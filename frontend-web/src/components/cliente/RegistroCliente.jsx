import { useState } from 'react'
import { api, dinero } from '../../api.js'
import { useCatalogos } from './useCatalogos.js'
import { Acceso, CLIENTE_VACIO, Contacto, DatosPersonales, Domicilio, Identidad, Laboral, cuerpoCliente } from './SeccionesCliente.jsx'
import { validarAcceso, validarDatos, validarIdentidad } from '../../validaciones.js'

const PASOS = [
  { id: 'personales', titulo: 'Datos personales', campos: ['nombre', 'segundoNombre', 'apellidoPaterno', 'apellidoMaterno', 'fechaNacimiento', 'sexo', 'estadoCivil', 'nacionalidad', 'entidadNacimiento'] },
  { id: 'identidad', titulo: 'CURP y RFC', campos: ['curp', 'rfc'] },
  { id: 'contacto', titulo: 'Contacto', campos: ['correo', 'telefonoMovil', 'telefonoAlterno', 'idVerificacionCorreo'] },
  { id: 'domicilio', titulo: 'Domicilio', prefijo: 'domicilio.' },
  { id: 'laboral', titulo: 'Información laboral', campos: ['sectorLaboral', 'ocupacion', 'empresa', 'rangoIngreso', 'ingresoMensual'] },
  { id: 'acceso', titulo: 'Acceso y seguridad', campos: ['password', 'confirmarPassword', 'pin', 'aceptaTerminos', 'aceptaPrivacidad'] },
  { id: 'revision', titulo: 'Revisión' },
]

const pasoDeCampo = (campo) => {
  const i = PASOS.findIndex((p) => (p.prefijo && campo.startsWith(p.prefijo)) || p.campos?.includes(campo))
  return i < 0 ? 0 : i
}

/**
 * Registro de cliente por pasos. modo="publico": al terminar inicia sesión y pide 2FA (onRegistrado).
 * modo="ejecutivo": el ejecutivo da de alta al cliente y ve el resumen.
 */
