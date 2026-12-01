import { useEffect, useRef, useState } from 'react'
import { api, dinero } from '../../api.js'
import Campo from './Campo.jsx'
import { AYUDA, REGLAS_PASSWORD, digitoCurp, fuerzaPassword, hace120ISO, hace18ISO, RX } from '../../validaciones.js'

// Filtros de escritura: evitan que el usuario capture caracteres que nunca serían válidos.
const soloLetras = (v) => v.replace(/[^A-Za-zÁÉÍÓÚÜÑáéíóúüñ ]/g, '').replace(/\s{2,}/g, ' ')
const soloDigitos = (v, max) => v.replace(/\D/g, '').slice(0, max)
const mayusculas = (v, max) => v.toUpperCase().replace(/[^A-ZÑ&0-9]/g, '').slice(0, max)

/** Datos personales. */
export function DatosPersonales({ datos, set, errores, catalogos }) {
  return (
    <div className="grid-form">
      <Campo etiqueta="Nombre" ayuda={AYUDA.nombre} error={errores.nombre} valor={datos.nombre} max={50}>
        <input value={datos.nombre} maxLength={50} autoComplete="given-name" onChange={(e) => set('nombre', soloLetras(e.target.value))} />
      </Campo>
      <Campo etiqueta="Segundo nombre" opcional ayuda={AYUDA.segundoNombre} error={errores.segundoNombre} valor={datos.segundoNombre} max={50}>
        <input value={datos.segundoNombre} maxLength={50} autoComplete="additional-name" onChange={(e) => set('segundoNombre', soloLetras(e.target.value))} />
      </Campo>
      <Campo etiqueta="Apellido paterno" ayuda={AYUDA.apellido} error={errores.apellidoPaterno} valor={datos.apellidoPaterno} max={50}>
        <input value={datos.apellidoPaterno} maxLength={50} autoComplete="family-name" onChange={(e) => set('apellidoPaterno', soloLetras(e.target.value))} />
      </Campo>
      <Campo etiqueta="Apellido materno" ayuda={AYUDA.apellido} error={errores.apellidoMaterno} valor={datos.apellidoMaterno} max={50}>
        <input value={datos.apellidoMaterno} maxLength={50} onChange={(e) => set('apellidoMaterno', soloLetras(e.target.value))} />
      </Campo>
      <Campo etiqueta="Fecha de nacimiento" ayuda={AYUDA.fechaNacimiento} error={errores.fechaNacimiento}>
        <input type="date" value={datos.fechaNacimiento} min={hace120ISO()} max={hace18ISO()} autoComplete="bday" onChange={(e) => set('fechaNacimiento', e.target.value)} />
      </Campo>
      <Campo etiqueta="Sexo" ayuda="Como aparece en tu CURP" error={errores.sexo}>
        <select value={datos.sexo} onChange={(e) => set('sexo', e.target.value)}>
          <option value="">Selecciona…</option>
          {catalogos.sexos.map((s) => <option key={s.clave} value={s.clave}>{s.nombre}</option>)}
        </select>
      </Campo>
      <Campo etiqueta="Estado civil" ayuda="Selecciona una opción del catálogo" error={errores.estadoCivil}>
        <select value={datos.estadoCivil} onChange={(e) => set('estadoCivil', e.target.value)}>
          <option value="">Selecciona…</option>
          {catalogos.estadosCiviles.map((s) => <option key={s.clave} value={s.clave}>{s.nombre}</option>)}
        </select>
      </Campo>
      <Campo etiqueta="Nacionalidad" ayuda={`Catálogo de ${catalogos.paises.length} países`} error={errores.nacionalidad}>
        <SelectorPais valor={datos.nacionalidad} paises={catalogos.paises} onChange={(v) => set('nacionalidad', v)} />
      </Campo>
      <Campo etiqueta="Entidad de nacimiento" ayuda="Necesaria para la CURP" error={errores.entidadNacimiento} ancho="completo">
        <select value={datos.entidadNacimiento} onChange={(e) => set('entidadNacimiento', e.target.value)}>
          <option value="">Selecciona…</option>
          {catalogos.entidadesNacimiento.map((s) => <option key={s.clave} value={s.clave}>{s.nombre} ({s.clave})</option>)}
        </select>
      </Campo>
    </div>
  )
}

