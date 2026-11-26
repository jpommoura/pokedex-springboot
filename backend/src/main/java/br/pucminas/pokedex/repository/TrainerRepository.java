package br.pucminas.pokedex.repository;

import br.pucminas.pokedex.model.Trainer;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TrainerRepository extends MongoRepository<Trainer, Integer> {

    // Treinadores que têm o Pokémon em algum dos times (teams.pokemonIds contém o ID)
    List<Trainer> findByTeamsPokemonIds(Integer pokemonId);
}
