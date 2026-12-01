import { useEffect, useRef, useState } from 'react'
import { api } from '../../api.js'

// Caché: los textos legales se piden una vez por visita.
let cache = null

export function useLegales() {
  const [legales, setLegales] = useState(cache)
  const [error, setError] = useState('')
  useEffect(() => {
    if (cache) return
    api.legales().then((r) => { cache = r.datos; setLegales(cache) }).catch((e) => setError(e.message))
  }, [])
  return { legales, error }
}

/**
 * Ventana con el texto completo de los términos o del aviso de privacidad.
 * "Acepto" solo se habilita después de llegar al final del texto.
 */
export default function DocumentoLegal({ documento, onAceptar, onCerrar }) {
  const [leido, setLeido] = useState(false)
  const cuerpo = useRef(null)
  const cerrar = useRef(null)

  useEffect(() => {
    cerrar.current?.focus()
    const esc = (e) => { if (e.key === 'Escape') onCerrar() }
    window.addEventListener('keydown', esc)
    return () => window.removeEventListener('keydown', esc)
  }, [onCerrar])

  // Si el texto cabe sin desplazarse, se considera leído.
  useEffect(() => {
    const el = cuerpo.current
    if (el && el.scrollHeight <= el.clientHeight + 8) setLeido(true)
  }, [documento])

  const alDesplazar = (e) => {
    const el = e.currentTarget
    if (el.scrollTop + el.clientHeight >= el.scrollHeight - 24) setLeido(true)
  }

  return (
    <div className="modal-fondo" onClick={onCerrar}>
      <div className="modal modal-legal" role="dialog" aria-modal="true" aria-labelledby="titulo-legal" onClick={(e) => e.stopPropagation()}>
        <div className="legal-cabecera">
          <div>
            <h3 id="titulo-legal" style={{ margin: 0 }}>{documento.titulo}</h3>
            <span className="sutil">Versión {documento.version} · vigente desde el {documento.vigencia}</span>
          </div>
          <button ref={cerrar} type="button" className="btn btn-texto btn-chico" onClick={onCerrar} aria-label="Cerrar">✕</button>
        </div>
        <div className="legal-cuerpo" ref={cuerpo} onScroll={alDesplazar} tabIndex={0}>
          <p className="legal-resumen">{documento.resumen}</p>
          {documento.secciones.map((s) => (
            <section key={s.titulo}>
              <h4>{s.titulo}</h4>
              {s.parrafos.map((p, i) => <p key={i}>{p}</p>)}
            </section>
          ))}
        </div>
        <div className="modal-acciones">
          {!leido && <span className="sutil" style={{ marginRight: 'auto', alignSelf: 'center' }}>Desplázate hasta el final para aceptar</span>}
          <button type="button" className="btn btn-secundario" onClick={onCerrar}>Cerrar</button>
          {onAceptar && <button type="button" className="btn btn-primario" disabled={!leido} onClick={onAceptar}>He leído y acepto</button>}
        </div>
      </div>
    </div>
  )
}
