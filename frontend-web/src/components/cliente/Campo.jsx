import { cloneElement, useId } from 'react'

/**
 * Campo de formulario accesible: etiqueta, control, ayuda con las restricciones, contador y error.
 * El error reemplaza a la ayuda y se anuncia a lectores de pantalla.
 */
export default function Campo({ etiqueta, ayuda, error, valor, max, opcional, children, ancho }) {
  const id = useId()
  const idAyuda = `${id}-ayuda`
  const control = cloneElement(children, {
    id,
    'aria-invalid': error ? true : undefined,
    'aria-describedby': idAyuda,
  })
  const largo = typeof valor === 'string' ? valor.length : null
  return (
    <div className={`campo ${ancho === 'completo' ? 'campo-completo' : ''}`}>
      <label htmlFor={id} className="campo-etiqueta">
        {etiqueta} {opcional && <span className="opcional">(opcional)</span>}
      </label>
      {control}
      <div className="campo-pie" id={idAyuda}>
        {error
          ? <span className="error-campo" role="alert">{error}</span>
          : <span className="campo-ayuda">{ayuda}</span>}
        {max && largo !== null && <span className={`contador ${largo > max ? 'excedido' : ''}`}>{largo}/{max}</span>}
      </div>
    </div>
  )
}
