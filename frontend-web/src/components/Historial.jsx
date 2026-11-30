import { useCallback, useEffect, useState } from 'react'
import { api, dinero, fechaHora } from '../api.js'

const TAMANO = 10
const COLORES = ['#3aaea7', '#6fcfc8', '#4f9fb8', '#a6e3dd', '#2b7f8f']

/** Dona del gasto total y barras por categoría (estilo de la 3a pantalla del frame). */
function ResumenGasto({ recarga }) {
  const [compras, setCompras] = useState([])
  useEffect(() => { api.historial(0, 50).then((r) => setCompras(r.datos.transacciones)).catch(() => {}) }, [recarga])
  if (compras.length === 0) return null

  const total = compras.reduce((s, c) => s + Number(c.totalCargado ?? c.importe), 0)
  const porCategoria = Object.entries(compras.reduce((acc, c) => {
    acc[c.categoria] = (acc[c.categoria] || 0) + Number(c.totalCargado ?? c.importe)
    return acc
  }, {})).sort((a, b) => b[1] - a[1]).slice(0, 4)
  const max = Math.max(...porCategoria.map(([, v]) => v), 1)
  const R = 88, C = 2 * Math.PI * R
  let acumulado = 0

  return (
    <div className="resumen-historial vidrio">
      <div className="dona">
        <svg viewBox="0 0 220 220" aria-hidden="true">
          <circle cx="110" cy="110" r={R} fill="none" stroke="#e2f6f3" strokeWidth="20" />
          {porCategoria.map(([cat, v], i) => {
            const largo = (v / total) * C
            const seg = <circle key={cat} cx="110" cy="110" r={R} fill="none" stroke={COLORES[i]} strokeWidth="20"
                                strokeDasharray={`${Math.max(largo - 4, 1)} ${C}`} strokeDashoffset={-acumulado}
                                strokeLinecap="round" transform="rotate(-90 110 110)" />
            acumulado += largo
            return seg
          })}
        </svg>
        <div className="centro"><strong>{dinero(total)}</strong><span className="sutil">Total gastado</span></div>
      </div>
      <div className="barras">
        <h3 style={{ fontSize: '1.05rem', textAlign: 'center' }}>Gasto por categoría</h3>
        {porCategoria.map(([cat, v], i) => (
          <div key={cat} className="barra-cat">
            <div className="encabezado"><span><span style={{ color: COLORES[i] }}>●</span> {cat}</span><strong>{dinero(v)}</strong></div>
            <div className="pista"><div className="relleno" style={{ width: `${(v / max) * 100}%` }} /><div className="perilla" style={{ left: `${(v / max) * 100}%` }} /></div>
          </div>
        ))}
      </div>
    </div>
  )
}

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

      <ResumenGasto recarga={datos} />

      {error && <div className="alerta alerta-error">{error}</div>}

      {!cargando && !error && filas.length === 0 ? (
        <div className="vacio vidrio">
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
