package br.pucminas.pokedex.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Atributos base do Pokémon (subdocumento embutido em "pokemons"). */
public record Stats(
        @NotNull @Min(1) @Max(255) Integer hp,
        @NotNull @Min(1) @Max(255) Integer attack,
        @NotNull @Min(1) @Max(255) Integer defense,
        @NotNull @Min(1) @Max(255) Integer specialAttack,
        @NotNull @Min(1) @Max(255) Integer specialDefense,
        @NotNull @Min(1) @Max(255) Integer speed) {
}
