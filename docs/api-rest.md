# API REST

Base URL:

| Contesto | URL |
|---|---|
| Docker, dal browser tramite Nginx | `http://localhost:3000/api` (stessa origine del frontend) |
| Docker, backend diretto | `http://localhost:8082/api` |
| Backend avviato in locale (`mvnw spring-boot:run`) | `http://localhost:8082/api` |

Tutte le risposte sono JSON (`application/json`). Gli errori usano il formato **ProblemDetail**
(RFC 9457).

## Autenticazione

Tutte le API, tranne `/api/auth/csrf` e `/api/auth/login`, richiedono una sessione. Il login è a
sessione con cookie `JSESSIONID` (HttpOnly) e protezione CSRF per le SPA:

1. `GET /api/auth/csrf` crea il cookie `XSRF-TOKEN`;
2. ogni POST, PUT e DELETE invia lo stesso valore nell'intestazione `X-XSRF-TOKEN`;
3. `POST /api/auth/login` (form `username`, `password`) apre la sessione;
4. `GET /api/auth/me` restituisce utente e ruolo e rigenera il token CSRF, che cambia dopo il login.

| Situazione | Risposta |
|---|---|
| nessuna sessione | 401 |
| ruolo insufficiente (USER su un endpoint ADMIN) | 403 "Permessi insufficienti: operazione riservata agli amministratori" |
| token CSRF mancante o scaduto | 403 "Token CSRF mancante o scaduto: ricarica la pagina e riprova" |
| credenziali errate | 401 "Username o password non validi" |

La regola è "chiuso salvo eccezioni": ciò che non è aperto esplicitamente in `SecurityConfig` è
riservato all'ADMIN.

## Intestazione `X-Data-Source`

Ogni **lettura** che passa dal failover risponde con l'intestazione `X-Data-Source`:

| Valore | Significato |
|---|---|
| `PRIMARY` | dati letti dal database principale `ikary_db` |
| `RESERVE` | primario non disponibile (guasto reale o simulato): dati dalla copia di riserva `altro_db` |

Il frontend la legge in `api/client.ts` e la mostra nel badge in alto. `CorsConfig` la espone
(`exposedHeaders`), così la legge anche un client su un'altra origine come `fetch-ikary`.

## Riepilogo endpoint

| Metodo | Path | Ruolo | Descrizione | Failover | Codici |
|---|---|---|---|---|---|
| GET | `/api/auth/csrf` | pubblico | crea il cookie `XSRF-TOKEN` | – | 204 |
| POST | `/api/auth/login` | pubblico | login (form `username`, `password`) | sì | 204, 401, 503 |
| GET | `/api/auth/me` | autenticato | utente e ruolo della sessione | – | 200, 401 |
| POST | `/api/auth/logout` | autenticato | chiude la sessione | – | 204 |
| GET | `/api/recipes` | USER, ADMIN | catalogo ricette, ordine alfabetico | sì | 200 |
| GET | `/api/recipes/{id}` | USER, ADMIN | dettaglio ricetta: ingredienti con quantità e passi | sì | 200, 404 |
| GET | `/api/chat/status` | USER, ADMIN | chatbot attivo e messaggi rimasti | – | 200 |
| POST | `/api/chat` | USER, ADMIN | domanda al chatbot | sì (tool) | 200, 400, 429, 503 |
| DELETE | `/api/chat` | USER, ADMIN | nuova conversazione | – | 204 |
| GET | `/api/ingredients` | ADMIN | tutti gli ingredienti, ordine alfabetico | sì | 200 |
| GET | `/api/customers` | ADMIN | tutti i clienti | sì | 200 |
| POST | `/api/customers` | ADMIN | crea un cliente | no, solo primario | 201, 400, 409, 503 |
| GET | `/api/customers/{id}/pantry` | ADMIN | dispensa del cliente | sì | 200, 404 |
| PUT | `/api/customers/{id}/pantry` | ADMIN | sostituisce la dispensa | no, solo primario | 200, 400, 404, 503 |
| GET | `/api/customers/{id}/recipe-suggestions` | ADMIN | ricette suggerite in base alla dispensa | sì | 200, 404 |
| GET | `/api/failover` | ADMIN | stato del failover | – | 200 |
| PUT | `/api/failover/simulation` | ADMIN | attiva o disattiva il guasto simulato | – | 200, 400 |
| GET | `/api/admin/users` | ADMIN | elenco utenti | sì | 200 |
| POST | `/api/admin/users` | ADMIN | crea un utente | no, solo primario (copia anche nella riserva) | 201, 400, 409, 503 |