function SelectorPais({ valor, paises, onChange }) {
  const pais = paises.find((p) => p.clave === valor)
  return (
    <div className="selector-pais">
      {pais && <img src={pais.bandera} alt="" width="24" height="16" />}
      <select value={valor} onChange={(e) => onChange(e.target.value)}>
        <option value="">Selecciona…</option>
        {paises.map((p) => <option key={p.clave} value={p.clave}>{p.nombre}</option>)}
      </select>
    </div>
  )
}

/** CURP y RFC con cálculo automático (algoritmos oficiales, en el servidor). */
export function Identidad({ datos, set, errores }) {
  const [calculando, setCalculando] = useState(false)
  const [nota, setNota] = useState('')
  const [errorCalculo, setErrorCalculo] = useState('')
  const listo = datos.nombre && datos.apellidoPaterno && datos.apellidoMaterno && datos.fechaNacimiento && datos.sexo && datos.entidadNacimiento

  const calcular = async () => {
    setCalculando(true)
    setErrorCalculo('')
    try {
      const r = await api.calcularCurp({
        nombre: datos.nombre.trim(), segundoNombre: datos.segundoNombre.trim(), apellidoPaterno: datos.apellidoPaterno.trim(),
        apellidoMaterno: datos.apellidoMaterno.trim(), fechaNacimiento: datos.fechaNacimiento, sexo: datos.sexo,
        entidadNacimiento: datos.entidadNacimiento,
      })
      set('curp', r.datos.curp)
      set('rfc', r.datos.rfc)
      setNota(r.datos.nota)
    } catch (e) {
      setErrorCalculo(e.datos && typeof e.datos === 'object' ? Object.values(e.datos).join(' · ') : e.message)
    } finally {
      setCalculando(false)
    }
  }

  const curp = datos.curp || ''
  const verificador = curp.length === 18 && RX.curp.test(curp) ? digitoCurp(curp.slice(0, 17)) === curp[17] : null

  return (
    <div>
      <div className="calcular-curp vidrio">
        <div>
          <strong>Calcular CURP y RFC con tus datos</strong>
          <p className="sutil">Usamos los algoritmos oficiales de RENAPO y el SAT con tu nombre, fecha, sexo y entidad de nacimiento.</p>
        </div>
        <button type="button" className="btn btn-primario btn-chico" disabled={!listo || calculando} onClick={calcular}>
          {calculando ? 'Calculando…' : 'Calcular'}
        </button>
      </div>
      {!listo && <p className="sutil">Completa primero tus datos personales para poder calcularlas.</p>}
      {errorCalculo && <div className="alerta alerta-error">{errorCalculo}</div>}
      {nota && <div className="alerta alerta-info">{nota}</div>}
      <div className="grid-form">
        <Campo etiqueta="CURP" ayuda={AYUDA.curp} error={errores.curp} valor={curp} max={18}>
          <input className="mono" value={curp} maxLength={18} onChange={(e) => set('curp', mayusculas(e.target.value, 18))} placeholder="PELJ900515HGTRPN06" />
        </Campo>
        <Campo etiqueta="RFC" ayuda={AYUDA.rfc} error={errores.rfc} valor={datos.rfc} max={13}>
          <input className="mono" value={datos.rfc} maxLength={13} onChange={(e) => set('rfc', mayusculas(e.target.value, 13))} placeholder="PELJ9005152A0" />
        </Campo>
      </div>
      {verificador !== null && (
        <p className={verificador ? 'texto-exito' : 'texto-error'}>
          {verificador ? '✓ El dígito verificador de la CURP es correcto' : '✕ El dígito verificador no coincide: revisa la CURP'}
        </p>
      )}
    </div>
  )
}

