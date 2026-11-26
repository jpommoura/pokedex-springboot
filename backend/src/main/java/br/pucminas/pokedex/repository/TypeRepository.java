package br.pucminas.pokedex.repository;

import br.pucminas.pokedex.model.PokemonType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface TypeRepository extends MongoRepository<PokemonType, Integer> {

    Optional<PokemonType> findByNameIgnoreCase(String name);
}
