import { useCallback, useEffect, useState } from 'react'
import { api, correosRecientes, onSesionCerrada, token } from './api.js'
import Login from './components/Login.jsx'
import Verificar2fa from './components/Verificar2fa.jsx'
import Header from './components/Header.jsx'
import Catalogo from './components/Catalogo.jsx'
import Historial from './components/Historial.jsx'
import Inicio from './components/Inicio.jsx'
import MiPerfil from './components/cliente/MiPerfil.jsx'
import PanelEjecutivo from './components/ejecutivo/PanelEjecutivo.jsx'

const INTERVALO_SESION_MS = 10000

export default function App() {
  const [etapa, setEtapa] = useState(token.get() ? 'cargando' : 'login') // login | otp | app | cargando
  const [desafio, setDesafio] = useState(null)
  const [perfil, setPerfil] = useState(null)
  const [vista, setVista] = useState('inicio')
  const [avisoCierre, setAvisoCierre] = useState('')

  const salir = useCallback((mensaje = '') => {
    token.clear()
    setPerfil(null)
    setDesafio(null)
    setAvisoCierre(mensaje)
    setEtapa('login')
  }, [])

  useEffect(() => { onSesionCerrada((mensaje) => salir(mensaje)) }, [salir])

  const refrescarPerfil = useCallback(async () => {
    try {
      const r = await api.sesion()
      setPerfil(r.datos)
      setEtapa('app')
    } catch (e) {
      if (!e.red && etapa === 'cargando') salir()
    }
  }, [etapa, salir])

  // Al recargar la página se valida el token guardado.
  useEffect(() => { if (etapa === 'cargando') refrescarPerfil() }, [etapa, refrescarPerfil])

  // Detección en vivo: si otro dispositivo fuerza el cierre, el backend responde 401 y se vuelve al login.
  useEffect(() => {
    if (etapa !== 'app') return
    const id = setInterval(refrescarPerfil, INTERVALO_SESION_MS)
    return () => clearInterval(id)
  }, [etapa, refrescarPerfil])

  const alIniciar = (login) => {
    token.set(login.token)
    correosRecientes.agregar(login.perfil?.email) // solo el correo, nunca la contraseña
    setPerfil(login.perfil)
    setAvisoCierre('')
    setVista('inicio')
    setEtapa('app')
  }

  const cerrarSesion = async () => {
    try { await api.logout() } catch { /* el token ya no era válido */ }
    salir()
  }

  if (etapa === 'cargando') {
    return <div className="pantalla-centro"><div className="spinner" aria-label="Cargando" /></div>
  }

  if (etapa === 'login') {
    // Si el servidor ya abrió la sesión (sin segundo factor) se entra directo; si pide código, se muestra la verificación.
    return <Login aviso={avisoCierre} onDesafio={(d) => {
      if (d.requiere2fa === false && d.sesion) { alIniciar(d.sesion); return }
      setDesafio(d); setEtapa('otp')
    }} />
  }

  if (etapa === 'otp') {
    return <Verificar2fa desafio={desafio} onExito={alIniciar} onVolver={() => setEtapa('login')} />
  }

  // El ejecutivo administra clientes; no compra productos.
  if (perfil?.rol === 'EJECUTIVO') {
    return <PanelEjecutivo perfil={perfil} onSalir={cerrarSesion} />
  }

  return (
    <div className="app">
      <Header perfil={perfil} vista={vista} onVista={setVista} onSalir={cerrarSesion} />
      <main className="contenido">
        {vista === 'inicio' && <Inicio perfil={perfil} onVista={setVista} />}
        {vista === 'catalogo' && <Catalogo perfil={perfil} onCompra={refrescarPerfil} />}
        {vista === 'historial' && <Historial />}
        {vista === 'perfil' && <MiPerfil perfil={perfil} onActualizado={refrescarPerfil} />}
      </main>
    </div>
  )
}
