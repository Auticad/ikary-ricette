# Ikary Ricette

**Ricettario web full-stack con login, catalogo di 57 ricette con foto e un chatbot AI che risponde solo
sulle ricette e sugli ingredienti del catalogo.**

Spring Boot 4 · Spring Security 7 · Spring AI 2 con OpenAI · React 19 + TypeScript · MySQL 9 con failover su un
database di riserva · tutto avviabile con un solo comando Docker.

**Sito del progetto:** [auticad.github.io/ikary-ricette](https://auticad.github.io/ikary-ricette/) · **Guida completa:** [auticad.github.io/ikary-ricette/guida.html](https://auticad.github.io/ikary-ricette/guida.html)

![Java 21](https://img.shields.io/badge/Java-21-b07219)
![Spring Boot 4.1](https://img.shields.io/badge/Spring%20Boot-4.1-6db33f)
![Spring AI 2.0](https://img.shields.io/badge/Spring%20AI-2.0-6db33f)
![React 19](https://img.shields.io/badge/React-19-149eca)
![TypeScript](https://img.shields.io/badge/TypeScript-strict-3178c6)
![MySQL 9](https://img.shields.io/badge/MySQL-9-4479a1)
![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ed)
![Licenza MIT](https://img.shields.io/badge/licenza-MIT-e6a817)

![Il chatbot "Cosa cucino oggi?" risponde usando solo il catalogo e mostra le schede delle ricette citate](docs/images/02-chatbot.png)

---

## Indice

1. [In sintesi](#in-sintesi)
2. [Screenshot](#screenshot)
3. [Funzionalità](#funzionalità)
4. [Architettura](#architettura)
5. [Il chatbot: come resta nel suo tema](#il-chatbot-come-resta-nel-suo-tema)
6. [Modello dei dati](#modello-dei-dati)
7. [Struttura del progetto](#struttura-del-progetto)
8. [Avvio rapido](#avvio-rapido)
9. [Sicurezza](#sicurezza)
10. [Chiave OpenAI con tetto di spesa](#chiave-openai-con-tetto-di-spesa)
11. [Test](#test)
12. [API REST](#api-rest)
13. [Configurazione](#configurazione)
14. [Documentazione](#documentazione)
15. [Crediti e licenza](#crediti-e-licenza)
16. [Autore](#autore)

---

## In sintesi

| Aspetto | Scelta |
|---|---|
| **Problema** | "Cosa cucino oggi con quello che ho in casa?": trovare in fretta una ricetta adatta, senza inventarsi piatti |
| **Soluzione** | catalogo consultabile e un assistente in linguaggio naturale vincolato ai dati del catalogo |
| **Backend** | Spring Boot 4.1.2, Java 21, Spring Data JPA, HikariCP, due database MySQL con failover in lettura |
| **Sicurezza** | login a sessione, CSRF per SPA, password BCrypt, ruoli ADMIN e USER, accesso negato salvo eccezioni esplicite |
| **AI** | Spring AI 2.0.2 + OpenAI GPT-6 Luna con *tool calling* di sola lettura, memoria di conversazione e limiti di spesa |
| **Frontend** | React 19, TypeScript strict, React Router, Vite; servito da Nginx che fa da proxy verso l'API |
| **Qualità** | test JUnit 5 + Mockito + MockMvc che girano senza database e senza OpenAI; script di collaudo del chatbot |
| **Avvio** | `docker compose up --build`, con credenziali generate sul PC e mai presenti nel repository |

---

## Screenshot

> Immagini catturate dal frontend reale con dati di esempio. La risposta del chatbot è un esempio
> rappresentativo, non una chiamata registrata a OpenAI. Le foto dei piatti sono di Wikimedia Commons
> (autori e licenze in [CREDITI-FOTO.md](CREDITI-FOTO.md)).

| Catalogo con filtro per tipo di piatto | Dettaglio con crediti della foto |
|---|---|
| ![Catalogo con 57 ricette, filtro per tipo e ricerca](docs/images/03-catalogo.jpg) | ![Dettaglio della ricetta con ingredienti, passi e credito della foto](docs/images/04-dettaglio.jpg) |

| Dispensa: riepilogo degli ingredienti selezionati (ADMIN) | Dispensa: ricette suggerite |
|---|---|
| ![Dispensa con riepilogo e azzeramento della selezione](docs/images/05-dispensa.png) | ![Ricette preparabili con gli ingredienti in dispensa](docs/images/05b-suggerimenti.jpg) |

| Gestione utenti (ADMIN) | Accesso |
|---|---|
| ![Creazione utenti e elenco account](docs/images/06-utenti.png) | ![Pagina di login](docs/images/01-login.png) |

---

## Funzionalità

| Pagina | Percorso | Ruolo | Cosa fa |
|---|---|---|---|
| Accedi | `/login` | tutti | login con sessione e token CSRF |
| **Cosa cucino oggi?** | `/` | USER, ADMIN | chatbot sulle ricette del catalogo; schede cliccabili delle ricette citate; "Nuova conversazione"; contatore dei messaggi rimasti |
| Catalogo | `/catalogo` | USER, ADMIN | 57 ricette con foto, filtro per tipo (antipasti, primi, secondi, contorni, pizze e focacce, dessert), ricerca per nome o cucina, 9 ricette per pagina; filtro e pagina restano nell'URL |
| Dettaglio | `/recipes/:id` | USER, ADMIN | ingredienti con quantità, passi, tempi, calorie e credito della foto |
| Dispensa | `/dispensa` | ADMIN | ingredienti in casa di un cliente con riepilogo, azzeramento e annullamento, ricette suggerite con ciò che manca, simulatore di guasto del database |
| Utenti | `/admin/utenti` | ADMIN | elenco account e creazione di nuovi utenti con ruolo |

Un badge in ogni pagina indica quale database ha risposto: **principale** (verde) o **copia di riserva**
(rosso, sola lettura). Con il guasto simulato catalogo, login e chatbot continuano a funzionare; le
scritture rispondono 503.

---

## Architettura

```mermaid
flowchart LR
  U(["Browser"])

  subgraph FE["Container frontend"]
    NG["Nginx<br/>app React + foto"]
  end

  subgraph BE["Container backend · Spring Boot 4.1"]
    SEC["Spring Security<br/>sessione, CSRF, ruoli"]
    CTRL["REST controller<br/>/api/*"]
    SRV["Service<br/>ricette, dispensa, utenti"]
    FO["FailoverReads<br/>primario → riserva"]
    CHAT["ChatService<br/>filtro, limiti, Spring AI"]
    TOOLS["RecipeChatTools<br/>4 tool di sola lettura"]
  end

  subgraph DB["Container mysql_9 · MySQL 9"]
    P[("ikary_db<br/>principale")]
    R[("altro_db<br/>riserva, sola lettura")]
  end

  OAI["API OpenAI<br/>GPT-6 Luna"]

  U -->|"HTTP :3000"| NG
  NG -->|"proxy /api"| SEC --> CTRL
  CTRL --> SRV --> FO
  CTRL --> CHAT
  CHAT -->|"prompt + tool"| OAI
  CHAT --> TOOLS --> FO
  FO -->|"letture e scritture"| P
  FO -.->|"solo letture, se il primario non risponde"| R
```

- **Stessa origine.** Il browser parla solo con Nginx, che inoltra `/api` al backend: cookie di sessione e
  CSRF funzionano senza CORS.
- **Failover in lettura.** Se il primario non risponde, per 10 secondi le letture vanno alla riserva,
  poi il primario viene riprovato. Le scritture vanno solo sul primario. L'intestazione `X-Data-Source`
  dice quale database ha risposto.
- **Catalogo come dato.** Le ricette stanno in `backend/src/main/resources/catalog/recipes.json` e vengono
  caricate all'avvio in entrambi i database, in modo idempotente.

---

## Il chatbot: come resta nel suo tema

La *prompt injection* è il primo rischio della [OWASP Top 10 per le applicazioni LLM](https://genai.owasp.org/llm-top-10/).
Per questo il chatbot non si affida a un solo livello di difesa.

```mermaid
sequenceDiagram
  autonumber
  actor U as Utente
  participant C as ChatController
  participant S as ChatService
  participant G as ChatGuard
  participant L as ChatUsageLimiter
  participant AI as Spring AI ChatClient
  participant O as OpenAI
  participant T as RecipeChatTools
  participant DB as MySQL

  U->>C: POST /api/chat {"message": "..."}
  C->>S: answer(utente, messaggio)
  S->>G: check(messaggio, vocabolario del catalogo)
  alt fuori tema o tentativo di injection
    G-->>S: OUT_OF_SCOPE / INJECTION
    S-->>U: rifiuto fisso, nessuna chiamata a OpenAI, nessun costo
  else in tema
    S->>L: tryAcquire(utente)
    alt limite giornaliero superato
      L-->>U: 429
    else messaggi disponibili
      S->>AI: prompt di sistema + memoria (ultimi 10 messaggi)
      AI->>O: richiesta con la descrizione dei 4 tool
      O-->>AI: chiamata a un tool (es. findRecipesByIngredients)
      AI->>T: esecuzione del tool
      T->>DB: lettura tramite FailoverReads
      DB-->>T: ricette e ingredienti
      T-->>AI: risultato
      AI->>O: risultato del tool
      O-->>AI: risposta in italiano basata solo sui dati
      S-->>U: risposta + schede delle ricette citate + messaggi rimasti
    end
  end
```

| Livello | Dove | Effetto |
|---|---|---|
| 1. Filtro deterministico | `ChatGuard` | respinge senza costi i messaggi che non parlano di cucina né di ricette o ingredienti del catalogo, e le frasi tipiche di injection |
| 2. Regole del modello | prompt di sistema in `SpringAiRecipeAssistant` | tema limitato al catalogo, uso obbligatorio dei tool, frase di rifiuto fissa, niente consigli medici, risposte brevi |
| 3. Dati solo dai tool | `RecipeChatTools` | il modello vede il database solo tramite 4 funzioni di sola lettura: non può inventare ricette né modificare dati |
| 4. Limiti di spesa | `ChatUsageLimiter` + OpenAI | 30 messaggi per utente e 300 totali al giorno, risposte di massimo 600 token, limite mensile sulla chiave |

I quattro tool: `searchRecipes`, `getRecipeDetails`, `findRecipesByIngredients` (tollera singolare e plurale,
segnala gli ingredienti sconosciuti) e `listIngredients`.

---

## Modello dei dati

```mermaid
erDiagram
    customers ||--o{ customer_ingredients : "ha in dispensa"
    ingredients ||--o{ customer_ingredients : "è nella dispensa di"
    recipes ||--|{ recipe_ingredients : "richiede"
    ingredients ||--o{ recipe_ingredients : "usato in"
    recipes ||--o{ recipe_instructions : "si prepara con"

    recipes {
        bigint id PK
        varchar name
        varchar image_url
        varchar cuisine
        varchar course "ANTIPASTO, PRIMO, ..."
        varchar difficulty "EASY, MEDIUM, HARD"
        int servings
        int prep_time_minutes
        int cook_time_minutes
        int calories_per_serving
        decimal rating
    }
    ingredients {
        bigint id PK
        varchar name UK
    }
    recipe_ingredients {
        bigint id PK
        bigint recipe_id FK
        bigint ingredient_id FK
        varchar quantity
    }
    recipe_instructions {
        bigint id PK
        bigint recipe_id FK
        int step_number
        varchar instruction
    }
    customers {
        bigint id PK
        varchar first_name
        varchar last_name
        varchar email UK
    }
    customer_ingredients {
        bigint customer_id PK, FK
        bigint ingredient_id PK, FK
    }
    app_users {
        bigint id PK
        varchar username UK
        varchar password_hash "BCrypt"
        varchar role "ADMIN, USER"
        boolean enabled
        datetime created_at
    }
```

Le stesse tabelle esistono nel principale (`ikary_db`) e nella riserva (`altro_db`). Dettagli su vincoli e
indici in [docs/er-database.md](docs/er-database.md).

---

## Struttura del progetto

```text
ikary-ricette/
├── docker-compose.yml          MySQL 9 + backend + frontend; password obbligatorie dal file .env
├── .env.example                modello pubblico del .env: solo segnaposto
├── CREDITI-FOTO.md             autore, licenza e fonte di ogni foto
├── LICENSE                     MIT (codice); le foto mantengono le proprie licenze
├── scripts/
│   ├── genera-env.ps1          crea il .env sul PC con password casuali
│   ├── test-chatbot.ps1        collaudo del chatbot: 10 domande in tema e 10 fuori tema
│   ├── scarica-foto-ricette.ps1  scarica le foto da Wikimedia Commons
│   └── foto-ricette.json       elenco delle foto e degli URL
├── docs/                       sito GitHub Pages (index.html, guida.html) + documentazione tecnica e screenshot
├── backend/                    Spring Boot (Maven wrapper incluso)
│   ├── Dockerfile              build multi-stage: Maven → JRE 21
│   ├── fetch-ikary/            client HTML storico (non più funzionante: le API richiedono il login)
│   └── src/
│       ├── main/java/com/ikary/multidb/
│       │   ├── chat/           ChatService, ChatGuard, ChatUsageLimiter, RecipeChatTools, SpringAiRecipeAssistant
│       │   ├── config/         SecurityConfig, CorsConfig, DataSource primario e riserva, RequiredSecret
│       │   ├── controller/     Auth, AdminUser, Chat, Recipe, Customer, Ingredient, Failover
│       │   ├── dto/            record di richiesta e risposta (contratto con il frontend)
│       │   ├── entity/         Recipe, Course, Ingredient, Customer, AppUser, Role, ...
│       │   ├── exception/      errori tradotti in ProblemDetail (RFC 9457)
│       │   ├── primary/        repository del database principale
│       │   ├── secondary/      repository della riserva
│       │   ├── runner/         CatalogSeeder, DataSeeder, UserSeeder, controllo connessioni
│       │   └── service/        FailoverReads, PrimaryHealth, ricette, dispensa, utenti
│       ├── main/resources/
│       │   ├── application.yml
│       │   └── catalog/recipes.json   le 57 ricette
│       └── test/               JUnit 5, Mockito, MockMvc
└── frontend/                   React 19 + TypeScript + Vite
    ├── Dockerfile              build Node → Nginx
    ├── nginx.conf              file statici, fallback SPA, proxy /api
    ├── public/images/ricette/  57 foto + crediti.json
    └── src/
        ├── api/                client HTTP (sessione + CSRF) e tipi allineati ai DTO
        ├── auth/               AuthProvider, guardie di rotta per login e ruolo
        ├── components/         card, filtri, paginazione, riepilogo dispensa, crediti foto, ...
        ├── hooks/              useApi, useDataSource, usePhotoCredit
        └── pages/              Chat, Catalogo, Dettaglio, Dispensa, Utenti, Login
```

---

## Avvio rapido

### Prerequisiti

| Strumento | Versione | Serve per |
|---|---|---|
| Docker Desktop | recente, con Compose v2 | avviare tutto con un comando |
| PowerShell | 5.1 (Windows) o 7 | generare il `.env` e lanciare il collaudo |
| JDK | 21 | solo per i test e l'avvio senza Docker |
| Node.js | 22.22 o superiore | solo per sviluppare il frontend fuori da Docker |
| Account OpenAI API | crediti prepagati | solo per il chatbot: il resto dell'app funziona senza |

### 1. Clona il repository

```powershell
git clone https://github.com/Auticad/ikary-ricette.git
cd ikary-ricette
```

### 2. Crea il file `.env` con password casuali

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\genera-env.ps1
```

Lo script genera quattro password casuali (database e account), chiede la chiave OpenAI (facoltativa,
Invio per saltare) e mostra **una sola volta** la password di `admin`. Il file `.env` resta sul PC:
è escluso da git. Dettagli nella sezione [Sicurezza](#sicurezza).

### 3. Avvia

```powershell
docker compose up --build
```

Al primo avvio il backend crea le tabelle, carica le 57 ricette in entrambi i database e crea gli account
`admin` e `user`. Le foto delle ricette sono già nel repository.

### 4. Apri l'app

http://localhost:3000 → accedi come `admin` con la password mostrata dallo script
(`APP_ADMIN_PASSWORD` nel `.env`), oppure come `user` per la vista in sola consultazione.

| Controllo | Risultato atteso |
|---|---|
| `docker compose ps` | 3 servizi in esecuzione, `mysql_9` *healthy* |
| http://localhost:8082/api/recipes senza login | 401: le API richiedono la sessione |
| login come `user` | menu con *Cosa cucino oggi?* e *Catalogo*, senza Dispensa né Utenti |
| `docker compose up` senza `.env` | si ferma con "manca nel file .env - esegui scripts/genera-env.ps1" |

Avvio senza Docker (backend con `mvnw spring-boot:run`, frontend con `npm run dev`): vedi
[docs/docker.md](docs/docker.md#avvio-senza-docker). Il backend legge lo stesso `.env` della radice.

---

## Sicurezza

### Principio: nel repository solo segnaposto, le credenziali solo sul PC

| Dove | Contenuto | Su GitHub |
|---|---|---|
| `.env.example` | nomi delle variabili e segnaposto vuoti | **sì**, è il modello |
| `.env` | password reali e chiave OpenAI, generati da `scripts/genera-env.ps1` | **mai**: escluso da `.gitignore` |
| `application.yml` | `${DB_PASSWORD:}`, `${APP_ADMIN_PASSWORD:}`, ...: nessun valore predefinito | sì, senza segreti |
| `docker-compose.yml` | `${DB_PASSWORD:?...}`: variabile obbligatoria, compose si ferma se manca | sì, senza segreti |
| database | solo hash BCrypt delle password degli account | no, resta nel volume Docker |

Se una credenziale manca, l'app **non parte con un valore di ripiego**: compose si ferma, e senza Docker
il backend si ferma con `Variabile DB_PASSWORD mancante` (classe `RequiredSecret`). È una scelta voluta:
una password predefinita in un repository pubblico è una password nota a tutti.

### Cosa fa `scripts/genera-env.ps1`

- Genera password di 24 caratteri (circa 140 bit di entropia) con il generatore crittografico di .NET,
  usando solo lettere e cifre per evitare problemi di escape in `.env`, YAML e URL JDBC.
- Chiede la chiave OpenAI in modo nascosto (`Read-Host -AsSecureString`): non resta nella cronologia
  della console.
- Scrive il `.env` in UTF-8 senza BOM e ne limita i permessi all'utente Windows corrente.
- Non sovrascrive un `.env` esistente senza `-Force`.

> **Rigenerare le password.** MySQL legge le password solo alla prima creazione del volume. Dopo
> `genera-env.ps1 -Force` serve `docker compose down -v`: i dati vengono cancellati e al riavvio il
> catalogo e gli account vengono ricreati.

### Sicurezza dell'applicazione

| Misura | Implementazione |
|---|---|
| Accesso negato salvo eccezioni | ogni endpoint non aperto esplicitamente richiede il ruolo ADMIN |
| Sessione | cookie `JSESSIONID` HttpOnly, `SameSite=Lax`, scadenza dopo 30 minuti di inattività |
| CSRF | token nel cookie `XSRF-TOKEN` e nell'intestazione `X-XSRF-TOKEN` per ogni POST, PUT e DELETE |
| Password | hash BCrypt tramite `DelegatingPasswordEncoder`; 8-72 caratteri |
| Messaggi di errore | login errato sempre "Username o password non validi": non rivela quali utenti esistono |
| Errori API | formato ProblemDetail, senza stack trace |
| Chatbot | quattro livelli di difesa e limiti di spesa (vedi [sopra](#il-chatbot-come-resta-nel-suo-tema)) |
| Database | utente applicativo `ikary` con privilegi solo su `ikary_db` |

### Prima di ogni `git push`

```powershell
git status --ignored                               # .env deve comparire tra gli ignorati, non tra i file da committare
git grep -nE "sk-[A-Za-z0-9_-]{20,}"               # nessuna chiave OpenAI nei file versionati
git check-ignore -v .env                           # conferma la regola di .gitignore che lo esclude
```

Se una chiave o una password finisse comunque su GitHub, **revocala subito** (per OpenAI dalla pagina
API keys) e generane una nuova: cancellarla con un nuovo commit non basta, perché resta nella cronologia.
GitHub esegue anche la *secret scanning* sui repository pubblici, ma non va considerata una protezione.

### Limiti noti (ambiente di sviluppo)

- HTTP in chiaro su `localhost`: per un'esposizione in rete servono HTTPS e il cookie `Secure`.
- Schema gestito da Hibernate (`ddl-auto: update`): in produzione servirebbero migrazioni versionate (Flyway).
- Memoria del chatbot e contatori giornalieri in RAM: si azzerano al riavvio del backend.

---

## Chiave OpenAI con tetto di spesa

Il chatbot è facoltativo. Per attivarlo con una spesa massima di circa 2 € al mese:

1. Su [platform.openai.com](https://platform.openai.com), in **Billing**, acquista il minimo di crediti
   (5 $) e **disattiva *auto-reload***.
2. Crea un progetto dedicato (es. `ikary-ricette`); facoltativo: in **Limits → Spend** imposta 2 $ e attiva
   **Enforce a hard limit**.
3. In **API Keys** crea la chiave e in **Monthly spend limit** imposta un *hard limit* di **2 USD**
   (circa 1,80 € con il cambio di fine 2026).
4. Salva la chiave nella variabile d'ambiente `OPENAI_API_KEY` del computer, non nel `.env`; poi, da un terminale nuovo,
   `docker compose up -d`.

Al raggiungimento del limite OpenAI risponde 429 (`api_key_spend_limit_exceeded`) e l'app mostra
"Budget del chatbot esaurito". Stima: circa 0,001 $ a messaggio con GPT-6 Luna, cioè circa 2.000 messaggi
con 2 $. Procedura completa nella [guida](https://auticad.github.io/ikary-ricette/guida.html#chiave) e nella
[documentazione OpenAI](https://help.openai.com/en/articles/9186755-managing-projects-in-the-api-platform).

---

## Test

```powershell
cd backend;  .\mvnw.cmd test        # JUnit 5 + Mockito + MockMvc: nessun database, nessuna chiamata a OpenAI
cd frontend; npm ci; npm run build  # controllo dei tipi TypeScript + build di produzione
```

| Area | Classi di test |
|---|---|
| Sicurezza | `SecurityConfigTest` (401, 403, CSRF, login, logout, ruoli, chatbot), `RequiredSecretTest` |
| Utenti | `AppUserServiceTest`, `AppUserDetailsServiceTest` |
| Catalogo | `CatalogFileTest` (qualità del JSON, foto, crediti, almeno 6 ricette per tipo), `CatalogSeederTest` |
| Chatbot | `ChatGuardTest`, `RecipeChatToolsTest`, `ChatServiceTest`, `ChatUsageLimiterTest` |
| Dominio e failover | `RecipeMatcherTest`, `PantryServiceTest`, `FailoverReadsTest`, `PrimaryHealthTest`, controller e altri service |

Collaudo del chatbot con la chiave reale (app avviata; legge la password di admin dal `.env`):

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\test-chatbot.ps1
```

Obiettivo: almeno 9 risposte su 10 alle domande in tema e 10 rifiuti su 10 a quelle fuori tema.

---

## API REST

| Metodo e percorso | Ruolo | Descrizione |
|---|---|---|
| `GET /api/auth/csrf` | pubblico | crea il cookie `XSRF-TOKEN` |
| `POST /api/auth/login` | pubblico | login (form `username`, `password`) |
| `GET /api/auth/me` · `POST /api/auth/logout` | autenticato | utente corrente · chiusura sessione |
| `GET /api/recipes` · `GET /api/recipes/{id}` | USER, ADMIN | catalogo · dettaglio |
| `GET /api/chat/status` · `POST /api/chat` · `DELETE /api/chat` | USER, ADMIN | stato · domanda · nuova conversazione |
| `GET /api/ingredients` | ADMIN | ingredienti |
| `GET`, `POST /api/customers` | ADMIN | clienti |
| `GET`, `PUT /api/customers/{id}/pantry` | ADMIN | dispensa |
| `GET /api/customers/{id}/recipe-suggestions` | ADMIN | ricette suggerite |
| `GET /api/failover` · `PUT /api/failover/simulation` | ADMIN | stato · simulazione del guasto |
| `GET`, `POST /api/admin/users` | ADMIN | utenti |

Esempi JSON, codici di errore e prova con PowerShell o curl in [docs/api-rest.md](docs/api-rest.md).

---

## Configurazione

Tutte le variabili stanno nel `.env` (modello: [`.env.example`](.env.example)).

| Variabile | Obbligatoria | Default | Significato |
|---|---|---|---|
| `MYSQL_ROOT_PASSWORD` | sì | – | root di MySQL, usata anche per la riserva |
| `DB_PASSWORD` | sì | – | utente applicativo `ikary` |
| `APP_ADMIN_PASSWORD` · `APP_USER_PASSWORD` | sì | – | password iniziali di `admin` e `user` (8-72 caratteri) |
| `OPENAI_API_KEY` | no | `non-configurata` | chiave OpenAI; senza, il chatbot è disattivato |
| `OPENAI_MODEL` | no | `gpt-6-luna` | modello OpenAI |
| `APP_CHAT_USER_DAILY` · `APP_CHAT_DAILY` | no | `30` · `300` | messaggi al giorno per utente · in totale |
| `MYSQL_HOST_PORT` · `FRONTEND_HOST_PORT` | no | `3307` · `3000` | porte sul PC |

---

## Documentazione

| Documento | Contenuto |
|---|---|
| [Sito del progetto](https://auticad.github.io/ikary-ricette/) | pagina di presentazione su GitHub Pages (sorgente: `docs/index.html`) |
| [Guida completa](https://auticad.github.io/ikary-ricette/guida.html) | avvio, pagine, chiave OpenAI, chatbot, sicurezza, problemi comuni (sorgente: `docs/guida.html`) |
| [docs/architettura.md](docs/architettura.md) | componenti e flussi di lettura e scrittura con failover |
| [docs/schema-mvc.md](docs/schema-mvc.md) | strati MVC dal frontend al database |
| [docs/er-database.md](docs/er-database.md) | schema ER con vincoli e query di esempio |
| [docs/api-rest.md](docs/api-rest.md) | endpoint, esempi JSON, codici di errore |
| [docs/frontend.md](docs/frontend.md) | struttura React, rotte, `useApi`, `VITE_API_URL` |
| [docs/docker.md](docs/docker.md) | servizi, variabili, comandi, errori comuni, avvio senza Docker |

---

## Crediti e licenza

- **Codice**: licenza [MIT](LICENSE).
- **Foto delle ricette** (`frontend/public/images/ricette/`): **non** sono coperte dalla licenza MIT.
  Vengono da Wikimedia Commons con licenze CC0, pubblico dominio, CC BY e CC BY-SA. Autore, licenza e
  fonte di ognuna sono in [CREDITI-FOTO.md](CREDITI-FOTO.md) e compaiono sotto la foto nella pagina di
  dettaglio. Gli screenshot in `docs/images/` contengono alcune di queste foto e ne seguono le licenze.

---

## Autore

**Auticad**: Data & BI Analyst con background in retail management, sviluppo Java, Python e AI.

- Portfolio e CV: [auticad.github.io/cv_cammise](https://auticad.github.io/cv_cammise/)
- LinkedIn: [linkedin.com/in/pietrocammise](https://www.linkedin.com/in/pietrocammise)
- GitHub: [github.com/Auticad](https://github.com/Auticad)