---

## Ricette

### `GET /api/recipes`

Catalogo completo, ordinato per nome (`RecipeController.findAll` → `FailoverReads.recipes`). Se il
database non ha ricette risponde `[]`.

```json
[
  {
    "id": 6,
    "name": "Aglio, olio e peperoncino",
    "imageUrl": "/images/ricette/aglio-olio-e-peperoncino.jpg",
    "cuisine": "Italian",
    "course": "PRIMO",
    "difficulty": "EASY",
    "servings": 2,
    "totalTimeMinutes": 17,
    "caloriesPerServing": 480,
    "rating": 4.4
  }
]
```

| Campo | Tipo | Note |
|---|---|---|
| `difficulty` | `"EASY"` \| `"MEDIUM"` \| `"HARD"` | etichette italiane nel frontend: Facile, Media, Difficile |
| `totalTimeMinutes` | intero | preparazione + cottura, calcolato, non salvato |
| `course` | `"ANTIPASTO"` \| `"PRIMO"` \| `"SECONDO"` \| `"CONTORNO"` \| `"DESSERT"` \| `"LIEVITATO"` | tipo di piatto; filtro del catalogo (`/catalogo?tipo=primo`); può essere `null` per ricette inserite a mano |
| `imageUrl`, `caloriesPerServing`, `rating` | possono essere `null` | il frontend mostra un segnaposto o nasconde il dato |

### `GET /api/recipes/{id}`

```json
{
  "id": 1,
  "name": "Spaghetti al pomodoro",
  "imageUrl": "/images/ricette/spaghetti-al-pomodoro.jpg",
  "cuisine": "Italian",
  "course": "PRIMO",
  "difficulty": "EASY",
  "servings": 2,
  "prepTimeMinutes": 10,
  "cookTimeMinutes": 15,
  "totalTimeMinutes": 25,
  "caloriesPerServing": 520,
  "rating": 4.5,
  "ingredients": [{ "name": "aglio", "quantity": "1 spicchio" }],
  "instructions": [{ "stepNumber": 1, "instruction": "Scalda l'olio in padella e fai dorare l'aglio." }]
}
```

Gli ingredienti sono in ordine alfabetico, i passi per `stepNumber`. Se la ricetta non esiste risponde 404:

```json
{ "detail": "Ricetta 999 non trovata", "instance": "/api/recipes/999", "status": 404, "title": "Not Found" }
```

---

## Chatbot

### `POST /api/chat`

```json
{ "message": "Cosa posso cucinare con uova e zucchine?" }
```

`message` è obbligatorio, massimo 500 caratteri (oltre: 400). Risposta:

```json
{
  "answer": "Con uova e zucchine puoi preparare la Frittata di zucchine...",
  "recipes": [{ "id": 12, "name": "Frittata di zucchine", "imageUrl": "/images/ricette/frittata-di-zucchine.jpg", "course": "SECONDO" }],
  "outOfScope": false,
  "remainingToday": 29
}
```

| Campo | Note |
|---|---|
| `recipes` | ricette del catalogo citate nella risposta, per le schede cliccabili |
| `outOfScope` | `true` se la domanda è stata respinta; se l'ha respinta il filtro `ChatGuard` non c'è chiamata a OpenAI e il messaggio non viene conteggiato |
| `remainingToday` | messaggi rimasti all'utente oggi (fuso Europe/Rome) |

