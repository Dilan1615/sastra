import { useEffect, useId, type ReactNode } from 'react'

interface ModalProps {
  titulo: string
  children: ReactNode
  abierto: boolean
  onCerrar: () => void
}

export function Modal({ titulo, children, abierto, onCerrar }: ModalProps) {
  const id = useId()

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
    <div className="modal-fondo" onMouseDown={(evento) => evento.target === evento.currentTarget && onCerrar()}>
      <div className="modal" role="dialog" aria-modal="true" aria-labelledby={id}>
        <h2 id={id}>{titulo}</h2>
        {children}
      </div>
    </div>
  )
}
