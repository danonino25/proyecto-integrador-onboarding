// Reglas de validación del cliente. Son las mismas del backend (Bean Validation); aquí se usan para
// avisar mientras el usuario escribe. El servidor vuelve a validar todo.

export const RX = {
  nombre: /^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+( [A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*$/,
  curp: /^[A-Z][AEIOUX][A-Z]{2}\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])[HMX](AS|BC|BS|CC|CL|CM|CS|CH|DF|DG|GT|GR|HG|JC|MC|MN|MS|NT|NL|OC|PL|QT|QR|SP|SL|SR|TC|TS|TL|VZ|YN|ZS|NE)[B-DF-HJ-NP-TV-Z]{3}[A-Z\d]\d$/,
  rfc: /^[A-ZÑ&]{3,4}\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])[A-Z\d]{2}[A\d]$/,
  correo: /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/,
  telefono: /^\d{10}$/,
  cp: /^\d{5}$/,
  numero: /^[A-Za-z0-9 \-/]{1,10}$/,
  texto: /^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 .,#'\-/()]+$/,
  empresa: /^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 .,&'\-/()]+$/,
  pin: /^\d{4}$/,
}

/** Texto de ayuda que se muestra debajo de cada campo (las restricciones, a la vista). */
export const AYUDA = {
  nombre: '2 a 50 caracteres · solo letras y espacios',
  segundoNombre: 'Opcional · máximo 50 caracteres · solo letras',
  apellido: '2 a 50 caracteres · solo letras y espacios',
  fechaNacimiento: 'Debes tener 18 años o más',
  curp: '18 caracteres · se valida el dígito verificador y que coincida con tus datos',
  rfc: '13 caracteres (persona física) · 12 si es persona moral',
  correo: 'Máximo 100 caracteres · será tu usuario para entrar',
  telefono: 'Exactamente 10 dígitos',
  telefonoAlterno: 'Opcional · 10 dígitos · distinto al móvil',
  cp: '5 dígitos · al escribirlo completamos estado, municipio y colonias',
  calle: '2 a 100 caracteres',
  numero: '1 a 10 caracteres: letras, números, guion o /',
  sector: 'Catálogo de sectores económicos (INEGI)',
  ocupacion: 'Elige primero el sector',
  empresa: '2 a 100 caracteres · si trabajas por tu cuenta escribe "Independiente"',
  ingreso: 'Mayor a cero · debe estar dentro del rango elegido',
  password: '8 a 64 caracteres con mayúscula, minúscula, número y carácter especial',
  pin: '4 dígitos · lo pediremos para autorizar cada compra',
}

export const REGLAS_PASSWORD = [
  { id: 'largo', texto: 'Entre 8 y 64 caracteres', ok: (p) => p.length >= 8 && p.length <= 64 },
  { id: 'mayus', texto: 'Una letra mayúscula', ok: (p) => /[A-Z]/.test(p) },
  { id: 'minus', texto: 'Una letra minúscula', ok: (p) => /[a-z]/.test(p) },
  { id: 'numero', texto: 'Un número', ok: (p) => /\d/.test(p) },
  { id: 'especial', texto: 'Un carácter especial (! # $ % & …)', ok: (p) => /[^A-Za-z0-9\s]/.test(p) },
  { id: 'espacios', texto: 'Sin espacios', ok: (p) => p.length > 0 && !/\s/.test(p) },
]

export const edad = (iso) => {
  if (!iso) return null
  const f = new Date(iso + 'T00:00:00'), h = new Date()
  let e = h.getFullYear() - f.getFullYear()
  if (h.getMonth() < f.getMonth() || (h.getMonth() === f.getMonth() && h.getDate() < f.getDate())) e--
  return e
}

export const hoyISO = () => new Date().toISOString().slice(0, 10)
export const hace18ISO = () => { const d = new Date(); d.setFullYear(d.getFullYear() - 18); return d.toISOString().slice(0, 10) }
export const hace120ISO = () => { const d = new Date(); d.setFullYear(d.getFullYear() - 120); return d.toISOString().slice(0, 10) }

const nombreReq = (v, etiqueta) => {
  const s = (v || '').trim()
  if (!s) return `${etiqueta} es obligatorio`
  if (s.length < 2 || s.length > 50) return `${etiqueta}: entre 2 y 50 caracteres (llevas ${s.length})`
  if (!RX.nombre.test(s.replace(/\s+/g, ' '))) return `${etiqueta}: solo letras y espacios`
  return null
}

