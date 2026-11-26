package br.pucminas.pokedex.config;

import br.pucminas.pokedex.model.Pokemon;
import br.pucminas.pokedex.model.PokemonType;
import br.pucminas.pokedex.model.Stats;
import br.pucminas.pokedex.model.Team;
import br.pucminas.pokedex.model.Trainer;
import br.pucminas.pokedex.model.TypeRef;
import br.pucminas.pokedex.repository.PokemonRepository;
import br.pucminas.pokedex.repository.TrainerRepository;
import br.pucminas.pokedex.repository.TypeRepository;
import br.pucminas.pokedex.seed.SqlScriptParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Popula o MongoDB a partir do Script_Pokedex.sql ao iniciar a aplicação.
 *
 * Conversão do modelo relacional para documentos:
 * - Pokemon + Rel_Pokemon_Type + Types -> coleção "pokemons" (tipos embutidos em cada documento)
 * - Types -> coleção "types"
 * - Trainers + Rel_Trainer_Pokemon -> coleção "trainers" (IDs dos Pokémon dentro de cada time)
 *
 * O arquivo seed-extras.json completa o que o script não tem (o tipo do Mew e as versões
 * extras dos times de Ash, Brock e Misty que a Pokédex já usava na Atividade 03).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String SQL_FILE = "data/Script_Pokedex.sql";
    private static final String EXTRAS_FILE = "data/seed-extras.json";
    private static final String DEFAULT_TEAM_LABEL = "Time principal";

    private final PokemonRepository pokemonRepository;
    private final TypeRepository typeRepository;
    private final TrainerRepository trainerRepository;
    private final ObjectMapper objectMapper;

    @Value("${pokedex.seed.enabled:true}")
    private boolean enabled;

    @Value("${pokedex.seed.reset:false}")
    private boolean reset;

    public DataSeeder(PokemonRepository pokemonRepository, TypeRepository typeRepository,
                      TrainerRepository trainerRepository, ObjectMapper objectMapper) {
        this.pokemonRepository = pokemonRepository;
        this.typeRepository = typeRepository;
        this.trainerRepository = trainerRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(String... args) throws IOException {
        if (!enabled) return;
        if (reset) {
            log.info("SEED_RESET=true: apagando as coleções pokemons, types e trainers");
            pokemonRepository.deleteAll();
            typeRepository.deleteAll();
            trainerRepository.deleteAll();
        } else if (pokemonRepository.count() > 0) {
            log.info("Banco já populado ({} Pokémon). Importação ignorada.", pokemonRepository.count());
            return;
        }

        Map<String, List<Map<String, String>>> tables = SqlScriptParser.parse(read(SQL_FILE));
        Extras extras = objectMapper.readValue(read(EXTRAS_FILE), Extras.class);

        List<PokemonType> types = rows(tables, "Types").stream()
                .map(r -> new PokemonType(integer(r, "ID_Type"), r.get("Type")))
                .toList();
        typeRepository.saveAll(types);
        Map<Integer, PokemonType> typeById = types.stream()
                .collect(Collectors.toMap(PokemonType::getId, Function.identity()));
        Map<String, PokemonType> typeByName = types.stream()
                .collect(Collectors.toMap(t -> t.getName().toLowerCase(), Function.identity()));

        // Rel_Pokemon_Type: ID do Pokémon -> tipos, na ordem do script
        Map<Integer, List<TypeRef>> typesOfPokemon = new LinkedHashMap<>();
        for (Map<String, String> r : rows(tables, "Rel_Pokemon_Type")) {
            PokemonType t = typeById.get(integer(r, "ID_Type"));
            typesOfPokemon.computeIfAbsent(integer(r, "ID_Pokemon"), k -> new ArrayList<>())
                    .add(new TypeRef(t.getId(), t.getName()));
        }
        // Pokémon sem tipo no script (o Mew) recebem o tipo definido no seed-extras.json
        extras.pokemonTypes().forEach((id, names) -> typesOfPokemon.computeIfAbsent(id, k -> names.stream()
                .map(n -> typeByName.get(n.toLowerCase()))
                .map(t -> new TypeRef(t.getId(), t.getName()))
                .collect(Collectors.toCollection(ArrayList::new))));

        List<Pokemon> pokemons = rows(tables, "Pokemon").stream()
                .map(r -> {
                    int id = integer(r, "ID_Pokemon");
                    Stats stats = new Stats(integer(r, "HP"), integer(r, "Attack"), integer(r, "Defense"),
                            integer(r, "Special_Attack"), integer(r, "Special_Defense"), integer(r, "Speed"));
                    return new Pokemon(id, r.get("Pokemon"), stats, typesOfPokemon.getOrDefault(id, new ArrayList<>()));
                })
                .toList();
        pokemonRepository.saveAll(pokemons);

        // Rel_Trainer_Pokemon: ID do treinador -> IDs dos Pokémon (pode repetir, ex.: 3 Venonat do Koga)
        Map<Integer, List<Integer>> pokemonOfTrainer = new LinkedHashMap<>();
        for (Map<String, String> r : rows(tables, "Rel_Trainer_Pokemon")) {
            pokemonOfTrainer.computeIfAbsent(integer(r, "ID_Trainer"), k -> new ArrayList<>())
                    .add(integer(r, "ID_Pokemon"));
        }
        List<Trainer> trainers = rows(tables, "Trainers").stream()
                .map(r -> {
                    int id = integer(r, "ID_Trainer");
                    List<Team> teams = extras.trainerTeams().containsKey(id)
                            ? extras.trainerTeams().get(id)
                            : List.of(new Team(DEFAULT_TEAM_LABEL, pokemonOfTrainer.getOrDefault(id, List.of())));
                    return new Trainer(id, r.get("Trainer"), integer(r, "Badges"), teams);
                })
                .toList();
        trainerRepository.saveAll(trainers);

        log.info("MongoDB populado a partir do {}: {} Pokémon, {} tipos, {} treinadores",
                SQL_FILE, pokemons.size(), types.size(), trainers.size());
    }

    private static List<Map<String, String>> rows(Map<String, List<Map<String, String>>> tables, String table) {
        List<Map<String, String>> rows = tables.get(table);
        if (rows == null) throw new IllegalStateException("Tabela " + table + " não encontrada no " + SQL_FILE);
        return rows;
    }

    private static Integer integer(Map<String, String> row, String column) {
        String value = row.get(column);
        return value == null ? null : Integer.valueOf(value.trim());
    }

    private static String read(String path) throws IOException {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Conteúdo do seed-extras.json. */
    public record Extras(Map<Integer, List<String>> pokemonTypes, Map<Integer, List<Team>> trainerTeams) {
        Extras {
            pokemonTypes = pokemonTypes == null ? Map.of() : pokemonTypes;
            trainerTeams = trainerTeams == null ? Map.of() : trainerTeams;
        }
    }
}
