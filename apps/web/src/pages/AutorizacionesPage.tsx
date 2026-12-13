import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../api/client'
import type { Autorizacion, Proyecto } from '../api/types'
import { EstadoBadge } from '../components/EstadoBadge'
import { Modal } from '../components/Modal'
import { abreviarHash, formatearFecha, mensajeError } from '../util/formato'

const FILTROS = [
  ['TODAS', 'Todas'],
  ['ACTIVA', 'Activa'],
  ['VENCIDA', 'Vencida'],
  ['REVOCADA', 'Revocada'],
  ['RENOVADA', 'Renovada'],
] as const

export function AutorizacionesPage() {
  const { proyectoId } = useParams()
  const id = Number(proyectoId)

  const [proyecto, setProyecto] = useState<Proyecto | null>(null)
  const [autorizaciones, setAutorizaciones] = useState<Autorizacion[]>([])
  const [filtro, setFiltro] = useState<string>('TODAS')
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [aRevocar, setARevocar] = useState<Autorizacion | null>(null)
  const [revocando, setRevocando] = useState(false)

  const cargar = useCallback(async () => {
    setError('')
    try {
      const [datosProyecto, datosAutorizaciones] = await Promise.all([
        api.proyecto(id),
        api.autorizaciones(id),
      ])
      setProyecto(datosProyecto)
      setAutorizaciones(datosAutorizaciones)
    } catch (fallo) {
      setError(mensajeError(fallo))
    } finally {
      setCargando(false)
    }
  }, [id])

  useEffect(() => {
    void cargar()
  }, [cargar])

  const visibles = useMemo(
    () => (filtro === 'TODAS' ? autorizaciones : autorizaciones.filter((a) => a.estado === filtro)),
    [autorizaciones, filtro],
  )

  const ramasCubiertas = useMemo(
    () =>
      Array.from(
        new Set(
          autorizaciones
            .filter((autorizacion) => autorizacion.estado === 'ACTIVA')
            .flatMap((autorizacion) => autorizacion.ramas),
        ),
      ).sort(),
    [autorizaciones],
  )

  const puedeGestionar = proyecto?.puedeGestionar ?? false

  const revocar = async () => {
    if (!aRevocar) {
      return
    }
    setRevocando(true)
    setError('')
    try {
      const actualizada = await api.revocar(id, aRevocar.id)
      setAutorizaciones((actuales) =>
        actuales.map((autorizacion) => (autorizacion.id === actualizada.id ? actualizada : autorizacion)),
      )
      setARevocar(null)
    } catch (fallo) {
      setError(mensajeError(fallo))
      setARevocar(null)
    } finally {
      setRevocando(false)
    }
  }

  return (
    <>
      <p className="migas">
        <Link to="/proyectos">Proyectos</Link> / {proyecto?.nombre ?? 'Proyecto'} / Autorizaciones
      </p>

      <header className="encabezado">
        <div>
          <h1>Autorizaciones</h1>
          <p className="subtitulo">
            Gestiona las autorizaciones firmadas que habilitan análisis en las ramas del proyecto.
          </p>
        </div>
        <div className="acciones">
          {puedeGestionar ? (
            <Link className="boton" to={`/proyectos/${id}/autorizaciones/registrar`}>
              Registrar autorización
            </Link>
          ) : (
            <span className="solo-lectura">Solo lectura (revisor)</span>
          )}
        </div>
      </header>

      {error && (
        <div className="mensaje error" role="alert" style={{ marginBottom: 16 }}>
          {error}
        </div>
      )}

      <div className="panel" style={{ marginBottom: 16 }}>
        <div className="fila" style={{ justifyContent: 'space-between' }}>
          <div className="campo" style={{ minWidth: 220 }}>
            <label htmlFor="filtro-estado">Estado</label>
            <select id="filtro-estado" value={filtro} onChange={(evento) => setFiltro(evento.target.value)}>
              {FILTROS.map(([valor, etiqueta]) => (
                <option key={valor} value={valor}>
                  {etiqueta}
                </option>
              ))}
            </select>
          </div>
          <span className="contador">{visibles.length} autorizaciones</span>
        </div>

        <div className="separador" />

        <div className="fila">
          <strong style={{ fontSize: 13 }}>Ramas cubiertas:</strong>
          {ramasCubiertas.length > 0 ? (
            <ul className="chips">
              {ramasCubiertas.map((rama) => (
                <li key={rama} className="chip">
                  {rama}
                </li>
              ))}
            </ul>
          ) : (
            <span className="contador">Ninguna</span>
          )}
        </div>
        <p className="contador" style={{ marginTop: 6 }}>
          Solo las ramas con una autorización ACTIVA vigente habilitan análisis.
        </p>
      </div>

      {cargando ? (
        <div className="cargando" role="status">
          Cargando autorizaciones…
        </div>
      ) : visibles.length === 0 ? (
        <div className="vacio">No hay autorizaciones para el filtro seleccionado.</div>
      ) : (
        <div className="tabla-marco">
          <table className="tabla">
            <thead>
              <tr>
                <th>Identificador</th>
                <th>Estado</th>
                <th>Ramas autorizadas</th>
                <th>Vigencia</th>
                <th>Hash SHA-256</th>
                <th>Responsable</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              {visibles.map((autorizacion) => (
                <tr key={autorizacion.id}>
                  <td>
                    <Link className="principal" to={`/proyectos/${id}/autorizaciones/${autorizacion.id}`}>
                      AUT-{autorizacion.id}
                    </Link>
                  </td>
                  <td>
                    <EstadoBadge
                      estado={autorizacion.estado}
                      fechaVencimiento={autorizacion.fechaVencimiento}
                    />
                  </td>
                  <td>
                    <ul className="chips">
                      {autorizacion.ramas.map((rama) => (
                        <li key={rama} className="chip">
                          {rama}
                        </li>
                      ))}
                    </ul>
                  </td>
                  <td>
                    {formatearFecha(autorizacion.fecha)} → {formatearFecha(autorizacion.fechaVencimiento)}
                  </td>
                  <td className="mono" title={autorizacion.hashSha256}>
                    {abreviarHash(autorizacion.hashSha256)}
                  </td>
                  <td>{autorizacion.registradaPor}</td>
                  <td>
                    <div className="acciones-celda">
                      <Link
                        className="boton enlace pequeno"
                        to={`/proyectos/${id}/autorizaciones/${autorizacion.id}`}
                      >
                        Ver
                      </Link>
                      {puedeGestionar && autorizacion.estado === 'ACTIVA' && (
                        <>
                          <Link
                            className="boton enlace pequeno"
                            to={`/proyectos/${id}/autorizaciones/${autorizacion.id}/renovar`}
                          >
                            Renovar
                          </Link>
                          <button
                            type="button"
                            className="boton enlace pequeno peligro"
                            onClick={() => setARevocar(autorizacion)}
                          >
                            Revocar
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal titulo="Revocar autorización" abierto={aRevocar !== null} onCerrar={() => setARevocar(null)}>
        <p>
          La autorización AUT-{aRevocar?.id} quedará inhabilitada de inmediato y sus ramas se
          liberarán. Se conserva para auditoría.
        </p>
        <div className="acciones fin">
          <button type="button" className="boton secundario" onClick={() => setARevocar(null)}>
            Cancelar
          </button>
          <button type="button" className="boton peligro" onClick={revocar} disabled={revocando}>
            {revocando ? 'Revocando…' : 'Revocar autorización'}
          </button>
        </div>
      </Modal>
    </>
  )
}