/** Valida los datos personales, contacto, domicilio y laborales. Devuelve { campo: mensaje }. */
export function validarDatos(d, catalogos) {
  const e = {}
  const put = (k, m) => { if (m) e[k] = m }
  put('nombre', nombreReq(d.nombre, 'El nombre'))
  if (d.segundoNombre?.trim()) {
    if (d.segundoNombre.trim().length > 50) e.segundoNombre = 'Máximo 50 caracteres'
    else if (!RX.nombre.test(d.segundoNombre.trim().replace(/\s+/g, ' '))) e.segundoNombre = 'Solo letras y espacios'
  }
  put('apellidoPaterno', nombreReq(d.apellidoPaterno, 'El apellido paterno'))
  put('apellidoMaterno', nombreReq(d.apellidoMaterno, 'El apellido materno'))
  if (!d.fechaNacimiento) e.fechaNacimiento = 'La fecha de nacimiento es obligatoria'
  else if (d.fechaNacimiento > hoyISO()) e.fechaNacimiento = 'No puede ser una fecha futura'
  else if (edad(d.fechaNacimiento) < 18) e.fechaNacimiento = `Debe ser mayor de edad (tiene ${edad(d.fechaNacimiento)} años)`
  else if (edad(d.fechaNacimiento) > 120) e.fechaNacimiento = 'La fecha no puede ser de hace más de 120 años'
  if (!d.sexo) e.sexo = 'Selecciona el sexo'
  if (!d.estadoCivil) e.estadoCivil = 'Selecciona el estado civil'
  if (!d.nacionalidad) e.nacionalidad = 'Selecciona la nacionalidad'
  if (!d.entidadNacimiento) e.entidadNacimiento = 'Selecciona la entidad de nacimiento'

  const correo = (d.correo || '').trim()
  if (!correo) e.correo = 'El correo es obligatorio'
  else if (correo.length > 100) e.correo = 'Máximo 100 caracteres'
  else if (!RX.correo.test(correo)) e.correo = 'Formato no válido (ejemplo: nombre@dominio.com)'
  if (!RX.telefono.test(d.telefonoMovil || '')) e.telefonoMovil = 'Debe tener exactamente 10 dígitos'
  if (d.telefonoAlterno) {
    if (!RX.telefono.test(d.telefonoAlterno)) e.telefonoAlterno = 'Debe tener exactamente 10 dígitos'
    else if (d.telefonoAlterno === d.telefonoMovil) e.telefonoAlterno = 'Debe ser distinto al teléfono móvil'
  }

  const dom = d.domicilio || {}
  if (!RX.cp.test(dom.codigoPostal || '')) e['domicilio.codigoPostal'] = 'Debe tener exactamente 5 dígitos'
  const largo = (v, min, max) => (v || '').trim().length >= min && (v || '').trim().length <= max
  if (!largo(dom.calle, 2, 100)) e['domicilio.calle'] = 'La calle debe tener entre 2 y 100 caracteres'
  else if (!RX.texto.test(dom.calle.trim())) e['domicilio.calle'] = 'Contiene caracteres no permitidos'
  if (!RX.numero.test((dom.numeroExterior || '').trim())) e['domicilio.numeroExterior'] = '1 a 10 caracteres (letras, números, guion o /)'
  if (dom.numeroInterior && !RX.numero.test(dom.numeroInterior.trim())) e['domicilio.numeroInterior'] = '1 a 10 caracteres (letras, números, guion o /)'
  if (!largo(dom.colonia, 2, 100)) e['domicilio.colonia'] = 'Selecciona o escribe la colonia'
  if (!largo(dom.municipio, 2, 100)) e['domicilio.municipio'] = 'El municipio es obligatorio'
  if (!largo(dom.estado, 2, 60)) e['domicilio.estado'] = 'El estado es obligatorio'
  if (!dom.pais) e['domicilio.pais'] = 'Selecciona el país'

  const sector = catalogos?.sectoresLaborales?.find((s) => s.clave === d.sectorLaboral)
  if (!d.sectorLaboral) e.sectorLaboral = 'Selecciona el sector en el que trabajas'
  else if (catalogos?.sectoresLaborales && !sector) e.sectorLaboral = 'El sector no existe en el catálogo'
  if (!d.ocupacion) e.ocupacion = 'Selecciona tu puesto de trabajo'
  else if (sector && !sector.puestos.includes(d.ocupacion)) e.ocupacion = `Selecciona un puesto del sector ${sector.nombre}`
  if (!largo(d.empresa, 2, 100)) e.empresa = 'La empresa debe tener entre 2 y 100 caracteres'
  else if (!RX.empresa.test(d.empresa.trim())) e.empresa = 'Contiene caracteres no permitidos'
  if (!d.rangoIngreso) e.rangoIngreso = 'Selecciona el rango de ingreso'
  const ingreso = Number(d.ingresoMensual)
  if (!d.ingresoMensual || !(ingreso > 0)) e.ingresoMensual = 'El ingreso mensual debe ser mayor a cero'
  else if (!/^\d{1,7}(\.\d{1,2})?$/.test(String(d.ingresoMensual))) e.ingresoMensual = 'Máximo 7 enteros y 2 decimales'
  else {
    const r = catalogos?.rangosIngreso?.find((x) => x.clave === d.rangoIngreso)
    if (r && (ingreso < r.minimo || ingreso > r.maximo)) e.ingresoMensual = `Debe estar dentro del rango elegido (${r.nombre})`
  }
  return e
}

