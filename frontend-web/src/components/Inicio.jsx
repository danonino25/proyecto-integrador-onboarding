import { useEffect, useMemo, useState } from 'react'
import { api, dinero, fechaHora } from '../api.js'
import Icono, { iconoCategoria } from './Icono.jsx'

/** Gráfica de línea suave del gasto por día (últimos 7 días con compras). */
function GraficaGasto({ puntos }) {
  const W = 520, H = 210, M = { izq: 44, der: 16, arr: 18, aba: 30 }
  if (puntos.length === 0) {
    return <div className="vacio sutil" style={{ padding: '2.5rem 1rem' }}>Tus compras aparecerán aquí en una gráfica.</div>
  }
  const max = Math.max(...puntos.map((p) => p.total), 1)
  const tope = Math.ceil(max / 100) * 100
  const ancho = W - M.izq - M.der, alto = H - M.arr - M.aba
  const x = (i) => M.izq + (puntos.length === 1 ? ancho / 2 : (i * ancho) / (puntos.length - 1))
  const y = (v) => M.arr + alto - (v / tope) * alto
  const pts = puntos.map((p, i) => [x(i), y(p.total)])
  // Curva suave (Catmull-Rom → Bézier)
  const d = pts.reduce((acc, [px, py], i) => {
    if (i === 0) return `M${px},${py}`
    const [x0, y0] = pts[i - 2] || pts[i - 1], [x1, y1] = pts[i - 1], [x3, y3] = pts[i + 1] || [px, py]
    const c1 = [x1 + (px - x0) / 6, y1 + (py - y0) / 6], c2 = [px - (x3 - x1) / 6, py - (y3 - y1) / 6]
    return `${acc} C${c1[0]},${c1[1]} ${c2[0]},${c2[1]} ${px},${py}`
  }, '')
  const iMax = puntos.findIndex((p) => p.total === max)
  const marcas = [0, .25, .5, .75, 1].map((f) => Math.round(tope * f))

  return (
    <svg className="grafica" viewBox={`0 0 ${W} ${H}`} role="img" aria-label="Gasto por día de tus últimas compras">
      <defs>
        <linearGradient id="columna" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#3aaea7" stopOpacity=".45" />
          <stop offset="1" stopColor="#3aaea7" stopOpacity=".05" />
        </linearGradient>
      </defs>
      {marcas.map((m) => (
        <text key={m} x={M.izq - 8} y={y(m) + 4} textAnchor="end">${m >= 1000 ? `${(m / 1000).toFixed(1)}k` : m}</text>
      ))}
      <rect x={pts[iMax][0] - 22} y={M.arr} width="44" height={alto} rx="10" fill="url(#columna)" />
      <path d={d} fill="none" stroke="#3aaea7" strokeWidth="4" strokeLinecap="round" />
      <circle cx={pts[iMax][0]} cy={pts[iMax][1]} r="7" fill="#fff" stroke="#3aaea7" strokeWidth="3" />
      <g transform={`translate(${pts[iMax][0]},${pts[iMax][1] - 22})`}>
        <rect x="-30" y="-14" width="60" height="22" rx="8" fill="#fff" />
        <text x="0" y="2" textAnchor="middle" style={{ fill: '#1d3a39', fontWeight: 700 }}>{dinero(max).replace('.00', '')}</text>
      </g>
      {puntos.map((p, i) => (
        <text key={p.dia} x={x(i)} y={H - 8} textAnchor="middle">{p.etiqueta}</text>
      ))}
    </svg>
  )
}

