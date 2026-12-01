import { useState } from 'react'
import { api } from '../../api.js'
import Campo from './Campo.jsx'
import { AYUDA, REGLAS_PASSWORD } from '../../validaciones.js'

export default function CambiarPassword({ idUsuario, onListo }) {
  const [d, setD] = useState({ passwordActual: '', passwordNueva: '', confirmarPassword: '' })
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState('')
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)
  const set = (k) => (e) => { setD((x) => ({ ...x, [k]: e.target.value })); setErrores((x) => ({ ...x, [k]: undefined })) }

  const enviar = async (ev) => {
    ev.preventDefault()
    const e = {}
    if (!d.passwordActual) e.passwordActual = 'Escribe tu contraseña actual'
    if (!REGLAS_PASSWORD.every((r) => r.ok(d.passwordNueva))) e.passwordNueva = 'La nueva contraseña no cumple los requisitos'
    else if (d.passwordNueva === d.passwordActual) e.passwordNueva = 'Debe ser distinta a la actual'
    if (d.confirmarPassword !== d.passwordNueva) e.confirmarPassword = 'Las contraseñas no coinciden'
    setErrores(e)
    if (Object.keys(e).length) return
    setEnviando(true)
    setError('')
    try {
      const r = await api.cambiarPassword({ id: idUsuario, ...d })
      setMensaje(r.mensaje)
      setD({ passwordActual: '', passwordNueva: '', confirmarPassword: '' })
      onListo?.()
    } catch (err) {
      if (err.datos && typeof err.datos === 'object') setErrores(err.datos)
      setError(err.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form onSubmit={enviar} noValidate className="registro">
      <div className="grid-form">
        <Campo etiqueta="Contraseña actual" error={errores.passwordActual} ayuda="La que usas para entrar" ancho="completo">
          <input type="password" value={d.passwordActual} maxLength={64} autoComplete="current-password" onChange={set('passwordActual')} />
        </Campo>
        <Campo etiqueta="Nueva contraseña" error={errores.passwordNueva} ayuda={AYUDA.password}>
          <input type="password" value={d.passwordNueva} maxLength={64} autoComplete="new-password" onChange={set('passwordNueva')} />
        </Campo>
        <Campo etiqueta="Confirmar nueva contraseña" error={errores.confirmarPassword} ayuda="Escríbela de nuevo">
          <input type="password" value={d.confirmarPassword} maxLength={64} autoComplete="new-password" onChange={set('confirmarPassword')} />
        </Campo>
      </div>
      <ul className="checklist">
        {REGLAS_PASSWORD.map((r) => <li key={r.id} className={r.ok(d.passwordNueva) ? 'cumple' : ''}>{r.ok(d.passwordNueva) ? '✓' : '○'} {r.texto}</li>)}
      </ul>
      {error && <div className="alerta alerta-error" role="alert">{error}</div>}
      {mensaje && <div className="alerta alerta-exito" role="status">{mensaje}</div>}
      <div className="modal-acciones">
        <button className="btn btn-primario" disabled={enviando}>{enviando ? 'Guardando…' : 'Cambiar contraseña'}</button>
      </div>
    </form>
  )
}