/** Contacto. */
export function Contacto({ datos, set, errores, soloLectura }) {
  return (
    <div className="grid-form">
      <Campo etiqueta="Correo electrónico" ayuda={AYUDA.correo} error={errores.correo} valor={datos.correo} max={100} ancho="completo">
        <input type="email" value={datos.correo} maxLength={100} autoComplete="email" readOnly={soloLectura} onChange={(e) => set('correo', e.target.value.trim())} />
      </Campo>
      <Campo etiqueta="Teléfono móvil" ayuda={AYUDA.telefono} error={errores.telefonoMovil} valor={datos.telefonoMovil} max={10}>
        <input inputMode="numeric" value={datos.telefonoMovil} maxLength={10} autoComplete="tel-national" onChange={(e) => set('telefonoMovil', soloDigitos(e.target.value, 10))} />
      </Campo>
      <Campo etiqueta="Teléfono alternativo" opcional ayuda={AYUDA.telefonoAlterno} error={errores.telefonoAlterno} valor={datos.telefonoAlterno} max={10}>
        <input inputMode="numeric" value={datos.telefonoAlterno} maxLength={10} onChange={(e) => set('telefonoAlterno', soloDigitos(e.target.value, 10))} />
      </Campo>
    </div>
  )
}

/** Domicilio con autocompletado por código postal. */
export function Domicilio({ datos, setDom, errores, catalogos }) {
  const dom = datos.domicilio
  const [estadoCp, setEstadoCp] = useState({ cargando: false, mensaje: '', colonias: [] })
  const [otraColonia, setOtraColonia] = useState(false)
  const ultimoCp = useRef('')
  const esMexico = dom.pais === 'MX'

  useEffect(() => {
    if (!esMexico || !RX.cp.test(dom.codigoPostal) || ultimoCp.current === dom.codigoPostal) return
    ultimoCp.current = dom.codigoPostal
    let vigente = true
    setEstadoCp({ cargando: true, mensaje: 'Buscando código postal…', colonias: [] })
    api.codigoPostal(dom.codigoPostal).then((r) => {
      if (!vigente) return
      const d = r.datos
      setDom('estado', d.estado)
      if (d.municipio) setDom('municipio', d.municipio)
      const colonias = d.colonias || []
      if (colonias.length === 1) setDom('colonia', colonias[0])
      else if (!colonias.includes(dom.colonia)) setDom('colonia', '')
      setOtraColonia(colonias.length === 0)
      setEstadoCp({ cargando: false, mensaje: `✓ ${d.municipio ? d.municipio + ', ' : ''}${d.estado} · ${colonias.length} colonia(s) · ${d.fuente}`, colonias })
    }).catch((e) => {
      if (!vigente) return
      setOtraColonia(true)
      setEstadoCp({ cargando: false, mensaje: e.status === 404 ? 'No encontramos ese código postal: captura los datos manualmente.' : e.message, colonias: [] })
    })
    return () => { vigente = false }
  }, [dom.codigoPostal, esMexico]) // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div className="grid-form">
      <Campo etiqueta="País" ayuda="Catálogo de países" error={errores['domicilio.pais']}>
        <SelectorPais valor={dom.pais} paises={catalogos.paises} onChange={(v) => { ultimoCp.current = ''; setDom('pais', v) }} />
      </Campo>
      <Campo etiqueta="Código postal" ayuda={estadoCp.mensaje || AYUDA.cp} error={errores['domicilio.codigoPostal']} valor={dom.codigoPostal} max={5}>
        <input inputMode="numeric" value={dom.codigoPostal} maxLength={5} autoComplete="postal-code" onChange={(e) => setDom('codigoPostal', soloDigitos(e.target.value, 5))} />
      </Campo>
      <Campo etiqueta="Estado" ayuda={esMexico ? 'Se llena con el código postal' : 'Estado o provincia'} error={errores['domicilio.estado']}>
        {esMexico ? (
          <select value={dom.estado} onChange={(e) => setDom('estado', e.target.value)}>
            <option value="">Selecciona…</option>
            {catalogos.estados.map((s) => <option key={s.clave} value={s.nombre}>{s.nombre}</option>)}
          </select>
        ) : (
          <input value={dom.estado} maxLength={60} onChange={(e) => setDom('estado', e.target.value)} />
        )}
      </Campo>
      <Campo etiqueta="Municipio o alcaldía" ayuda="2 a 100 caracteres" error={errores['domicilio.municipio']} valor={dom.municipio} max={100}>
        <input value={dom.municipio} maxLength={100} onChange={(e) => setDom('municipio', e.target.value)} />
      </Campo>
      <Campo etiqueta="Colonia" ayuda={estadoCp.colonias.length ? 'Elige de la lista o escribe otra' : '2 a 100 caracteres'} error={errores['domicilio.colonia']} ancho="completo">
        {estadoCp.colonias.length > 0 && !otraColonia ? (
          <select value={dom.colonia} onChange={(e) => (e.target.value === '__otra' ? (setOtraColonia(true), setDom('colonia', '')) : setDom('colonia', e.target.value))}>
            <option value="">Selecciona tu colonia…</option>
            {estadoCp.colonias.map((c) => <option key={c} value={c}>{c}</option>)}
            <option value="__otra">Otra (escribirla)</option>
          </select>
        ) : (
          <input value={dom.colonia} maxLength={100} onChange={(e) => setDom('colonia', e.target.value)} />
        )}
      </Campo>
      <Campo etiqueta="Calle" ayuda={AYUDA.calle} error={errores['domicilio.calle']} valor={dom.calle} max={100} ancho="completo">
        <input value={dom.calle} maxLength={100} autoComplete="address-line1" onChange={(e) => setDom('calle', e.target.value)} />
      </Campo>
      <Campo etiqueta="Número exterior" ayuda={AYUDA.numero} error={errores['domicilio.numeroExterior']} valor={dom.numeroExterior} max={10}>
        <input value={dom.numeroExterior} maxLength={10} onChange={(e) => setDom('numeroExterior', e.target.value)} />
      </Campo>
      <Campo etiqueta="Número interior" opcional ayuda={AYUDA.numero} error={errores['domicilio.numeroInterior']} valor={dom.numeroInterior} max={10}>
        <input value={dom.numeroInterior} maxLength={10} onChange={(e) => setDom('numeroInterior', e.target.value)} />
      </Campo>
    </div>
  )
}

