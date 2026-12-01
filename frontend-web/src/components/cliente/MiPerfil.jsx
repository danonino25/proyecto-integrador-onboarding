import { useCallback, useEffect, useState } from 'react'
import { api } from '../../api.js'
import { DetalleCliente, EditarCliente } from './FichaCliente.jsx'
import CambiarPassword from './CambiarPassword.jsx'

/** Expediente del cliente autenticado: consulta, actualización y cambio de contraseña. */
export default function MiPerfil({ perfil, onActualizado }) {
  const [cliente, setCliente] = useState(null)
  const [modo, setModo] = useState('ver') // ver | editar | password
  const [error, setError] = useState('')
  const [aviso, setAviso] = useState('')

  const cargar = useCallback(async () => {
    try {
      const r = await api.consultarCliente({ id: perfil.idCliente })
      setCliente(r.datos)
    } catch (e) {
      setError(e.message)
    }
  }, [perfil.idCliente])

  useEffect(() => { cargar() }, [cargar])

  if (error) return <div className="alerta alerta-error">{error}</div>
  if (!cliente) return <div className="pantalla-centro" style={{ minHeight: 200 }}><div className="spinner" aria-label="Cargando" /></div>

  return (
    <section>
      <div className="seccion-titulo">
        <div>
          <h2>Mi perfil</h2>
          <p className="sutil">Tu expediente como cliente. Puedes actualizar tus datos de contacto, domicilio y empleo.</p>
        </div>
        <div className="pestanas" style={{ display: 'flex', margin: 0 }}>
          <button className={modo === 'ver' ? 'activa' : ''} onClick={() => setModo('ver')}>Mis datos</button>
          <button className={modo === 'editar' ? 'activa' : ''} onClick={() => setModo('editar')}>Editar</button>
          <button className={modo === 'password' ? 'activa' : ''} onClick={() => setModo('password')}>Contraseña</button>
        </div>
      </div>
      {aviso && <div className="alerta alerta-exito" role="status">{aviso}</div>}
      <div className="panel vidrio">
        {modo === 'ver' && <DetalleCliente cliente={cliente} />}
        {modo === 'editar' && (
          <EditarCliente cliente={cliente} onCancelar={() => setModo('ver')}
                         onGuardado={(c) => { setCliente(c); setModo('ver'); setAviso('Tus datos se actualizaron correctamente.'); onActualizado?.() }} />
        )}
        {modo === 'password' && <CambiarPassword idUsuario={perfil.idUsuario} />}
      </div>
    </section>
  )
}
