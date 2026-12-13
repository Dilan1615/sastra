import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../api/client'
import type { Proyecto } from '../api/types'
import { FormularioAutorizacion } from '../components/FormularioAutorizacion'
import { mensajeError } from '../util/formato'

export function RegistrarAutorizacionPage() {
  const { proyectoId } = useParams()
  const id = Number(proyectoId)
  const navegar = useNavigate()

  const [proyecto, setProyecto] = useState<Proyecto | null>(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let vigente = true
    api
      .proyecto(id)
      .then((datos) => {
        if (vigente) {
          setProyecto(datos)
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
  }, [id])

  if (cargando) {
    return (
      <div className="cargando" role="status">
        Cargando proyecto…
      </div>
    )
  }

  if (!proyecto || !proyecto.puedeGestionar) {
    return (
      <>
        <div className="mensaje error" role="alert">
          {error || 'Solo el propietario del proyecto puede registrar autorizaciones.'}
        </div>
        <div className="acciones" style={{ marginTop: 16 }}>
          <Link className="boton secundario" to={`/proyectos/${id}/autorizaciones`}>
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
        <Link to={`/proyectos/${id}/autorizaciones`}>{proyecto.nombre}</Link> / Registrar autorización
      </p>

      <header className="encabezado">
        <div>
          <h1>Registrar autorización</h1>
          <p className="subtitulo">
            Registra el PDF firmado y define la vigencia y las ramas cubiertas. La validación del
            documento y el hash la realiza el sistema.
          </p>
        </div>
      </header>

      <div className="mensaje info" style={{ marginBottom: 16 }}>
        Proyecto <strong>{proyecto.nombre}</strong> · Responsable <strong>{proyecto.propietarioNombre}</strong>.
        La autorización quedará en estado <strong>ACTIVA</strong> al registrarse.
      </div>

      <FormularioAutorizacion
        etiquetaBoton="Registrar autorización"
        onCancelar={() => navegar(`/proyectos/${id}/autorizaciones`)}
        onGuardar={async (datos) => {
          const creada = await api.registrar(id, datos)
          navegar(`/proyectos/${id}/autorizaciones/${creada.id}`, { replace: true })
        }}
      />
    </>
  )
}
