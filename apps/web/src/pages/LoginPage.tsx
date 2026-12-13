import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useSesion } from '../session/SesionContext'
import { mensajeError } from '../util/formato'

export function LoginPage() {
  const { iniciarSesion } = useSesion()
  const navegar = useNavigate()
  const ubicacion = useLocation()
  const desde = (ubicacion.state as { desde?: string } | null)?.desde ?? '/proyectos'

  const [correo, setCorreo] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)

  const enviar = async (evento: FormEvent) => {
    evento.preventDefault()
    setError('')
    setEnviando(true)
    try {
      await iniciarSesion(correo.trim(), password)
      navegar(desde, { replace: true })
    } catch (fallo) {
      setError(mensajeError(fallo))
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
          <h1>Iniciar sesión</h1>
          <p className="subtitulo">Accede con tu cuenta de desarrollador o revisor.</p>

          {error && (
            <div className="mensaje error" role="alert" style={{ marginBottom: 20 }}>
              {error}
            </div>
          )}

          <form className="formulario" onSubmit={enviar} noValidate>
            <div className="campo">
              <label htmlFor="correo">Correo</label>
              <input
                id="correo"
                type="email"
                autoComplete="email"
                value={correo}
                onChange={(evento) => setCorreo(evento.target.value)}
                required
              />
            </div>

            <div className="campo">
              <label htmlFor="password">Contraseña</label>
              <input
                id="password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(evento) => setPassword(evento.target.value)}
                required
              />
            </div>

            <button type="submit" className="boton" disabled={enviando}>
              {enviando ? 'Iniciando…' : 'Iniciar sesión'}
            </button>
          </form>
        </div>

        <p className="pie">
          ¿No tienes cuenta? <Link to="/registro">Crear una cuenta</Link>
        </p>
      </div>
    </div>
  )
}
