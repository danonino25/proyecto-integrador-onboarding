import { dinero } from '../api.js'

export default function Header({ perfil, vista, onVista, onSalir }) {
  const cuenta = perfil?.cuentas?.find((c) => c.activa) ?? perfil?.cuentas?.[0]
  return (
    <header className="barra">
      <div className="barra-marca">
        <div className="logo logo-chico">P</div>
        <span>PagoFácil</span>
      </div>

      <nav className="pestanas" aria-label="Secciones">
        <button className={vista === 'catalogo' ? 'activa' : ''} aria-current={vista === 'catalogo'}
                onClick={() => onVista('catalogo')}>Catálogo</button>
        <button className={vista === 'historial' ? 'activa' : ''} aria-current={vista === 'historial'}
                onClick={() => onVista('historial')}>Historial</button>
      </nav>

      <div className="barra-usuario">
        {cuenta && (
          <div className="saldo">
            <span className="sutil">Saldo · ****{cuenta.numeroCuenta.slice(-4)}</span>
            <strong>{dinero(cuenta.saldo)}</strong>
          </div>
        )}
        <div className="usuario">
          <span>{perfil?.nombre}</span>
          <span className="chip">Sesión WEB</span>
        </div>
        <button className="btn btn-secundario btn-chico" onClick={onSalir}>Cerrar sesión</button>
      </div>
    </header>
  )
}
