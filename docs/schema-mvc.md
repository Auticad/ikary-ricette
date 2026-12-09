# Schema MVC del progetto Ikary

Il progetto realizza l'esercizio "ricette dalla dispensa" come **API REST Spring Boot su due database**,
con un **frontend React** che la consuma. Tutto lo stack parte con `docker compose up --build`.

- **Model**: entity JPA, repository e service del backend (`backend/`).
- **Controller**: i `@RestController` del package `controller`, che rispondono in JSON.
- **View**: la rappresentazione JSON prodotta dai DTO, mostrata da un client esterno:
  - il **frontend React** (`frontend/`), servito da Nginx, che è la View principale;
  - la pagina storica `backend/fetch-ikary` (HTML + JavaScript), che React riproduce.

Il database **principale** (`ikary_db`) contiene i dati dell'esercizio. Il **secondario** (`altro_db`) è
una **copia di riserva in sola lettura**: se il principale non risponde (guasto reale o simulato) le
letture passano alla riserva e le scritture rispondono 503.

## Schema

```mermaid
flowchart TB
  subgraph VIEW["View - client"]
    subgraph FE["frontend React 19 + TypeScript (container frontend, Nginx :80)"]
      PG["pages/<br/>PantryPage, RecipesPage,<br/>RecipeDetailPage"]
      CMP["components/<br/>FailoverPanel, SuggestionCard,<br/>RecipeDetails, RecipeCard..."]
      HK["hooks/useApi<br/>loading, errore, lista vuota"]
      CL["api/client.ts<br/>fetch + VITE_API_URL<br/>legge X-Data-Source"]
    end
    NG["Nginx<br/>proxy /api/ → backend:8082"]
    V2["backend/fetch-ikary<br/>client storico HTML + JS"]
  end

  subgraph CTRL["Controller - package controller"]
    C1["CustomerController<br/>/api/customers"]
    C2["IngredientController<br/>/api/ingredients"]
    C3["RecipeController<br/>/api/recipes, /api/recipes/{id}"]
    C4["FailoverController<br/>/api/failover"]
    OR["OriginResponse<br/>intestazione X-Data-Source"]
  end

  subgraph SRV["Service - package service"]
    FR["FailoverReads<br/>letture: primario, poi riserva"]
    PH["PrimaryHealth<br/>stato del primario, simulazione"]
    S1["CustomerService<br/>IngredientService<br/>RecipeService"]
    S2["PantryService<br/>RecipeSuggestionService<br/>RecipeMatcher"]
    RS["ReserveReadService<br/>sola lettura"]
    NS["NoteService<br/>demo due database"]
  end

  subgraph MODEL["Model - accesso ai dati"]
    subgraph ENT["entity - condivise"]
      EN["Customer, Ingredient, Recipe,<br/>RecipeIngredient, RecipeInstruction"]
    end
    subgraph MP["Primario: ikary_db"]
      PR["primary.repository"]
    end
    subgraph MS["Riserva: altro_db"]
      SR["secondary.repository<br/>Reserve*Repository<br/>SecondaryNoteRepository"]
    end
  end

  subgraph CFG["Configurazione"]
    PROPS["DataSourcesProperties<br/>DB_* e DB2_*"]
    JPA["JpaSupport"]
    PC["PrimaryDataSourceConfig"]
    SC["SecondaryDataSourceConfig"]
    CORS["CorsConfig"]
  end
  RUN["runner<br/>ConnectionCheckRunner<br/>DataSeeder, CatalogSeeder"]
  DTO["dto<br/>RecipeSummaryDto, RecipeDetailDto,<br/>RecipeSuggestionDto...<br/>exception: ApiExceptionHandler"]

  PG --> CMP
  PG --> HK
  CMP --> HK
  HK --> CL
  CMP -->|"PUT dispensa,<br/>PUT simulazione"| CL
  CL -->|"HTTP + JSON<br/>stessa origine /api"| NG
  NG --> C1
  NG --> C2
  NG --> C3
  NG --> C4
  V2 -.->|"HTTP + JSON<br/>CORS, porta 8082"| C1

  C1 -->|"GET"| FR
  C2 -->|"GET"| FR
  C3 -->|"GET"| FR
  C1 -->|"POST, PUT"| S1
  C1 -->|"POST, PUT"| S2
  C1 -->|"requireWritable"| PH
  C4 --> PH
  C1 & C2 & C3 -.->|"ResponseEntity"| OR
  FR --> PH
  FR -->|"primario ok"| S1
  FR -->|"primario ok"| S2
  FR -->|"errore di connessione<br/>o guasto simulato"| RS
  S1 -.->|"restituisce"| DTO
  RS -.->|"restituisce"| DTO

  S1 -->|"primaryTransactionManager"| PR
  S2 -->|"primaryTransactionManager"| PR
  NS -->|"primaryTransactionManager"| PR
  NS -->|"secondaryTransactionManager"| SR
  RS -->|"secondaryTransactionManager<br/>readOnly"| SR
  PR --> EN
  SR --> EN

  PROPS --> PC
  PROPS --> SC
  JPA --> PC
  JPA --> SC
  PC -.->|"EMF, TxManager,<br/>EnableJpaRepositories"| MP
  SC -.->|"EMF, TxManager,<br/>EnableJpaRepositories"| MS
  RUN -.->|"seed su entrambi"| PC
  RUN -.->|"seed su entrambi"| SC
  CORS -.->|"serve solo ai client su altra origine<br/>espone X-Data-Source"| V2
```

