import { useEffect, useRef, useState } from 'react'
import { fechaHora, nombrePlataforma } from '../api.js'

export default function SesionActivaModal({ datos, onConfirmar, onCancelar }) {
  const [cargando, setCargando] = useState(false)
  const [error, setError] = useState('')
  const cancelarRef = useRef(null)

  useEffect(() => {
    cancelarRef.current?.focus()
    const esc = (e) => { if (e.key === 'Escape' && !cargando) onCancelar() }
    window.addEventListener('keydown', esc)
    return () => window.removeEventListener('keydown', esc)
  }, [cargando, onCancelar])

  const confirmar = async () => {
    setCargando(true)
    setError('')
    try { await onConfirmar() } catch (e) { setError(e.message); setCargando(false) }
  }

  return (
    <div className="modal-fondo">
      <div className="modal" role="dialog" aria-modal="true" aria-labelledby="titulo-sesion">
        <div className="icono-circulo icono-aviso" aria-hidden="true">!</div>
        <h3 id="titulo-sesion">Ya tienes una sesión abierta</h3>
        <p>
          Tu cuenta está abierta en <strong>{nombrePlataforma(datos.plataformaActiva)}</strong> desde
          el {fechaHora(datos.fechaInicio)}. Solo se permite una sesión a la vez.
        </p>
        <p className="sutil">
          Si continúas, esa sesión se cerrará cuando confirmes el código de verificación.
        </p>
        {error && <div className="alerta alerta-error">{error}</div>}
        <div className="modal-acciones">
          <button ref={cancelarRef} className="btn btn-secundario" onClick={onCancelar} disabled={cargando}>
            Cancelar
          </button>
          <button className="btn btn-peligro" onClick={confirmar} disabled={cargando}>
            {cargando ? 'Enviando código…' : `Cerrar sesión en ${datos.plataformaActiva === 'MOVIL' ? 'el móvil' : 'la Web'}`}
          </button>
        </div>
      </div>
    </div>
  )
}