export function validarIdentidad(d) {
  const e = {}
  const curp = (d.curp || '').toUpperCase()
  if (!curp) e.curp = 'La CURP es obligatoria'
  else if (curp.length !== 18) e.curp = `Debe tener 18 caracteres (llevas ${curp.length})`
  else if (!RX.curp.test(curp)) e.curp = 'El formato de la CURP no es válido'
  else if (digitoCurp(curp.slice(0, 17)) !== curp[17]) e.curp = 'El dígito verificador (último carácter) no es correcto'
  else if (d.fechaNacimiento && curp.slice(4, 10) !== d.fechaNacimiento.slice(2).replaceAll('-', '')) e.curp = 'La fecha de la CURP no coincide con tu fecha de nacimiento'
  else if (d.sexo && curp[10] !== d.sexo) e.curp = 'El sexo de la CURP no coincide con el capturado'
  else if (d.entidadNacimiento && curp.slice(11, 13) !== d.entidadNacimiento) e.curp = 'La entidad de la CURP no coincide con tu entidad de nacimiento'
  const rfc = (d.rfc || '').toUpperCase()
  if (!rfc) e.rfc = 'El RFC es obligatorio'
  else if (rfc.length < 12 || rfc.length > 13) e.rfc = `Debe tener 12 o 13 caracteres (llevas ${rfc.length})`
  else if (!RX.rfc.test(rfc)) e.rfc = 'El formato del RFC no es válido'
  else if (d.fechaNacimiento && rfc.slice(rfc.length - 9, rfc.length - 3) !== d.fechaNacimiento.slice(2).replaceAll('-', '')) e.rfc = 'La fecha del RFC no coincide con tu fecha de nacimiento'
  return e
}

export function validarAcceso(d) {
  const e = {}
  if (!REGLAS_PASSWORD.every((r) => r.ok(d.password || ''))) e.password = 'La contraseña no cumple todos los requisitos'
  if (!d.confirmarPassword) e.confirmarPassword = 'Confirma la contraseña'
  else if (d.confirmarPassword !== d.password) e.confirmarPassword = 'Las contraseñas no coinciden'
  if (!RX.pin.test(d.pin || '')) e.pin = 'El PIN debe tener exactamente 4 dígitos'
  if (!d.aceptaTerminos) e.aceptaTerminos = 'Debes leer y aceptar los términos y condiciones'
  if (!d.aceptaPrivacidad) e.aceptaPrivacidad = 'Debes leer y aceptar el aviso de privacidad'
  return e
}

const DICC = '0123456789ABCDEFGHIJKLMNÑOPQRSTUVWXYZ'
export function digitoCurp(diecisiete) {
  let suma = 0
  for (let i = 0; i < 17; i++) suma += DICC.indexOf(diecisiete[i]) * (18 - i)
  return String((10 - (suma % 10)) % 10)
}

export const fuerzaPassword = (p) => REGLAS_PASSWORD.filter((r) => r.ok(p || '')).length
