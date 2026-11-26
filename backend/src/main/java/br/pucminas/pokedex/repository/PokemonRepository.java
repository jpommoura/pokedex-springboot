package br.pucminas.pokedex.repository;

import br.pucminas.pokedex.model.Pokemon;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PokemonRepository extends MongoRepository<Pokemon, Integer> {

    // Busca por parte do nome, sem diferenciar maiúsculas (ex.: "pika" -> Pikachu)
    List<Pokemon> findByNameContainingIgnoreCase(String name, Sort sort);

    // Consulta no campo embutido types.name (ex.: "Fire")
    List<Pokemon> findByTypesNameIgnoreCase(String type, Sort sort);

    List<Pokemon> findByNameContainingIgnoreCaseAndTypesNameIgnoreCase(String name, String type, Sort sort);

    boolean existsByNameIgnoreCase(String name);

    Pokemon findTopByOrderByIdDesc();
}
