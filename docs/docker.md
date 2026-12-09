# Docker

Tutta l'applicazione parte dalla radice del progetto con:

```powershell
docker compose up --build
```

| Servizio | Immagine | Porta sul PC | URL |
|---|---|---|---|
| `mysql_9` | `mysql:9` | 3307 → 3306 | `localhost:3307` (DBeaver, Workbench) |
| `backend` | build di `backend/Dockerfile` | 8082 | http://localhost:8082/api/recipes |
| `frontend` | build di `frontend/Dockerfile` | 3000 → 80 | http://localhost:3000 |

## Ordine di avvio

```mermaid
flowchart LR
  M["mysql_9<br/>healthcheck mysqladmin ping"] -->|"service_healthy"| B["backend<br/>crea tabelle + seed"]
  B -->|"service_started"| F["frontend<br/>Nginx"]
```

- Il backend aspetta che MySQL risponda al `healthcheck`: senza, il pool Hikari fallirebbe all'avvio.
- Nginx risolve `backend` a ogni richiesta (`resolver 127.0.0.11`), quindi parte anche se il backend
  non è ancora pronto. Nei primi secondi `/api` può rispondere 502: la UI mostra l'errore con "Riprova".

## Immagini

**Backend** (`backend/Dockerfile`), multi-stage:

1. `maven:3.9-eclipse-temurin-21`: `dependency:go-offline` sul solo `pom.xml` (strato in cache), poi
   `package -DskipTests`.
2. `eclipse-temurin:21-jre`: solo il JAR, eseguito da un utente non root.

**Frontend** (`frontend/Dockerfile`), multi-stage:

1. `node:24-alpine`: `npm ci`, poi `npm run build` con `ARG VITE_API_URL=/api`.
2. `nginx:1.29-alpine`: `dist/` + `nginx.conf` (fallback SPA, cache lunga su `/assets/`, gzip, proxy
   `/api/`).

## Variabili

Le **password non hanno valori predefiniti**: compose le legge dal file `.env` nella radice, creato sul PC
da `scripts/genera-env.ps1` ed escluso da git. Se una manca, `docker compose up` si ferma con
"manca nel file .env - esegui scripts/genera-env.ps1". Il modello pubblico è `.env.example`.

| Variabile | Default | Usata da | Effetto |
|---|---|---|---|
| `MYSQL_ROOT_PASSWORD` | nessuno, obbligatoria | `mysql_9`, `backend` (`DB2_PASSWORD`) | password di root |
| `DB_PASSWORD` | nessuno, obbligatoria | `mysql_9` (`MYSQL_PASSWORD`), `backend` | password dell'utente applicativo `ikary` |
| `APP_ADMIN_PASSWORD` / `APP_USER_PASSWORD` | nessuno, obbligatorie (8-72 caratteri) | `backend` | password iniziali degli account `admin` e `user` |
| `OPENAI_API_KEY` | vuota: chatbot disattivato | `backend` | chiave OpenAI |
| `DB_USER` | `ikary` | `mysql_9` (`MYSQL_USER`), `backend` | utente applicativo del primario |
| `MYSQL_HOST_PORT` | `3307` | `mysql_9` | porta MySQL sul PC |
| `FRONTEND_HOST_PORT` | `3000` | `frontend` | porta del frontend sul PC |

Variabili d'ambiente del container `backend`, lette da `application.yml`:

| Variabile | Valore in compose | Default senza Docker |
|---|---|---|
| `SERVER_PORT` | `8082` | `8082` |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `mysql_9` / `3306` / `ikary_db` | `localhost` / `3310` / `ikary_db` |
| `DB2_HOST` / `DB2_PORT` / `DB2_NAME` | `mysql_9` / `3306` / `altro_db` | `localhost` / `3306` / `altro_db` |
| `DB2_USER` / `DB2_PASSWORD` | `root` / `${MYSQL_ROOT_PASSWORD}` | `root` / da `.env` (nessun default) |

> Dentro la rete di compose l'host MySQL è **`mysql_9`** (nome del servizio) e la porta è **3306**
> (quella interna del container), non `localhost` e non la porta pubblicata sul PC.

