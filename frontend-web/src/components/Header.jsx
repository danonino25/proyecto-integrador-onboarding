import { useEffect, useRef, useState } from 'react'
import { dinero } from '../api.js'
import Icono from './Icono.jsx'

export const VISTAS = [
  { id: 'catalogo', texto: 'Catálogo', icono: 'tienda' },
  { id: 'inicio', texto: 'Inicio', icono: 'persona' },
  { id: 'historial', texto: 'Historial', icono: 'recibo' },
]

export const iniciales = (nombre = '') =>
  nombre.split(' ').filter(Boolean).slice(0, 2).map((p) => p[0]).join('').toUpperCase() || 'U'

export default function Header({ perfil, vista, onVista, onSalir }) {
  const [menu, setMenu] = useState(false)
  const menuRef = useRef(null)
  const cuenta = perfil?.cuentas?.find((c) => c.activa) ?? perfil?.cuentas?.[0]

  useEffect(() => {
    if (!menu) return
    const cerrar = (e) => { if (!menuRef.current?.contains(e.target)) setMenu(false) }
    const esc = (e) => { if (e.key === 'Escape') setMenu(false) }
    document.addEventListener('mousedown', cerrar)
    document.addEventListener('keydown', esc)
    return () => { document.removeEventListener('mousedown', cerrar); document.removeEventListener('keydown', esc) }
  }, [menu])

  return (
    <>
      <header className="barra vidrio">
        <div className="perfil-mini">
          <div className="avatar" aria-hidden="true">{iniciales(perfil?.nombre)}</div>
          <div>
            <strong>{perfil?.nombre}</strong>
            <span>{perfil?.email}</span>
          </div>
        </div>

        <nav className="pestanas" aria-label="Secciones">
          {VISTAS.map((v) => (
            <button key={v.id} className={vista === v.id ? 'activa' : ''} aria-current={vista === v.id ? 'page' : undefined}
                    onClick={() => onVista(v.id)}>
              <Icono nombre={v.icono} tam={18} /> {v.texto}
            </button>
          ))}
        </nav>

        <div className="barra-acciones">
          {cuenta && (
            <div className="saldo-barra" style={{ textAlign: 'right' }}>
              <span className="sutil" style={{ fontSize: '.78rem' }}>Saldo</span>
              <div><strong>{dinero(cuenta.saldo)}</strong></div>
            </div>
          )}
          <div className="menu" ref={menuRef}>
            <button className="btn-redondo" aria-label="Menú de la cuenta" aria-expanded={menu} onClick={() => setMenu((m) => !m)}>
              <Icono nombre="menu" />
            </button>
            {menu && (
              <div className="menu-panel vidrio" role="menu">
                <span className="sutil">Sesión activa en la Web</span>
                <button role="menuitem" onClick={() => { setMenu(false); onVista('perfil') }}>
                  <span style={{ display: 'inline-flex', gap: '.5rem', alignItems: 'center' }}><Icono nombre="persona" tam={18} /> Mi perfil</span>
                </button>
                {cuenta && <span className="sutil">Cuenta ****{cuenta.numeroCuenta.slice(-4)}</span>}
                <button role="menuitem" onClick={() => { setMenu(false); onSalir() }}>
                  <span style={{ display: 'inline-flex', gap: '.5rem', alignItems: 'center' }}><Icono nombre="salir" tam={18} /> Cerrar sesión</span>
                </button>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Barra inferior para pantallas chicas: Catálogo · Inicio (central elevado) · Historial */}
      <nav className="nav-inferior vidrio" aria-label="Secciones">
        {VISTAS.map((v) => (
          <button key={v.id} aria-label={v.texto} aria-current={vista === v.id ? 'page' : undefined}
                  className={`${v.id === 'inicio' ? 'central' : ''} ${vista === v.id ? 'activa' : ''}`}
                  onClick={() => onVista(v.id)}>
            <Icono nombre={v.icono} tam={v.id === 'inicio' ? 28 : 26} />
          </button>
        ))}
      </nav>
    </>
  )
}
