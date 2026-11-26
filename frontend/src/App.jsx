import { useEffect, useMemo, useState } from 'react'
import Header from './components/Header'
import SearchBar from './components/SearchBar'
import Filters from './components/Filters'
import PokemonList from './components/PokemonList'
import PokemonDetails from './components/PokemonDetails'
import PokemonForm from './components/PokemonForm'
import TrainerList from './components/TrainerList'
import TrainerDetails from './components/TrainerDetails'
import CompareModal from './components/CompareModal'
import TeamBuilder from './components/TeamBuilder'
import TeamList from './components/TeamList'
import { useLocalStorage } from './hooks/useLocalStorage'
import { usePokedexData } from './hooks/usePokedexData'
import { STATS, matchesQuery, sortPokemon } from './utils/pokemon'
import { TEAM_SIZE } from './utils/teamAnalysis'
import { trainerHasPokemon } from './utils/trainers'
import './css/App.css'
import './css/PokemonForm.css'

// Menor e maior valor de cada atributo nos dados: são os limites dos sliders
const computeStatLimits = (list) =>
  Object.fromEntries(
    STATS.map((s) => {
      const values = list.map((p) => p.stats[s.key])
      return [s.key, values.length ? [Math.min(...values), Math.max(...values)] : [0, 255]]
    }),
  )

const inRange = (pokemon, ranges) =>
  STATS.every((s) => pokemon.stats[s.key] >= ranges[s.key][0] && pokemon.stats[s.key] <= ranges[s.key][1])

// Tira só a primeira ocorrência (o time pode ter o mesmo Pokémon repetido)
const withoutFirst = (list, id) => list.filter((_, i) => i !== list.indexOf(id))

// `id: null` = time novo, ainda não salvo
const newDraft = (pokemonIds = [], name = '') => ({ id: null, name, pokemonIds })

