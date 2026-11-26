package br.pucminas.pokedex.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Documento da coleção "pokemons". O número da Pokédex é o próprio _id.
 *
 * <pre>
 * { "_id": 25, "name": "Pikachu",
 *   "stats": { "hp": 35, "attack": 55, ... },
 *   "types": [ { "id": 5, "name": "Electric" } ] }
 * </pre>
 */
@Document(collection = "pokemons")
public class Pokemon {

    @Id
    private Integer id;

    @NotBlank(message = "O nome é obrigatório")
    @Size(max = 30, message = "O nome pode ter no máximo 30 caracteres")
    @Indexed
    private String name;

    @NotNull(message = "Os atributos são obrigatórios")
    @Valid
    private Stats stats;

    @Size(max = 2, message = "Um Pokémon pode ter no máximo 2 tipos")
    private List<TypeRef> types = new ArrayList<>();

    public Pokemon() {
    }

    public Pokemon(Integer id, String name, Stats stats, List<TypeRef> types) {
        this.id = id;
        this.name = name;
        this.stats = stats;
        this.types = types;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Stats getStats() { return stats; }
    public void setStats(Stats stats) { this.stats = stats; }

    public List<TypeRef> getTypes() { return types; }
    public void setTypes(List<TypeRef> types) { this.types = types; }
}
