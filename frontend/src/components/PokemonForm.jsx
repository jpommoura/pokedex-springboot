import { useEffect, useState } from 'react'
import PokemonImage from './PokemonImage'
import { STATS } from '../utils/pokemon'
import { colorOf } from '../utils/typeColors'
import '../css/PokemonDetails.css'
import '../css/PokemonForm.css'

const emptyStats = Object.fromEntries(STATS.map((s) => [s.key, 50]))

// Formulário (em modal) para cadastrar ou editar um Pokémon pela API.
// `pokemon` vazio = cadastro; preenchido = edição (o ID não muda).
export default function PokemonForm({ pokemon, types, suggestedId, onSubmit, onClose }) {
  const editing = Boolean(pokemon)
  const [id, setId] = useState(pokemon?.id ?? suggestedId)
  const [name, setName] = useState(pokemon?.name ?? '')
  const [type1, setType1] = useState(pokemon?.types[0]?.id ?? types[0]?.id ?? '')
  const [type2, setType2] = useState(pokemon?.types[1]?.id ?? '')
  const [stats, setStats] = useState(pokemon?.stats ?? emptyStats)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)

  // Fecha com Esc (se não estiver salvando) e trava o scroll do fundo
  useEffect(() => {
    const onKey = (e) => e.key === 'Escape' && !saving && onClose()
    document.addEventListener('keydown', onKey)
    const previous = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.removeEventListener('keydown', onKey)
      document.body.style.overflow = previous
    }
  }, [onClose, saving])

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError(null)
    const typeIds = [type1, type2].filter((t) => t !== '').map(Number)
    if (new Set(typeIds).size !== typeIds.length) {
      setError('Escolha dois tipos diferentes (ou deixe o segundo vazio).')
      return
    }
    const payload = {
      ...(editing || id === '' ? {} : { id: Number(id) }),
      name: name.trim(),
      stats: Object.fromEntries(STATS.map((s) => [s.key, Number(stats[s.key])])),
      types: typeIds.map((typeId) => ({ id: typeId })),
    }
    setSaving(true)
    try {
      await onSubmit(payload)
    } catch (err) {
      setError(err.message)
      setSaving(false)
    }
  }

  const accent = colorOf(types.find((t) => t.id === Number(type1))?.name ?? 'Normal')
  const previewId = Number(id) > 0 ? Number(id) : null

  return (
    <div className="modal-backdrop" onClick={() => !saving && onClose()}>
      <form
        className="modal pokemon-form"
        role="dialog"
        aria-modal="true"
        aria-labelledby="form-title"
        style={{ '--accent': accent }}
        onClick={(e) => e.stopPropagation()}
        onSubmit={handleSubmit}
      >
        <button type="button" className="modal__close" onClick={onClose} disabled={saving} aria-label="Fechar formulário">
          ×
        </button>

        <header className="pokemon-form__header">
          {previewId && <PokemonImage id={previewId} name={name || 'Pokémon'} className="pokemon-form__art" />}
          <h2 id="form-title">{editing ? `Editar ${pokemon.name}` : 'Cadastrar Pokémon'}</h2>
        </header>

        <div className="pokemon-form__row">
          <label className="field field--id">
            <span>Nº (ID)</span>
            <input
              type="number"
              min="1"
              value={id}
              disabled={editing}
              placeholder="Automático"
              onChange={(e) => setId(e.target.value)}
            />
          </label>
          <label className="field field--grow">
            <span>Nome</span>
            <input type="text" required maxLength={30} value={name} onChange={(e) => setName(e.target.value)} autoFocus />
          </label>
        </div>

        <div className="pokemon-form__row">
          <label className="field field--grow">
            <span>Tipo 1</span>
            <select required value={type1} onChange={(e) => setType1(e.target.value)}>
              {types.map((t) => (
                <option key={t.id} value={t.id}>{t.name}</option>
              ))}
            </select>
          </label>
          <label className="field field--grow">
            <span>Tipo 2 (opcional)</span>
            <select value={type2} onChange={(e) => setType2(e.target.value)}>
              <option value="">Nenhum</option>
              {types.map((t) => (
                <option key={t.id} value={t.id}>{t.name}</option>
              ))}
            </select>
          </label>
        </div>

        <fieldset className="pokemon-form__stats">
          <legend>Atributos (1 a 255)</legend>
          {STATS.map((s) => (
            <label key={s.key} className="field">
              <span>{s.label}</span>
              <input
                type="number"
                min="1"
                max="255"
                required
                value={stats[s.key]}
                onChange={(e) => setStats((prev) => ({ ...prev, [s.key]: e.target.value }))}
              />
            </label>
          ))}
        </fieldset>

        {error && <p className="pokemon-form__error" role="alert">{error}</p>}

        <div className="pokemon-form__actions">
          <button type="button" className="btn" onClick={onClose} disabled={saving}>
            Cancelar
          </button>
          <button type="submit" className="btn btn--active" disabled={saving}>
            {saving ? 'Salvando…' : editing ? 'Salvar alterações' : 'Cadastrar'}
          </button>
        </div>
      </form>
    </div>
  )
}
