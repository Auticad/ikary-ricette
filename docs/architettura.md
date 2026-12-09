# Architettura

## Panoramica

| Componente | Tecnologia | Cartella | Container | Porta sul PC |
|---|---|---|---|---|
| Frontend | React 19 + TypeScript 7 + Vite 8, react-router 8 | `frontend/` | `frontend` (Nginx) | 3000 (`FRONTEND_HOST_PORT`) |
| Backend | Spring Boot 4.1, Java 21, Spring Data JPA, HikariCP | `backend/` | `backend` | 8082 |
| Database | MySQL 9: `ikary_db` (primario) + `altro_db` (riserva) | – | `mysql_9` | 3307 (`MYSQL_HOST_PORT`) |

```mermaid
flowchart LR
  B["Browser"] -->|"http://localhost:3000"| N
  subgraph DOCKER["docker compose - rete ikary-ricette_default"]
    N["frontend<br/>Nginx :80<br/>file statici React"] -->|"/api/* → http://backend:8082"| S["backend<br/>Spring Boot :8082"]
    S -->|"JDBC HikariPool-Primary<br/>utente ikary"| P[("mysql_9<br/>ikary_db")]
    S -->|"JDBC HikariPool-Secondary<br/>utente root, sola lettura"| R[("mysql_9<br/>altro_db")]
  end
```

Scelte principali:

- **Il browser non vede mai il backend direttamente.** Il bundle React chiama `/api/...` sulla
  **stessa origine** (`VITE_API_URL=/api`) e Nginx inoltra a `backend:8082`. Quindi niente CORS e
  niente `localhost` scritto nel codice: lo stesso bundle funziona su qualsiasi host.
- **Il frontend non parla con MySQL.** Solo il backend ha le credenziali JDBC.
- **Due database, un solo server in Docker.** `ikary_db` e `altro_db` stanno nello stesso container
  MySQL. Il backend li tratta come due DataSource distinti, ciascuno con la sua `EntityManagerFactory`
  e il suo `TransactionManager`.

## Flusso di una lettura con failover

```mermaid
sequenceDiagram
  autonumber
  participant UI as React (useApi)
  participant NG as Nginx
  participant RC as RecipeController
  participant FR as FailoverReads
  participant PH as PrimaryHealth
  participant RSV as RecipeService (primario)
  participant RES as ReserveReadService (riserva)

  UI->>NG: GET /api/recipes
  NG->>RC: GET /api/recipes
  RC->>FR: recipes()
  FR->>PH: isUsable()?
  alt primario utilizzabile
    FR->>RSV: findAll()
    alt risposta ok
      RSV-->>FR: lista RecipeSummaryDto
      FR->>PH: markRecovered()
      FR-->>RC: ReadResult(data, PRIMARY)
    else errore di connessione
      RSV--xFR: CannotCreateTransactionException
      FR->>PH: markFailure() (cooldown 10 s)
      FR->>RES: recipes()
      RES-->>FR: lista RecipeSummaryDto
      FR-->>RC: ReadResult(data, RESERVE)
    end
  else guasto simulato o cooldown attivo
    FR->>RES: recipes()
    RES-->>FR: lista RecipeSummaryDto
    FR-->>RC: ReadResult(data, RESERVE)
  end
  RC-->>NG: 200 + X-Data-Source
  NG-->>UI: 200 + X-Data-Source
  UI->>UI: stato "success" o "empty", aggiorna il badge
```

Punti chiave:

- `FailoverReads` **non** è transazionale di proposito. Se il primario è giù l'errore nasce quando si
  apre la transazione, cioè fuori dal metodo del service: per intercettarlo bisogna stare un livello
  sopra.
- Gli errori "di dominio" (`NotFoundException`) **non** attivano la riserva: un 404 è una risposta
  corretta, non un guasto.
- `isConnectionProblem()` risale la catena delle cause cercando eccezioni di connessione
  (`CannotCreateTransactionException`, `SQLTransientConnectionException`...).

## Flusso di una scrittura

```mermaid
sequenceDiagram
  participant UI as PantryPage
  participant CC as CustomerController
  participant PH as PrimaryHealth
  participant PS as PantryService

  UI->>CC: PUT /api/customers/1/pantry {ingredientIds}
  CC->>PH: requireWritable()
  alt primario utilizzabile
    CC->>PS: replacePantry(1, ids)
    PS-->>CC: lista Ingredient
    CC-->>UI: 200
    UI->>UI: ricarica i suggerimenti
  else primario non disponibile
    PH--xCC: ServiceUnavailableException
    CC-->>UI: 503 ProblemDetail
    UI->>UI: avviso "dispensa NON salvata", ricarica comunque i suggerimenti
  end
```

Le scritture non passano mai dalla riserva: è una copia indipendente e scriverci creerebbe dati che
il primario non conosce.

## Avvio del backend

1. `DataSourcesProperties` lega `spring.datasource.primary` e `secondary` da `application.yml`.
   Le variabili d'ambiente `DB_*` e `DB2_*` hanno la precedenza sui valori predefiniti.
2. `PrimaryDataSourceConfig` e `SecondaryDataSourceConfig` creano un pool Hikari ciascuno. Se un
   database non risponde **l'avvio fallisce**.
3. Hibernate crea o aggiorna le tabelle in entrambi i database (`ddl-auto: update`).
4. `ConnectionCheckRunner` scrive nel log database, utente e porta di ciascun pool.
5. `DataSeeder` carica il catalogo (`CatalogSeeder`) prima nel primario, poi nella riserva. Se la
   riserva fallisce scrive un warning e l'app parte comunque.

Log atteso in Docker:

```text
[PRIMARY] pool=HikariPool-Primary database=ikary_db utente=ikary@% porta=3306
[SECONDARY] pool=HikariPool-Secondary database=altro_db utente=root@% porta=3306
DataSeeder [primario]: aggiunte 9 ricette, 29 ingredienti coinvolti
DataSeeder [riserva]: aggiunte 9 ricette, 29 ingredienti coinvolti
```

## Documenti collegati

- [schema-mvc.md](schema-mvc.md): strati MVC e classi
- [er-database.md](er-database.md): tabelle e relazioni
- [api-rest.md](api-rest.md): endpoint
- [frontend.md](frontend.md): struttura del frontend React
- [docker.md](docker.md): avvio e configurazione dei container
