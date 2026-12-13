import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import type { Proyecto } from '../api/types'
import { mensajeError } from '../util/formato'

const ETIQUETA_ROL: Record<string, string> = {
  PROPIETARIO: 'Propietario',
  REVISOR: 'Revisor',
  DISPONIBLE: 'Sin propietario',
}

export function ProyectosPage() {
  const [proyectos, setProyectos] = useState<Proyecto[]>([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let vigente = true
    api
      .proyectos()
      .then((datos) => {
        if (vigente) {
          setProyectos(datos)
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
  }, [])

  return (
    <>
      <header className="encabezado">
        <div>
          <h1>Proyectos</h1>
          <p className="subtitulo">
            Selecciona un proyecto para gestionar sus autorizaciones de análisis.
          </p>
        </div>
        <span className="contador">{proyectos.length} proyectos</span>
      </header>

      {error && (
        <div className="mensaje error" role="alert">
          {error}
        </div>
      )}

      {cargando ? (
        <div className="cargando" role="status">
          Cargando proyectos…
        </div>
      ) : proyectos.length === 0 ? (
        <div className="vacio">
          No hay proyectos accesibles. Un proyecto aparece aquí cuando registras su primera
          autorización o cuando te asignan como revisor.
        </div>
      ) : (
        <div className="tabla-marco">
          <table className="tabla">
            <thead>
              <tr>
                <th>Proyecto</th>
                <th>Repositorio</th>
                <th>Tecnología</th>
                <th>Tu rol</th>
                <th>Autorizaciones</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              {proyectos.map((proyecto) => (
                <tr key={proyecto.id}>
                  <td>
                    <span className="principal">{proyecto.nombre}</span>
                    {proyecto.propietarioNombre && (
                      <span className="secundario">Propietario: {proyecto.propietarioNombre}</span>
                    )}
                  </td>
                  <td className="mono">{proyecto.urlRepositorio}</td>
                  <td>{proyecto.tecnologia}</td>
                  <td>{ETIQUETA_ROL[proyecto.rolActual] ?? proyecto.rolActual}</td>
                  <td>{proyecto.autorizaciones}</td>
                  <td>
                    <Link className="boton secundario pequeno" to={`/proyectos/${proyecto.id}/autorizaciones`}>
                      Ver autorizaciones
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