| Codice | Causa |
|---|---|
| 429 | limite giornaliero raggiunto (30 per utente, 300 in totale: `APP_CHAT_USER_DAILY`, `APP_CHAT_DAILY`) |
| 503 | chiave assente ("Chatbot non configurato"), budget OpenAI esaurito, chiave non valida o OpenAI non raggiungibile |

### `GET /api/chat/status`

```json
{ "enabled": true, "remainingToday": 30, "maxPerDay": 30 }
```

### `DELETE /api/chat`

Cancella la memoria della conversazione (ultimi 10 messaggi) dell'utente in questa sessione. Risponde 204.

---

## Utenti (ADMIN)

### `POST /api/admin/users`

```json
{ "username": "mario.rossi", "password": "almeno8caratteri", "role": "USER" }
```

Username da 3 a 50 caratteri (lettere, numeri, `.`, `_`, `-`), password da 8 a 72 caratteri, ruolo
`ADMIN` o `USER`. Risponde 201 con `id`, `username`, `role`, `enabled`, `createdAt` (mai l'hash della
password); 409 se lo username esiste già; 503 con il primario non disponibile.

---

## Ingredienti

### `GET /api/ingredients`

```json
[{ "id": 20, "name": "aglio" }, { "id": 13, "name": "basilico" }]
```

---

## Clienti e dispensa

### `GET /api/customers`

```json
[{ "id": 1, "firstName": "Mario", "lastName": "Rossi", "email": "mario.rossi@example.com" }]
```

### `POST /api/customers`

Body (validato con Bean Validation):

```json
{ "firstName": "Anna", "lastName": "Verdi", "email": "anna.verdi@example.com" }
```

| Campo | Regole |
|---|---|
| `firstName`, `lastName` | obbligatori, massimo 80 caratteri |
| `email` | obbligatoria, formato email, massimo 150 caratteri, unica |

| Risposta | Quando |
|---|---|
| 201 + `CustomerDto` | creato |
| 400 | validazione fallita; `detail` elenca i campi, es. `email: must be a well-formed email address; firstName: must not be blank` (lingua dei messaggi = locale della JVM) |
| 409 | `Email già registrata: ...` (controllo nel service + vincolo `uk_customers_email`) |
| 503 | primario non disponibile: la riserva è in sola lettura |

### `GET /api/customers/{id}/pantry`

Ingredienti nella dispensa del cliente, ordinati per nome. 404 se il cliente non esiste.

### `PUT /api/customers/{id}/pantry`

Sostituisce **tutta** la dispensa. Con una lista vuota la svuota.

```json
{ "ingredientIds": [20, 4, 25] }
```

| Risposta | Quando |
|---|---|
| 200 + lista `IngredientDto` | dispensa salvata |
| 400 | `ingredientIds` mancante o con valori `null` |
| 404 | cliente inesistente, oppure `Ingredienti non trovati: [...]`; in quel caso non salva nulla |
| 503 | primario non disponibile. Il frontend mostra "la dispensa NON è stata salvata" e ricarica i suggerimenti |

### `GET /api/customers/{id}/recipe-suggestions`

Tutte le ricette confrontate con la dispensa del cliente (`RecipeMatcher`):

```json
[
  {
    "recipeId": 2,
    "name": "Spaghetti alla carbonara",
    "imageUrl": null,
    "canCook": false,
    "matchedCount": 4,
    "requiredCount": 5,
    "missingIngredients": ["guanciale"]
  }
]
```

| Campo | Significato |
|---|---|
| `canCook` | `true` se non manca nessun ingrediente |
| `matchedCount` / `requiredCount` | ingredienti posseduti / ingredienti richiesti |
| `missingIngredients` | ingredienti mancanti, in ordine alfabetico |

---

## Failover

### `GET /api/failover`

```json
{ "simulated": false, "primaryAvailable": true, "activeSource": "PRIMARY" }
```

