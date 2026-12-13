import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AppShell } from './components/AppShell'
import { RutaProtegida, RutaPublica } from './components/Rutas'
import { AutorizacionDetallePage } from './pages/AutorizacionDetallePage'
import { AutorizacionesPage } from './pages/AutorizacionesPage'
import { LoginPage } from './pages/LoginPage'
import { ProyectosPage } from './pages/ProyectosPage'
import { RegistrarAutorizacionPage } from './pages/RegistrarAutorizacionPage'
import { RegistroPage } from './pages/RegistroPage'
import { RenovarAutorizacionPage } from './pages/RenovarAutorizacionPage'
import { SesionProvider } from './session/SesionContext'

export function RutasApp() {
  return (
    <Routes>
      <Route element={<RutaPublica />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/registro" element={<RegistroPage />} />
      </Route>

      <Route element={<RutaProtegida />}>
        <Route element={<AppShell />}>
          <Route path="/proyectos" element={<ProyectosPage />} />
          <Route path="/proyectos/:proyectoId/autorizaciones" element={<AutorizacionesPage />} />
          <Route
            path="/proyectos/:proyectoId/autorizaciones/registrar"
            element={<RegistrarAutorizacionPage />}
          />
          <Route
            path="/proyectos/:proyectoId/autorizaciones/:autorizacionId"
            element={<AutorizacionDetallePage />}
          />
          <Route
            path="/proyectos/:proyectoId/autorizaciones/:autorizacionId/renovar"
            element={<RenovarAutorizacionPage />}
          />
        </Route>
      </Route>

      <Route path="/" element={<Navigate to="/proyectos" replace />} />
      <Route path="*" element={<Navigate to="/proyectos" replace />} />
    </Routes>
  )
}

export default function App() {
  return (
    <BrowserRouter>
      <SesionProvider>
        <RutasApp />
      </SesionProvider>
    </BrowserRouter>
  )
}
