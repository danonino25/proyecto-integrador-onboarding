import { useEffect, useState } from 'react'
import { api } from '../../api.js'

// Caché en memoria: los catálogos se piden una sola vez por visita.
let cache = null
let promesa = null

async function cargar() {
  const [generales, paises] = await Promise.all([api.catalogos(), api.paises()])
  cache = { ...generales.datos, paises: paises.datos, fuentePaises: paises.mensaje }
  return cache
}

export function useCatalogos() {
  const [catalogos, setCatalogos] = useState(cache)
  const [error, setError] = useState('')

  useEffect(() => {
    if (cache) return
    promesa = promesa || cargar()
    promesa.then(setCatalogos).catch((e) => { promesa = null; setError(e.message) })
  }, [])

  return { catalogos, error }
}