export default function Inicio({ perfil, onVista }) {
  const [compras, setCompras] = useState([])
  const [total, setTotal] = useState(0)
  const [error, setError] = useState('')
  const cuenta = perfil?.cuentas?.find((c) => c.activa) ?? perfil?.cuentas?.[0]

  useEffect(() => {
    api.historial(0, 50)
      .then((r) => { setCompras(r.datos.transacciones); setTotal(r.datos.totalElementos) })
      .catch((e) => setError(e.message))
  }, [perfil?.cuentas?.[0]?.saldo])

  const gastado = compras.reduce((s, c) => s + Number(c.totalCargado ?? c.importe), 0)
  const puntos = useMemo(() => {
    const porDia = new Map()
    for (const c of compras) {
      const f = new Date(c.fechaHora)
      const clave = f.toISOString().slice(0, 10)
      const actual = porDia.get(clave) || { dia: clave, total: 0, etiqueta: f.toLocaleDateString('es-MX', { day: 'numeric', month: 'short' }) }
      actual.total += Number(c.totalCargado ?? c.importe)
      porDia.set(clave, actual)
    }
    if (porDia.size >= 2) return [...porDia.values()].sort((a, b) => a.dia.localeCompare(b.dia)).slice(-7)
    // Con un solo día de compras se grafica cada compra en orden cronológico.
    return [...compras].reverse().slice(-7).map((c) => ({
      dia: String(c.idTransaccion),
      total: Number(c.totalCargado ?? c.importe),
      etiqueta: new Date(c.fechaHora).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' }),
    }))
  }, [compras])

  return (
    <section className="inicio">
      <div className="panel vidrio">
        <div className="saldo-grande">
          <span className="sutil">Saldo disponible</span>
          <div className="monto">{dinero(cuenta?.saldo)}</div>
          <span className="sutil">Cuenta ****{cuenta?.numeroCuenta?.slice(-4)}</span>
        </div>
        <div className="mini-tarjetas">
          <div className="mini">
            <div className="icono-cuadro"><Icono nombre="entra" tam={20} /></div>
            <div><small>Total gastado</small><strong>{dinero(gastado)}</strong></div>
          </div>
          <div className="mini">
            <div className="icono-cuadro"><Icono nombre="sale" tam={20} /></div>
            <div><small>Compras exitosas</small><strong>{total}</strong></div>
          </div>
        </div>
        <h3 style={{ fontSize: '1rem' }}>Tus compras recientes</h3>
        {error ? <div className="alerta alerta-error">{error}</div> : <GraficaGasto puntos={puntos} />}
      </div>

      <div className="columna-derecha">
        <div className="tarjeta-cuenta">
          <small>Cuenta PagoFácil</small>
          <div className="numero mono">•••• •••• {(cuenta?.numeroCuenta || '0000').slice(-4)}</div>
          <div className="pie">
            <div><small>Titular</small><strong>{perfil?.nombre}</strong></div>
            <div style={{ textAlign: 'right' }}><small>Estado</small><strong>{cuenta?.activa ? 'Activa' : 'Inactiva'}</strong></div>
          </div>
        </div>

        <button className="vidrio lista-item clic" style={{ border: '1px solid var(--borde)', padding: '1rem 1.2rem', textAlign: 'left', font: 'inherit', color: 'inherit' }}
                onClick={() => onVista('catalogo')}>
          <div className="icono-cuadro"><Icono nombre="tienda" tam={20} /></div>
          <div className="texto"><strong>Comprar un producto</strong><span className="sutil">Recargas, paquetes, servicios y más</span></div>
          <span className="chip">Ir</span>
        </button>

        <div className="panel vidrio">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <h3 style={{ fontSize: '1rem' }}>Últimas compras</h3>
            <button className="btn btn-texto btn-chico" onClick={() => onVista('historial')}>Ver todo</button>
          </div>
          {compras.length === 0 ? (
            <p className="sutil">Aún no tienes compras exitosas.</p>
          ) : (
            <div className="lista">
              {compras.slice(0, 4).map((c) => (
                <div key={c.idTransaccion} className="lista-item">
                  <div className="icono-cuadro claro"><Icono nombre={iconoCategoria('', c.categoria)} tam={20} /></div>
                  <div className="texto"><strong>{c.producto}</strong><span className="sutil">{fechaHora(c.fechaHora)}</span></div>
                  <span className="monto">{dinero(c.totalCargado ?? c.importe)}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </section>
  )
}
