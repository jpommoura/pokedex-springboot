package br.pucminas.pokedex.service;

import br.pucminas.pokedex.exception.BusinessException;
import br.pucminas.pokedex.exception.ResourceNotFoundException;
import br.pucminas.pokedex.model.Pokemon;
import br.pucminas.pokedex.model.PokemonType;
import br.pucminas.pokedex.model.TypeRef;
import br.pucminas.pokedex.repository.PokemonRepository;
import br.pucminas.pokedex.repository.TypeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PokemonService {

    private static final Sort BY_ID = Sort.by("id");

    private final PokemonRepository pokemonRepository;
    private final TypeRepository typeRepository;

    public PokemonService(PokemonRepository pokemonRepository, TypeRepository typeRepository) {
        this.pokemonRepository = pokemonRepository;
        this.typeRepository = typeRepository;
    }

    /** Lista todos, ou filtra por parte do nome e/ou pelo nome do tipo. */
    public List<Pokemon> findAll(String name, String type) {
        boolean hasName = name != null && !name.isBlank();
        boolean hasType = type != null && !type.isBlank();
        if (hasName && hasType) {
            return pokemonRepository.findByNameContainingIgnoreCaseAndTypesNameIgnoreCase(name.trim(), type.trim(), BY_ID);
        }
        if (hasName) return pokemonRepository.findByNameContainingIgnoreCase(name.trim(), BY_ID);
        if (hasType) return pokemonRepository.findByTypesNameIgnoreCase(type.trim(), BY_ID);
        return pokemonRepository.findAll(BY_ID);
    }

    public Pokemon findById(Integer id) {
        return pokemonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pokémon " + id + " não encontrado"));
    }

    /** Cadastra. Se o ID não vier no corpo, usa o próximo número livre (maior ID + 1). */
    public Pokemon create(Pokemon pokemon) {
        if (pokemon.getId() == null) {
            Pokemon last = pokemonRepository.findTopByOrderByIdDesc();
            pokemon.setId(last == null ? 1 : last.getId() + 1);
        } else if (pokemon.getId() < 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "O ID deve ser maior que zero");
        } else if (pokemonRepository.existsById(pokemon.getId())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Já existe um Pokémon com o ID " + pokemon.getId());
        }
        pokemon.setName(pokemon.getName().trim());
        pokemon.setTypes(resolveTypes(pokemon.getTypes()));
        return pokemonRepository.save(pokemon);
    }

    /** Atualiza nome, atributos e tipos. O ID é sempre o da URL. */
    public Pokemon update(Integer id, Pokemon data) {
        Pokemon existing = findById(id);
        existing.setName(data.getName().trim());
        existing.setStats(data.getStats());
        existing.setTypes(resolveTypes(data.getTypes()));
        return pokemonRepository.save(existing);
    }

    public void delete(Integer id) {
        if (!pokemonRepository.existsById(id)) {
            throw new ResourceNotFoundException("Pokémon " + id + " não encontrado");
        }
        pokemonRepository.deleteById(id);
    }

    /**
     * Confere os tipos enviados com a coleção "types" (aceita { id } ou { name })
     * e devolve sempre { id, name } com o nome oficial. Remove repetidos.
     */
    private List<TypeRef> resolveTypes(List<TypeRef> requested) {
        if (requested == null || requested.isEmpty()) return new ArrayList<>();
        Map<Integer, TypeRef> resolved = new LinkedHashMap<>();
        for (TypeRef ref : requested) {
            if (ref == null) continue;
            PokemonType type;
            if (ref.id() != null) {
                type = typeRepository.findById(ref.id())
                        .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "Tipo " + ref.id() + " não existe"));
            } else if (ref.name() != null && !ref.name().isBlank()) {
                type = typeRepository.findByNameIgnoreCase(ref.name().trim())
                        .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "Tipo \"" + ref.name() + "\" não existe"));
            } else {
                continue;
            }
            resolved.put(type.getId(), new TypeRef(type.getId(), type.getName()));
        }
        if (resolved.size() > 2) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Um Pokémon pode ter no máximo 2 tipos");
        }
        return new ArrayList<>(resolved.values());
    }
}
