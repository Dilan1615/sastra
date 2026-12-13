import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { MemoryRouter } from 'react-router-dom'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { RutasApp } from '../App'
import { setAccessToken } from '../api/client'
import type { Autorizacion, Proyecto, TokenResponse, Usuario } from '../api/types'
import { SesionProvider } from '../session/SesionContext'

const usuario: Usuario = {
  id: 1,
  nombre: 'María Ríos',
  correo: 'maria@example.com',
  rol: 'DESARROLLADOR',
}

const sesion: TokenResponse = {
  accessToken: 'token-de-prueba',
  tokenType: 'Bearer',
  expiresIn: 900,
  usuario,
}

function fechaEnDias(dias: number): string {
  const fecha = new Date()
  fecha.setDate(fecha.getDate() + dias)
  return fecha.toISOString().slice(0, 10)
}

const proyecto: Proyecto = {
  id: 1,
  nombre: 'API Pagos',
  urlRepositorio: 'https://github.com/org/api-pagos',
  tecnologia: 'Java',
  propietarioId: 1,
  propietarioNombre: 'María Ríos',
  rolActual: 'PROPIETARIO',
  puedeGestionar: true,
  autorizaciones: 1,
}

const autorizacion: Autorizacion = {
  id: 14,
  proyectoId: 1,
  estado: 'ACTIVA',
  fecha: fechaEnDias(-10),
  fechaVencimiento: fechaEnDias(80),
  hashSha256: 'a9f2c31d4b5e6f708192a3b4c5d6e7f8091a2b3c4d5e6f708192a3b4c5d6e7f8',
  ramas: ['main', 'develop'],
  registradaPor: 'María Ríos',
  puedeGestionar: true,
  creadoEn: '2026-03-10T09:14:00Z',
  actualizadoEn: '2026-03-10T09:14:00Z',
}

const servidor = setupServer()

beforeAll(() => servidor.listen({ onUnhandledFrame: 'error' }))
afterAll(() => servidor.close())
beforeEach(() => setAccessToken(null))
afterEach(() => {
  servidor.resetHandlers()
  setAccessToken(null)
})

function sinSesion() {
  servidor.use(
    http.post('/api/auth/refresh', () => new HttpResponse(null, { status: 401 })),
  )
}

function conSesion() {
  servidor.use(
    http.post('/api/auth/refresh', () => HttpResponse.json(sesion)),
    http.get('/api/proyectos', () => HttpResponse.json([proyecto])),
  )
}

function renderizar(ruta: string) {
  return render(
    <MemoryRouter initialEntries={[ruta]}>
      <SesionProvider>
        <RutasApp />
      </SesionProvider>
    </MemoryRouter>,
  )
}

// jsdom no puede leer los bytes de un Blob al serializar multipart; para las
// pruebas de envío se simula la respuesta y se deja el resto a MSW.
function simularEnvio(ruta: string, estado: number, cuerpo: unknown) {
  const original = globalThis.fetch
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (entrada, init) => {
    const url = typeof entrada === 'string' ? entrada : entrada instanceof Request ? entrada.url : String(entrada)
    if (init?.method === 'POST' && url.endsWith(ruta)) {
      return new Response(JSON.stringify(cuerpo), {
        status: estado,
        headers: { 'Content-Type': 'application/json' },
      })
    }
    return original(entrada, init)
  })
}

