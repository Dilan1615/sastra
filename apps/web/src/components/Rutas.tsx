import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useSesion } from '../session/SesionContext'

export function RutaProtegida() {
  const { usuario, cargando } = useSesion()
  const ubicacion = useLocation()

  if (cargando) {
    return (
      <div className="cargando" role="status">
        Recuperando sesión…
      </div>
    )
  }

  if (!usuario) {
    return <Navigate to="/login" replace state={{ desde: ubicacion.pathname }} />
  }

  return <Outlet />
}

export function RutaPublica() {
  const { usuario, cargando } = useSesion()
  if (cargando) {
    return (
      <div className="cargando" role="status">
        Recuperando sesión…
      </div>
    )
  }
  if (usuario) {
    return <Navigate to="/proyectos" replace />
  }
  return <Outlet />
}
