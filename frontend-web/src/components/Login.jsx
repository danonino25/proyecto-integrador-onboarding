import { useState } from 'react'
import { api } from '../api.js'
import SesionActivaModal from './SesionActivaModal.jsx'
import Icono from './Icono.jsx'

const REGISTRO_VACIO = { nombre: '', email: '', telefono: '', password: '', confirmar: '', pin: '' }

export default function Login({ aviso, onDesafio }) {
  const [modo, setModo] = useState('login') // login | registro
  const [usuario, setUsuario] = useState('')
  const [password, setPassword] = useState('')
  const [registro, setRegistro] = useState(REGISTRO_VACIO)
  const [errores, setErrores] = useState({})
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)
  const [sesionActiva, setSesionActiva] = useState(null)

  const cambiarModo = (m) => { setModo(m); setError(''); setErrores({}) }

  // ---------------------------------------------------------------- Login
  const entrar = async (correo, clave) => {
    try {
      const r = await api.login(correo.trim(), clave)
      onDesafio(r.datos)
    } catch (err) {
      if (err.status === 409) setSesionActiva({ ...err.datos, mensaje: err.message, correo: correo.trim(), clave })
      else setError(err.message)
    }
  }

  const enviarLogin = async (e) => {
    e.preventDefault()
    setError('')
    setCargando(true)
    await entrar(usuario, password)
    setCargando(false)
  }

  const confirmarCierre = async () => {
    const r = await api.forzarCierre(sesionActiva.correo, sesionActiva.clave)
    setSesionActiva(null)
    onDesafio(r.datos)
  }

  // ---------------------------------------------------------------- Registro
  const cambiar = (campo) => (e) => {
    setRegistro((r) => ({ ...r, [campo]: e.target.value }))
    setErrores((er) => ({ ...er, [campo]: undefined }))
  }

  const validarRegistro = () => {
    const r = registro, er = {}
    if (r.nombre.trim().length < 2) er.nombre = 'Escribe tu nombre completo'
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(r.email.trim())) er.email = 'Escribe un correo válido'
    if (!/^\d{10}$/.test(r.telefono)) er.telefono = 'Debe tener 10 dígitos'
    if (r.password.length < 8) er.password = 'Mínimo 8 caracteres'
    if (r.confirmar !== r.password) er.confirmar = 'Las contraseñas no coinciden'
    if (!/^\d{4}$/.test(r.pin)) er.pin = 'El PIN tiene 4 dígitos'
    setErrores(er)
    return Object.keys(er).length === 0
  }

  const enviarRegistro = async (e) => {
    e.preventDefault()
    setError('')
    if (!validarRegistro()) return
    setCargando(true)
    try {
      const { confirmar, ...datos } = registro
      await api.registrar({ ...datos, nombre: datos.nombre.trim(), email: datos.email.trim() })
      // Cuenta creada: se inicia sesión de inmediato y se pide el segundo factor (2FA).
      await entrar(datos.email, datos.password)
    } catch (err) {
      if (err.status === 400 && err.datos && typeof err.datos === 'object') setErrores(err.datos)
      else setError(err.message)
    } finally {
      setCargando(false)
    }
  }

  const campo = (nombre, etiqueta, props = {}) => (
    <label>
      {etiqueta}
      <input value={registro[nombre]} onChange={cambiar(nombre)} aria-invalid={!!errores[nombre]} {...props} />
      {errores[nombre] && <span className="error-campo">{errores[nombre]}</span>}
    </label>
  )

  return (
    <div className="pantalla-centro">
      <div className="tarjeta acceso">
        <div className="acceso-marca">
          <div className="logo">P</div>
          <div>
            <h1 style={{ fontSize: '1.5rem', margin: 0 }}>PagoFácil</h1>
            <span className="sutil">Recargas, paquetes y pago de servicios</span>
          </div>
        </div>

        <div className="segmentado" role="tablist" aria-label="Acceso">
          <button role="tab" aria-selected={modo === 'login'} className={modo === 'login' ? 'activa' : ''} onClick={() => cambiarModo('login')}>Iniciar sesión</button>
          <button role="tab" aria-selected={modo === 'registro'} className={modo === 'registro' ? 'activa' : ''} onClick={() => cambiarModo('registro')}>Crear cuenta</button>
        </div>

        {aviso && <div className="alerta alerta-aviso" role="status">{aviso}</div>}

        {modo === 'login' ? (
          <form onSubmit={enviarLogin} noValidate>
            <p className="sutil">Usa las mismas credenciales que en la app móvil.</p>
            <label>
              Correo electrónico
              <input type="email" autoComplete="username" value={usuario}
                     onChange={(e) => setUsuario(e.target.value)} placeholder="tucorreo@ejemplo.com" required />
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
        ) : (
          <form onSubmit={enviarRegistro} noValidate>
            <p className="sutil">Te abriremos una cuenta con <strong>$1,000</strong> de saldo de prueba. Después verificaremos tu identidad con un código.</p>
            {campo('nombre', 'Nombre completo', { autoComplete: 'name', maxLength: 100 })}
            {campo('email', 'Correo electrónico', { type: 'email', autoComplete: 'email', maxLength: 100 })}
            {campo('telefono', 'Teléfono', { inputMode: 'numeric', maxLength: 10, autoComplete: 'tel', placeholder: '10 dígitos' })}
            <div className="fila-campos">
              {campo('password', 'Contraseña', { type: 'password', autoComplete: 'new-password', maxLength: 64 })}
              {campo('confirmar', 'Confirmar contraseña', { type: 'password', autoComplete: 'new-password', maxLength: 64 })}
            </div>
            {campo('pin', 'PIN de 4 dígitos para pagar', { type: 'password', inputMode: 'numeric', maxLength: 4, autoComplete: 'off' })}
            {error && <div className="alerta alerta-error" role="alert">{error}</div>}
            <button className="btn btn-primario" disabled={cargando}>
              {cargando ? 'Creando cuenta…' : 'Crear cuenta y verificar'}
            </button>
          </form>
        )}

        <p className="sutil" style={{ marginTop: '1.2rem', display: 'flex', gap: '.5rem', alignItems: 'center', justifyContent: 'center' }}>
          <Icono nombre="escudo" tam={18} /> Verificación en dos pasos · una sesión a la vez
        </p>
      </div>

      {sesionActiva && (
        <SesionActivaModal datos={sesionActiva} onConfirmar={confirmarCierre} onCancelar={() => setSesionActiva(null)} />
      )}
    </div>
  )
}
