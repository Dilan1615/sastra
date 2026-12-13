import { estadoVisual } from '../util/formato'

export function EstadoBadge({ estado, fechaVencimiento }: { estado: string; fechaVencimiento: string }) {
  const visual = estadoVisual(estado, fechaVencimiento)
  return (
    <span className={`estado ${visual.clave}`} title={visual.detalle}>
      {visual.etiqueta}
    </span>
  )
}
