import { useState } from 'react'

interface RamasEditorProps {
  ramas: string[]
  onCambiar: (ramas: string[]) => void
  deshabilitado?: boolean
}

export function RamasEditor({ ramas, onCambiar, deshabilitado = false }: RamasEditorProps) {
  const [entrada, setEntrada] = useState('')

  const agregar = () => {
    const limpia = entrada.trim()
    if (!limpia) {
      setEntrada('')
      return
    }
    if (!ramas.includes(limpia)) {
      onCambiar([...ramas, limpia])
    }
    setEntrada('')
  }

  return (
    <div className="campo">
      <label htmlFor="rama-nueva">Ramas cubiertas</label>
      <div className="fila">
        <input
          id="rama-nueva"
          type="text"
          value={entrada}
          placeholder="main, develop, release/1.x…"
          disabled={deshabilitado}
          onChange={(evento) => setEntrada(evento.target.value)}
          onKeyDown={(evento) => {
            if (evento.key === 'Enter') {
              evento.preventDefault()
              agregar()
            }
          }}
        />
        <button type="button" className="boton secundario" onClick={agregar} disabled={deshabilitado}>
          Añadir rama
        </button>
      </div>
      <span className="ayuda">Define qué ramas cubre esta autorización. Mínimo una.</span>
      {ramas.length > 0 ? (
        <ul className="chips" aria-label="Ramas seleccionadas">
          {ramas.map((rama) => (
            <li key={rama} className="chip">
              {rama}
              {!deshabilitado && (
                <button
                  type="button"
                  className="boton enlace pequeno"
                  aria-label={`Quitar ${rama}`}
                  onClick={() => onCambiar(ramas.filter((valor) => valor !== rama))}
                >
                  ×
                </button>
              )}
            </li>
          ))}
        </ul>
      ) : (
        <span className="error">Debe indicar al menos una rama.</span>
      )}
    </div>
  )
}
