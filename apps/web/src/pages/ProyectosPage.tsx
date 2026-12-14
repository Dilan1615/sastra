import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { ApiError, type Proyecto, type ProyectoRequest, type Revisor } from '../api/types'
import { Modal } from '../components/Modal'
import { mensajeError } from '../util/formato'

const ETIQUETA_ROL: Record<string, string> = {
  PROPIETARIO: 'Propietario',
  REVISOR: 'Revisor',
}

type ModoFormulario = 'crear' | 'editar'

interface ErroresProyecto {
  nombre?: string
  urlRepositorio?: string
  tecnologia?: string
}

const VACIO: ProyectoRequest = { nombre: '', urlRepositorio: '', tecnologia: '' }

function validar(datos: ProyectoRequest): ErroresProyecto {
  const errores: ErroresProyecto = {}
  if (!datos.nombre.trim()) {
    errores.nombre = 'El nombre es obligatorio'
  } else if (datos.nombre.trim().length > 160) {
    errores.nombre = 'El nombre no puede superar 160 caracteres'
  }
  if (!datos.urlRepositorio.trim()) {
    errores.urlRepositorio = 'La URL del repositorio es obligatoria'
  } else if (!/^https?:\/\/\S+$/.test(datos.urlRepositorio.trim())) {
    errores.urlRepositorio = 'La URL debe comenzar con http:// o https://'
  } else if (datos.urlRepositorio.trim().length > 500) {
    errores.urlRepositorio = 'La URL no puede superar 500 caracteres'
  }
  if (!datos.tecnologia.trim()) {
    errores.tecnologia = 'La tecnología es obligatoria'
  } else if (datos.tecnologia.trim().length > 80) {
    errores.tecnologia = 'La tecnología no puede superar 80 caracteres'
  }
  return errores
}

function compararPorNombre(a: Revisor, b: Revisor): number {
  return a.nombre.localeCompare(b.nombre, 'es')
}

