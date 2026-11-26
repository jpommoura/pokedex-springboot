package br.pucminas.pokedex.service;

import br.pucminas.pokedex.exception.ResourceNotFoundException;
import br.pucminas.pokedex.model.Trainer;
import br.pucminas.pokedex.repository.TrainerRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TrainerService {

    private final TrainerRepository trainerRepository;

    public TrainerService(TrainerRepository trainerRepository) {
        this.trainerRepository = trainerRepository;
    }

    public List<Trainer> findAll() {
        return trainerRepository.findAll(Sort.by("id"));
    }

    public Trainer findById(Integer id) {
        return trainerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Treinador " + id + " não encontrado"));
    }

    public List<Trainer> findByPokemon(Integer pokemonId) {
        return trainerRepository.findByTeamsPokemonIds(pokemonId);
    }
}
