# 💾 Pokédex Full Stack — React + Spring Boot + MongoDB

Atividade 04 — Desenvolvimento e Integração de Aplicações Web (PUC Minas).
Continuação da Atividade 03: a Pokédex em React + Vite deixou de ler o `pokedex-data.json` e passou a consumir uma **API REST em Spring Boot**, com os dados guardados no **MongoDB** (populado a partir do `Script_Pokedex.sql`).

**Autores:** Henrique Ignacio Ferreira Souza e João Pedro Oliveira Monteiro Moura

```text
Script_Pokedex.sql  →  MongoDB  →  Spring Boot REST API  →  React + Vite
```

## 📁 Estrutura

```text
pokedex/
├── frontend/            React + Vite (Pokédex da Atividade 03, agora integrada à API)
├── backend/             Spring Boot (Controller, Service, Repository, Model)
├── Script_Pokedex.sql   Fonte dos dados (fornecido pelo professor)
└── README.md
```

## ✅ Pré-requisitos

- **Java 21** ou mais recente
- **Maven** (ou uma IDE com Maven embutido, como IntelliJ IDEA ou VS Code com Extension Pack for Java)
- **Node.js 18+** e npm
- Um banco **MongoDB**: de preferência no **MongoDB Atlas** (gratuito) ou instalado localmente

## 🔐 1. Configurar o MongoDB

### MongoDB Atlas (recomendado)

1. Crie um cluster gratuito (M0) em <https://cloud.mongodb.com>.
2. Em **Database Access**, crie um usuário com senha.
3. Em **Network Access**, libere o seu IP (ou `0.0.0.0/0` só para testes).
4. Em **Connect → Drivers**, copie a connection string.
5. Na pasta `backend/`, copie o arquivo de exemplo e preencha com os seus dados:

```bash
cd backend
cp .env.example .env
```

```properties
MONGODB_URI=mongodb+srv://<usuario>:<senha>@<cluster>.mongodb.net/pokedex?retryWrites=true&w=majority
MONGODB_DATABASE=pokedex
```

> ⚠️ O `.env` está no `.gitignore`: **as credenciais não vão para o GitHub**. Só o `.env.example` (sem senha) é versionado.
> Também dá para definir `MONGODB_URI` como variável de ambiente do sistema ou na configuração de execução da IDE, em vez de usar o `.env`.

### MongoDB local

Sem `.env`, o backend usa `mongodb://localhost:27017/pokedex`. Basta ter o MongoDB rodando na máquina (ou via Docker: `docker run -d -p 27017:27017 mongo`).

## ☕ 2. Executar o backend

```bash
cd backend
mvn spring-boot:run
```

A API sobe em **http://localhost:8080**. Na primeira execução, se a coleção `pokemons` estiver vazia, o backend **lê o `Script_Pokedex.sql` e popula o MongoDB** automaticamente. No log aparece:

```text
MongoDB populado a partir do data/Script_Pokedex.sql: 151 Pokémon, 18 tipos, 12 treinadores
```

Nas execuções seguintes a importação é pulada, e os cadastros/edições feitos pela aplicação ficam salvos. Para apagar tudo e importar de novo, rode uma vez com `SEED_RESET=true` (no `.env` ou como variável de ambiente) e depois remova essa linha.

> Pela IDE: abra a pasta `backend/` como projeto Maven e execute a classe `PokedexApplication`.

## ⚛️ 3. Executar o frontend

Em outro terminal:

```bash
cd frontend
npm install
npm run dev
```

Abra **http://localhost:5173**. O frontend chama a API em `http://localhost:8080/api`; para mudar o endereço, copie `frontend/.env.example` para `frontend/.env` e altere `VITE_API_URL`.

## 🗄️ Modelagem no MongoDB

O script SQL tem 5 tabelas (`Pokemon`, `Types`, `Trainers`, `Rel_Pokemon_Type`, `Rel_Trainer_Pokemon`). No MongoDB elas viraram **3 coleções**:

| Coleção | Origem no SQL | Como ficou |
|---|---|---|
| `pokemons` | `Pokemon` + `Rel_Pokemon_Type` + `Types` | Os tipos ficam **embutidos** no documento do Pokémon (o "join" sai de graça na leitura) |
| `types` | `Types` | Lista de tipos, usada no filtro e para validar o cadastro |
| `trainers` | `Trainers` + `Rel_Trainer_Pokemon` | Os Pokémon de cada treinador viram uma lista de IDs (referência para `pokemons`) dentro de cada time |

Exemplo de documento da coleção `pokemons` (o número da Pokédex é o `_id`):

```json
{
  "_id": 25,
  "name": "Pikachu",
  "stats": { "hp": 35, "attack": 55, "defense": 40, "specialAttack": 50, "specialDefense": 50, "speed": 90 },
  "types": [ { "id": 5, "name": "Electric" } ]
}
```