/** Información laboral con catálogo de rangos de ingreso. */
export function Laboral({ datos, set, errores, catalogos }) {
  const rango = catalogos.rangosIngreso.find((r) => r.clave === datos.rangoIngreso)
  return (
    <div className="grid-form">
      <Campo etiqueta="Ocupación" ayuda={AYUDA.ocupacion} error={errores.ocupacion} valor={datos.ocupacion} max={100}>
        <input value={datos.ocupacion} maxLength={100} autoComplete="organization-title" onChange={(e) => set('ocupacion', e.target.value)} />
      </Campo>
      <Campo etiqueta="Empresa" ayuda={AYUDA.empresa} error={errores.empresa} valor={datos.empresa} max={100}>
        <input value={datos.empresa} maxLength={100} autoComplete="organization" onChange={(e) => set('empresa', e.target.value)} />
      </Campo>
      <Campo etiqueta="Rango de ingreso mensual" ayuda="Catálogo de rangos" error={errores.rangoIngreso}>
        <select value={datos.rangoIngreso} onChange={(e) => set('rangoIngreso', e.target.value)}>
          <option value="">Selecciona…</option>
          {catalogos.rangosIngreso.map((r) => <option key={r.clave} value={r.clave}>{r.nombre}</option>)}
        </select>
      </Campo>
      <Campo etiqueta="Ingreso mensual exacto" ayuda={rango ? `Entre ${dinero(rango.minimo)} y ${dinero(rango.maximo)}` : AYUDA.ingreso} error={errores.ingresoMensual}>
        <input inputMode="decimal" value={datos.ingresoMensual} placeholder="0.00"
               onChange={(e) => set('ingresoMensual', e.target.value.replace(/[^\d.]/g, '').replace(/(\..*)\./g, '$1').replace(/^(\d{0,7})\d*(\.\d{0,2})?.*$/, '$1$2'))} />
      </Campo>
    </div>
  )
}

