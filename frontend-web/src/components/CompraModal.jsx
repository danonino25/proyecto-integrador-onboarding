import { useEffect, useRef, useState } from 'react'
import { api, dinero, imagen } from '../api.js'

const ESTADOS = {
  EXITOSA: { titulo: 'Compra exitosa', clase: 'exito', icono: '✓' },
  RECHAZADA: { titulo: 'Compra rechazada', clase: 'error', icono: '✕' },
  PENDIENTE: { titulo: 'Compra pendiente', clase: 'aviso', icono: '…' },
  ERROR_COMUNICACION: { titulo: 'Error de comunicación', clase: 'neutro', icono: '!' },
}

const MENSAJE_EXTRA = {
  PENDIENTE: 'El procesador aún no confirma la operación. La verificaremos automáticamente; si se aplica, aparecerá en tu historial y se descontará de tu saldo.',
  RECHAZADA: 'No se realizó ningún cargo a tu cuenta.',
  ERROR_COMUNICACION: 'No se realizó ningún cargo a tu cuenta. Inténtalo de nuevo en unos minutos.',
}

// Pasos: formulario → confirmación → resultado
export default function CompraModal({ producto, perfil, onCerrar, onCompra }) {
  const cuentas = perfil?.cuentas?.filter((c) => c.activa) ?? []
  const [paso, setPaso] = useState('formulario')
  const [form, setForm] = useState({
    numeroCuenta: cuentas[0]?.numeroCuenta ?? '',
    telefono: '',
    referencia: '',
    montoPago: producto.montoFijo ? String(producto.precio) : '',
    pin: '',
  })
  const [errores, setErrores] = useState({})
  const [enviando, setEnviando] = useState(false)
  const [resultado, setResultado] = useState(null)
  const primerCampo = useRef(null)
  const esReferencia = producto.tipoReferencia === 'REFERENCIA'
  const esCanjeable = producto.tipoReferencia === 'NINGUNO'
  const comision = esReferencia ? Number(producto.comision || 0) : 0
  const total = Number(form.montoPago || 0) + comision

  useEffect(() => {
    if (paso === 'formulario') primerCampo.current?.focus()
    const esc = (e) => { if (e.key === 'Escape' && !enviando) onCerrar() }
    window.addEventListener('keydown', esc)
    return () => window.removeEventListener('keydown', esc)
  }, [paso, enviando, onCerrar])

  const cambiar = (campo) => (e) => {
    setForm((f) => ({ ...f, [campo]: e.target.value }))
    setErrores((er) => ({ ...er, [campo]: undefined }))
  }

  const validar = () => {
    const er = {}
    if (!form.numeroCuenta) er.numeroCuenta = 'No tienes una cuenta activa'
    if (!/^\d{10}$/.test(form.telefono)) er.telefono = 'Escribe un teléfono de 10 dígitos'
    if (esReferencia && !form.referencia.trim()) er.referencia = 'Escribe la referencia que aparece en tu recibo'
    const monto = Number(form.montoPago)
    if (!producto.montoFijo && (!monto || monto < producto.montoMinimo || monto > producto.montoMaximo)) {
      er.montoPago = `El monto debe estar entre ${dinero(producto.montoMinimo)} y ${dinero(producto.montoMaximo)}`
    }
    if (!/^\d{4}$/.test(form.pin)) er.pin = 'El PIN tiene 4 dígitos'
    setErrores(er)
    return Object.keys(er).length === 0
  }

  const revisar = (e) => {
    e.preventDefault()
    if (validar()) setPaso('confirmacion')
  }

  const pagar = async () => {
    setEnviando(true)
    try {
      const r = await api.sendTx({
        numeroCuenta: form.numeroCuenta,
        pin: form.pin,
        idProducto: producto.idProducto,
        idServicio: producto.idServicio,
        telefono: form.telefono,
        referencia: esReferencia ? form.referencia.trim() : form.telefono,
        montoPago: Number(form.montoPago),
        unidad: 'PORTAL_WEB',
      })
      setResultado({ estado: r.datos.estadoTransaccion, mensaje: r.datos.mensajeProveedor || r.mensaje, datos: r.datos })
      onCompra()
    } catch (err) {
      if (err.red || err.status === 503) {
        setResultado({ estado: 'ERROR_COMUNICACION', mensaje: err.message })
      } else if (err.status === 400 && err.datos && typeof err.datos === 'object') {
        setErrores(err.datos) // errores de Bean Validation por campo
        setPaso('formulario')
        return
      } else if (err.status !== 401) {
        setResultado({ estado: 'RECHAZADA', mensaje: err.message })
      }
    } finally {
      setEnviando(false)
      setForm((f) => ({ ...f, pin: '' }))
    }
    setPaso('resultado')
  }

  const destino = esReferencia ? `Referencia ${form.referencia}` : esCanjeable ? 'Código digital (se muestra al terminar)' : `Número ${form.telefono}`
  const est = resultado && ESTADOS[resultado.estado]
  const cuentaSel = cuentas.find((c) => c.numeroCuenta === form.numeroCuenta)

  return (
    <div className="modal-fondo">
      <div className="modal modal-ancho" role="dialog" aria-modal="true" aria-labelledby="titulo-compra">
        {paso === 'formulario' && (
          <form onSubmit={revisar} noValidate>
            <div className="compra-encabezado">
              <img src={imagen(producto.urlImagen)} alt="" onError={(e) => { e.currentTarget.style.visibility = 'hidden' }} />
              <div>
                <h3 id="titulo-compra">{producto.nombre}</h3>
                <p className="sutil">{producto.servicio} · {producto.categoria}</p>
              </div>
            </div>
            {producto.descripcion && <p className="descripcion-producto">{producto.descripcion}</p>}

            <label>
              Cuenta de cargo
              <select value={form.numeroCuenta} onChange={cambiar('numeroCuenta')}>
                {cuentas.map((c) => (
                  <option key={c.numeroCuenta} value={c.numeroCuenta}>****{c.numeroCuenta.slice(-4)} · saldo {dinero(c.saldo)}</option>
                ))}
              </select>
              {errores.numeroCuenta && <span className="error-campo">{errores.numeroCuenta}</span>}
            </label>

            <label>
              {esReferencia || esCanjeable ? 'Tu teléfono de contacto' : 'Número a recargar'}
              <input ref={primerCampo} inputMode="numeric" maxLength={10} value={form.telefono}
                     onChange={cambiar('telefono')} placeholder="10 dígitos" aria-invalid={!!errores.telefono} />
              {errores.telefono && <span className="error-campo">{errores.telefono}</span>}
            </label>

            {esReferencia && (
              <label>
                Referencia del recibo
                <input value={form.referencia} maxLength={100} onChange={cambiar('referencia')} aria-invalid={!!errores.referencia} />
                {errores.referencia && <span className="error-campo">{errores.referencia}</span>}
              </label>
            )}

            <label>
              Importe
              <input inputMode="decimal" value={form.montoPago} readOnly={producto.montoFijo}
                     onChange={cambiar('montoPago')} aria-invalid={!!errores.montoPago}
                     placeholder={producto.montoFijo ? '' : `${producto.montoMinimo} – ${producto.montoMaximo}`} />
              {comision > 0 && <span className="sutil">+ comisión {dinero(comision)}</span>}
              {errores.montoPago && <span className="error-campo">{errores.montoPago}</span>}
            </label>

            <label>
              PIN de la cuenta
              <input type="password" inputMode="numeric" maxLength={4} autoComplete="off" value={form.pin}
                     onChange={cambiar('pin')} aria-invalid={!!errores.pin} />
              {errores.pin && <span className="error-campo">{errores.pin}</span>}
            </label>

            <div className="modal-acciones">
              <button type="button" className="btn btn-secundario" onClick={onCerrar}>Cancelar</button>
              <button className="btn btn-primario">Continuar</button>
            </div>
          </form>
        )}

        {paso === 'confirmacion' && (
          <div>
            <h3 id="titulo-compra">Confirma tu compra</h3>
            <p className="sutil">Revisa los datos. Al confirmar, la operación se envía al procesador de pagos.</p>
            <dl className="detalle">
              <dt>Producto</dt><dd>{producto.nombre}</dd>
              <dt>Destino</dt><dd>{destino}</dd>
              <dt>Importe</dt><dd>{dinero(form.montoPago)}</dd>
              {comision > 0 && <><dt>Comisión</dt><dd>{dinero(comision)}</dd></>}
              <dt>Total a cargar</dt><dd className="total">{dinero(total)}</dd>
              <dt>Cuenta</dt><dd>****{form.numeroCuenta.slice(-4)}</dd>
            </dl>
            {cuentaSel && cuentaSel.saldo < total && <div className="alerta alerta-error">Tu saldo no alcanza para esta compra.</div>}
            <div className="modal-acciones">
              <button className="btn btn-secundario" onClick={() => setPaso('formulario')} disabled={enviando}>Editar</button>
              <button className="btn btn-primario" onClick={pagar} disabled={enviando}>
                {enviando ? 'Procesando pago…' : `Confirmar y pagar ${dinero(total)}`}
              </button>
            </div>
          </div>
        )}

        {paso === 'resultado' && resultado && (
          <div className="resultado" role="status">
            <div className={`icono-circulo icono-${est.clase}`} aria-hidden="true">{est.icono}</div>
            <h3>{est.titulo}</h3>
            <p>{resultado.mensaje}</p>
            {resultado.datos?.codigoRespuesta && (
              <div className="respuesta-gestopago" aria-label="Respuesta de Gestopago">
                <span className="sutil">Respuesta de Gestopago</span>
                <span className="mono">CODIGO <strong>{resultado.datos.codigoRespuesta}</strong> · NUM_AUTORIZACION <strong>{resultado.datos.numeroAutorizacion ?? '-1'}</strong></span>
              </div>
            )}
            {resultado.datos?.codigoCanje && (
              <div className="codigo-canje">
                <span className="sutil">Tu código</span>
                <strong className="mono">{resultado.datos.codigoCanje}</strong>
              </div>
            )}
            {resultado.datos && (
              <dl className="detalle">
                <dt>Producto</dt><dd>{resultado.datos.producto}</dd>
                <dt>Importe</dt><dd>{dinero(resultado.datos.montoPago)}</dd>
                {Number(resultado.datos.comision) > 0 && <><dt>Comisión</dt><dd>{dinero(resultado.datos.comision)}</dd></>}
                <dt>Referencia</dt><dd>{resultado.datos.referencia}</dd>
                <dt>UPC</dt><dd className="mono">{resultado.datos.upc}</dd>
                {resultado.datos.idTxGestopago && <><dt>ID de transacción</dt><dd className="mono">{resultado.datos.idTxGestopago}</dd></>}
                <dt>Saldo restante</dt><dd>{dinero(resultado.datos.saldoRestante)}</dd>
              </dl>
            )}
            {resultado.datos?.instrucciones && <p className="instrucciones">{resultado.datos.instrucciones}</p>}
            {MENSAJE_EXTRA[resultado.estado] && <p className="sutil">{MENSAJE_EXTRA[resultado.estado]}</p>}
            {resultado.datos && <p className="sutil">📧 Te enviamos a tu correo el ticket de este intento con la respuesta de Gestopago.</p>}
            <div className="modal-acciones">
              {resultado.estado !== 'EXITOSA' && resultado.estado !== 'PENDIENTE' && (
                <button className="btn btn-secundario" onClick={() => { setResultado(null); setPaso('formulario') }}>Intentar de nuevo</button>
              )}
              <button className="btn btn-primario" onClick={onCerrar}>Listo</button>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