export default function App() {
  // Dados vindos da API (React → Spring Boot → MongoDB)
  const {
    pokemon: allPokemon,
    types,
    trainers,
    status,
    error,
    reload,
    createPokemon,
    updatePokemon,
    deletePokemon,
  } = usePokedexData()

  // Só mostra no filtro os tipos que realmente aparecem nos Pokémon (ignora "Typeless")
  const filterTypes = useMemo(() => {
    const usedTypeIds = new Set(allPokemon.flatMap((p) => p.types.map((t) => t.id)))
    return types.filter((t) => usedTypeIds.has(t.id))
  }, [allPokemon, types])
  // Tipos que podem ser escolhidos no formulário de cadastro/edição
  const formTypes = useMemo(() => types.filter((t) => t.name !== 'Typeless'), [types])
  const pokemonById = useMemo(() => new Map(allPokemon.map((p) => [p.id, p])), [allPokemon])
  const statLimits = useMemo(() => computeStatLimits(allPokemon), [allPokemon])
  const toPokemon = (ids) => ids.map((id) => pokemonById.get(id)).filter(Boolean)

  const [view, setView] = useState('pokedex')
  const [query, setQuery] = useState('')
  const [selectedTypes, setSelectedTypes] = useState([])
  const [typeMode, setTypeMode] = useState('any')
  // Só guarda os atributos que o usuário mudou; o resto usa os limites dos dados
  // (assim os sliders se ajustam quando um Pokémon é cadastrado, editado ou excluído)
  const [statOverrides, setStatOverrides] = useState({})
  const statRanges = useMemo(() => ({ ...statLimits, ...statOverrides }), [statLimits, statOverrides])
  const [caughtFilter, setCaughtFilter] = useState('all')
  const [sortKey, setSortKey] = useState('id')
  const [favoritesOnly, setFavoritesOnly] = useState(false)
  const [selectedId, setSelectedId] = useState(null)
  const [selectedTrainerId, setSelectedTrainerId] = useState(null)
  const [compareId, setCompareId] = useState(null)
  // Formulário de cadastro/edição: null = fechado; { pokemon: null } = novo; { pokemon } = edição
  const [form, setForm] = useState(null)
  const [favorites, setFavorites] = useLocalStorage('pokedex:favorites', [])
  const [caught, setCaught] = useLocalStorage('pokedex:caught', [])
  // Times salvos ({ id, name, pokemonIds }) e o rascunho do montador (time sendo criado/editado).
  // O rascunho fica salvo também, para não perder a edição ao recarregar a página.
  const [teams, setTeams] = useLocalStorage('pokedex:teams', [])
  const [draft, setDraft] = useLocalStorage('pokedex:teamDraft', null)
  const [openTeamId, setOpenTeamId] = useState(null)
  const [viewMode, setViewMode] = useLocalStorage('pokedex:viewMode', 'grid')
  const [theme, setTheme] = useLocalStorage('pokedex:theme', 'light')

  useEffect(() => {
    document.documentElement.dataset.theme = theme
  }, [theme])

  // Estado derivado: lista filtrada + ordenada
  const visiblePokemon = useMemo(() => {
    const hasType = (p, id) => p.types.some((t) => t.id === id)
    const filtered = allPokemon.filter(
      (p) =>
        matchesQuery(p, query) &&
        (selectedTypes.length === 0 ||
          (typeMode === 'all'
            ? selectedTypes.every((id) => hasType(p, id))
            : selectedTypes.some((id) => hasType(p, id)))) &&
        inRange(p, statRanges) &&
        (!favoritesOnly || favorites.includes(p.id)) &&
        (caughtFilter === 'all' || caught.includes(p.id) === (caughtFilter === 'caught')),
    )
    return sortPokemon(filtered, sortKey)
  }, [allPokemon, query, selectedTypes, typeMode, statRanges, sortKey, favoritesOnly, favorites, caughtFilter, caught])

  const toggleFavorite = (id) =>
    setFavorites((prev) => (prev.includes(id) ? prev.filter((f) => f !== id) : [...prev, id]))

  const toggleCaught = (id) =>
    setCaught((prev) => (prev.includes(id) ? prev.filter((c) => c !== id) : [...prev, id]))

  // Muda os Pokémon do rascunho (se ainda não houver um, começa um time novo)
  const updateDraftMembers = (update) =>
    setDraft((prev) => {
      const current = prev ?? newDraft()
      return { ...current, pokemonIds: update(current.pokemonIds) }
    })
  const addToTeam = (id) => updateDraftMembers((ids) => (ids.length < TEAM_SIZE ? [...ids, id] : ids))
  const toggleTeamMember = (id) =>
    updateDraftMembers((ids) =>
      ids.includes(id) ? withoutFirst(ids, id) : ids.length < TEAM_SIZE ? [...ids, id] : ids,
    )
  const draftIds = draft?.pokemonIds ?? []
  const openTeam = teams.find((t) => t.id === openTeamId) ?? null

  const createTeam = () => {
    setOpenTeamId(null)
    setDraft(newDraft())
  }

  const saveDraft = () => {
    const id = draft.id ?? Date.now()
    const saved = { id, name: draft.name.trim() || 'Time sem nome', pokemonIds: draft.pokemonIds }
    setTeams((prev) => (draft.id === null ? [...prev, saved] : prev.map((t) => (t.id === id ? saved : t))))
    setDraft(null)
    setOpenTeamId(id)
  }

  const deleteTeam = () => {
    if (!window.confirm(`Excluir o time "${openTeam.name}"?`)) return
    setTeams((prev) => prev.filter((t) => t.id !== openTeam.id))
    setOpenTeamId(null)
  }

  // Vindo dos detalhes do treinador: abre o montador com uma cópia do time dele
  const analyzeTrainerTeam = (ids, name) => {
    setDraft(newDraft(ids.slice(0, TEAM_SIZE), name))
    setOpenTeamId(null)
    setSelectedTrainerId(null)
    setView('teams')
  }

  const changeView = (next) => {
    setView(next)
    // Clicar em "Times" volta para a lista (o rascunho em edição continua aberto)
    if (next === 'teams') setOpenTeamId(null)
  }

  const toggleType = (id) =>
    setSelectedTypes((prev) => (prev.includes(id) ? prev.filter((t) => t !== id) : [...prev, id]))

  const clearFilters = () => {
    setQuery('')
    setSelectedTypes([])
    setStatOverrides({})
    setFavoritesOnly(false)
    setCaughtFilter('all')
  }

  const pickRandom = () => {
    const pool = visiblePokemon.length > 0 ? visiblePokemon : allPokemon
    if (pool.length === 0) return
    setSelectedId(pool[Math.floor(Math.random() * pool.length)].id)
  }

  // ---- Cadastro, edição e exclusão (persistidos no MongoDB pela API) ----
  const openCreateForm = () => setForm({ pokemon: null })

  const openEditForm = (pokemon) => {
    setSelectedId(null)
    setForm({ pokemon })
  }

  // Erros da API sobem para o formulário, que mostra a mensagem
  const submitForm = async (payload) => {
    const saved = form.pokemon
      ? await updatePokemon(form.pokemon.id, payload)
      : await createPokemon(payload)
    setForm(null)
    setSelectedId(saved.id)
  }

  const removePokemon = async (pokemon) => {
    if (!window.confirm(`Excluir ${pokemon.name} da Pokédex? Essa ação não pode ser desfeita.`)) return
    try {
      await deletePokemon(pokemon.id)
      setSelectedId(null)
      setFavorites((prev) => prev.filter((id) => id !== pokemon.id))
      setCaught((prev) => prev.filter((id) => id !== pokemon.id))
    } catch (e) {
      window.alert(e.message)
    }
  }

  const nextId = allPokemon.reduce((max, p) => Math.max(max, p.id), 0) + 1
  const caughtCount = caught.filter((id) => pokemonById.has(id)).length

  const selectedPokemon = selectedId !== null ? pokemonById.get(selectedId) ?? null : null
  const trainersOfSelected = selectedPokemon
    ? trainers.filter((t) => trainerHasPokemon(t, selectedPokemon.id))
    : []

  const selectedTrainer =
    selectedTrainerId !== null ? trainers.find((t) => t.id === selectedTrainerId) : null
  // A comparação substitui os detalhes do Pokémon (não ficam dois modais empilhados)
  const openCompare = (id) => {
    setSelectedId(null)
    setCompareId(id)
  }
  const compareBase = compareId !== null ? pokemonById.get(compareId) ?? null : null

  return (
    <div className="app">
      <Header
        view={view}
        onChangeView={changeView}
        theme={theme}
        onToggleTheme={() => setTheme((t) => (t === 'dark' ? 'light' : 'dark'))}
        total={allPokemon.length}
        caughtCount={caughtCount}
      />

      <main>
        {status === 'loading' ? (
          <div className="api-status" role="status">
            <h2>Carregando a Pokédex…</h2>
            <p className="muted">Buscando os dados na API.</p>
          </div>
        ) : status === 'error' ? (
          <div className="api-status" role="alert">
            <h2>Não foi possível carregar os dados</h2>
            <p className="muted">{error}</p>
            <button type="button" className="btn btn--active" onClick={reload}>
              Tentar de novo
            </button>
          </div>
        ) : view === 'pokedex' ? (
          <>
            <div className="pokedex-toolbar">
              <SearchBar value={query} onChange={setQuery} />
              <button type="button" className="btn btn--active pokedex-toolbar__add" onClick={openCreateForm}>
                + Cadastrar Pokémon
              </button>
            </div>
            <Filters
              types={filterTypes}
              selectedTypes={selectedTypes}
              onToggleType={toggleType}
              onClearTypes={() => setSelectedTypes([])}
              typeMode={typeMode}
              onTypeModeChange={setTypeMode}
              sortKey={sortKey}
              onSortChange={setSortKey}
              favoritesOnly={favoritesOnly}
              onToggleFavoritesOnly={() => setFavoritesOnly((v) => !v)}
              favoritesCount={favorites.length}
              caughtFilter={caughtFilter}
              onCaughtFilterChange={setCaughtFilter}
              statLimits={statLimits}
              statRanges={statRanges}
              onStatRangeChange={(key, range) => setStatOverrides((prev) => ({ ...prev, [key]: range }))}
              onResetStatRanges={() => setStatOverrides({})}
              viewMode={viewMode}
              onViewModeChange={setViewMode}
              onRandom={pickRandom}
            />
            <PokemonList
              pokemon={visiblePokemon}
              viewMode={viewMode}
              favorites={favorites}
              caught={caught}
              sortKey={sortKey}
              onSortChange={setSortKey}
              onSelect={setSelectedId}
              onToggleFavorite={toggleFavorite}
              onToggleCaught={toggleCaught}
              onClear={clearFilters}
            />
          </>
        ) : view === 'trainers' ? (
          <TrainerList trainers={trainers} onSelectTrainer={setSelectedTrainerId} />
        ) : draft ? (
          <TeamBuilder
            editable
            name={draft.name}
            team={toPokemon(draft.pokemonIds)}
            pokemonList={allPokemon}
            onNameChange={(name) => setDraft((prev) => ({ ...prev, name }))}
            onAdd={addToTeam}
            onRemove={(index) => updateDraftMembers((ids) => ids.filter((_, i) => i !== index))}
            onSave={saveDraft}
            onCancel={() => setDraft(null)}
            onSelectPokemon={setSelectedId}
          />
        ) : openTeam ? (
          <TeamBuilder
            key={openTeam.id}
            name={openTeam.name}
            team={toPokemon(openTeam.pokemonIds)}
            onEdit={() => setDraft({ ...openTeam })}
            onDelete={deleteTeam}
            onBack={() => setOpenTeamId(null)}
            onSelectPokemon={setSelectedId}
          />
        ) : (
          <TeamList teams={teams} pokemonById={pokemonById} onOpen={setOpenTeamId} onCreate={createTeam} />
        )}
      </main>

      {selectedTrainer && (
        <TrainerDetails
          key={selectedTrainer.id}
          trainer={selectedTrainer}
          pokemonById={pokemonById}
          covered={selectedPokemon !== null || compareBase !== null}
          onClose={() => setSelectedTrainerId(null)}
          onSelectPokemon={setSelectedId}
          onAnalyzeTeam={analyzeTrainerTeam}
        />
      )}

      {selectedPokemon && (
        <PokemonDetails
          pokemon={selectedPokemon}
          pokemonById={pokemonById}
          trainers={trainersOfSelected}
          isFavorite={favorites.includes(selectedPokemon.id)}
          isCaught={caught.includes(selectedPokemon.id)}
          inTeam={draftIds.includes(selectedPokemon.id)}
          teamFull={draftIds.length >= TEAM_SIZE}
          onClose={() => setSelectedId(null)}
          onToggleFavorite={toggleFavorite}
          onToggleCaught={toggleCaught}
          onToggleTeam={toggleTeamMember}
          onCompare={openCompare}
          onSelectPokemon={setSelectedId}
          onEdit={openEditForm}
          onDelete={removePokemon}
        />
      )}

      {form && (
        <PokemonForm
          pokemon={form.pokemon}
          types={formTypes}
          suggestedId={nextId}
          onSubmit={submitForm}
          onClose={() => setForm(null)}
        />
      )}

      {compareBase && (
        <CompareModal base={compareBase} pokemonList={allPokemon} onClose={() => setCompareId(null)} />
      )}
    </div>
  )
}
