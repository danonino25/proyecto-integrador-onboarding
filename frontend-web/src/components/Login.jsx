import { useState } from 'react'
import { api } from '../api.js'
import SesionActivaModal from './SesionActivaModal.jsx'

export default function Login({ aviso, onDesafio }) {
  const [usuario, setUsuario] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)
  const [sesionActiva, setSesionActiva] = useState(null)

  const enviar = async (e) => {
    e.preventDefault()
    setError('')
    setCargando(true)
    try {
      const r = await api.login(usuario.trim(), password)
      onDesafio(r.datos)
    } catch (err) {
      if (err.status === 409) setSesionActiva({ ...err.datos, mensaje: err.message })
      else setError(err.message)
    } finally {
      setCargando(false)
    }
  }

  const confirmarCierre = async () => {
    const r = await api.forzarCierre(usuario.trim(), password)
    setSesionActiva(null)
    onDesafio(r.datos)
  }

  return (
    <div className="pantalla-auth">
      <section className="auth-marca">
        <div className="logo">P</div>
        <h1>PagoFácil</h1>
        <p>Recargas, paquetes y pago de servicios desde la Web o tu celular.</p>
        <ul>
          <li>Una sola sesión activa por usuario</li>
          <li>Verificación en dos pasos</li>
          <li>Historial compartido entre Web y móvil</li>
        </ul>
      </section>

      <form className="tarjeta auth-form" onSubmit={enviar} noValidate>
        <h2>Iniciar sesión</h2>
        <p className="sutil">Usa las mismas credenciales que en la app móvil.</p>

        {aviso && <div className="alerta alerta-aviso" role="status">{aviso}</div>}

        <label>
          Correo electrónico
          <input type="email" autoComplete="username" value={usuario}
                 onChange={(e) => setUsuario(e.target.value)} placeholder="juan.perez@example.com" required />
        </label>
        <label>
          Contraseña
          <input type="password" autoComplete="current-password" value={password}
                 onChange={(e) => setPassword(e.target.value)} required />
        </label>

        {error && <div className="alerta alerta-error" role="alert">{error}</div>}

        <button className="btn btn-primario" disabled={cargando || !usuario || !password}>
          {cargando ? 'Validando…' : 'Continuar'}
        </button>
      </form>

      {sesionActiva && (
        <SesionActivaModal datos={sesionActiva} onConfirmar={confirmarCierre} onCancelar={() => setSesionActiva(null)} />
      )}
    </div>
  )
}