## Corrispondenza strati ↔ cartelle

| Strato | Cartella | Responsabilità |
|---|---|---|
| View (pagine) | `frontend/src/pages/` | composizione della schermata, scelta dello stato da mostrare |
| View (componenti) | `frontend/src/components/` | elementi riutilizzabili: card, pannello failover, messaggi di stato |
| View (dati) | `frontend/src/hooks/`, `frontend/src/api/` | chiamate HTTP, tipi allineati ai DTO, stato loading/errore/vuoto |
| Controller | `backend/.../controller/` | mappatura HTTP → service, codici di stato, intestazione `X-Data-Source` |
| DTO | `backend/.../dto/` | contratto JSON tra backend e frontend (record Java ↔ interfacce TypeScript) |
| Service | `backend/.../service/` | regole di business, transazioni, failover |
| Repository | `backend/.../primary/repository/`, `.../secondary/repository/` | accesso ai dati, un package per database |
| Entity | `backend/.../entity/` | mappatura delle tabelle, condivisa dai due database (vedi [er-database.md](er-database.md)) |
| Configurazione | `backend/.../config/` | DataSource, EntityManagerFactory e TransactionManager per database, CORS |

## Contratto DTO ↔ TypeScript

| DTO Java (backend) | Interfaccia TypeScript (frontend) | Endpoint |
|---|---|---|
| `RecipeSummaryDto` | `RecipeSummary` (`api/recipes.ts`) | `GET /api/recipes` |
| `RecipeDetailDto` | `RecipeDetail` (`api/recipes.ts`) | `GET /api/recipes/{id}` |
| `CustomerDto` | `Customer` (`api/pantry.ts`) | `GET /api/customers` |
| `IngredientDto` | `Ingredient` (`api/pantry.ts`) | `GET /api/ingredients`, `GET/PUT .../pantry` |
| `RecipeSuggestionDto` | `RecipeSuggestion` (`api/pantry.ts`) | `GET /api/customers/{id}/recipe-suggestions` |
| `FailoverStatusDto` | `FailoverStatus` (`api/pantry.ts`) | `GET /api/failover`, `PUT /api/failover/simulation` |

Se si cambia un record Java, l'interfaccia TypeScript corrispondente va aggiornata a mano: nessun
generatore di codice li tiene allineati.

## Limiti

- La riserva è una copia indipendente (riempita dal seed), **non una replica**: clienti e dispense
  creati dopo l'avvio esistono solo sul primario.
- Entrambi i database devono essere raggiungibili **all'avvio**, perché il pool Hikari si ferma subito
  se non si collega. Il failover copre solo i guasti durante l'esecuzione.
- Con `docker compose` primario e riserva stanno sullo **stesso server MySQL**: il failover si dimostra
  con il simulatore (`PUT /api/failover/simulation`), non spegnendo un container. Per un guasto
  "fisico" servirebbe un secondo servizio MySQL.
- Le due transazioni (primario e riserva) sono indipendenti: non c'è atomicità tra i database (servirebbe
  XA/JTA).
