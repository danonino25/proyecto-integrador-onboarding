import { useCallback, useEffect, useState } from 'react'
import { api, dinero, fechaHora } from '../../api.js'
import { DetalleCliente, EditarCliente } from '../cliente/FichaCliente.jsx'
import RegistroCliente from '../cliente/RegistroCliente.jsx'
import Icono from '../Icono.jsx'

const CRITERIOS = [
  { id: 'id', texto: 'ID', ayuda: 'Número entero', valida: (v) => /^\d{1,12}$/.test(v), transformar: (v) => Number(v) },
  { id: 'curp', texto: 'CURP', ayuda: '18 caracteres', valida: (v) => v.length === 18, transformar: (v) => v.toUpperCase() },
  { id: 'rfc', texto: 'RFC', ayuda: '12 o 13 caracteres', valida: (v) => v.length >= 12 && v.length <= 13, transformar: (v) => v.toUpperCase() },
  { id: 'correo', texto: 'Correo', ayuda: 'correo@dominio.com', valida: (v) => /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(v), transformar: (v) => v },
  { id: 'numeroCuenta', texto: 'Número de cuenta', ayuda: '10 dígitos', valida: (v) => /^\d{10}$/.test(v), transformar: (v) => v },
]

export default function PanelEjecutivo({ perfil, onSalir }) {
  const [vista, setVista] = useState('clientes')
  return (
    <div className="app">
      <header className="barra vidrio">
        <div className="perfil-mini">
          <div className="avatar" aria-hidden="true"><Icono nombre="escudo" /></div>
          <div><strong>Panel del ejecutivo</strong><span>{perfil.email}</span></div>
        </div>
        <nav className="pestanas" aria-label="Secciones" style={{ display: 'flex' }}>
          <button className={vista === 'clientes' ? 'activa' : ''} onClick={() => setVista('clientes')}><Icono nombre="persona" tam={18} /> Clientes</button>
          <button className={vista === 'cuentas' ? 'activa' : ''} onClick={() => setVista('cuentas')}><Icono nombre="tarjeta" tam={18} /> Cuentas</button>
          <button className={vista === 'alta' ? 'activa' : ''} onClick={() => setVista('alta')}><Icono nombre="check" tam={18} /> Registrar cliente</button>
        </nav>
        <button className="btn btn-secundario btn-chico" onClick={onSalir}>Cerrar sesión</button>
      </header>
      <main className="contenido">
        {vista === 'clientes' && <Clientes />}
        {vista === 'cuentas' && <Cuentas />}
        {vista === 'alta' && (
          <section className="panel vidrio">
            <h2>Registrar cliente</h2>
            <p className="sutil">Al registrar se crean automáticamente la cuenta bancaria (ACTIVA) y el usuario de acceso del cliente.</p>
            <RegistroCliente modo="ejecutivo" onCancelar={() => setVista('clientes')} />
          </section>
        )}
      </main>
    </div>
  )
}

