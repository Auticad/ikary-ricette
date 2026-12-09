# Frontend React

React 19 + TypeScript (strict) + Vite, routing con react-router. Chiama solo le API REST del
backend, mai MySQL. La pagina Dispensa riproduce la pagina storica `backend/fetch-ikary`: stessi testi,
stesso flusso, stessi colori. Dalla fase 3 ci sono anche login (`auth/`), chatbot (`ChatPage`),
gestione utenti (`UsersPage`) e filtro per tipo di piatto nel catalogo: i dettagli d'uso sono in
[GUIDA-COMPLETA.html](../GUIDA-COMPLETA.html).

## Struttura

```text
frontend/
├── Dockerfile              build Node 24 → file statici serviti da Nginx
├── nginx.conf              SPA fallback + proxy /api/ → backend:8082
├── index.html
├── package.json            react, react-dom, react-router (+ vite, typescript in dev)
├── tsconfig.json
├── vite.config.ts
└── src/
    ├── main.tsx            createRoot + StrictMode
    ├── App.tsx             definizione delle rotte
    ├── index.css           stile ripreso da fetch-ikary
    ├── vite-env.d.ts       tipo di import.meta.env.VITE_API_URL
    ├── api/
    │   ├── client.ts       fetch centralizzato: apiGet, apiPut, ApiError, store X-Data-Source
    │   ├── recipes.ts      tipi RecipeSummary / RecipeDetail, etichette difficoltà
    │   └── pantry.ts       tipi Customer / Ingredient / RecipeSuggestion / FailoverStatus
    ├── hooks/
    │   ├── useApi.ts       GET con stati loading / error / empty / success
    │   └── useDataSource.ts  ultimo X-Data-Source (useSyncExternalStore)
    ├── components/
    │   ├── Layout.tsx              header, menu, <Outlet />, footer
    │   ├── FailoverPanel.tsx       badge database + pulsante "Simula guasto"
    │   ├── DataSourceBadge.tsx     "Dati dal database principale / dalla copia di riserva"
    │   ├── CustomerSelect.tsx      menu a tendina dei clienti
    │   ├── IngredientChecklist.tsx checkbox della dispensa (componente controllato)
    │   ├── SuggestionCard.tsx      card suggerita: badge, "Ti manca", "Come si prepara"
    │   ├── RecipeDetails.tsx       pannello "Come si prepara" (scaricato al primo clic)
    │   ├── RecipeCard.tsx          card del catalogo
    │   ├── RecipeGrid.tsx          griglia del catalogo
    │   ├── RecipeImage.tsx         immagine lazy con segnaposto 🍽️
    │   ├── RecipeMeta.tsx          difficoltà · tempo · porzioni · kcal · voto
    │   ├── StatusMessage.tsx       Loading, ErrorMessage (con Riprova), EmptyState
    │   └── RouteError.tsx          error boundary delle rotte
    └── pages/
        ├── LoginPage.tsx           "/login"       accesso
        ├── ChatPage.tsx            "/"            Cosa cucino oggi? (chatbot)
        ├── PantryPage.tsx          "/dispensa"    Dispensa (ADMIN)
        ├── UsersPage.tsx           "/admin/utenti" gestione utenti (ADMIN)
        ├── RecipesPage.tsx         "/catalogo"    catalogo con filtro per tipo, ricerca e paginazione
        ├── RecipeDetailPage.tsx    "/recipes/:id" dettaglio
        └── NotFoundPage.tsx        "*"
```

## Rotte

| Path | Pagina | API chiamate |
|---|---|---|
| `/login` | `LoginPage` (pubblica) | `GET /auth/csrf`, `POST /auth/login`, `GET /auth/me` |
| `/` | `ChatPage`, "Cosa cucino oggi?" | `GET /chat/status`, `POST /chat`, `DELETE /chat` |
| `/catalogo` | `RecipesPage` | `GET /recipes` |
| `/recipes/:id` | `RecipeDetailPage` | `GET /recipes/{id}` |
| `/dispensa` | `PantryPage`, "Dispensa" (ADMIN) | `GET /customers`, `GET /ingredients`, `GET/PUT /customers/{id}/pantry`, `GET /customers/{id}/recipe-suggestions`, `GET /recipes/{id}`, `GET /failover`, `PUT /failover/simulation` |
| `/admin/utenti` | `UsersPage` (ADMIN) | `GET /admin/users`, `POST /admin/users` |
| qualsiasi altro | `NotFoundPage` | – |

Le rotte sono gestite dal browser. Al refresh di `/recipes/3` Nginx risponde con `index.html`
(`try_files $uri $uri/ /index.html`) e decide react-router.

## Configurazione: `VITE_API_URL`