describe('autenticación en la interfaz', () => {
  it('redirige a /login cuando no hay sesión', async () => {
    sinSesion()
    renderizar('/proyectos')

    expect(await screen.findByRole('heading', { name: 'Iniciar sesión' })).toBeInTheDocument()
  })

  it('recupera la sesión al recargar usando el refresh', async () => {
    conSesion()
    renderizar('/proyectos')

    expect(await screen.findByText('API Pagos')).toBeInTheDocument()
    expect(screen.getByText('María Ríos')).toBeInTheDocument()
  })

  it('inicia sesión y redirige al listado de proyectos', async () => {
    sinSesion()
    servidor.use(
      http.post('/api/auth/login', () => HttpResponse.json(sesion)),
      http.get('/api/proyectos', () => HttpResponse.json([proyecto])),
    )
    const usuarioEvento = userEvent.setup()
    renderizar('/login')

    await usuarioEvento.type(await screen.findByLabelText('Correo'), 'maria@example.com')
    await usuarioEvento.type(screen.getByLabelText('Contraseña'), 'Secreta123')
    await usuarioEvento.click(screen.getByRole('button', { name: 'Iniciar sesión' }))

    expect(await screen.findByRole('heading', { name: 'Proyectos' })).toBeInTheDocument()
    expect(await screen.findByText('API Pagos')).toBeInTheDocument()
  })

  it('muestra el error de credenciales y conserva el correo', async () => {
    sinSesion()
    servidor.use(
      http.post('/api/auth/login', () =>
        HttpResponse.json({ detail: 'Credenciales inválidas' }, { status: 401 }),
      ),
    )
    const usuarioEvento = userEvent.setup()
    renderizar('/login')

    const correo = await screen.findByLabelText('Correo')
    await usuarioEvento.type(correo, 'maria@example.com')
    await usuarioEvento.type(screen.getByLabelText('Contraseña'), 'incorrecta')
    await usuarioEvento.click(screen.getByRole('button', { name: 'Iniciar sesión' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Credenciales inválidas')
    expect(correo).toHaveValue('maria@example.com')
  })

  it('informa el correo duplicado al registrarse', async () => {
    sinSesion()
    servidor.use(
      http.post('/api/auth/registro', () =>
        HttpResponse.json({ detail: 'El correo ya está registrado' }, { status: 409 }),
      ),
    )
    const usuarioEvento = userEvent.setup()
    renderizar('/registro')

    await usuarioEvento.type(await screen.findByLabelText('Nombre'), 'María Ríos')
    await usuarioEvento.type(screen.getByLabelText('Correo'), 'maria@example.com')
    await usuarioEvento.type(screen.getByLabelText('Contraseña'), 'Secreta123')
    await usuarioEvento.click(screen.getByRole('button', { name: 'Crear cuenta' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Ya existe una cuenta con ese correo')
  })

  it('valida la política de contraseña antes de enviar', async () => {
    sinSesion()
    const usuarioEvento = userEvent.setup()
    renderizar('/registro')

    await usuarioEvento.type(await screen.findByLabelText('Nombre'), 'María Ríos')
    await usuarioEvento.type(screen.getByLabelText('Correo'), 'maria@example.com')
    await usuarioEvento.type(screen.getByLabelText('Contraseña'), 'debil')
    await usuarioEvento.click(screen.getByRole('button', { name: 'Crear cuenta' }))

    expect(await screen.findByText('La contraseña debe tener al menos 8 caracteres')).toBeInTheDocument()
  })
})

describe('autorizaciones en la interfaz', () => {
  it('lista las autorizaciones con estado, ramas y hash', async () => {
    conSesion()
    servidor.use(
      http.get('/api/proyectos/1', () => HttpResponse.json(proyecto)),
      http.get('/api/proyectos/1/autorizaciones', () => HttpResponse.json([autorizacion])),
    )
    renderizar('/proyectos/1/autorizaciones')

    expect(await screen.findByText('AUT-14')).toBeInTheDocument()
    expect(screen.getAllByText('main').length).toBeGreaterThan(0)
    expect(screen.getByText('a9f2…e7f8')).toBeInTheDocument()
    expect(screen.getByText('Registrar autorización')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Revocar' })).toBeInTheDocument()
  })

  it('muestra la vista de revisor sin acciones de gestión', async () => {
    servidor.use(
      http.post('/api/auth/refresh', () =>
        HttpResponse.json({ ...sesion, usuario: { ...usuario, id: 2, nombre: 'Juan Pérez' } }),
      ),
    )
    servidor.use(
      http.get('/api/proyectos/1', () =>
        HttpResponse.json({
          ...proyecto,
          propietarioId: 1,
          propietarioNombre: 'María Ríos',
          rolActual: 'REVISOR',
          puedeGestionar: false,
        }),
      ),
      http.get('/api/proyectos/1/autorizaciones', () =>
        HttpResponse.json([{ ...autorizacion, puedeGestionar: false }]),
      ),
    )
    renderizar('/proyectos/1/autorizaciones')

    expect(await screen.findByText('Solo lectura (revisor)')).toBeInTheDocument()
    expect(await screen.findByText('AUT-14')).toBeInTheDocument()
    expect(screen.queryByText('Registrar autorización')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Revocar' })).not.toBeInTheDocument()
    expect(screen.queryByText('Renovar')).not.toBeInTheDocument()
  })

  it('registra una autorización con PDF y ramas', async () => {
    conSesion()
    servidor.use(
      http.get('/api/proyectos/1', () => HttpResponse.json(proyecto)),
      http.get('/api/proyectos/1/autorizaciones/14', () => HttpResponse.json(autorizacion)),
    )
    simularEnvio('/api/proyectos/1/autorizaciones', 201, autorizacion)
    const usuarioEvento = userEvent.setup()
    renderizar('/proyectos/1/autorizaciones/registrar')

    const archivo = new File(['%PDF-1.4\nprueba\n%%EOF'], 'autorizacion.pdf', {
      type: 'application/pdf',
    })
    await usuarioEvento.upload(await screen.findByLabelText('Archivo PDF firmado'), archivo)
    await usuarioEvento.type(screen.getByLabelText('Ramas cubiertas'), 'main')
    await usuarioEvento.click(screen.getByRole('button', { name: 'Añadir rama' }))
    await usuarioEvento.click(screen.getByRole('button', { name: 'Registrar autorización' }))

    expect(await screen.findByRole('heading', { name: 'AUT-14' })).toBeInTheDocument()
  })

  it('muestra el conflicto cuando una rama ya está cubierta', async () => {
    conSesion()
    servidor.use(
      http.get('/api/proyectos/1', () => HttpResponse.json(proyecto)),
    )
    simularEnvio('/api/proyectos/1/autorizaciones', 409, {
      detail: "La rama 'main' ya está cubierta por una autorización activa",
    })
    const usuarioEvento = userEvent.setup()
    renderizar('/proyectos/1/autorizaciones/registrar')

    const archivo = new File(['%PDF-1.4'], 'autorizacion.pdf', { type: 'application/pdf' })
    await usuarioEvento.upload(await screen.findByLabelText('Archivo PDF firmado'), archivo)
    await usuarioEvento.type(screen.getByLabelText('Ramas cubiertas'), 'main')
    await usuarioEvento.click(screen.getByRole('button', { name: 'Añadir rama' }))
    await usuarioEvento.click(screen.getByRole('button', { name: 'Registrar autorización' }))

    expect(await screen.findByRole('alert')).toHaveTextContent("La rama 'main' ya está cubierta")
  })

  it('exige confirmación antes de revocar y actualiza el estado', async () => {
    conSesion()
    servidor.use(
      http.get('/api/proyectos/1', () => HttpResponse.json(proyecto)),
      http.get('/api/proyectos/1/autorizaciones', () => HttpResponse.json([autorizacion])),
      http.post('/api/proyectos/1/autorizaciones/14/revocar', () =>
        HttpResponse.json({ ...autorizacion, estado: 'REVOCADA' }),
      ),
    )
    const usuarioEvento = userEvent.setup()
    renderizar('/proyectos/1/autorizaciones')

    await usuarioEvento.click(await screen.findByRole('button', { name: 'Revocar' }))
    const dialogo = screen.getByRole('dialog', { name: 'Revocar autorización' })
    expect(dialogo).toBeInTheDocument()
    expect(screen.getByText(/quedará inhabilitada de inmediato/)).toBeInTheDocument()

    await usuarioEvento.click(within(dialogo).getByRole('button', { name: 'Revocar autorización' }))

    await waitFor(() => {
      expect(screen.getByText('Revocada', { selector: '.estado' })).toBeInTheDocument()
    })
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })
})