function Clientes() {
  const [filtros, setFiltros] = useState({ texto: '', activo: '', fechaDesde: '', fechaHasta: '' })
  const [pagina, setPagina] = useState(0)
  const [datos, setDatos] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [criterio, setCriterio] = useState('curp')
  const [valor, setValor] = useState('')
  const [errorConsulta, setErrorConsulta] = useState('')
  const [seleccion, setSeleccion] = useState(null)
  const [recarga, setRecarga] = useState(0)

  const cargar = useCallback(async () => {
    if (filtros.fechaDesde && filtros.fechaHasta && filtros.fechaDesde > filtros.fechaHasta) {
      setError('La fecha inicial no puede ser posterior a la final'); return
    }
    setCargando(true)
    setError('')
    try {
      const r = await api.buscarClientes({
        texto: filtros.texto.trim() || null, activo: filtros.activo === '' ? null : filtros.activo === 'true',
        fechaDesde: filtros.fechaDesde || null, fechaHasta: filtros.fechaHasta || null, pagina, tamanoPagina: 10,
      })
      setDatos(r.datos)
    } catch (e) {
      setError(e.datos && typeof e.datos === 'object' ? Object.values(e.datos).join(' · ') : e.message)
    } finally {
      setCargando(false)
    }
  }, [filtros, pagina])

  useEffect(() => { const t = setTimeout(cargar, filtros.texto ? 300 : 0); return () => clearTimeout(t) }, [cargar, recarga])

  const abrir = async (body) => {
    setErrorConsulta('')
    try {
      const r = await api.consultarCliente(body)
      setSeleccion(r.datos)
    } catch (e) {
      setErrorConsulta(e.datos && typeof e.datos === 'object' ? Object.values(e.datos).join(' · ') : e.message)
    }
  }

  const c = CRITERIOS.find((x) => x.id === criterio)
  const consultar = (ev) => {
    ev.preventDefault()
    const v = valor.trim()
    if (!c.valida(v)) { setErrorConsulta(`${c.texto}: ${c.ayuda}`); return }
    abrir({ [criterio]: c.transformar(v) })
  }
  const setF = (k) => (e) => { setPagina(0); setFiltros((f) => ({ ...f, [k]: e.target.value })) }

  return (
    <section>
      <div className="seccion-titulo">
        <div><h2>Clientes</h2><p className="sutil">Consulta, actualiza o da de baja clientes. La baja es lógica: la información se conserva.</p></div>
      </div>

      <form className="panel vidrio consulta-exacta" onSubmit={consultar}>
        <strong>Consulta exacta</strong>
        <select value={criterio} onChange={(e) => { setCriterio(e.target.value); setErrorConsulta('') }} aria-label="Criterio de consulta">
          {CRITERIOS.map((x) => <option key={x.id} value={x.id}>{x.texto}</option>)}
        </select>
        <input value={valor} onChange={(e) => setValor(e.target.value)} placeholder={c.ayuda} aria-label={`Valor de ${c.texto}`} maxLength={100} />
        <button className="btn btn-primario btn-chico">Consultar</button>
        {errorConsulta && <span className="error-campo" role="alert">{errorConsulta}</span>}
      </form>

      <div className="filtros-panel vidrio">
        <input className="buscador" type="search" placeholder="Buscar por nombre, correo, CURP o RFC" value={filtros.texto} onChange={setF('texto')} maxLength={100} aria-label="Buscar clientes" />
        <select value={filtros.activo} onChange={setF('activo')} aria-label="Estatus">
          <option value="">Todos</option><option value="true">Activos</option><option value="false">Dados de baja</option>
        </select>
        <label className="en-linea">Registrados desde <input type="date" value={filtros.fechaDesde} max={filtros.fechaHasta || undefined} onChange={setF('fechaDesde')} /></label>
        <label className="en-linea">hasta <input type="date" value={filtros.fechaHasta} min={filtros.fechaDesde || undefined} onChange={setF('fechaHasta')} /></label>
      </div>

      {error && <div className="alerta alerta-error">{error}</div>}
      <div className="tabla-contenedor tarjeta">
        <table>
          <thead><tr><th>ID</th><th>Cliente</th><th>CURP</th><th>RFC</th><th>Cuenta</th><th>Registro</th><th>Estatus</th></tr></thead>
          <tbody>
            {(datos?.contenido || []).map((x) => (
              <tr key={x.id} className="fila-clic" onClick={() => abrir({ id: x.id })}>
                <td>{x.id}</td>
                <td><strong>{x.nombreCompleto}</strong><div className="sutil">{x.correo}</div></td>
                <td className="mono">{x.curp}</td><td className="mono">{x.rfc}</td><td className="mono">{x.numeroCuenta}</td>
                <td>{fechaHora(x.fechaRegistro)}</td>
                <td><span className={`chip ${x.activo ? '' : 'chip-aviso'}`}>{x.activo ? 'Activo' : 'Baja'}</span></td>
              </tr>
            ))}
            {!cargando && datos?.contenido.length === 0 && <tr><td colSpan="7" className="sutil" style={{ textAlign: 'center' }}>No hay clientes con esos filtros.</td></tr>}
          </tbody>
        </table>
      </div>
      {datos && datos.totalPaginas > 1 && (
        <div className="paginacion">
          <button className="btn btn-secundario btn-chico" disabled={pagina === 0} onClick={() => setPagina((p) => p - 1)}>Anterior</button>
          <span>Página {pagina + 1} de {datos.totalPaginas} · {datos.totalElementos} clientes</span>
          <button className="btn btn-secundario btn-chico" disabled={pagina + 1 >= datos.totalPaginas} onClick={() => setPagina((p) => p + 1)}>Siguiente</button>
        </div>
      )}
      {datos && <p className="sutil">{datos.totalElementos} cliente(s) en total con estos filtros.</p>}

      {seleccion && <ModalCliente cliente={seleccion} onCerrar={() => setSeleccion(null)} onCambio={(cl) => { setSeleccion(cl); setRecarga((n) => n + 1) }} />}
    </section>
  )
}

