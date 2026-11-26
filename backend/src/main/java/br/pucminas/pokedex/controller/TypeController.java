package br.pucminas.pokedex.controller;

import br.pucminas.pokedex.model.PokemonType;
import br.pucminas.pokedex.service.TypeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/types")
public class TypeController {

    private final TypeService typeService;

    public TypeController(TypeService typeService) {
        this.typeService = typeService;
    }

    @GetMapping
    public List<PokemonType> findAll() {
        return typeService.findAll();
    }
}