| Campo | Significato |
|---|---|
| `simulated` | interruttore manuale attivo |
| `primaryAvailable` | le richieste vengono provate sul primario: nessuna simulazione e nessun periodo di attesa in corso |
| `activeSource` | `PRIMARY` o `RESERVE`: database che serve le letture adesso |

### `PUT /api/failover/simulation`

```json
{ "primaryDown": true }
```

Risponde con il nuovo stato. Con `true` le letture passano alla riserva e le scritture rispondono 503.
Con `false` si torna al primario e l'attesa si azzera.

Senza simulazione, dopo un **vero** errore di connessione il primario viene evitato per
`app.failover.cooldown-ms` millisecondi (predefinito 10000); poi la prima richiesta lo riprova.

---

## Codici di errore

| Status | Eccezione | Origine |
|---|---|---|
| 400 | `MethodArgumentNotValidException` | body non valido (`@Valid`) |
| 401 | Spring Security | sessione assente o credenziali errate |
| 403 | Spring Security | ruolo insufficiente o token CSRF mancante |
| 429 | `TooManyRequestsException` | limite giornaliero del chatbot |
| 404 | `NotFoundException` | cliente, ricetta o ingrediente inesistente |
| 409 | `ConflictException`, `DataIntegrityViolationException` | email duplicata o altro vincolo violato |
| 503 | `ServiceUnavailableException` | scrittura con primario non disponibile |
| 503 | `CannotCreateTransactionException`, `DataAccessResourceFailureException` | database irraggiungibile senza alternativa |

Tutte le eccezioni sono tradotte da `ApiExceptionHandler` (`@RestControllerAdvice`). Il frontend mostra
il campo `detail` (vedi `errorMessage()` in `frontend/src/api/client.ts`).

## Prova rapida

Le API richiedono login e token CSRF: un client deve conservare i cookie della sessione.

PowerShell (login come admin, poi letture e simulazione del guasto):

```powershell
$api = "http://localhost:8082/api"
$adminPassword = ((Get-Content .env | Where-Object { $_ -like "APP_ADMIN_PASSWORD=*" }) -split "=", 2)[1]   # dal .env, mai scritta nei comandi
$s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
function Xsrf { ($s.Cookies.GetCookies([Uri]$api) | Where-Object Name -eq "XSRF-TOKEN").Value }
Invoke-WebRequest "$api/auth/csrf" -WebSession $s -UseBasicParsing | Out-Null
Invoke-WebRequest "$api/auth/login" -Method Post -Body @{ username = "admin"; password = $adminPassword } `
  -Headers @{ "X-XSRF-TOKEN" = (Xsrf) } -WebSession $s -UseBasicParsing | Out-Null
Invoke-RestMethod "$api/auth/me" -WebSession $s
Invoke-RestMethod "$api/customers/1/recipe-suggestions" -WebSession $s
Invoke-RestMethod "$api/failover/simulation" -Method Put -ContentType "application/json" `
  -Body '{"primaryDown":true}' -Headers @{ "X-XSRF-TOKEN" = (Xsrf) } -WebSession $s
```

Bash / Git Bash:

```bash
P=$(grep '^APP_ADMIN_PASSWORD=' .env | cut -d= -f2-)    # dal .env, mai scritta nei comandi
curl -c cj -b cj -s http://localhost:8082/api/auth/csrf
T=$(awk '/XSRF-TOKEN/ {print $7}' cj)
curl -c cj -b cj -H "X-XSRF-TOKEN: $T" --data-urlencode "username=admin" --data-urlencode "password=$P" http://localhost:8082/api/auth/login
curl -c cj -b cj -s http://localhost:8082/api/auth/me
curl -b cj -i http://localhost:8082/api/recipes       # guarda l'intestazione X-Data-Source
```

Per il chatbot c'è lo script completo `scripts/test-chatbot.ps1` (10 domande in tema e 10 fuori tema).
