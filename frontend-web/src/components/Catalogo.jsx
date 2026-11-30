import { useEffect, useState } from 'react'
import { api, dinero, imagen } from '../api.js'
import CompraModal from './CompraModal.jsx'

export default function Catalogo({ perfil, onCompra }) {
  const [categorias, setCategorias] = useState([])
  const [todas, setTodas] = useState([])
  const [categoria, setCategoria] = useState('')
  const [busqueda, setBusqueda] = useState('')
  const [fuente, setFuente] = useState('')
  const [aviso, setAviso] = useState('')
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [seleccion, setSeleccion] = useState(null)
  const [recarga, setRecarga] = useState(0)

  // Los filtros viajan en el cuerpo de POST /api/productos/catalogo.
  useEffect(() => {
    let vigente = true
    const id = setTimeout(async () => {
      setCargando(true)
      setError('')
      try {
        const r = await api.catalogo({ categoria, busqueda })
        if (!vigente) return
        setCategorias(r.datos.categorias)
        setFuente(r.datos.fuente)
        setAviso(r.datos.aviso || '')
        if (!categoria && !busqueda) setTodas(r.datos.categorias.map((c) => c.nombre))
      } catch (e) {
        if (vigente) setError(e.message)
      } finally {
        if (vigente) setCargando(false)
      }
    }, busqueda ? 300 : 0)
    return () => { vigente = false; clearTimeout(id) }
  }, [categoria, busqueda, recarga])

  return (
    <section>
      <div className="seccion-titulo">
        <div>
          <h2>Catálogo de productos</h2>
          <p className="sutil">
            Recargas, paquetes, servicios y entretenimiento
            {fuente && <> · <span className="chip chip-suave">{fuente === "GESTOPAGO_API" ? "Catálogo Gestopago" : "Catálogo PagoFácil"}</span></>}
          </p>
        </div>
        <input className="buscador" type="search" placeholder="Buscar producto…" value={busqueda}
               onChange={(e) => setBusqueda(e.target.value)} aria-label="Buscar producto" />
      </div>

      <div className="filtros" role="tablist" aria-label="Categorías">
        <button role="tab" aria-selected={!categoria} className={!categoria ? 'activa' : ''} onClick={() => setCategoria('')}>Todas</button>
        {todas.map((c) => (
          <button key={c} role="tab" aria-selected={categoria === c} className={categoria === c ? 'activa' : ''}
                  onClick={() => setCategoria(c)}>{c}</button>
        ))}
      </div>

      {aviso && <div className="alerta alerta-aviso">{aviso}</div>}
      {error && <div className="alerta alerta-error">{error} <button className="btn btn-texto" onClick={() => setRecarga((n) => n + 1)}>Reintentar</button></div>}

      {cargando && !categorias.length ? (
        <div className="rejilla">{Array.from({ length: 8 }).map((_, i) => <div key={i} className="tarjeta producto esqueleto" />)}</div>
      ) : !categorias.length && !error ? (
        <div className="vacio vidrio">
          <p>No encontramos productos con esos filtros.</p>
          <button className="btn btn-secundario" onClick={() => { setBusqueda(''); setCategoria('') }}>Limpiar filtros</button>
        </div>
      ) : (
        categorias.map((cat) => (
          <div key={cat.nombre} className="categoria">
            <h3>{cat.nombre} <span className="sutil">({cat.productos.length})</span></h3>
            <div className="rejilla">
              {cat.productos.map((p) => (
                <article key={`${p.idProducto}-${p.idServicio}`} className="tarjeta producto">
                  <div className="producto-imagen">
                    <img src={imagen(p.urlImagen || cat.urlImagen)} alt={p.servicio || ''} loading="lazy"
                         onError={(e) => { e.currentTarget.src = imagen(cat.urlImagen) }} />
                  </div>
                  <div className="producto-cuerpo">
                    <span className="sutil producto-servicio">{p.servicio}</span>
                    <h4>{p.nombre}</h4>
                    <p className="sutil producto-desc">{p.descripcion}</p>
                    <div className="producto-pie">
                      <strong>{p.montoFijo ? dinero(p.precio) : (
                        <span>Monto libre{Number(p.comision) > 0 && <span className="sutil"> + {dinero(p.comision)} comisión</span>}</span>
                      )}</strong>
                      <button className="btn btn-primario btn-chico" onClick={() => setSeleccion(p)}>Comprar</button>
                    </div>
                  </div>
                </article>
              ))}
            </div>
          </div>
        ))
      )}

      {seleccion && (
        <CompraModal producto={seleccion} perfil={perfil} onCerrar={() => setSeleccion(null)} onCompra={onCompra} />
      )}
    </section>
  )
}
