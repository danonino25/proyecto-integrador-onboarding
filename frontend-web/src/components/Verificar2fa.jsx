import { useEffect, useRef, useState } from 'react'
import { api } from '../api.js'

export default function Verificar2fa({ desafio, onExito, onVolver }) {
  const [codigo, setCodigo] = useState('')
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)
  const [restante, setRestante] = useState(desafio.expiraEnSegundos)
  const inputRef = useRef(null)

  useEffect(() => { inputRef.current?.focus() }, [])
  useEffect(() => {
    const id = setInterval(() => setRestante((s) => Math.max(0, s - 1)), 1000)
    return () => clearInterval(id)
  }, [])

  const enviar = async (e) => {
    e.preventDefault()
    setCargando(true)
    setError('')
    try {
      const r = await api.verificar2fa(desafio.idDesafio, codigo)
      onExito(r.datos)
    } catch (err) {
      setError(err.message)
      setCodigo('')
      inputRef.current?.focus()
    } finally {
      setCargando(false)
    }
  }

  const mm = String(Math.floor(restante / 60)).padStart(2, '0')
  const ss = String(restante % 60).padStart(2, '0')
  const expirado = restante === 0

  return (
    <div className="pantalla-centro">
      <form className="tarjeta acceso otp" onSubmit={enviar}>
        <div className="icono-circulo" aria-hidden="true">🔒</div>
        <h2>Verificación en dos pasos</h2>
        <p className="sutil">{desafio.enviadoPorCorreo
          ? <>Enviamos un código de 6 dígitos a tu correo <strong>{desafio.destino}</strong>. Revisa también la carpeta de spam.</>
          : <>Generamos un código de 6 dígitos para <strong>{desafio.destino}</strong>.</>}</p>

        {desafio.cerraraSesionPrevia && (
          <div className="alerta alerta-aviso">Al verificar, se cerrará tu sesión en el otro dispositivo.</div>
        )}
        {desafio.otpDemo && (
          <div className="alerta alerta-info">Modo demostración — código: <strong className="mono">{desafio.otpDemo}</strong></div>
        )}

        <label className="otp-label">
          Código de verificación
          <input ref={inputRef} className="otp-input mono" inputMode="numeric" autoComplete="one-time-code"
                 maxLength={6} value={codigo} disabled={expirado}
                 onChange={(e) => setCodigo(e.target.value.replace(/\D/g, '').slice(0, 6))} />
        </label>

        <p className={`contador ${expirado ? 'texto-error' : ''}`}>
          {expirado ? 'El código expiró. Vuelve a iniciar sesión.' : `Vence en ${mm}:${ss}`}
        </p>

        {error && <div className="alerta alerta-error" role="alert">{error}</div>}

        <button className="btn btn-primario" disabled={cargando || codigo.length !== 6 || expirado}>
          {cargando ? 'Verificando…' : 'Verificar e ingresar'}
        </button>
        <button type="button" className="btn btn-texto" onClick={onVolver}>Volver al inicio de sesión</button>
      </form>
    </div>
  )
}
