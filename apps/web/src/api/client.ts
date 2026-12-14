import {
  ApiError,
  type Autorizacion,
  type ProblemDetail,
  type Proyecto,
  type ProyectoRequest,
  type Revisor,
  type TokenResponse,
} from './types'

const BASE = '/api'

// El token de acceso vive solo en memoria; el de renovación viaja en cookie HttpOnly.
let accessToken: string | null = null
let refreshEnCurso: Promise<TokenResponse | null> | null = null

export function setAccessToken(token: string | null) {
  accessToken = token
}

async function leerError(respuesta: Response): Promise<ApiError> {
  let problema: ProblemDetail = {}
  try {
    problema = (await respuesta.json()) as ProblemDetail
  } catch {
    // Respuesta sin cuerpo JSON.
  }
  const mensaje = problema.detail || problema.title || `Error ${respuesta.status}`
  return new ApiError(respuesta.status, mensaje, problema.errores ?? {})
}

async function enviar(ruta: string, init: RequestInit, token: string | null): Promise<Response> {
  const cabeceras = new Headers(init.headers)
  if (token) {
    cabeceras.set('Authorization', `Bearer ${token}`)
  }
  if (init.body && !(init.body instanceof FormData) && !cabeceras.has('Content-Type')) {
    cabeceras.set('Content-Type', 'application/json')
  }
  return fetch(`${BASE}${ruta}`, { ...init, headers: cabeceras, credentials: 'include' })
}

async function solicitar<T>(ruta: string, init: RequestInit = {}): Promise<T> {
  let respuesta = await enviar(ruta, init, accessToken)

  if (respuesta.status === 401 && accessToken && !ruta.startsWith('/auth/')) {
    const renovado = await renovarSesion()
    if (renovado) {
      respuesta = await enviar(ruta, init, renovado.accessToken)
    }
  }

  if (!respuesta.ok) {
    throw await leerError(respuesta)
  }
  if (respuesta.status === 204) {
    return undefined as T
  }
  return (await respuesta.json()) as T
}

export async function renovarSesion(): Promise<TokenResponse | null> {
  if (refreshEnCurso) {
    return refreshEnCurso
  }
  refreshEnCurso = (async () => {
    try {
      const respuesta = await fetch(`${BASE}/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
      })
      if (!respuesta.ok) {
        accessToken = null
        return null
      }
      const sesion = (await respuesta.json()) as TokenResponse
      accessToken = sesion.accessToken
      return sesion
    } catch {
      accessToken = null
      return null
    } finally {
      refreshEnCurso = null
    }
  })()
  return refreshEnCurso
}

export const api = {
  async login(correo: string, password: string): Promise<TokenResponse> {
    const sesion = await solicitar<TokenResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ correo, password }),
    })
    accessToken = sesion.accessToken
    return sesion
  },

  async registro(nombre: string, correo: string, password: string): Promise<void> {
    await solicitar<void>('/auth/registro', {
      method: 'POST',
      body: JSON.stringify({ nombre, correo, password }),
    })
  },

  async logout(): Promise<void> {
    try {
      await fetch(`${BASE}/auth/logout`, { method: 'POST', credentials: 'include' })
    } finally {
      accessToken = null
    }
  },

  proyectos(): Promise<Proyecto[]> {
    return solicitar<Proyecto[]>('/proyectos')
  },

  proyecto(proyectoId: number): Promise<Proyecto> {
    return solicitar<Proyecto>(`/proyectos/${proyectoId}`)
  },

  crearProyecto(datos: ProyectoRequest): Promise<Proyecto> {
    return solicitar<Proyecto>('/proyectos', {
      method: 'POST',
      body: JSON.stringify(datos),
    })
  },

  editarProyecto(proyectoId: number, datos: ProyectoRequest): Promise<Proyecto> {
    return solicitar<Proyecto>(`/proyectos/${proyectoId}`, {
      method: 'PUT',
      body: JSON.stringify(datos),
    })
  },

  revisores(proyectoId: number): Promise<Revisor[]> {
    return solicitar<Revisor[]>(`/proyectos/${proyectoId}/revisores`)
  },

  agregarRevisor(proyectoId: number, correo: string): Promise<Revisor> {
    return solicitar<Revisor>(`/proyectos/${proyectoId}/revisores`, {
      method: 'POST',
      body: JSON.stringify({ correo }),
    })
  },

  quitarRevisor(proyectoId: number, desarrolladorId: number): Promise<void> {
    return solicitar<void>(`/proyectos/${proyectoId}/revisores/${desarrolladorId}`, {
      method: 'DELETE',
    })
  },

  autorizaciones(proyectoId: number): Promise<Autorizacion[]> {
    return solicitar<Autorizacion[]>(`/proyectos/${proyectoId}/autorizaciones`)
  },

  autorizacion(proyectoId: number, autorizacionId: number): Promise<Autorizacion> {
    return solicitar<Autorizacion>(`/proyectos/${proyectoId}/autorizaciones/${autorizacionId}`)
  },

  registrar(proyectoId: number, datos: FormData): Promise<Autorizacion> {
    return solicitar<Autorizacion>(`/proyectos/${proyectoId}/autorizaciones`, {
      method: 'POST',
      body: datos,
    })
  },

  renovar(proyectoId: number, autorizacionId: number, datos: FormData): Promise<Autorizacion> {
    return solicitar<Autorizacion>(`/proyectos/${proyectoId}/autorizaciones/${autorizacionId}/renovar`, {
      method: 'POST',
      body: datos,
    })
  },

  revocar(proyectoId: number, autorizacionId: number): Promise<Autorizacion> {
    return solicitar<Autorizacion>(
      `/proyectos/${proyectoId}/autorizaciones/${autorizacionId}/revocar`,
      { method: 'POST' },
    )
  },

  async descargarDocumento(proyectoId: number, autorizacionId: number): Promise<Blob> {
    let respuesta = await enviar(
      `/proyectos/${proyectoId}/autorizaciones/${autorizacionId}/documento`,
      {},
      accessToken,
    )
    if (respuesta.status === 401 && accessToken) {
      const renovado = await renovarSesion()
      if (renovado) {
        respuesta = await enviar(
          `/proyectos/${proyectoId}/autorizaciones/${autorizacionId}/documento`,
          {},
          renovado.accessToken,
        )
      }
    }
    if (!respuesta.ok) {
      throw await leerError(respuesta)
    }
    return respuesta.blob()
  },
}
