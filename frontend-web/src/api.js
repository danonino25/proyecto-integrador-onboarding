// Cliente HTTP único para el backend. Todos los endpoints son POST con cuerpo JSON
// (regla del proyecto: sin @PathVariable ni @RequestParam).

export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')
const CLAVE_TOKEN = 'pf_token'
// El backend en el plan gratuito de Render se apaga tras ~15 min sin uso y tarda hasta ~1 min en despertar:
// se espera lo suficiente para no mostrar un error falso mientras arranca.
const TIMEOUT_MS = 90000

/** Despierta el backend en cuanto se abre la página, para que el login ya lo encuentre listo. */
export const despertarServidor = () => {
  fetch(API_URL + '/img/datos.svg', { cache: 'no-store' }).catch(() => { /* sin conexión: el login lo informará */ })
}

export class ApiError extends Error {
  constructor({ status, codigo, mensaje, datos, red = false }) {
    super(mensaje)
    this.status = status
    this.codigo = codigo
    this.datos = datos
    this.red = red // true = no hubo respuesta del servidor (error de comunicación)
  }
}

let alCerrarseSesion = () => {}
export const onSesionCerrada = (fn) => { alCerrarseSesion = fn }

export const token = {
  get: () => sessionStorage.getItem(CLAVE_TOKEN),
  set: (t) => sessionStorage.setItem(CLAVE_TOKEN, t),
  clear: () => sessionStorage.removeItem(CLAVE_TOKEN),
}

export const post = (ruta, cuerpo = {}) => llamar('POST', ruta, cuerpo)

export async function llamar(metodo, ruta, cuerpo) {
  const ctrl = new AbortController()
  const timer = setTimeout(() => ctrl.abort(), TIMEOUT_MS)
  const headers = { 'Content-Type': 'application/json' }
  const t = token.get()
  if (t) headers.Authorization = `Bearer ${t}`

  let res
  try {
    res = await fetch(API_URL + ruta, { method: metodo, headers, body: metodo === 'GET' ? undefined : JSON.stringify(cuerpo ?? {}), signal: ctrl.signal })
  } catch (e) {
    throw new ApiError({ status: 0, codigo: -1, red: true,
      mensaje: e?.name === 'AbortError'
        ? 'El servidor tardó demasiado en responder. Puede estar iniciándose: inténtalo de nuevo en unos segundos.'
        : 'No fue posible comunicarse con el servidor. Revisa tu conexión e inténtalo de nuevo.' })
  } finally {
    clearTimeout(timer)
  }

  let json = null
  try { json = await res.json() } catch { /* respuesta sin cuerpo */ }

  if (res.status === 401 && t) {
    token.clear()
    alCerrarseSesion(json?.mensaje || 'Tu sesión ya no está activa.')
  }
  if (!res.ok) {
    throw new ApiError({ status: res.status, codigo: json?.codigo ?? 1, datos: json?.datos,
      mensaje: json?.mensaje || `Error ${res.status}` })
  }
  return json // { codigo, mensaje, datos }
}

export const api = {
  login: (usuario, password, forzarCierre = false) =>
    post('/api/auth/login', { usuario, password, plataforma: 'WEB', forzarCierre }),
  forzarCierre: (usuario, password) =>
    post('/api/auth/forzar-cierre-sesion', { usuario, password, plataforma: 'WEB' }),
  verificar2fa: (idDesafio, codigo) => post('/api/auth/verificar-2fa', { idDesafio, codigo }),
  sesion: () => post('/api/auth/sesion'),
  logout: () => post('/api/auth/logout'),
  catalogo: (filtros = {}) => post('/api/productos/catalogo', filtros),
  sendTx: (datos) => post('/api/pagos/sendTx', datos),
  historial: (pagina = 0, tamanoPagina = 10) => post('/api/pagos/historial', { pagina, tamanoPagina }),

  // Catálogos (públicos)
  catalogos: () => llamar('GET', '/api/catalogos'),
  paises: () => llamar('GET', '/api/catalogos/paises'),
  codigoPostal: (codigoPostal) => post('/api/catalogos/codigo-postal', { codigoPostal }),
  calcularCurp: (datos) => post('/api/catalogos/curp', datos),
  legales: () => llamar('GET', '/api/catalogos/legales'),

  // Clientes
  verificarCorreo: (correo, nombre) => post('/api/clientes/verificar-correo', { correo, nombre }),
  confirmarCorreo: (idVerificacion, codigo) => post('/api/clientes/confirmar-correo', { idVerificacion, codigo }),
  registrarCliente: (datos) => post('/api/clientes', datos),
  clientes: () => llamar('GET', '/api/clientes'),
  buscarClientes: (filtros) => post('/api/clientes/buscar', filtros),
  consultarCliente: (criterio) => post('/api/clientes/consultar', criterio),
  actualizarCliente: (datos) => llamar('PUT', '/api/clientes', datos),
  bajaCliente: (id, motivo) => llamar('DELETE', '/api/clientes', { id, motivo }),

  // Cuentas y usuarios
  consultarCuenta: (numeroCuenta) => post('/api/cuentas/consultar', { numeroCuenta }),
  saldo: (numeroCuenta) => post('/api/cuentas/saldo', { numeroCuenta }),
  cuentasActivas: () => llamar('GET', '/api/cuentas/activas'),
  consultarUsuario: (id) => post('/api/usuarios/consultar', { id }),
  cambiarPassword: (datos) => llamar('PUT', '/api/usuarios/password', datos),
}

// Correos con los que se inició sesión en este navegador, para sugerirlos en el login.
// Solo se guarda el correo: la contraseña NUNCA se almacena.
const CLAVE_CORREOS = 'pf_correos_recientes'
export const correosRecientes = {
  lista: () => { try { const l = JSON.parse(localStorage.getItem(CLAVE_CORREOS) || '[]'); return Array.isArray(l) ? l.filter((c) => typeof c === 'string').slice(0, 5) : [] } catch { return [] } },
  agregar: (correo) => {
    const c = (correo || '').trim().toLowerCase()
    if (!c) return
    localStorage.setItem(CLAVE_CORREOS, JSON.stringify([c, ...correosRecientes.lista().filter((x) => x !== c)].slice(0, 5)))
  },
  quitar: (correo) => localStorage.setItem(CLAVE_CORREOS, JSON.stringify(correosRecientes.lista().filter((x) => x !== correo))),
  limpiar: () => localStorage.removeItem(CLAVE_CORREOS),
}

export const imagen =(url) => (!url ? null : url.startsWith('http') ? url : API_URL + url)

export const dinero = (n) =>
  n == null ? '—' : Number(n).toLocaleString('es-MX', { style: 'currency', currency: 'MXN' })

export const fechaHora = (iso) =>
  iso ? new Date(iso).toLocaleString('es-MX', { dateStyle: 'medium', timeStyle: 'short' }) : '—'

export const nombrePlataforma = (p) => (p === 'MOVIL' ? 'la app móvil' : 'la Web')
