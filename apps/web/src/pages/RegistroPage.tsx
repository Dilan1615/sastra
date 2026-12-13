import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ApiError } from '../api/types'
import { useSesion } from '../session/SesionContext'
import { mensajeError } from '../util/formato'

interface Errores {
  nombre?: string
  correo?: string
  password?: string
}

function validar(nombre: string, correo: string, password: string): Errores {
  const errores: Errores = {}
  if (!nombre.trim()) {
    errores.nombre = 'El nombre es obligatorio'
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo.trim())) {
    errores.correo = 'Introduce un correo válido'
  }
  if (password.length < 8) {
    errores.password = 'La contraseña debe tener al menos 8 caracteres'
  } else if (!/[A-Z]/.test(password) || !/[a-z]/.test(password) || !/\d/.test(password)) {
    errores.password = 'La contraseña debe incluir mayúscula, minúscula y dígito'
  }
  return errores
}

export function RegistroPage() {
  const { registrarse } = useSesion()
  const navegar = useNavigate()

  const [nombre, setNombre] = useState('')
  const [correo, setCorreo] = useState('')
  const [password, setPassword] = useState('')
  const [errores, setErrores] = useState<Errores>({})
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)

  const enviar = async (evento: FormEvent) => {
    evento.preventDefault()
    setError('')
    const encontrados = validar(nombre, correo, password)
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) {
      return
    }

    setEnviando(true)
    try {
      await registrarse(nombre.trim(), correo.trim(), password)
      navegar('/proyectos', { replace: true })
    } catch (fallo) {
      if (fallo instanceof ApiError && fallo.status === 409) {
        setError('Ya existe una cuenta con ese correo')
      } else {
        setError(mensajeError(fallo))
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="acceso">
      <div className="acceso-caja">
        <div className="acceso-marca">
          <strong>SASTRA</strong>
          <p>Gestión de autorizaciones para análisis SAST y SCA.</p>
        </div>

        <div className="panel">
          <h1>Crear cuenta</h1>
          <p className="subtitulo">La cuenta se crea con rol de desarrollador.</p>

          {error && (
            <div className="mensaje error" role="alert" style={{ marginBottom: 20 }}>
              {error}
            </div>
          )}

          <form className="formulario" onSubmit={enviar} noValidate>
            <div className="campo">
              <label htmlFor="nombre">Nombre</label>
              <input
                id="nombre"
                type="text"
                autoComplete="name"
                value={nombre}
                onChange={(evento) => setNombre(evento.target.value)}
                aria-invalid={Boolean(errores.nombre)}
              />
              {errores.nombre && <span className="error">{errores.nombre}</span>}
            </div>

            <div className="campo">
              <label htmlFor="correo">Correo</label>
              <input
                id="correo"
                type="email"
                autoComplete="email"
                value={correo}
                onChange={(evento) => setCorreo(evento.target.value)}
                aria-invalid={Boolean(errores.correo)}
              />
              {errores.correo && <span className="error">{errores.correo}</span>}
            </div>

            <div className="campo">
              <label htmlFor="password">Contraseña</label>
              <input
                id="password"
                type="password"
                autoComplete="new-password"
                value={password}
                onChange={(evento) => setPassword(evento.target.value)}
                aria-invalid={Boolean(errores.password)}
              />
              <span className="ayuda">Mínimo 8 caracteres, con mayúscula, minúscula y dígito.</span>
              {errores.password && <span className="error">{errores.password}</span>}
            </div>

            <button type="submit" className="boton" disabled={enviando}>
              {enviando ? 'Creando cuenta…' : 'Crear cuenta'}
            </button>
          </form>
        </div>

        <p className="pie">
          ¿Ya tienes cuenta? <Link to="/login">Iniciar sesión</Link>
        </p>
      </div>
    </div>
  )
}
