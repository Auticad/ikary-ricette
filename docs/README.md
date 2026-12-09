# Documentazione - Ikary Ricette

Ricettario full-stack con login, catalogo di 57 ricette con foto e chatbot "Cosa cucino oggi?":

- **frontend** React 19 + TypeScript (Vite, Nginx);
- **backend** Spring Boot 4 con Spring Security (ruoli ADMIN e USER) e due database MySQL:
  primario e riserva in sola lettura con failover;
- **chatbot** Spring AI 2.0 + OpenAI, limitato alle ricette e agli ingredienti del catalogo;
- **MySQL 9**, tutto in Docker.

La guida completa per avvio, uso, chiave OpenAI con tetto di spesa e collaudo è
[GUIDA-COMPLETA.html](../GUIDA-COMPLETA.html), nella radice del progetto.

## Avvio in 4 passi

1. Avvia Docker Desktop.
2. Crea il file `.env` con password casuali: `powershell -ExecutionPolicy Bypass -File .\scripts\genera-env.ps1`
   (chiede la chiave OpenAI, facoltativa). Il `.env` resta sul PC: è escluso da git.
3. Dalla radice del progetto: `docker compose up --build`.
4. Apri http://localhost:3000 e accedi come `admin` con la password mostrata dallo script
   (`APP_ADMIN_PASSWORD` nel `.env`); se la porta è occupata vedi [docker.md](docker.md#conflitti-con-installazioni-esistenti).

## Indice

| Documento | Contenuto |
|---|---|
| [architettura.md](architettura.md) | componenti, flussi di lettura e scrittura con failover (diagrammi di sequenza), avvio del backend |
| [schema-mvc.md](schema-mvc.md) | strati MVC dal frontend al database, classi e package, contratto DTO ↔ TypeScript |
| [er-database.md](er-database.md) | schema ER in Mermaid: tabelle, chiavi, vincoli, relazioni, query di esempio |
| [api-rest.md](api-rest.md) | tutti gli endpoint con esempi JSON, codici di errore, intestazione `X-Data-Source` |
| [frontend.md](frontend.md) | struttura React, `useApi`, rotte, `VITE_API_URL`, confronto con fetch-ikary |
| [docker.md](docker.md) | servizi, variabili, porte, comandi, errori comuni, avvio senza Docker |
| [init-ikary-db.sql](init-ikary-db.sql) | crea `ikary_db` e l'utente `ikary` (solo per l'avvio senza Docker) |

## Struttura del progetto

```text
ikary-ricette/
├── docker-compose.yml      mysql_9 + backend + frontend
├── .env.example            modello del file .env (chiave OpenAI, password, limiti del chatbot)
├── GUIDA-COMPLETA.html     guida d'uso completa
├── CREDITI-FOTO.md         autore e licenza delle foto (Wikimedia Commons)
├── scripts/                download delle foto e collaudo del chatbot
├── docs/                   questa documentazione
├── backend/                Spring Boot
│   ├── Dockerfile
│   ├── fetch-ikary/        client storico HTML + JavaScript (non funziona più: le API richiedono il login)
│   └── src/
└── frontend/               React + TypeScript + Vite
    ├── Dockerfile
    ├── nginx.conf
    └── src/
```

## Funzionalità

| Pagina | Ruolo | Cosa fa |
|---|---|---|
| **Accedi** (`/login`) | tutti | login con sessione e token CSRF |
| **Cosa cucino oggi?** (`/`) | USER, ADMIN | chatbot sulle ricette del catalogo, con schede delle ricette citate; 30 messaggi al giorno per utente |
| **Catalogo** (`/catalogo`) | USER, ADMIN | 57 ricette con foto, filtro per tipo di piatto, ricerca per nome o cucina, 9 ricette per pagina |
| **Dettaglio** (`/recipes/:id`) | USER, ADMIN | foto con crediti, ingredienti con quantità, passi di preparazione |
| **Dispensa** (`/dispensa`) | ADMIN | scelta del cliente, ingredienti in dispensa con riepilogo e azzeramento, ricette suggerite, simulatore di guasto del database |
| **Utenti** (`/admin/utenti`) | ADMIN | elenco account e creazione di nuovi utenti |

In ogni pagina il badge in alto indica quale database ha risposto: **principale** (verde) o
**copia di riserva** (rosso, sola lettura).

## Verifica rapida

| Controllo | Risultato atteso |
|---|---|
| `docker compose ps` | 3 servizi `running`, `mysql_9` `healthy` |
| http://localhost:8082/api/recipes senza login | 401 (le API richiedono la sessione) |
| http://localhost:3000 | pagina di accesso |
| login `user` (password `APP_USER_PASSWORD` nel `.env`) | menu con *Cosa cucino oggi?* e *Catalogo*, niente Dispensa né Utenti |
| login `admin`, Dispensa, "Simula guasto" e poi "Cerca ricette" | badge rosso, avviso "la dispensa NON è stata salvata" |
| `scripts\test-chatbot.ps1` (con la chiave OpenAI) | almeno 9/10 risposte in tema e 10/10 rifiuti fuori tema |

## Test

```powershell
cd backend;  .\mvnw test          # JUnit 5 + Mockito + MockMvc (senza database e senza OpenAI)
cd frontend; npm run build        # controllo dei tipi TypeScript + build
```