export default function RegistroCliente({ modo = 'publico', onRegistrado, onCancelar }) {
  const { catalogos, error: errorCatalogos } = useCatalogos()
  const [paso, setPaso] = useState(0)
  const [datos, setDatos] = useState(CLIENTE_VACIO)
  const [errores, setErrores] = useState({})
  const [enviando, setEnviando] = useState(false)
  const [errorGeneral, setErrorGeneral] = useState('')
  const [resultado, setResultado] = useState(null)

  if (errorCatalogos) return <div className="alerta alerta-error">No se pudieron cargar los catálogos: {errorCatalogos}</div>
  if (!catalogos) return <div className="pantalla-centro" style={{ minHeight: 200 }}><div className="spinner" aria-label="Cargando catálogos" /></div>

  const set = (campo, valor) => {
    setDatos((d) => ({ ...d, [campo]: valor }))
    setErrores((e) => ({ ...e, [campo]: undefined }))
  }
  const setDom = (campo, valor) => {
    setDatos((d) => ({ ...d, domicilio: { ...d.domicilio, [campo]: valor } }))
    setErrores((e) => ({ ...e, [`domicilio.${campo}`]: undefined }))
  }

  // Todos los errores del formulario, incluida la verificación del correo con el código.
  const validarTodo = () => {
    const todos = { ...validarDatos(datos, catalogos), ...validarIdentidad(datos), ...validarAcceso(datos) }
    if (!todos.correo && !(datos.idVerificacionCorreo && datos.correoVerificado === datos.correo)) {
      todos.correo = 'Verifica tu correo con el código que te enviamos antes de continuar'
    }
    return todos
  }

  const erroresDelPaso = (i) => {
    const todos = validarTodo()
    const p = PASOS[i]
    return Object.fromEntries(Object.entries(todos).filter(([k]) => (p.prefijo && k.startsWith(p.prefijo)) || p.campos?.includes(k)))
  }

  const siguiente = () => {
    const e = erroresDelPaso(paso)
    if (Object.keys(e).length) { setErrores((x) => ({ ...x, ...e })); return }
    setPaso((p) => Math.min(p + 1, PASOS.length - 1))
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const enviar = async () => {
    // Revalida todo antes de enviar y salta al primer paso con errores.
    const todos = validarTodo()
    if (Object.keys(todos).length) {
      setErrores(todos)
      setPaso(pasoDeCampo(Object.keys(todos)[0]))
      return
    }
    setEnviando(true)
    setErrorGeneral('')
    try {
      const r = await api.registrarCliente(cuerpoCliente(datos))
      setResultado(r.datos)
      if (modo === 'publico') onRegistrado?.(r.datos, datos.correo.trim().toLowerCase(), datos.password)
    } catch (err) {
      if (err.datos && typeof err.datos === 'object' && !Array.isArray(err.datos)) {
        setErrores(err.datos)
        setPaso(pasoDeCampo(Object.keys(err.datos)[0]))
        // Si el servidor rechaza el comprobante del correo (venció o ya se usó), se pide verificar de nuevo.
        if (err.datos.correo) setDatos((d) => ({ ...d, idVerificacionCorreo: '', correoVerificado: '' }))
      }
      setErrorGeneral(err.message)
    } finally {
      setEnviando(false)
    }
  }

  if (resultado && modo === 'ejecutivo') {
    return (
      <div className="resultado">
        <div className="icono-circulo icono-exito" aria-hidden="true">✓</div>
        <h3>Cliente registrado</h3>
        <p>{resultado.nombreCompleto}</p>
        <dl className="detalle">
          <dt>ID de cliente</dt><dd>{resultado.idCliente}</dd>
          <dt>Cuenta</dt><dd className="mono">{resultado.cuenta.numeroCuenta}</dd>
          <dt>Saldo inicial</dt><dd>{dinero(resultado.cuenta.saldo)}</dd>
          <dt>Estatus</dt><dd>{resultado.cuenta.estatus}</dd>
          <dt>Usuario de acceso</dt><dd>{resultado.correo}</dd>
        </dl>
        <p className="sutil">{resultado.correoBienvenidaEnviado ? 'Le enviamos un correo de bienvenida.' : 'El envío de correos no está configurado en este servidor.'}</p>
        <div className="modal-acciones">
          <button className="btn btn-secundario" onClick={() => { setResultado(null); setDatos(CLIENTE_VACIO); setPaso(0) }}>Registrar otro</button>
          <button className="btn btn-primario" onClick={onCancelar}>Listo</button>
        </div>
      </div>
    )
  }

  const p = PASOS[paso]
  const props = { datos, set, setDom, errores, catalogos }
  const nombrePais = (c) => catalogos.paises.find((x) => x.clave === c)?.nombre || c
  const nombreCat = (lista, c) => lista.find((x) => x.clave === c)?.nombre || c

  return (
    <div className="registro">
      <ol className="pasos" aria-label="Progreso del registro">
        {PASOS.map((x, i) => (
          <li key={x.id} className={i === paso ? 'actual' : i < paso ? 'hecho' : ''} aria-current={i === paso ? 'step' : undefined}>
            <span className="punto">{i < paso ? '✓' : i + 1}</span><span className="texto-paso">{x.titulo}</span>
          </li>
        ))}
      </ol>
      <h3>{p.titulo} <span className="sutil">· paso {paso + 1} de {PASOS.length}</span></h3>

      {p.id === 'personales' && <DatosPersonales {...props} />}
      {p.id === 'identidad' && <Identidad {...props} />}
      {p.id === 'contacto' && <Contacto {...props} verificarCorreo />}
      {p.id === 'domicilio' && <Domicilio {...props} />}
      {p.id === 'laboral' && <Laboral {...props} />}
      {p.id === 'acceso' && <Acceso {...props} />}
      {p.id === 'revision' && (
        <div className="revision">
          <dl className="detalle">
            <dt>Nombre</dt><dd>{[datos.nombre, datos.segundoNombre, datos.apellidoPaterno, datos.apellidoMaterno].filter(Boolean).join(' ')}</dd>
            <dt>Nacimiento</dt><dd>{datos.fechaNacimiento} · {nombreCat(catalogos.entidadesNacimiento, datos.entidadNacimiento)}</dd>
            <dt>Sexo / Estado civil</dt><dd>{nombreCat(catalogos.sexos, datos.sexo)} · {nombreCat(catalogos.estadosCiviles, datos.estadoCivil)}</dd>
            <dt>Nacionalidad</dt><dd>{nombrePais(datos.nacionalidad)}</dd>
            <dt>CURP / RFC</dt><dd className="mono">{datos.curp} · {datos.rfc}</dd>
            <dt>Contacto</dt><dd>{datos.correo} ✓ · {datos.telefonoMovil}{datos.telefonoAlterno ? ` · ${datos.telefonoAlterno}` : ''}</dd>
            <dt>Domicilio</dt><dd>{datos.domicilio.calle} {datos.domicilio.numeroExterior}{datos.domicilio.numeroInterior ? ` int. ${datos.domicilio.numeroInterior}` : ''}, {datos.domicilio.colonia}, {datos.domicilio.municipio}, {datos.domicilio.estado}, CP {datos.domicilio.codigoPostal}, {nombrePais(datos.domicilio.pais)}</dd>
            <dt>Empleo</dt><dd>{datos.ocupacion} en {datos.empresa} · {nombreCat(catalogos.sectoresLaborales, datos.sectorLaboral)}</dd>
            <dt>Ingreso</dt><dd>{dinero(datos.ingresoMensual)} ({nombreCat(catalogos.rangosIngreso, datos.rangoIngreso)})</dd>
          </dl>
          <p className="sutil">Al confirmar se creará automáticamente una cuenta bancaria ACTIVA con número único y un usuario de acceso con tu correo.</p>
        </div>
      )}

      {errorGeneral && <div className="alerta alerta-error" role="alert">{errorGeneral}</div>}

      <div className="modal-acciones">
        {paso === 0
          ? onCancelar && <button type="button" className="btn btn-secundario" onClick={onCancelar}>Cancelar</button>
          : <button type="button" className="btn btn-secundario" onClick={() => setPaso((x) => x - 1)} disabled={enviando}>Anterior</button>}
        {paso < PASOS.length - 1
          ? <button type="button" className="btn btn-primario" onClick={siguiente}>Continuar</button>
          : <button type="button" className="btn btn-primario" onClick={enviar} disabled={enviando}>{enviando ? 'Registrando…' : modo === 'ejecutivo' ? 'Registrar cliente' : 'Crear mi cuenta'}</button>}
      </div>
    </div>
  )
}
