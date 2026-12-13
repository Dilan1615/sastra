import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, renovarSesion, setAccessToken } from '../api/client'
import type { Usuario } from '../api/types'

interface SesionContexto {
  usuario: Usuario | null
  cargando: boolean
  iniciarSesion: (correo: string, password: string) => Promise<void>
  registrarse: (nombre: string, correo: string, password: string) => Promise<void>
  cerrarSesion: () => Promise<void>
}

const Contexto = createContext<SesionContexto | null>(null)

export function SesionProvider({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(null)
  const [cargando, setCargando] = useState(true)

  useEffect(() => {
    let vigente = true
    renovarSesion()
      .then((sesion) => {
        if (vigente && sesion) {
          setUsuario(sesion.usuario)
        }
      })
      .finally(() => {
        if (vigente) {
          setCargando(false)
        }
      })
    return () => {
      vigente = false
    }
  }, [])

  const iniciarSesion = useCallback(async (correo: string, password: string) => {
    const sesion = await api.login(correo, password)
    setUsuario(sesion.usuario)
  }, [])

  const registrarse = useCallback(async (nombre: string, correo: string, password: string) => {
    await api.registro(nombre, correo, password)
    const sesion = await api.login(correo, password)
    setUsuario(sesion.usuario)
  }, [])

  const cerrarSesion = useCallback(async () => {
    await api.logout()
    setAccessToken(null)
    setUsuario(null)
  }, [])

  const valor = useMemo(
    () => ({ usuario, cargando, iniciarSesion, registrarse, cerrarSesion }),
    [usuario, cargando, iniciarSesion, registrarse, cerrarSesion],
  )

  return <Contexto.Provider value={valor}>{children}</Contexto.Provider>
}

export function useSesion(): SesionContexto {
  const contexto = useContext(Contexto)
  if (!contexto) {
    throw new Error('useSesion debe usarse dentro de SesionProvider')
  }
  return contexto
}
