import { ApiError } from '../api/types'

export function formatearFecha(iso: string | null | undefined): string {
  if (!iso) {
    return '—'
  }
  const [anio, mes, dia] = iso.slice(0, 10).split('-')
  if (!anio || !mes || !dia) {
    return iso
  }
  return `${dia}/${mes}/${anio}`
}

export function formatearFechaHora(iso: string | null | undefined): string {
  if (!iso) {
    return '—'
  }
  const fecha = new Date(iso)
  if (Number.isNaN(fecha.getTime())) {
    return iso
  }
  return fecha.toLocaleString('es', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

export function diasHasta(iso: string, hoy = new Date()): number {
  const [anio, mes, dia] = iso.slice(0, 10).split('-').map(Number)
  const objetivo = Date.UTC(anio, mes - 1, dia)
  const actual = Date.UTC(hoy.getFullYear(), hoy.getMonth(), hoy.getDate())
  return Math.round((objetivo - actual) / 86_400_000)
}

export interface EstadoVisual {
  clave: 'ACTIVA' | 'POR_VENCER' | 'VENCIDA' | 'REVOCADA' | 'RENOVADA'
  etiqueta: string
  detalle: string
}

export function estadoVisual(estado: string, fechaVencimiento: string): EstadoVisual {
  if (estado === 'ACTIVA') {
    const dias = diasHasta(fechaVencimiento)
    if (dias <= 30) {
      return {
        clave: 'POR_VENCER',
        etiqueta: 'Por vencer',
        detalle: dias < 0 ? 'Vencida' : dias === 0 ? 'Vence hoy' : `Vence en ${dias} días`,
      }
    }
    return { clave: 'ACTIVA', etiqueta: 'Activa', detalle: 'En vigor' }
  }
  const etiquetas: Record<string, string> = {
    VENCIDA: 'Vencida',
    REVOCADA: 'Revocada',
    RENOVADA: 'Renovada',
  }
  const etiqueta = etiquetas[estado] ?? estado
  return { clave: (estado as EstadoVisual['clave']) ?? 'VENCIDA', etiqueta, detalle: etiqueta }
}

export function abreviarHash(hash: string): string {
  if (hash.length <= 16) {
    return hash
  }
  return `${hash.slice(0, 4)}…${hash.slice(-4)}`
}

export function mensajeError(error: unknown): string {
  if (error instanceof ApiError) {
    const detalles = Object.values(error.errores)
    if (detalles.length > 0) {
      return `${error.message}: ${detalles.join('. ')}`
    }
    return error.message
  }
  if (error instanceof Error) {
    return error.message
  }
  return 'Ha ocurrido un error inesperado'
}
