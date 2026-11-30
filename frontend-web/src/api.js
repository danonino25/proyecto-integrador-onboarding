// Cliente HTTP único para el backend. Todos los endpoints son POST con cuerpo JSON
// (regla del proyecto: sin @PathVariable ni @RequestParam).

export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')
const CLAVE_TOKEN = 'pf_token'
const TIMEOUT_MS = 15000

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

export async function post(ruta, cuerpo = {}) {
  const ctrl = new AbortController()
  const timer = setTimeout(() => ctrl.abort(), TIMEOUT_MS)
  const headers = { 'Content-Type': 'application/json' }
  const t = token.get()
  if (t) headers.Authorization = `Bearer ${t}`

  let res
  try {
    res = await fetch(API_URL + ruta, { method: 'POST', headers, body: JSON.stringify(cuerpo), signal: ctrl.signal })
  } catch {
    throw new ApiError({ status: 0, codigo: -1, red: true,
      mensaje: 'No fue posible comunicarse con el servidor. Revisa tu conexión e inténtalo de nuevo.' })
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
  registrar: (datos) => post('/api/usuarios/crear', datos),
  forzarCierre: (usuario, password) =>
    post('/api/auth/forzar-cierre-sesion', { usuario, password, plataforma: 'WEB' }),
  verificar2fa: (idDesafio, codigo) => post('/api/auth/verificar-2fa', { idDesafio, codigo }),
  sesion: () => post('/api/auth/sesion'),
  logout: () => post('/api/auth/logout'),
  catalogo: (filtros = {}) => post('/api/productos/catalogo', filtros),
  sendTx: (datos) => post('/api/pagos/sendTx', datos),
  historial: (pagina = 0, tamanoPagina = 10) => post('/api/pagos/historial', { pagina, tamanoPagina }),
}

export const imagen = (url) => (!url ? null : url.startsWith('http') ? url : API_URL + url)

export const dinero = (n) =>
  n == null ? '—' : Number(n).toLocaleString('es-MX', { style: 'currency', currency: 'MXN' })

export const fechaHora = (iso) =>
  iso ? new Date(iso).toLocaleString('es-MX', { dateStyle: 'medium', timeStyle: 'short' }) : '—'

export const nombrePlataforma = (p) => (p === 'MOVIL' ? 'la app móvil' : 'la Web')
