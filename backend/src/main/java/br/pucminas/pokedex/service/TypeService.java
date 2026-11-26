package br.pucminas.pokedex.service;

import br.pucminas.pokedex.model.PokemonType;
import br.pucminas.pokedex.repository.TypeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TypeService {

    private final TypeRepository typeRepository;

    public TypeService(TypeRepository typeRepository) {
        this.typeRepository = typeRepository;
    }

    public List<PokemonType> findAll() {
        return typeRepository.findAll(Sort.by("id"));
    }
}
