import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useSesion } from '../session/SesionContext'

export function AppShell() {
  const { usuario, cerrarSesion } = useSesion()
  const navegar = useNavigate()

  const salir = async () => {
    await cerrarSesion()
    navegar('/login', { replace: true })
  }

  return (
    <div className="shell">
      <a className="saltar" href="#contenido">
        Saltar al contenido
      </a>
      <aside className="sidebar" aria-label="Navegación principal">
        <div className="marca">
          <strong>SASTRA</strong>
          <span>Security Ops</span>
        </div>

        <nav className="nav">
          <NavLink to="/proyectos" className={({ isActive }) => (isActive ? 'activo' : '')}>
            Proyectos
          </NavLink>
          <span className="inactivo">
            Autorizaciones <small>por proyecto</small>
          </span>
          <span className="inactivo">
            Ejecuciones <small>próximamente</small>
          </span>
          <span className="inactivo">
            Hallazgos <small>próximamente</small>
          </span>
        </nav>

        <div className="sesion">
          <div className="usuario">
            <strong>{usuario?.nombre}</strong>
            <span>{usuario?.correo}</span>
          </div>
          <button type="button" className="boton secundario pequeno" onClick={salir}>
            Cerrar sesión
          </button>
        </div>
      </aside>

      <main className="contenido" id="contenido">
        <Outlet />
      </main>
    </div>
  )
}
