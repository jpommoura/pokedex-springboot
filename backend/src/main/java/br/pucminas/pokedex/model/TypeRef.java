package br.pucminas.pokedex.model;

/**
 * Tipo embutido no documento do Pokémon ({ id, name }).
 * Guardar o nome junto evita um "join" com a coleção types a cada leitura.
 */
public record TypeRef(Integer id, String name) {
}
