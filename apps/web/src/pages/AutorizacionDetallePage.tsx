import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../api/client'
import type { Autorizacion, Proyecto } from '../api/types'
import { EstadoBadge } from '../components/EstadoBadge'
import { Modal } from '../components/Modal'
import { formatearFecha, formatearFechaHora, mensajeError } from '../util/formato'

export function AutorizacionDetallePage() {
  const { proyectoId, autorizacionId } = useParams()
  const idProyecto = Number(proyectoId)
  const idAutorizacion = Number(autorizacionId)
  const navegar = useNavigate()

  const [proyecto, setProyecto] = useState<Proyecto | null>(null)
  const [autorizacion, setAutorizacion] = useState<Autorizacion | null>(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [confirmar, setConfirmar] = useState(false)
  const [revocando, setRevocando] = useState(false)
  const [descargando, setDescargando] = useState(false)

  useEffect(() => {
    let vigente = true
    Promise.all([api.proyecto(idProyecto), api.autorizacion(idProyecto, idAutorizacion)])
      .then(([datosProyecto, datosAutorizacion]) => {
        if (vigente) {
          setProyecto(datosProyecto)
          setAutorizacion(datosAutorizacion)
        }
      })
      .catch((fallo) => {
        if (vigente) {
          setError(mensajeError(fallo))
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
  }, [idProyecto, idAutorizacion])

  const descargar = async () => {
    setDescargando(true)
    setError('')
    try {
      const blob = await api.descargarDocumento(idProyecto, idAutorizacion)
      const url = URL.createObjectURL(blob)
      const enlace = document.createElement('a')
      enlace.href = url
      enlace.download = `autorizacion-${idAutorizacion}.pdf`
      document.body.appendChild(enlace)
      enlace.click()
      enlace.remove()
      URL.revokeObjectURL(url)
    } catch (fallo) {
      setError(mensajeError(fallo))
    } finally {
      setDescargando(false)
    }
  }

  const revocar = async () => {
    if (!autorizacion) {
      return
    }
    setRevocando(true)
    try {
      const actualizada = await api.revocar(idProyecto, autorizacion.id)
      setAutorizacion(actualizada)
      setConfirmar(false)
    } catch (fallo) {
      setError(mensajeError(fallo))
      setConfirmar(false)
    } finally {
      setRevocando(false)
    }
  }

  if (cargando) {
    return (
      <div className="cargando" role="status">
        Cargando autorización…
      </div>
    )
  }

  if (!autorizacion) {
    return (
      <div className="mensaje error" role="alert">
        {error || 'La autorización no existe'}
      </div>
    )
  }

  const puedeGestionar = autorizacion.puedeGestionar
  const activa = autorizacion.estado === 'ACTIVA'

  return (
    <>
      <p className="migas">
        <Link to="/proyectos">Proyectos</Link> /{' '}
        <Link to={`/proyectos/${idProyecto}/autorizaciones`}>{proyecto?.nombre ?? 'Proyecto'}</Link> / AUT-
        {autorizacion.id}
      </p>

      <header className="encabezado">
        <div>
          <div className="fila">
            <h1>AUT-{autorizacion.id}</h1>
            <EstadoBadge estado={autorizacion.estado} fechaVencimiento={autorizacion.fechaVencimiento} />
          </div>
          <p className="subtitulo">
            Documento firmado e integridad de la autorización que habilita análisis en sus ramas.
          </p>
        </div>
        <div className="acciones">
          {puedeGestionar && activa && (
            <>
              <Link
                className="boton secundario"
                to={`/proyectos/${idProyecto}/autorizaciones/${autorizacion.id}/renovar`}
              >
                Renovar
              </Link>
              <button type="button" className="boton peligro" onClick={() => setConfirmar(true)}>
                Revocar
              </button>
            </>
          )}
          {!puedeGestionar && <span className="solo-lectura">Solo lectura (revisor)</span>}
        </div>
      </header>

      {error && (
        <div className="mensaje error" role="alert" style={{ marginBottom: 16 }}>
          {error}
        </div>
      )}

      <section className="ficha">
        <h2>Datos de la autorización</h2>
        <dl>
          <dt>Identificador</dt>
          <dd className="hash">AUT-{autorizacion.id}</dd>
          <dt>Estado</dt>
          <dd>
            <EstadoBadge estado={autorizacion.estado} fechaVencimiento={autorizacion.fechaVencimiento} />
          </dd>
          <dt>Proyecto</dt>
          <dd>{proyecto?.nombre ?? `#${idProyecto}`}</dd>
          <dt>Ramas autorizadas</dt>
          <dd>
            <ul className="chips">
              {autorizacion.ramas.map((rama) => (
                <li key={rama} className="chip">
                  {rama}
                </li>
              ))}
            </ul>
          </dd>
          <dt>Fecha de autorización</dt>
          <dd>{formatearFecha(autorizacion.fecha)}</dd>
          <dt>Fecha de vencimiento</dt>
          <dd>{formatearFecha(autorizacion.fechaVencimiento)}</dd>
          <dt>Responsable</dt>
          <dd>{autorizacion.registradaPor}</dd>
          <dt>Propietario del proyecto</dt>
          <dd>{proyecto?.propietarioNombre ?? `#${idProyecto}`}</dd>
          <dt>Revisores</dt>
          <dd>
            {proyecto && proyecto.revisores.length > 0 ? (
              <ul className="chips">
                {proyecto.revisores.map((revisor) => (
                  <li key={revisor.id} className="chip" title={revisor.correo}>
                    {revisor.nombre}
                  </li>
                ))}
              </ul>
            ) : (
              <span className="firma-vacia">Sin revisores</span>
            )}
          </dd>
        </dl>
      </section>

      <section className="ficha" style={{ marginTop: 16 }}>
        <h2>Documento firmado e integridad</h2>
        <dl>
          <dt>Archivo</dt>
          <dd>
            <div className="fila">
              <span className="hash">autorizacion-{autorizacion.id}.pdf</span>
              <button type="button" className="boton secundario pequeno" onClick={descargar} disabled={descargando}>
                {descargando ? 'Descargando…' : 'Descargar PDF'}
              </button>
            </div>
          </dd>
          <dt>Hash SHA-256</dt>
          <dd className="hash">{autorizacion.hashSha256}</dd>
          <dt>Origen</dt>
          <dd>Hash calculado por el servidor al guardar el PDF firmado.</dd>
          <dt>Verificación</dt>
          <dd>El hash se recalcula al descargar y se compara con el documento almacenado.</dd>
          <dt>Registrada</dt>
          <dd>{formatearFechaHora(autorizacion.creadoEn)}</dd>
          <dt>Última actualización</dt>
          <dd>{formatearFechaHora(autorizacion.actualizadoEn)}</dd>
        </dl>
      </section>

      <Modal titulo="Revocar autorización" abierto={confirmar} onCerrar={() => setConfirmar(false)}>
        <p>
          Al revocar, la autorización queda inhabilitada de inmediato y sus ramas se liberan. Se
          conserva para auditoría.
        </p>
        <div className="acciones fin">
          <button type="button" className="boton secundario" onClick={() => setConfirmar(false)}>
            Cancelar
          </button>
          <button type="button" className="boton peligro" onClick={revocar} disabled={revocando}>
            {revocando ? 'Revocando…' : 'Revocar autorización'}
          </button>
        </div>
      </Modal>

      <div className="acciones" style={{ marginTop: 24 }}>
        <button
          type="button"
          className="boton secundario"
          onClick={() => navegar(`/proyectos/${idProyecto}/autorizaciones`)}
        >
          Volver al listado
        </button>
      </div>
    </>
  )
}
