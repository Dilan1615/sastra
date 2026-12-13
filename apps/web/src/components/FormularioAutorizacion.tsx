import { useState, type FormEvent } from 'react'
import { mensajeError } from '../util/formato'
import { RamasEditor } from './RamasEditor'

interface FormularioAutorizacionProps {
  ramasIniciales?: string[]
  fechaInicial?: string
  etiquetaBoton: string
  onGuardar: (datos: FormData) => Promise<void>
  onCancelar: () => void
}

function hoyIso(): string {
  const ahora = new Date()
  const mes = String(ahora.getMonth() + 1).padStart(2, '0')
  const dia = String(ahora.getDate()).padStart(2, '0')
  return `${ahora.getFullYear()}-${mes}-${dia}`
}

export function FormularioAutorizacion({
  ramasIniciales = [],
  fechaInicial,
  etiquetaBoton,
  onGuardar,
  onCancelar,
}: FormularioAutorizacionProps) {
  const [pdf, setPdf] = useState<File | null>(null)
  const [hash, setHash] = useState('')
  const [fecha, setFecha] = useState(fechaInicial ?? hoyIso())
  const [ramas, setRamas] = useState<string[]>(ramasIniciales)
  const [error, setError] = useState('')
  const [errores, setErrores] = useState<{ pdf?: string; hash?: string; ramas?: string }>({})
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
    if (hash.trim() && !/^[0-9a-fA-F]{64}$/.test(hash.trim())) {
      encontrados.hash = 'El hash debe tener 64 caracteres hexadecimales'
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
    if (fecha) {
      datos.append('fecha', fecha)
    }
    if (hash.trim()) {
      datos.append('hashSha256', hash.trim())
    }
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
            <span className="ayuda">Máximo 10 MB. El sistema valida la firma %PDF y calcula el hash.</span>
            {pdf && <span className="ayuda">Seleccionado: {pdf.name}</span>}
            {errores.pdf && <span className="error">{errores.pdf}</span>}
          </div>

          <div className="campo mono">
            <label htmlFor="hash">Hash SHA-256</label>
            <input
              id="hash"
              type="text"
              value={hash}
              placeholder="64 caracteres hexadecimales (opcional)"
              onChange={(evento) => setHash(evento.target.value)}
              aria-invalid={Boolean(errores.hash)}
            />
            <span className="ayuda">
              Si lo indicas, debe corresponder al PDF. Si lo dejas vacío, el servidor lo calcula.
            </span>
            {errores.hash && <span className="error">{errores.hash}</span>}
          </div>
        </div>
      </section>

      <section className="panel">
        <h2>Vigencia</h2>
        <div className="formulario ancho">
          <div className="campo">
            <label htmlFor="fecha">Fecha de autorización</label>
            <input
              id="fecha"
              type="date"
              value={fecha}
              onChange={(evento) => setFecha(evento.target.value)}
            />
            <span className="ayuda">La fecha de vencimiento se calcula automáticamente (+3 meses).</span>
          </div>
        </div>
      </section>

      <section className="panel">
        <h2>Ramas autorizadas</h2>
        <RamasEditor ramas={ramas} onCambiar={setRamas} deshabilitado={enviando} />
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
