import { useCallback, useEffect, useState } from 'react'
import { api, dinero, fechaHora } from '../api.js'

const TAMANO = 10

export default function Historial() {
  const [pagina, setPagina] = useState(0)
  const [datos, setDatos] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [detalle, setDetalle] = useState(null)

  const cargar = useCallback(async () => {
    setCargando(true)
    setError('')
    try {
      const r = await api.historial(pagina, TAMANO)
      setDatos(r.datos)
    } catch (e) {
      setError(e.message)
    } finally {
      setCargando(false)
    }
  }, [pagina])

  useEffect(() => { cargar() }, [cargar])

  const filas = datos?.transacciones ?? []

  return (
    <section>
      <div className="seccion-titulo">
        <div>
          <h2>Historial de compras</h2>
          <p className="sutil">Solo compras confirmadas como exitosas, hechas desde la Web o la app móvil.</p>
        </div>
        <button className="btn btn-secundario" onClick={cargar} disabled={cargando}>
          {cargando ? 'Actualizando…' : 'Actualizar'}
        </button>
      </div>

      {error && <div className="alerta alerta-error">{error}</div>}

      {!cargando && !error && filas.length === 0 ? (
        <div className="vacio">
          <p>Aún no tienes compras exitosas.</p>
          <p className="sutil">Cuando compres algo en el catálogo, aparecerá aquí.</p>
        </div>
      ) : (
        <div className="tabla-contenedor tarjeta">
          <table>
            <thead>
              <tr>
                <th>Fecha y hora</th><th>Producto</th><th className="num">Importe</th>
                <th>Referencia</th><th>Autorización</th><th>Canal</th><th><span className="solo-lectores">Detalle</span></th>
              </tr>
            </thead>
            <tbody>
              {filas.map((t) => (
                <tr key={t.idTransaccion} className="fila-clic" onClick={() => setDetalle(t)}>
                  <td>{fechaHora(t.fechaHora)}</td>
                  <td><strong>{t.producto}</strong><div className="sutil">{t.categoria}</div></td>
                  <td className="num">{dinero(t.totalCargado ?? t.importe)}</td>
                  <td className="mono">{t.referencia}</td>
                  <td className="mono">{t.numeroAutorizacion ?? '—'}</td>
                  <td><span className="chip">{t.plataforma === 'MOVIL' ? 'Móvil' : 'Web'}</span></td>
                  <td><button className="btn btn-texto btn-chico" onClick={(e) => { e.stopPropagation(); setDetalle(t) }}>Ver detalle</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {datos && datos.totalPaginas > 1 && (
        <div className="paginacion">
          <button className="btn btn-secundario btn-chico" disabled={pagina === 0} onClick={() => setPagina((p) => p - 1)}>Anterior</button>
          <span>Página {pagina + 1} de {datos.totalPaginas} · {datos.totalElementos} compras</span>
          <button className="btn btn-secundario btn-chico" disabled={pagina + 1 >= datos.totalPaginas} onClick={() => setPagina((p) => p + 1)}>Siguiente</button>
        </div>
      )}

      {detalle && <DetalleCompra t={detalle} onCerrar={() => setDetalle(null)} />}
    </section>
  )
}

function DetalleCompra({ t, onCerrar }) {
  useEffect(() => {
    const esc = (e) => { if (e.key === 'Escape') onCerrar() }
    window.addEventListener('keydown', esc)
    return () => window.removeEventListener('keydown', esc)
  }, [onCerrar])

  return (
    <div className="modal-fondo" onClick={onCerrar}>
      <div className="modal modal-ancho" role="dialog" aria-modal="true" aria-labelledby="titulo-detalle" onClick={(e) => e.stopPropagation()}>
        <h3 id="titulo-detalle">{t.producto}</h3>
        <p className="sutil">{t.categoria} · {fechaHora(t.fechaHora)}</p>
        {t.codigoCanje && (
          <div className="codigo-canje"><span className="sutil">Código de canje</span><strong className="mono">{t.codigoCanje}</strong></div>
        )}
        <dl className="detalle">
          <dt>Importe</dt><dd>{dinero(t.importe)}</dd>
          {Number(t.comision) > 0 && <><dt>Comisión</dt><dd>{dinero(t.comision)}</dd></>}
          <dt>Total cargado</dt><dd>{dinero(t.totalCargado ?? t.importe)}</dd>
          <dt>Referencia</dt><dd className="mono">{t.referencia}</dd>
          <dt>Teléfono</dt><dd className="mono">{t.telefono}</dd>
          <dt>UPC</dt><dd className="mono">{t.upc}</dd>
          <dt>ID de transacción</dt><dd className="mono">{t.idTxGestopago ?? '—'}</dd>
          <dt>Autorización</dt><dd className="mono">{t.numeroAutorizacion ?? '—'}</dd>
          <dt>Hora local</dt><dd className="mono">{t.horaLocal}</dd>
          <dt>Canal</dt><dd>{t.plataforma === 'MOVIL' ? 'App móvil' : 'Web'}</dd>
        </dl>
        {t.instrucciones && <p className="instrucciones">{t.instrucciones}</p>}
        <div className="modal-acciones">
          <button className="btn btn-primario" onClick={onCerrar} autoFocus>Cerrar</button>
        </div>
      </div>
    </div>
  )
}
