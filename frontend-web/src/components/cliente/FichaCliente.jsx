import { useState } from 'react'
import { api, dinero, fechaHora } from '../../api.js'
import { useCatalogos } from './useCatalogos.js'
import { Contacto, DatosPersonales, Domicilio, Laboral, cuerpoCliente } from './SeccionesCliente.jsx'
import { validarDatos } from '../../validaciones.js'

/** Vista de solo lectura del expediente del cliente. */
export function DetalleCliente({ cliente }) {
  const { catalogos } = useCatalogos()
  const pais = (c) => catalogos?.paises.find((p) => p.clave === c)?.nombre || c
  const entidad = (c) => catalogos?.entidadesNacimiento.find((e) => e.clave === c)?.nombre || c
  const d = cliente.domicilio
  return (
    <div className="ficha">
      <div className="ficha-encabezado">
        <div>
          <h3 style={{ margin: 0 }}>{cliente.nombreCompleto}</h3>
          <span className="sutil">Cliente #{cliente.id} · registrado {fechaHora(cliente.fechaRegistro)}</span>
        </div>
        <span className={`chip ${cliente.activo ? '' : 'chip-aviso'}`}>{cliente.activo ? 'ACTIVO' : 'DADO DE BAJA'}</span>
      </div>
      {!cliente.activo && <div className="alerta alerta-aviso">Baja: {fechaHora(cliente.fechaBaja)} · {cliente.motivoBaja}</div>}
      <div className="ficha-grid">
        <section>
          <h4>Datos personales</h4>
          <dl className="detalle">
            <dt>Fecha de nacimiento</dt><dd>{cliente.fechaNacimiento} ({cliente.edad} años)</dd>
            <dt>Sexo</dt><dd>{cliente.sexoDescripcion}</dd>
            <dt>Estado civil</dt><dd>{cliente.estadoCivilDescripcion}</dd>
            <dt>Nacionalidad</dt><dd>{pais(cliente.nacionalidad)}</dd>
            <dt>Entidad de nacimiento</dt><dd>{entidad(cliente.entidadNacimiento)}</dd>
            <dt>CURP</dt><dd className="mono">{cliente.curp}</dd>
            <dt>RFC</dt><dd className="mono">{cliente.rfc}</dd>
          </dl>
        </section>
        <section>
          <h4>Contacto y domicilio</h4>
          <dl className="detalle">
            <dt>Correo</dt><dd>{cliente.correo}</dd>
            <dt>Teléfono móvil</dt><dd>{cliente.telefonoMovil}</dd>
            <dt>Teléfono alternativo</dt><dd>{cliente.telefonoAlterno || '—'}</dd>
            <dt>Domicilio</dt><dd>{d.calle} {d.numeroExterior}{d.numeroInterior ? ` int. ${d.numeroInterior}` : ''}</dd>
            <dt>Colonia</dt><dd>{d.colonia}</dd>
            <dt>Municipio / Estado</dt><dd>{d.municipio}, {d.estado}</dd>
            <dt>CP / País</dt><dd>{d.codigoPostal} · {pais(d.pais)}</dd>
          </dl>
        </section>
        <section>
          <h4>Información laboral</h4>
          <dl className="detalle">
            <dt>Sector</dt><dd>{cliente.sectorLaboralDescripcion || '—'}</dd>
            <dt>Puesto</dt><dd>{cliente.ocupacion}</dd>
            <dt>Empresa</dt><dd>{cliente.empresa}</dd>
            <dt>Ingreso mensual</dt><dd>{dinero(cliente.ingresoMensual)}</dd>
            <dt>Rango</dt><dd>{cliente.rangoIngresoDescripcion}</dd>
          </dl>
        </section>
        <section>
          <h4>Cuentas y acceso</h4>
          <dl className="detalle">
            {cliente.cuentas.map((c) => (
              <div key={c.id} style={{ display: 'contents' }}>
                <dt>Cuenta {c.numeroCuenta}</dt><dd>{dinero(c.saldo)} · <span className={`chip ${c.estatus === 'ACTIVA' ? '' : 'chip-aviso'}`}>{c.estatus}</span></dd>
              </div>
            ))}
            <dt>Usuario</dt><dd>{cliente.usuario?.correo} · {cliente.usuario?.activo ? 'activo' : 'inactivo'}</dd>
            <dt>Último acceso</dt><dd>{fechaHora(cliente.usuario?.ultimoAcceso)}</dd>
            <dt>Términos</dt><dd>{cliente.consentimiento?.versionTerminos ? `v${cliente.consentimiento.versionTerminos} · ${fechaHora(cliente.consentimiento.fechaAceptaTerminos)}` : '—'}</dd>
            <dt>Aviso de privacidad</dt><dd>{cliente.consentimiento?.versionPrivacidad ? `v${cliente.consentimiento.versionPrivacidad} · ${fechaHora(cliente.consentimiento.fechaAceptaPrivacidad)}` : '—'}</dd>
          </dl>
        </section>
      </div>
    </div>
  )
}

