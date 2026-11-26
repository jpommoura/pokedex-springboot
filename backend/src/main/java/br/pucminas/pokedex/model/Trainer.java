package br.pucminas.pokedex.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Documento da coleção "trainers". A tabela Rel_Trainer_Pokemon do script vira a lista
 * de IDs dentro de cada time (referência para a coleção pokemons).
 */
@Document(collection = "trainers")
public class Trainer {

    @Id
    private Integer id;
    private String name;
    private Integer badges;
    private List<Team> teams = new ArrayList<>();

    public Trainer() {
    }

    public Trainer(Integer id, String name, Integer badges, List<Team> teams) {
        this.id = id;
        this.name = name;
        this.badges = badges;
        this.teams = teams;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getBadges() { return badges; }
    public void setBadges(Integer badges) { this.badges = badges; }

    public List<Team> getTeams() { return teams; }
    public void setTeams(List<Team> teams) { this.teams = teams; }
}
