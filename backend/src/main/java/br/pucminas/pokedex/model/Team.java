package br.pucminas.pokedex.model;

import java.util.List;

/** Uma versão do time de um treinador (subdocumento de "trainers"). */
public record Team(String label, List<Integer> pokemonIds) {
}