const aFormulario = (c) => ({
  nombre: c.nombre, segundoNombre: c.segundoNombre || '', apellidoPaterno: c.apellidoPaterno, apellidoMaterno: c.apellidoMaterno,
  fechaNacimiento: c.fechaNacimiento, sexo: c.sexo, estadoCivil: c.estadoCivil, nacionalidad: c.nacionalidad,
  entidadNacimiento: c.entidadNacimiento, correo: c.correo, telefonoMovil: c.telefonoMovil, telefonoAlterno: c.telefonoAlterno || '',
  domicilio: { ...c.domicilio, numeroInterior: c.domicilio.numeroInterior || '' },
  sectorLaboral: c.sectorLaboral || '', ocupacion: c.ocupacion, empresa: c.empresa, ingresoMensual: String(c.ingresoMensual), rangoIngreso: c.rangoIngreso,
})

/** Edición del cliente: CURP, RFC y número de cuenta se muestran pero NO se pueden modificar. */
export function EditarCliente({ cliente, onGuardado, onCancelar }) {
  const { catalogos } = useCatalogos()
  const [datos, setDatos] = useState(() => aFormulario(cliente))
  const [errores, setErrores] = useState({})
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')

  if (!catalogos) return <div className="spinner" aria-label="Cargando" />

  const set = (k, v) => { setDatos((d) => ({ ...d, [k]: v })); setErrores((e) => ({ ...e, [k]: undefined })) }
  const setDom = (k, v) => { setDatos((d) => ({ ...d, domicilio: { ...d.domicilio, [k]: v } })); setErrores((e) => ({ ...e, [`domicilio.${k}`]: undefined })) }

  const guardar = async () => {
    const e = validarDatos(datos, catalogos)
    if (Object.keys(e).length) { setErrores(e); setError('Revisa los campos marcados'); return }
    setGuardando(true)
    setError('')
    try {
      const r = await api.actualizarCliente({ ...cuerpoCliente({ ...datos, curp: undefined, rfc: undefined }), id: cliente.id, version: cliente.version })
      onGuardado(r.datos)
    } catch (err) {
      if (err.datos && typeof err.datos === 'object') setErrores(err.datos)
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  const props = { datos, set, setDom, errores, catalogos }
  return (
    <div className="registro">
      <div className="alerta alerta-info">
        CURP <strong className="mono">{cliente.curp}</strong>, RFC <strong className="mono">{cliente.rfc}</strong> y número de cuenta
        {' '}<strong className="mono">{cliente.cuentas[0]?.numeroCuenta}</strong> no se pueden modificar. Los datos de nacimiento deben seguir coincidiendo con la CURP.
      </div>
      <h4>Datos personales</h4><DatosPersonales {...props} />
      <h4>Contacto</h4><Contacto {...props} />
      <h4>Domicilio</h4><Domicilio {...props} />
      <h4>Información laboral</h4><Laboral {...props} />
      {error && <div className="alerta alerta-error" role="alert">{error}</div>}
      <div className="modal-acciones">
        <button className="btn btn-secundario" onClick={onCancelar} disabled={guardando}>Cancelar</button>
        <button className="btn btn-primario" onClick={guardar} disabled={guardando}>{guardando ? 'Guardando…' : 'Guardar cambios'}</button>
      </div>
    </div>
  )
}