/** Contraseña con requisitos visibles, PIN y aviso de privacidad. */
export function Acceso({ datos, set, errores }) {
  const [ver, setVer] = useState(false)
  const fuerza = fuerzaPassword(datos.password)
  const niveles = ['Muy débil', 'Muy débil', 'Débil', 'Regular', 'Buena', 'Fuerte', 'Muy fuerte']
  return (
    <div className="grid-form">
      <Campo etiqueta="Contraseña" ayuda={AYUDA.password} error={errores.password} valor={datos.password} max={64}>
        <input type={ver ? 'text' : 'password'} value={datos.password} maxLength={64} autoComplete="new-password" onChange={(e) => set('password', e.target.value)} />
      </Campo>
      <Campo etiqueta="Confirmar contraseña" ayuda="Escríbela de nuevo" error={errores.confirmarPassword}>
        <input type={ver ? 'text' : 'password'} value={datos.confirmarPassword} maxLength={64} autoComplete="new-password" onChange={(e) => set('confirmarPassword', e.target.value)} />
      </Campo>
      <div className="campo-completo">
        <div className="medidor" aria-hidden="true"><div style={{ width: `${(fuerza / REGLAS_PASSWORD.length) * 100}%` }} className={`nivel-${fuerza}`} /></div>
        <p className="sutil" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <span>Seguridad: <strong>{datos.password ? niveles[fuerza] : '—'}</strong></span>
          <button type="button" className="btn btn-texto btn-chico" onClick={() => setVer((v) => !v)}>{ver ? 'Ocultar contraseñas' : 'Mostrar contraseñas'}</button>
        </p>
        <ul className="checklist">
          {REGLAS_PASSWORD.map((r) => (
            <li key={r.id} className={r.ok(datos.password || '') ? 'cumple' : ''}>{r.ok(datos.password || '') ? '✓' : '○'} {r.texto}</li>
          ))}
        </ul>
      </div>
      <Campo etiqueta="PIN para pagar" ayuda={AYUDA.pin} error={errores.pin}>
        <input type="password" inputMode="numeric" value={datos.pin} maxLength={4} autoComplete="off" onChange={(e) => set('pin', soloDigitos(e.target.value, 4))} />
      </Campo>
      <div className="campo campo-completo">
        <label className="casilla">
          <input type="checkbox" checked={datos.aceptaTerminos} onChange={(e) => set('aceptaTerminos', e.target.checked)} />
          Acepto el aviso de privacidad y el uso de mis datos para abrir mi cuenta.
        </label>
        {errores.aceptaTerminos && <span className="error-campo" role="alert">{errores.aceptaTerminos}</span>}
      </div>
    </div>
  )
}

export const CLIENTE_VACIO = {
  nombre: '', segundoNombre: '', apellidoPaterno: '', apellidoMaterno: '', fechaNacimiento: '', sexo: '', estadoCivil: '',
  nacionalidad: 'MX', entidadNacimiento: '', curp: '', rfc: '', correo: '', telefonoMovil: '', telefonoAlterno: '',
  domicilio: { calle: '', numeroExterior: '', numeroInterior: '', colonia: '', municipio: '', estado: '', codigoPostal: '', pais: 'MX' },
  ocupacion: '', empresa: '', ingresoMensual: '', rangoIngreso: '',
  password: '', confirmarPassword: '', pin: '', aceptaTerminos: false,
}

/** Prepara el cuerpo que espera el backend (recorta espacios y convierte el ingreso a número). */
export function cuerpoCliente(d) {
  const t = (v) => (v || '').trim().replace(/\s+/g, ' ')
  return {
    ...d,
    nombre: t(d.nombre), segundoNombre: t(d.segundoNombre), apellidoPaterno: t(d.apellidoPaterno), apellidoMaterno: t(d.apellidoMaterno),
    correo: t(d.correo).toLowerCase(), telefonoAlterno: d.telefonoAlterno || '', ocupacion: t(d.ocupacion), empresa: t(d.empresa),
    ingresoMensual: Number(d.ingresoMensual),
    domicilio: { ...d.domicilio, calle: t(d.domicilio.calle), colonia: t(d.domicilio.colonia), municipio: t(d.domicilio.municipio),
      numeroExterior: t(d.domicilio.numeroExterior), numeroInterior: t(d.domicilio.numeroInterior) },
  }
}
