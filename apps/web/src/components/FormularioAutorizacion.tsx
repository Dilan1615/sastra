import { useState, type FormEvent } from 'react'
import { mensajeError } from '../util/formato'
import { RamasEditor } from './RamasEditor'

interface FormularioAutorizacionProps {
  ramasIniciales?: string[]
  ramasBloqueadas?: boolean
  etiquetaBoton: string
  onGuardar: (datos: FormData) => Promise<void>
  onCancelar: () => void
}

export function FormularioAutorizacion({
  ramasIniciales = [],
  ramasBloqueadas = false,
  etiquetaBoton,
  onGuardar,
  onCancelar,
}: FormularioAutorizacionProps) {
  const [pdf, setPdf] = useState<File | null>(null)
  const [ramas, setRamas] = useState<string[]>(ramasIniciales)
  const [error, setError] = useState('')
  const [errores, setErrores] = useState<{ pdf?: string; ramas?: string }>({})
  const [enviando, setEnviando] = useState(false)

  const enviar = async (evento: FormEvent) => {
    evento.preventDefault()
    setError('')
    const encontrados: typeof errores = {}
    if (!pdf) {
      encontrados.pdf = 'El PDF firmado es obligatorio'
    } else if (!pdf.name.toLowerCase().endsWith('.pdf')) {
      encontrados.pdf = 'El archivo debe tener extensión .pdf'
    }
    if (ramas.length === 0) {
      encontrados.ramas = 'Debe indicar al menos una rama'
    }
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0 || !pdf) {
      return
    }

    const datos = new FormData()
    datos.append('pdf', pdf)
    for (const rama of ramas) {
      datos.append('ramas', rama)
    }

    setEnviando(true)
    try {
      await onGuardar(datos)
    } catch (fallo) {
      setError(mensajeError(fallo))
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form className="formulario ancho" onSubmit={enviar} noValidate>
      {error && (
        <div className="mensaje error" role="alert">
          {error}
        </div>
      )}

      <section className="panel">
        <h2>Documento firmado</h2>
        <div className="formulario ancho">
          <div className="campo">
            <label htmlFor="pdf">Archivo PDF firmado</label>
            <input
              id="pdf"
              type="file"
              accept="application/pdf,.pdf"
              onChange={(evento) => setPdf(evento.target.files?.[0] ?? null)}
              aria-invalid={Boolean(errores.pdf)}
            />
            <span className="ayuda">
              Máximo 10 MB. El servidor valida la firma PDF y calcula el hash SHA-256; no debes
              enviarlo.
            </span>
            {pdf && <span className="ayuda">Seleccionado: {pdf.name}</span>}
            {errores.pdf && <span className="error">{errores.pdf}</span>}
          </div>
        </div>
      </section>

      <section className="panel">
        <h2>Vigencia e integridad</h2>
        <dl className="datos-servidor">
          <div>
            <dt>Fecha de autorización</dt>
            <dd>La fija el servidor con la fecha UTC del día.</dd>
          </div>
          <div>
            <dt>Vencimiento</dt>
            <dd>La fecha de autorización más 3 meses calendario.</dd>
          </div>
          <div>
            <dt>Hash SHA-256</dt>
            <dd>Se calcula al guardar el PDF y se verifica en cada descarga.</dd>
          </div>
        </dl>
      </section>

      <section className="panel">
        <h2>Ramas autorizadas</h2>
        {ramasBloqueadas ? (
          <>
            <ul className="chips" aria-label="Ramas de la autorización renovada">
              {ramas.map((rama) => (
                <li key={rama} className="chip">
                  {rama}
                </li>
              ))}
            </ul>
            <p className="ayuda" style={{ marginTop: 10 }}>
              La renovación conserva exactamente estas ramas. Para cubrir otras, registra una
              autorización nueva.
            </p>
          </>
        ) : (
          <RamasEditor ramas={ramas} onCambiar={setRamas} deshabilitado={enviando} />
        )}
        {errores.ramas && <span className="error">{errores.ramas}</span>}
      </section>

      <div className="acciones fin">
        <button type="button" className="boton secundario" onClick={onCancelar} disabled={enviando}>
          Cancelar
        </button>
        <button type="submit" className="boton" disabled={enviando}>
          {enviando ? 'Guardando…' : etiquetaBoton}
        </button>
      </div>
    </form>
  )
}
