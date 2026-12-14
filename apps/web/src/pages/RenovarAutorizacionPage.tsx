import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../api/client'
import type { Autorizacion, Proyecto } from '../api/types'
import { EstadoBadge } from '../components/EstadoBadge'
import { FormularioAutorizacion } from '../components/FormularioAutorizacion'
import { formatearFecha, mensajeError } from '../util/formato'

export function RenovarAutorizacionPage() {
  const { proyectoId, autorizacionId } = useParams()
  const idProyecto = Number(proyectoId)
  const idAutorizacion = Number(autorizacionId)
  const navegar = useNavigate()

  const [proyecto, setProyecto] = useState<Proyecto | null>(null)
  const [autorizacion, setAutorizacion] = useState<Autorizacion | null>(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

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

  if (cargando) {
    return (
      <div className="cargando" role="status">
        Cargando autorización…
      </div>
    )
  }

  if (!proyecto || !autorizacion || !autorizacion.puedeGestionar || autorizacion.estado !== 'ACTIVA') {
    return (
      <>
        <div className="mensaje error" role="alert">
          {error || 'Solo se puede renovar una autorización ACTIVA sobre la que tengas gestión.'}
        </div>
        <div className="acciones" style={{ marginTop: 16 }}>
          <Link className="boton secundario" to={`/proyectos/${idProyecto}/autorizaciones`}>
            Volver al listado
          </Link>
        </div>
      </>
    )
  }

  return (
    <>
      <p className="migas">
        <Link to="/proyectos">Proyectos</Link> /{' '}
        <Link to={`/proyectos/${idProyecto}/autorizaciones`}>{proyecto.nombre}</Link> /{' '}
        <Link to={`/proyectos/${idProyecto}/autorizaciones/${autorizacion.id}`}>AUT-{autorizacion.id}</Link> /
        Renovar
      </p>

      <header className="encabezado">
        <div>
          <h1>Renovar autorización</h1>
          <p className="subtitulo">
            Crea una nueva autorización ACTIVA y marca AUT-{autorizacion.id} como RENOVADA. Conserva
            las mismas ramas y sube un PDF firmado nuevo; la trazabilidad se mantiene.
          </p>
        </div>
      </header>

      <div className="mensaje info" style={{ marginBottom: 16 }}>
        <div className="fila">
          <span>
            Renuevas <strong>AUT-{autorizacion.id}</strong> · vence{' '}
            {formatearFecha(autorizacion.fechaVencimiento)}
          </span>
          <EstadoBadge estado={autorizacion.estado} fechaVencimiento={autorizacion.fechaVencimiento} />
        </div>
        <p style={{ marginTop: 6 }}>
          La autorización anterior pasará a <strong>RENOVADA</strong>. Las ramas quedan bloqueadas, el
          periodo empieza en la fecha del servidor y el hash se calcula al guardar el nuevo PDF.
        </p>
      </div>

      <FormularioAutorizacion
        ramasIniciales={autorizacion.ramas}
        ramasBloqueadas
        etiquetaBoton="Renovar autorización"
        onCancelar={() => navegar(`/proyectos/${idProyecto}/autorizaciones/${autorizacion.id}`)}
        onGuardar={async (datos) => {
          const nueva = await api.renovar(idProyecto, autorizacion.id, datos)
          navegar(`/proyectos/${idProyecto}/autorizaciones/${nueva.id}`, { replace: true })
        }}
      />
    </>
  )
}