function ModalCliente({ cliente, onCerrar, onCambio }) {
  const [modo, setModo] = useState('ver') // ver | editar | baja
  const [motivo, setMotivo] = useState('')
  const [error, setError] = useState('')
  const [procesando, setProcesando] = useState(false)

  useEffect(() => {
    const esc = (e) => { if (e.key === 'Escape' && !procesando) onCerrar() }
    window.addEventListener('keydown', esc)
    return () => window.removeEventListener('keydown', esc)
  }, [procesando, onCerrar])

  const darDeBaja = async () => {
    setProcesando(true)
    setError('')
    try {
      const r = await api.bajaCliente(cliente.id, motivo.trim() || null)
      onCambio(r.datos)
      setModo('ver')
    } catch (e) {
      setError(e.message)
    } finally {
      setProcesando(false)
    }
  }

  return (
    <div className="modal-fondo">
      <div className="modal modal-ficha" role="dialog" aria-modal="true" aria-label={`Cliente ${cliente.nombreCompleto}`}>
        {modo === 'ver' && <DetalleCliente cliente={cliente} />}
        {modo === 'editar' && <EditarCliente cliente={cliente} onCancelar={() => setModo('ver')} onGuardado={(c) => { onCambio(c); setModo('ver') }} />}
        {modo === 'baja' && (
          <div>
            <div className="icono-circulo icono-aviso" aria-hidden="true">!</div>
            <h3>¿Dar de baja a {cliente.nombreCompleto}?</h3>
            <ul>
              <li>El cliente quedará <strong>inactivo</strong> (su información se conserva).</li>
              <li>Sus cuentas pasarán a <strong>INACTIVA</strong>.</li>
              <li>Su usuario se desactivará y se cerrarán sus sesiones abiertas.</li>
            </ul>
            <label>Motivo (opcional, máximo 200 caracteres)
              <textarea value={motivo} maxLength={200} rows={3} onChange={(e) => setMotivo(e.target.value)} />
            </label>
            <span className="sutil">{motivo.length}/200</span>
          </div>
        )}
        {error && <div className="alerta alerta-error" role="alert">{error}</div>}
        {modo !== 'editar' && (
          <div className="modal-acciones">
            {modo === 'ver' && <button className="btn btn-secundario" onClick={onCerrar}>Cerrar</button>}
            {modo === 'ver' && cliente.activo && <button className="btn btn-secundario" onClick={() => setModo('editar')}>Editar</button>}
            {modo === 'ver' && cliente.activo && <button className="btn btn-peligro" onClick={() => setModo('baja')}>Dar de baja</button>}
            {modo === 'baja' && <button className="btn btn-secundario" onClick={() => setModo('ver')} disabled={procesando}>Cancelar</button>}
            {modo === 'baja' && <button className="btn btn-peligro" onClick={darDeBaja} disabled={procesando}>{procesando ? 'Procesando…' : 'Confirmar baja'}</button>}
          </div>
        )}
      </div>
    </div>
  )
}

function Cuentas() {
  const [cuentas, setCuentas] = useState([])
  const [error, setError] = useState('')
  const [numero, setNumero] = useState('')
  const [saldo, setSaldo] = useState(null)
  const [errorSaldo, setErrorSaldo] = useState('')

  useEffect(() => { api.cuentasActivas().then((r) => setCuentas(r.datos)).catch((e) => setError(e.message)) }, [])

  const consultarSaldo = async (ev) => {
    ev.preventDefault()
    setSaldo(null)
    setErrorSaldo('')
    if (!/^\d{10}$/.test(numero)) { setErrorSaldo('El número de cuenta debe tener exactamente 10 dígitos'); return }
    try { setSaldo((await api.saldo(numero)).datos) } catch (e) { setErrorSaldo(e.message) }
  }

  return (
    <section>
      <div className="seccion-titulo"><div><h2>Cuentas</h2><p className="sutil">Cuentas activas y consulta de saldo.</p></div></div>
      <form className="panel vidrio consulta-exacta" onSubmit={consultarSaldo}>
        <strong>Consultar saldo</strong>
        <input value={numero} inputMode="numeric" maxLength={10} placeholder="Número de cuenta (10 dígitos)" onChange={(e) => setNumero(e.target.value.replace(/\D/g, ''))} aria-label="Número de cuenta" />
        <button className="btn btn-primario btn-chico">Consultar</button>
        {errorSaldo && <span className="error-campo" role="alert">{errorSaldo}</span>}
        {saldo && <span><strong>{dinero(saldo.saldo)}</strong> · {saldo.estatus} · consultado {fechaHora(saldo.consultadoEn)}</span>}
      </form>
      {error && <div className="alerta alerta-error">{error}</div>}
      <div className="tabla-contenedor tarjeta">
        <table>
          <thead><tr><th>Cuenta</th><th>Titular</th><th className="num">Saldo</th><th>Apertura</th><th>Estatus</th></tr></thead>
          <tbody>
            {cuentas.map((c) => (
              <tr key={c.id}>
                <td className="mono">{c.numeroCuenta}</td><td>{c.titular}</td><td className="num">{dinero(c.saldo)}</td>
                <td>{fechaHora(c.fechaApertura)}</td><td><span className="chip">{c.estatus}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p className="sutil">{cuentas.length} cuenta(s) activas.</p>
    </section>
  )
}