Exemplo da coleção `trainers`:

```json
{
  "_id": 6,
  "name": "Koga",
  "badges": 5,
  "teams": [ { "label": "Time principal", "pokemonIds": [48, 48, 48, 49] } ]
}
```

A importação é feita pela classe `DataSeeder`, que usa o `SqlScriptParser` para ler os `INSERT INTO` do script (não é preciso MySQL). O arquivo `backend/src/main/resources/data/seed-extras.json` completa o que o script não tem e a Pokédex da Atividade 03 já usava: o tipo do **Mew** (que não está em `Rel_Pokemon_Type`) e as versões extras dos times de Ash, Brock e Misty.

## 🌐 Endpoints

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/pokemons` | Lista todos os Pokémon |
| `GET` | `/api/pokemons/{id}` | Busca um Pokémon pelo ID |
| `POST` | `/api/pokemons` | Cadastra um Pokémon |
| `PUT` | `/api/pokemons/{id}` | Atualiza um Pokémon |
| `DELETE` | `/api/pokemons/{id}` | Remove um Pokémon |
| `GET` | `/api/pokemons?name=pika` | *(opcional)* Busca por parte do nome |
| `GET` | `/api/pokemons?type=Fire` | *(opcional)* Consulta por tipo (pode combinar com `name`) |
| `GET` | `/api/pokemons/{id}/trainers` | *(opcional)* Treinadores que têm o Pokémon |
| `GET` | `/api/types` | Lista os tipos |
| `GET` | `/api/trainers` | Lista os treinadores |
| `GET` | `/api/trainers/{id}` | Busca um treinador |

### Corpo do `POST` / `PUT`

```json
{
  "id": 152,
  "name": "Chikorita",
  "stats": { "hp": 45, "attack": 49, "defense": 65, "specialAttack": 49, "specialDefense": 65, "speed": 45 },
  "types": [ { "id": 4 } ]
}
```

- No `POST`, o `id` é opcional: sem ele, a API usa o próximo número livre.
- Os tipos podem ser enviados por `id` ou por `name` (`{ "name": "Grass" }`); a API confere na coleção `types` e grava o nome oficial. Máximo de 2 tipos.
- Os atributos vão de 1 a 255.

### Respostas e erros

| Situação | Status |
|---|---|
| Cadastro feito | `201 Created` (com o header `Location`) |
| Exclusão feita | `204 No Content` |
| Pokémon não encontrado | `404 Not Found` |
| ID já existe no cadastro | `409 Conflict` |
| Dados inválidos (nome vazio, atributo fora da faixa, tipo inexistente…) | `400 Bad Request` |

Os erros vêm em JSON, por exemplo: `{ "status": 409, "error": "Conflict", "message": "Já existe um Pokémon com o ID 25" }`.

Os endpoints podem ser testados com Postman, Insomnia ou Thunder Client.

## ⚛️ Integração com o React

- `frontend/src/services/api.js`: funções que chamam a API com `fetch`.
- `frontend/src/hooks/usePokedexData.js`: carrega Pokémon, tipos e treinadores da API e faz o cadastro/edição/exclusão, atualizando a lista na tela com a resposta.
- `frontend/src/components/PokemonForm.jsx`: modal de cadastro e edição.
- Na tela: botão **"+ Cadastrar Pokémon"** ao lado da busca; nos detalhes de cada Pokémon, botões **"✎ Editar"** e **"🗑 Excluir"** (com confirmação).
- Enquanto os dados carregam aparece uma mensagem; se a API estiver fora do ar, aparece um aviso com o botão "Tentar de novo".

Pesquisa, filtro por tipo, detalhes e atributos continuam funcionando como na Atividade 03, agora sobre os dados vindos do MongoDB. As outras funcionalidades da Atividade 03 (times, comparação, evolução, cartas TCG etc.) foram mantidas; mais detalhes em `frontend/README.md`.

## ☕ Organização do backend

```text
backend/src/main/java/br/pucminas/pokedex/
├── PokedexApplication.java
├── controller/   PokemonController, TypeController, TrainerController
├── service/      PokemonService (regras e validação), TypeService, TrainerService
├── repository/   PokemonRepository, TypeRepository, TrainerRepository (Spring Data MongoDB)
├── model/        Pokemon, Stats, TypeRef, PokemonType, Trainer, Team
├── config/       CorsConfig (libera o Vite) e DataSeeder (importa o SQL)
├── seed/         SqlScriptParser (lê os INSERTs do script)
└── exception/    Exceções e GlobalExceptionHandler (respostas de erro em JSON)
```

Tecnologias: Spring Boot 3.5, Spring Web, Spring Data MongoDB e Bean Validation.