La riserva usa `root` perché al primo avvio deve creare `altro_db` (`createDatabaseIfNotExist=true`).
L'utente `ikary` ha privilegi solo su `ikary_db`.

## Conflitti con installazioni esistenti

Il compose è pensato per convivere con quanto già presente sul PC:

- **Nome del progetto fisso.** `name: ikary-ricette` in `docker-compose.yml`: container, rete e volume si
  chiamano `ikary-ricette-<servizio>-1`, `ikary-ricette_default` e `ikary-ricette_mysql_data`, qualunque
  sia la cartella del clone. Nessun `container_name`, quindi nessun conflitto con altri container `mysql_9`.
- **MySQL su 3307.** Restano libere la 3306 e la 3310, spesso già usate da altri MySQL sul PC.
- **Frontend configurabile.** Se la 3000 è occupata:

```powershell
$env:FRONTEND_HOST_PORT = "3001"; docker compose up --build
```

## Comandi utili

```powershell
docker compose up --build -d                  # avvio in background
docker compose ps                             # stato dei servizi
docker compose logs -f backend                # log del backend
docker compose up --build -d frontend         # ricostruisce solo il frontend
docker compose down                           # ferma e rimuove i container (i dati restano)
docker compose down -v                        # anche il volume MySQL: al riavvio il seed riparte da zero
docker compose exec mysql_9 sh -c 'mysql -uikary -p"$MYSQL_PASSWORD" ikary_db'   # console SQL (password letta nel container)
```

## Errori comuni

| Sintomo | Causa | Soluzione |
|---|---|---|
| `Bind for 0.0.0.0:3000 failed: port is already allocated` | porta occupata da un altro processo | `FRONTEND_HOST_PORT=3001` oppure liberare la porta |
| il backend si riavvia, log `Communications link failure` | MySQL non ancora pronto o host sbagliato | controllare `DB_HOST=mysql_9` e il `healthcheck` |
| `Access denied for user 'ikary'` | volume MySQL creato con password diverse (MySQL le legge solo alla prima creazione del volume) | `docker compose down -v` e riavvio (si perdono i dati, il seed li ricrea) |
| `required variable ... manca nel file .env` | file `.env` assente o incompleto | `powershell -ExecutionPolicy Bypass -File .\scripts\genera-env.ps1` |
| `Variabile DB_PASSWORD mancante` nei log del backend | avvio senza Docker senza `.env` | creare il `.env` nella radice: il backend lo legge anche da `backend/` |
| la UI mostra "VITE_API_URL non è impostata" | build senza la variabile | build arg `VITE_API_URL` in compose, oppure `.env.development` per `npm run dev` |
| 404 al refresh di `/recipes/3` | Nginx senza fallback SPA | `try_files $uri $uri/ /index.html` (già presente in `nginx.conf`) |
| 502 su `/api` subito dopo l'avvio | backend ancora in avvio (~15 s) | attendere `Started IkaryMultiDbApplication` nei log, poi "Riprova" |
| badge rosso "copia di riserva" | guasto simulato attivo | pulsante "Ripristina il database principale" |

## Avvio senza Docker

1. File `.env` nella radice (`scripts/genera-env.ps1`). Aggiungi `DB2_PASSWORD=` con la password di root
   del MySQL di riserva su `localhost:3306` e allinea `DB_PASSWORD` a quella dell'utente `ikary`.
2. MySQL primario su `localhost:3310` con lo script [init-ikary-db.sql](init-ikary-db.sql) (sostituisci
   il segnaposto con il valore di `DB_PASSWORD`); host e porte diversi con le variabili `DB_*` / `DB2_*`.
3. Backend: `cd backend` → `.\mvnw spring-boot:run` (legge `../.env` tramite `spring.config.import`).
4. Frontend: crea `frontend/.env.development` con `VITE_API_URL=http://localhost:8082/api`, poi
   `cd frontend` → `npm install` → `npm run dev`. In questo caso il browser chiama il backend su un'altra
   origine e serve il CORS di `CorsConfig`, già configurato.
