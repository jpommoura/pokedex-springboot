// Comunicação com a API Spring Boot (React → Spring Boot → MongoDB).
// O endereço pode ser trocado no arquivo .env do frontend (VITE_API_URL).
const API_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api').replace(/\/$/, '')

async function request(path, options = {}) {
  let response
  try {
    response = await fetch(`${API_URL}${path}`, {
      ...options,
      headers: { 'Content-Type': 'application/json', ...options.headers },
    })
  } catch {
    throw new Error('Não foi possível conectar à API. Verifique se o backend está rodando.')
  }

  if (!response.ok) {
    // A API devolve { message, details? } nos erros
    const body = await response.json().catch(() => null)
    const details = body?.details?.length ? `: ${body.details.join('; ')}` : ''
    throw new Error((body?.message ?? `Erro ${response.status}`) + details)
  }
  return response.status === 204 ? null : response.json()
}

export const api = {
  getPokemons: () => request('/pokemons'),
  getPokemon: (id) => request(`/pokemons/${id}`),
  createPokemon: (pokemon) => request('/pokemons', { method: 'POST', body: JSON.stringify(pokemon) }),
  updatePokemon: (id, pokemon) => request(`/pokemons/${id}`, { method: 'PUT', body: JSON.stringify(pokemon) }),
  deletePokemon: (id) => request(`/pokemons/${id}`, { method: 'DELETE' }),
  getTypes: () => request('/types'),
  getTrainers: () => request('/trainers'),
}
