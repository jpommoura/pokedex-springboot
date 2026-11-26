import { useCallback, useEffect, useState } from 'react'
import { api } from '../services/api'

// Carrega Pokémon, tipos e treinadores da API e expõe as operações de cadastro/edição/exclusão.
// Depois de cada operação a lista local é atualizada com a resposta da API (sem recarregar tudo).
export function usePokedexData() {
  const [pokemon, setPokemon] = useState([])
  const [types, setTypes] = useState([])
  const [trainers, setTrainers] = useState([])
  const [status, setStatus] = useState('loading') // 'loading' | 'ready' | 'error'
  const [error, setError] = useState(null)

  const load = useCallback(async () => {
    setStatus('loading')
    setError(null)
    try {
      const [p, t, tr] = await Promise.all([api.getPokemons(), api.getTypes(), api.getTrainers()])
      setPokemon(p)
      setTypes(t)
      setTrainers(tr)
      setStatus('ready')
    } catch (e) {
      setError(e.message)
      setStatus('error')
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const createPokemon = async (data) => {
    const created = await api.createPokemon(data)
    setPokemon((prev) => [...prev, created].sort((a, b) => a.id - b.id))
    return created
  }

  const updatePokemon = async (id, data) => {
    const updated = await api.updatePokemon(id, data)
    setPokemon((prev) => prev.map((p) => (p.id === id ? updated : p)))
    return updated
  }

  const deletePokemon = async (id) => {
    await api.deletePokemon(id)
    setPokemon((prev) => prev.filter((p) => p.id !== id))
  }

  return { pokemon, types, trainers, status, error, reload: load, createPokemon, updatePokemon, deletePokemon }
}