L'URL del backend non è scritto nel codice: `api/client.ts` lo legge da `import.meta.env.VITE_API_URL`.
Vite **inserisce il valore nel bundle al momento della build**, quindi cambiarlo richiede una nuova build.

| Contesto | Valore | Dove si imposta |
|---|---|---|
| Docker | `/api` | `docker-compose.yml` → `build.args.VITE_API_URL` → `ARG` nel `Dockerfile` |
| `npm run dev` | `http://localhost:8082/api` | file `frontend/.env.development` (da creare, non versionato) |

Se la variabile manca, ogni chiamata fallisce con `ConfigError` e la UI mostra un messaggio esplicito,
invece di chiamare `undefined/recipes`.

## `useApi`: caricamento, errore, lista vuota

```ts
const recipes = useApi<RecipeSummary[]>("/recipes");

switch (recipes.status) {
  case "loading": return <Loading />;
  case "error":   return <ErrorMessage error={recipes.error} onRetry={recipes.reload} />;
  case "empty":   return <EmptyState>Nessuna ricetta</EmptyState>;
  case "success": return <RecipeGrid recipes={recipes.data} />;
}
```

- **Unione discriminata**: `data` esiste solo in `success` ed `empty`, `error` solo in `error`.
  TypeScript lo verifica a ogni `switch`.
- **`empty`** scatta quando la risposta è un array vuoto. Un oggetto singolo non è mai "vuoto".
- **Annullamento**: `AbortController` annulla la fetch se il path cambia o il componente si smonta. In
  sviluppo `StrictMode` monta due volte e la prima richiesta viene annullata senza errori.
- **Nessun dato vecchio**: il risultato è salvato con la chiave `path#reload`. Se la chiave corrente è
  diversa lo stato è `loading`, quindi non si vede mai per un attimo il dato della pagina precedente.
- **`reload()`** ripete la richiesta: pulsante "Riprova", ricarica dei suggerimenti dopo il salvataggio.
- **Errori**: `ApiError` contiene lo `status` HTTP (404 e 503 hanno una gestione dedicata) e il messaggio
  `detail` del ProblemDetail. Un errore di rete diventa "Backend non raggiungibile".

## Pagina "Dispensa" (`PantryPage`)

Riproduce `backend/fetch-ikary/recipes.js` passo per passo:

| fetch-ikary (JavaScript) | React |
|---|---|
| `Promise.all([customers, ingredients])` | due `useApi` nello stesso render: partono in parallelo |
| `<select id="customer_select">`, primo cliente selezionato | `CustomerSelect`; `selectedCustomerId ?? customers[0].id` |
| checkbox ridisegnate a ogni cambio cliente | `CustomerPantry` con `key={customerId}`: lo stato delle spunte riparte da zero |
| click su "Cerca ricette" → PUT, poi `loadRecipes()` | `useTransition` + `apiPut`, poi `suggestions.reload()`; pulsante disabilitato durante il salvataggio |
| 503 → `readonly_notice` | `ApiError.status === 503` → avviso, i suggerimenti si ricaricano comunque |
| `createRecipeCard()` | `SuggestionCard` |
| dettaglio chiesto al primo clic, poi solo mostra/nascondi | `requested` monta `RecipeDetails` una volta; `open` agisce solo su `hidden` |
| `showOrigin(X-Data-Source)` | store in `client.ts` + `useDataSource()` (`useSyncExternalStore`) |
| pulsante simulatore → PUT → `loadCustomerData()` | `FailoverPanel.onToggled` → `reloadKey` rimonta la sezione cliente |
| testi inseriti con `textContent`, mai `innerHTML` | JSX: React fa l'escape dei testi, nessun `dangerouslySetInnerHTML` |

## Accessibilità

- `role="status"` su caricamento e conteggi, `role="alert"` sugli errori.
- `aria-expanded` e `aria-controls` sul pulsante "Come si prepara".
- `aria-pressed` sul pulsante del simulatore.
- `<label>` associata a ogni controllo; link "Vai al contenuto"; contorno di focus visibile (`:focus-visible`).
- Card del catalogo cliccabili per intero con un solo elemento focalizzabile (link con `::after`).

## Comandi

```powershell
cd frontend
npm install
npm run dev         # http://localhost:5173, richiede frontend/.env.development
npm run typecheck   # tsc --noEmit
npm run build       # typecheck + build in dist/
```

Node: almeno 22.22 (lo richiede react-router 8; con versioni precedenti `npm` mostra solo un avviso
`EBADENGINE`). L'immagine Docker usa Node 24.

## Aggiungere una pagina

1. Tipi del DTO in `src/api/` (allineati al record Java).
2. Pagina in `src/pages/` con `useApi<T>(path)` e uno `switch` sullo stato.
3. Rotta in `src/App.tsx`, voce di menu in `components/Layout.tsx`.
4. `npm run build` per controllare i tipi.
