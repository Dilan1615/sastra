export type EstadoAutorizacion = 'ACTIVA' | 'REVOCADA' | 'VENCIDA' | 'RENOVADA'

export type RolProyecto = 'PROPIETARIO' | 'REVISOR'

export interface Usuario {
  id: number
  nombre: string
  correo: string
  rol: string
}

export interface TokenResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  usuario: Usuario
}

export interface Revisor {
  id: number
  nombre: string
  correo: string
}

export interface Proyecto {
  id: number
  nombre: string
  urlRepositorio: string
  tecnologia: string
  propietarioId: number
  propietarioNombre: string
  rolActual: RolProyecto
  puedeGestionar: boolean
  autorizaciones: number
  revisores: Revisor[]
}

export interface ProyectoRequest {
  nombre: string
  urlRepositorio: string
  tecnologia: string
}

export interface Autorizacion {
  id: number
  proyectoId: number
  estado: EstadoAutorizacion
  fecha: string
  fechaVencimiento: string
  hashSha256: string
  ramas: string[]
  registradaPor: string
  puedeGestionar: boolean
  creadoEn: string
  actualizadoEn: string
}

export interface ProblemDetail {
  title?: string
  detail?: string
  status?: number
  errores?: Record<string, string>
}

export class ApiError extends Error {
  readonly status: number
  readonly errores: Record<string, string>

  constructor(status: number, message: string, errores: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.errores = errores
  }
}
