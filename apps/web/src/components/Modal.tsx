import { useEffect, useId, useRef, type ReactNode } from 'react'

interface ModalProps {
  titulo: string
  children: ReactNode
  abierto: boolean
  onCerrar: () => void
}

export function Modal({ titulo, children, abierto, onCerrar }: ModalProps) {
  const id = useId()
  const contenedor = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!abierto) {
      return
    }
    const anterior = document.activeElement instanceof HTMLElement ? document.activeElement : null
    const foco = contenedor.current?.querySelector<HTMLElement>(
      'input:not([type="hidden"]), select, textarea, button',
    )
    foco?.focus()
    const desborde = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.body.style.overflow = desborde
      anterior?.focus()
    }
  }, [abierto])

  useEffect(() => {
    if (!abierto) {
      return
    }
    const manejar = (evento: KeyboardEvent) => {
      if (evento.key === 'Escape') {
        onCerrar()
      }
    }
    document.addEventListener('keydown', manejar)
    return () => document.removeEventListener('keydown', manejar)
  }, [abierto, onCerrar])

  if (!abierto) {
    return null
  }

  return (
    <div
      className="modal-fondo"
      onMouseDown={(evento) => evento.target === evento.currentTarget && onCerrar()}
    >
      <div className="modal" role="dialog" aria-modal="true" aria-labelledby={id} ref={contenedor}>
        <h2 id={id}>{titulo}</h2>
        {children}
      </div>
    </div>
  )
}
