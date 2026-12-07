import { useEffect, useState } from 'react'
import { api, correosRecientes } from '../api.js'
import SesionActivaModal from './SesionActivaModal.jsx'
import Icono from './Icono.jsx'
import RegistroCliente from './cliente/RegistroCliente.jsx'

export default function Login({ aviso, onDesafio }) {
  const [modo, setModo] = useState('login') // login | registro
  const [usuario, setUsuario] = useState('')
  const [password, setPassword] = useState('')
  const [verPassword, setVerPassword] = useState(false)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [cargando, setCargando] = useState(false)
  // Si el servidor tarda (está despertando en Render), se avisa en lugar de parecer congelado.
  const [lento, setLento] = useState(false)
  useEffect(() => {
    if (!cargando) { setLento(false); return }
    const id = setTimeout(() => setLento(true), 4000)
    return () => clearTimeout(id)
  }, [cargando])
  const [sesionActiva, setSesionActiva] = useState(null)
  const [recientes, setRecientes] = useState(() => correosRecientes.lista())
  // El campo de contraseña arranca en solo lectura para que el navegador no lo rellene solo al abrir la página.
  const [claveEditable, setClaveEditable] = useState(false)

  const cambiarModo = (m) => { setModo(m); setError(''); setExito('') }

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
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(usuario.trim())) { setError('Escribe un correo electrónico válido'); return }
    setCargando(true)
    await entrar(usuario, password)
    setCargando(false)
  }

  const confirmarCierre = async () => {
    const r = await api.forzarCierre(sesionActiva.correo, sesionActiva.clave)
    setSesionActiva(null)
    onDesafio(r.datos)
  }

  // Registro exitoso: se inicia sesión con las credenciales nuevas y se pide el segundo factor.
  const alRegistrarse = async (resultado, correo, clave) => {
    setExito(`¡Cuenta ${resultado.cuenta.numeroCuenta} creada! Entrando…`)
    await entrar(correo, clave)
  }

  return (
    <div className="pantalla-centro">
      <div className={`tarjeta acceso ${modo === 'registro' ? 'acceso-ancho' : ''}`}>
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
        {exito && <div className="alerta alerta-exito" role="status">{exito}</div>}

        {modo === 'login' ? (
          <form onSubmit={enviarLogin} noValidate autoComplete="off">
            <p className="sutil">Usa las mismas credenciales que en la app móvil.</p>
            <label>
              Correo electrónico
              <input type="email" name="pf-correo" autoComplete="email" value={usuario} maxLength={100}
                     onChange={(e) => setUsuario(e.target.value)} placeholder="tucorreo@ejemplo.com" required />
            </label>
            {recientes.length > 0 && (
              <div className="correos-recientes" aria-label="Correos usados en este navegador">
                {recientes.map((c) => (
                  <span key={c} className="correo-chip">
                    <button type="button" onClick={() => { setUsuario(c); setPassword('') }} title="Usar este correo">{c}</button>
                    <button type="button" aria-label={`Olvidar ${c}`} title="Olvidar este correo"
                            onClick={() => { correosRecientes.quitar(c); setRecientes(correosRecientes.lista()) }}>✕</button>
                  </span>
                ))}
              </div>
            )}
            <label>
              Contraseña
              <div className="con-boton">
                <input type={verPassword ? 'text' : 'password'} name="pf-clave" autoComplete="off" value={password} maxLength={64}
                       readOnly={!claveEditable} onFocus={() => setClaveEditable(true)}
                       data-lpignore="true" data-1p-ignore="true" data-form-type="other"
                       onChange={(e) => setPassword(e.target.value)} required />
                <button type="button" className="btn btn-texto btn-chico" onClick={() => setVerPassword((v) => !v)}
                        aria-label={verPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}>{verPassword ? 'Ocultar' : 'Ver'}</button>
              </div>
            </label>
            {error && <div className="alerta alerta-error" role="alert">{error}</div>}
            <button className="btn btn-primario" disabled={cargando || !usuario || !password}>
              {cargando ? (lento ? 'Despertando el servidor…' : 'Validando…') : 'Continuar'}
            </button>
            {lento && <p className="sutil" role="status" style={{ textAlign: 'center' }}>El servidor gratuito se estaba apagando por inactividad; puede tardar hasta un minuto la primera vez.</p>}
          </form>
        ) : (
          <>
            {error && <div className="alerta alerta-error" role="alert">{error}</div>}
            <RegistroCliente modo="publico" onRegistrado={alRegistrarse} onCancelar={() => cambiarModo('login')} />
          </>
        )}

        <p className="sutil" style={{ marginTop: '1.2rem', display: 'flex', gap: '.5rem', alignItems: 'center', justifyContent: 'center' }}>
          <Icono nombre="escudo" tam={18} /> Correo verificado al registrarte · una sesión a la vez
        </p>
      </div>

      {sesionActiva && (
        <SesionActivaModal datos={sesionActiva} onConfirmar={confirmarCierre} onCancelar={() => setSesionActiva(null)} />
      )}
    </div>
  )
}