export function ProyectosPage() {
  const [proyectos, setProyectos] = useState<Proyecto[]>([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [aviso, setAviso] = useState('')

  const [modo, setModo] = useState<ModoFormulario | null>(null)
  const [editandoId, setEditandoId] = useState<number | null>(null)
  const [datos, setDatos] = useState<ProyectoRequest>(VACIO)
  const [errores, setErrores] = useState<ErroresProyecto>({})
  const [errorFormulario, setErrorFormulario] = useState('')
  const [guardando, setGuardando] = useState(false)

  const [panel, setPanel] = useState<Proyecto | null>(null)
  const [revisores, setRevisores] = useState<Revisor[]>([])
  const [correo, setCorreo] = useState('')
  const [errorRevisor, setErrorRevisor] = useState('')
  const [asignando, setAsignando] = useState(false)
  const [confirmandoId, setConfirmandoId] = useState<number | null>(null)
  const [quitandoId, setQuitandoId] = useState<number | null>(null)

  useEffect(() => {
    let vigente = true
    api
      .proyectos()
      .then((datosProyectos) => {
        if (vigente) {
          setProyectos(datosProyectos)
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

  const abrirCrear = () => {
    setAviso('')
    setModo('crear')
    setEditandoId(null)
    setDatos(VACIO)
    setErrores({})
    setErrorFormulario('')
  }

  const abrirEditar = (proyecto: Proyecto) => {
    setAviso('')
    setModo('editar')
    setEditandoId(proyecto.id)
    setDatos({
      nombre: proyecto.nombre,
      urlRepositorio: proyecto.urlRepositorio,
      tecnologia: proyecto.tecnologia,
    })
    setErrores({})
    setErrorFormulario('')
  }

  const cerrarFormulario = () => {
    if (guardando) {
      return
    }
    setModo(null)
    setEditandoId(null)
    setErrorFormulario('')
  }

  const guardar = async (evento: FormEvent) => {
    evento.preventDefault()
    setErrorFormulario('')
    const encontrados = validar(datos)
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) {
      return
    }

    const limpio: ProyectoRequest = {
      nombre: datos.nombre.trim(),
      urlRepositorio: datos.urlRepositorio.trim(),
      tecnologia: datos.tecnologia.trim(),
    }

    setGuardando(true)
    try {
      if (modo === 'editar' && editandoId !== null) {
        const actualizado = await api.editarProyecto(editandoId, limpio)
        setProyectos((actuales) =>
          actuales.map((proyecto) => (proyecto.id === actualizado.id ? actualizado : proyecto)),
        )
        setAviso('Los datos del proyecto se actualizaron.')
      } else {
        const creado = await api.crearProyecto(limpio)
        setProyectos((actuales) => [creado, ...actuales])
        setAviso('El proyecto quedó registrado a tu nombre como propietario.')
      }
      setModo(null)
      setEditandoId(null)
    } catch (fallo) {
      if (fallo instanceof ApiError && Object.keys(fallo.errores).length > 0) {
        setErrores(fallo.errores as ErroresProyecto)
      }
      setErrorFormulario(mensajeError(fallo))
    } finally {
      setGuardando(false)
    }
  }

  const abrirPanel = (proyecto: Proyecto) => {
    setAviso('')
    setPanel(proyecto)
    setRevisores([...proyecto.revisores].sort(compararPorNombre))
    setCorreo('')
    setErrorRevisor('')
    setConfirmandoId(null)
  }

  const cerrarPanel = () => {
    if (asignando || quitandoId !== null) {
      return
    }
    setPanel(null)
    setConfirmandoId(null)
  }

  const asignarRevisor = async (evento: FormEvent) => {
    evento.preventDefault()
    if (!panel) {
      return
    }
    setErrorRevisor('')
    const limpio = correo.trim().toLowerCase()
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(limpio)) {
      setErrorRevisor('Introduce un correo válido')
      return
    }
    if (revisores.some((revisor) => revisor.correo.toLowerCase() === limpio)) {
      setErrorRevisor('Esa cuenta ya es revisora de este proyecto')
      return
    }

    setAsignando(true)
    try {
      const revisor = await api.agregarRevisor(panel.id, limpio)
      const lista = [...revisores.filter((actual) => actual.id !== revisor.id), revisor].sort(
        compararPorNombre,
      )
      setRevisores(lista)
      setProyectos((actuales) =>
        actuales.map((proyecto) =>
          proyecto.id === panel.id ? { ...proyecto, revisores: lista } : proyecto,
        ),
      )
      setCorreo('')
    } catch (fallo) {
      setErrorRevisor(mensajeError(fallo))
    } finally {
      setAsignando(false)
    }
  }

  const quitarRevisor = async (revisor: Revisor) => {
    if (!panel) {
      return
    }
    setErrorRevisor('')
    setQuitandoId(revisor.id)
    try {
      await api.quitarRevisor(panel.id, revisor.id)
      const lista = revisores.filter((actual) => actual.id !== revisor.id)
      setRevisores(lista)
      setProyectos((actuales) =>
        actuales.map((proyecto) =>
          proyecto.id === panel.id ? { ...proyecto, revisores: lista } : proyecto,
        ),
      )
      setConfirmandoId(null)
    } catch (fallo) {
      setErrorRevisor(mensajeError(fallo))
    } finally {
      setQuitandoId(null)
    }
  }

  return (
    <>
      <header className="encabezado">
        <div>
          <h1>Proyectos</h1>
          <p className="subtitulo">
            Cada proyecto pertenece a quien lo registra. El propietario gestiona las autorizaciones
            y puede sumar revisores de solo lectura.
          </p>
        </div>
        <div className="acciones">
          <button type="button" className="boton" onClick={abrirCrear}>
            Registrar proyecto
          </button>
          <span className="contador">{proyectos.length} proyectos</span>
        </div>
      </header>

      {error && (
        <div className="mensaje error" role="alert" style={{ marginBottom: 16 }}>
          {error}
        </div>
      )}

      {aviso && (
        <div className="mensaje exito" role="status" style={{ marginBottom: 16 }}>
          {aviso}
        </div>
      )}

      {cargando ? (
        <div className="cargando" role="status">
          Cargando proyectos…
        </div>
      ) : proyectos.length === 0 ? (
        <div className="vacio">
          <p>Todavía no tienes proyectos registrados.</p>
          <p className="contador" style={{ marginTop: 6 }}>
            Registra el primero para poder cargar sus autorizaciones firmadas.
          </p>
          <div className="acciones" style={{ justifyContent: 'center', marginTop: 16 }}>
            <button type="button" className="boton" onClick={abrirCrear}>
              Registrar proyecto
            </button>
          </div>
        </div>
      ) : (
        <div className="tabla-marco">
          <table className="tabla">
            <thead>
              <tr>
                <th>Proyecto</th>
                <th>Repositorio</th>
                <th>Tu rol</th>
                <th>Autorizaciones</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              {proyectos.map((proyecto) => {
                const propietario = proyecto.rolActual === 'PROPIETARIO'
                return (
                  <tr key={proyecto.id}>
                    <td>
                      <span className="principal">{proyecto.nombre}</span>
                      <span className="secundario">Propietario: {proyecto.propietarioNombre}</span>
                      <ul className="firmas" aria-label="Revisores">
                        {proyecto.revisores.length === 0 ? (
                          <li className="firma-vacia">Sin revisores</li>
                        ) : (
                          proyecto.revisores.map((revisor) => (
                            <li className="firma" key={revisor.id} title={revisor.correo}>
                              {revisor.nombre}
                            </li>
                          ))
                        )}
                      </ul>
                    </td>
                    <td>
                      <span className="mono">{proyecto.urlRepositorio}</span>
                      <span className="secundario">{proyecto.tecnologia}</span>
                    </td>
                    <td>
                      <span
                        className={`sello ${propietario ? 'sello-propietario' : 'sello-revisor'}`}
                        title={propietario ? 'Acceso total' : 'Solo lectura'}
                      >
                        {ETIQUETA_ROL[proyecto.rolActual] ?? proyecto.rolActual}
                      </span>
                    </td>
                    <td>{proyecto.autorizaciones}</td>
                    <td>
                      <div className="acciones-celda">
                        <Link
                          className="boton enlace pequeno"
                          to={`/proyectos/${proyecto.id}/autorizaciones`}
                        >
                          Autorizaciones
                        </Link>
                        {propietario && (
                          <>
                            <button
                              type="button"
                              className="boton enlace pequeno"
                              onClick={() => abrirEditar(proyecto)}
                            >
                              Editar
                            </button>
                            <button
                              type="button"
                              className="boton enlace pequeno"
                              onClick={() => abrirPanel(proyecto)}
                            >
                              Revisores ({proyecto.revisores.length})
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}

      <Modal
        titulo={modo === 'editar' ? 'Editar proyecto' : 'Registrar proyecto'}
        abierto={modo !== null}
        onCerrar={cerrarFormulario}
      >
        <p>
          {modo === 'editar'
            ? 'Los cambios conservan la propiedad del proyecto.'
            : 'Quien registra el proyecto queda como propietario y conserva el acceso total.'}
        </p>

        {errorFormulario && (
          <div className="mensaje error" role="alert" style={{ marginBottom: 16 }}>
            {errorFormulario}
          </div>
        )}

        <form className="formulario" onSubmit={guardar} noValidate>
          <div className="campo">
            <label htmlFor="proyecto-nombre">Nombre</label>
            <input
              id="proyecto-nombre"
              type="text"
              value={datos.nombre}
              maxLength={160}
              onChange={(evento) => setDatos({ ...datos, nombre: evento.target.value })}
              aria-invalid={Boolean(errores.nombre)}
            />
            {errores.nombre && <span className="error">{errores.nombre}</span>}
          </div>

          <div className="campo mono">
            <label htmlFor="proyecto-url">URL del repositorio</label>
            <input
              id="proyecto-url"
              type="url"
              value={datos.urlRepositorio}
              maxLength={500}
              placeholder="https://github.com/org/repositorio"
              onChange={(evento) => setDatos({ ...datos, urlRepositorio: evento.target.value })}
              aria-invalid={Boolean(errores.urlRepositorio)}
            />
            <span className="ayuda">Debe ser única: dos proyectos no pueden compartir repositorio.</span>
            {errores.urlRepositorio && <span className="error">{errores.urlRepositorio}</span>}
          </div>

          <div className="campo">
            <label htmlFor="proyecto-tecnologia">Tecnología</label>
            <input
              id="proyecto-tecnologia"
              type="text"
              value={datos.tecnologia}
              maxLength={80}
              placeholder="Java, Node, Python…"
              onChange={(evento) => setDatos({ ...datos, tecnologia: evento.target.value })}
              aria-invalid={Boolean(errores.tecnologia)}
            />
            {errores.tecnologia && <span className="error">{errores.tecnologia}</span>}
          </div>

          <div className="acciones fin">
            <button
              type="button"
              className="boton secundario"
              onClick={cerrarFormulario}
              disabled={guardando}
            >
              Cancelar
            </button>
            <button type="submit" className="boton" disabled={guardando}>
              {guardando ? 'Guardando…' : modo === 'editar' ? 'Guardar cambios' : 'Crear proyecto'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal titulo="Revisores del proyecto" abierto={panel !== null} onCerrar={cerrarPanel}>
        <p>
          El propietario conserva el acceso total. Los revisores consultan el proyecto, sus
          autorizaciones y el PDF firmado en solo lectura.
        </p>

        <form className="fila revisor-alta" onSubmit={asignarRevisor} noValidate>
          <div className="campo crecer">
            <label htmlFor="revisor-correo">Correo de la cuenta</label>
            <input
              id="revisor-correo"
              type="email"
              value={correo}
              placeholder="persona@equipo.com"
              onChange={(evento) => setCorreo(evento.target.value)}
              aria-invalid={Boolean(errorRevisor)}
            />
          </div>
          <button type="submit" className="boton" disabled={asignando}>
            {asignando ? 'Asignando…' : 'Asignar revisor'}
          </button>
        </form>

        {errorRevisor && (
          <div className="mensaje error" role="alert" style={{ marginTop: 12 }}>
            {errorRevisor}
          </div>
        )}

        <div className="revisor-cabecera">
          <h3>Revisores asignados</h3>
          <span className="contador">{revisores.length}</span>
        </div>

        {revisores.length === 0 ? (
          <p className="firma-vacia">Sin revisores. La lista se limita al propietario.</p>
        ) : (
          <ul className="revisor-lista">
            {revisores.map((revisor) => (
              <li className="revisor-item" key={revisor.id}>
                <div>
                  <strong>{revisor.nombre}</strong>
                  <span className="mono">{revisor.correo}</span>
                </div>
                {confirmandoId === revisor.id ? (
                  <div className="confirmar" role="group" aria-label={`Confirmar baja de ${revisor.nombre}`}>
                    <span>¿Quitar el acceso?</span>
                    <button
                      type="button"
                      className="boton peligro pequeno"
                      onClick={() => quitarRevisor(revisor)}
                      disabled={quitandoId === revisor.id}
                    >
                      {quitandoId === revisor.id ? 'Quitando…' : 'Quitar'}
                    </button>
                    <button
                      type="button"
                      className="boton secundario pequeno"
                      onClick={() => setConfirmandoId(null)}
                      disabled={quitandoId === revisor.id}
                    >
                      Cancelar
                    </button>
                  </div>
                ) : (
                  <button
                    type="button"
                    className="boton enlace pequeno peligro"
                    onClick={() => setConfirmandoId(revisor.id)}
                  >
                    Quitar
                  </button>
                )}
              </li>
            ))}
          </ul>
        )}

        <div className="acciones fin" style={{ marginTop: 24 }}>
          <button type="button" className="boton secundario" onClick={cerrarPanel}>
            Cerrar
          </button>
        </div>
      </Modal>
    </>
  )
}
