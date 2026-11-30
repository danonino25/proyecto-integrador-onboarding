// Íconos de trazo (estilo del frame de referencia), sin dependencias externas.
const RUTAS = {
  inicio: 'M3 11.5 12 4l9 7.5M5.5 10v9.5h13V10',
  persona: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm-7.5 8.5c.8-3.6 3.9-5.5 7.5-5.5s6.7 1.9 7.5 5.5',
  tienda: 'M4 9.5 5.5 4h13L20 9.5M4 9.5h16M4 9.5c0 1.7 1.3 3 3 3s3-1.3 3-3m0 0c0 1.7 1.3 3 3 3s3-1.3 3-3m0 0c0 1.7 1.3 3 3 3s3-1.3 3-3M5.5 12.3V20h13v-7.7',
  recibo: 'M6 3h12v18l-3-2-3 2-3-2-3 2V3Zm3 5h6M9 12h6M9 16h3',
  escudo: 'M12 3 4.5 6v5.5c0 4.6 3.2 8.4 7.5 9.5 4.3-1.1 7.5-4.9 7.5-9.5V6L12 3Z',
  menu: 'M5 8h14M5 12h14M5 16h14',
  salir: 'M15 4h4v16h-4M10 8l-4 4 4 4M6 12h10',
  entra: 'M17 7 7 17m0 0h7m-7 0v-7',
  sale: 'M7 17 17 7m0 0h-7m7 0v7',
  telefono: 'M8 3h8a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1Zm3 15h2',
  rayo: 'M13 3 5 13.5h6L10 21l8-10.5h-6L13 3Z',
  regalo: 'M4 9h16v4H4zM5 13h14v8H5zM12 9v12M12 9c-1.5-3-5-3-5-1s3 1 5 1Zm0 0c1.5-3 5-3 5-1s-3 1-5 1Z',
  candado: 'M7 11V8a5 5 0 0 1 10 0v3M6 11h12v10H6z',
  check: 'M5 12.5 10 17l9-10',
  tarjeta: 'M3 6h18v12H3zM3 10h18M7 15h4',
}

export default function Icono({ nombre, tam = 22, grosor = 1.8 }) {
  return (
    <svg width={tam} height={tam} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={grosor}
         strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={RUTAS[nombre] || RUTAS.tienda} />
    </svg>
  )
}

export const iconoCategoria = (tipoReferencia, categoria = '') => {
  if (/servicio|agua|luz|gobierno|impuesto/i.test(categoria) || tipoReferencia === 'REFERENCIA') return 'rayo'
  if (/entreten|prepago|regalo/i.test(categoria) || tipoReferencia === 'NINGUNO') return 'regalo'
  return 'telefono'
}
