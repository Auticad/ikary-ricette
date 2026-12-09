// RICETTE IN BASE AGLI INGREDIENTI SELEZIONATI  -  client per il backend "ikary"
// Backend Spring "ikary": avvialo prima di aprire la pagina (porta 8082).
// Client STORICO, sostituito dal frontend React: non funziona più perché le API ora richiedono il login.
// Include il SIMULATORE DI GUASTO: il pulsante in alto spegne "a comando"
// il database principale (ikary_db) e mostra che le letture passano alla copia di riserva (altro_db).
//
// Nota di sicurezza: i testi arrivati dal server si inseriscono con textContent / append(),
// mai con innerHTML, così un nome contenente codice HTML viene mostrato come testo e non eseguito.

const API_URL = "http://localhost:8082/api";

const customerSelect = document.querySelector("#customer_select");
const ingredientsBox = document.querySelector("#ingredients_list");
const recipesBox = document.querySelector("#recipes_list");
const message = document.querySelector("#message");
const searchBtn = document.querySelector("#search_btn");

// pannello del failover
const sourceBadge = document.querySelector("#source_badge");
const failoverBtn = document.querySelector("#failover_btn");
const failoverNote = document.querySelector("#failover_note");
const readOnlyNotice = document.querySelector("#readonly_notice");

let allIngredients = []; // elenco completo degli ingredienti, caricato una sola volta

const DIFFICULTY_LABELS = { EASY: "Facile", MEDIUM: "Media", HARD: "Difficile" };

// id del cliente scelto nel menu a tendina
function currentCustomerId() {
  return Number(customerSelect.value);
}

// fetch + conversione in JSON; se il server risponde con un errore (404, 500...) lancia un'eccezione
function getJson(url) {
  return fetch(url).then((response) => {
    // l'intestazione X-Data-Source dice quale database ha risposto: PRIMARY o RESERVE
    const origin = response.headers.get("X-Data-Source");
    if (origin) {
      showOrigin(origin);
    }
    if (!response.ok) {
      throw new Error("Richiesta fallita (" + response.status + "): " + url);
    }
    return response.json();
  });
}

function showBackendError(error) {
  console.log(error);
  message.textContent = "Errore: il backend è avviato su localhost:8082?";
}

// 1) ALL'APERTURA: CARICO CLIENTI E INGREDIENTI (due richieste in parallelo)
Promise.all([getJson(API_URL + "/customers"), getJson(API_URL + "/ingredients")])
  .then(([customers, ingredients]) => {
    console.log(customers, ingredients);
    allIngredients = ingredients;

    customers.forEach((customer) => {
      const option = document.createElement("option");
      option.value = customer.id;
      option.textContent = customer.firstName + " " + customer.lastName;
      customerSelect.appendChild(option);
    });

    if (customers.length === 0) {
      message.textContent = "Nessun cliente presente nel database.";
      return;
    }
    // il primo cliente è già selezionato: mostro la sua dispensa e le sue ricette
    return loadCustomerData();
  })
  .catch(showBackendError);

// CAMBIO CLIENTE: ricarico dispensa e ricette del nuovo cliente
customerSelect.addEventListener("change", () => {
  loadCustomerData().catch(showBackendError);
});

// DISEGNA LE CHECKBOX SPUNTANDO GLI INGREDIENTI GIA' IN DISPENSA, POI CARICA LE RICETTE
function loadCustomerData() {
  return getJson(API_URL + "/customers/" + currentCustomerId() + "/pantry").then((pantry) => {
    console.log(pantry);

    // salvo solo gli id della dispensa, es. [1, 5, 8]
    const pantryIds = pantry.map((item) => item.id);

    ingredientsBox.textContent = ""; // svuoto le checkbox del cliente precedente
    allIngredients.forEach((ingredient) => {
      const label = document.createElement("label");
      label.className = "ingredient";

      const checkbox = document.createElement("input");
      checkbox.type = "checkbox";
      checkbox.name = "ingredient";
      checkbox.value = ingredient.id;
      checkbox.checked = pantryIds.includes(ingredient.id);

      label.appendChild(checkbox);
      label.append(" " + ingredient.name); // append(stringa) crea un nodo di testo: nessun HTML interpretato
      ingredientsBox.appendChild(label);
    });

    return loadRecipes();
  });
}

// 2) CLICK SU "CERCA RICETTE": SALVO LA DISPENSA E RICARICO LE RICETTE
searchBtn.addEventListener("click", () => {
  const selected = document.querySelectorAll("input[name='ingredient']:checked");

  // dagli input spuntati prendo gli id (il value è una stringa, lo converto in numero)
  const ids = [];
  selected.forEach((input) => {
    ids.push(Number(input.value));
  });
  console.log("Ingredienti selezionati:", ids);

  fetch(API_URL + "/customers/" + currentCustomerId() + "/pantry", {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ ingredientIds: ids }),
  })
    .then((response) => {
      if (response.status === 503) {
        // primario non disponibile: la riserva è in sola lettura, la dispensa non si può salvare
        readOnlyNotice.textContent =
          "Database principale non disponibile: la dispensa NON è stata salvata (la riserva è in sola lettura). " +
          "Qui sotto i suggerimenti per la dispensa già salvata.";
        return loadRecipes();
      }
      if (!response.ok) {
        throw new Error("Salvataggio dispensa fallito: " + response.status);
      }
      readOnlyNotice.textContent = "";
      return loadRecipes();
    })
    .catch((error) => {
      console.log(error);
      message.textContent = "Errore nel salvataggio degli ingredienti.";
    });
});

// 3) CHIEDE AL BACKEND LE RICETTE SUGGERITE E CREA LE CARD
function loadRecipes() {
  return getJson(API_URL + "/customers/" + currentCustomerId() + "/recipe-suggestions")
    .then((recipes) => {
      console.log(recipes);

      recipesBox.textContent = ""; // svuoto le card della ricerca precedente

      if (recipes.length === 0) {
        message.textContent = "Nessuna ricetta trovata: prova a selezionare altri ingredienti.";
        return;
      }
      message.textContent = "Trovate " + recipes.length + " ricette.";

      recipes.forEach((recipe) => {
        recipesBox.appendChild(createRecipeCard(recipe));
      });
    })
    .catch((error) => {
      console.log(error);
      message.textContent = "Errore nel caricamento delle ricette.";
    });
}

// COSTRUISCE LA CARD DI UNA RICETTA
function createRecipeCard(recipe) {
  const card = document.createElement("article");
  card.className = "recipe-card";

  // immagine: se il backend non la manda metto un'icona
  const imageBox = document.createElement("div");
  imageBox.className = "recipe-img";
  if (recipe.imageUrl) {
    const img = document.createElement("img");
    img.src = recipe.imageUrl;
    img.alt = recipe.name;
    imageBox.appendChild(img);
  } else {
    imageBox.textContent = "🍽️";
  }

  const content = document.createElement("div");
  content.className = "recipe-content";

  const title = document.createElement("h3");
  title.className = "recipe-title";
  title.textContent = recipe.name;
  content.appendChild(title);

  // badge verde se ho tutto, giallo se manca qualcosa
  const badge = document.createElement("span");
  const icon = document.createElement("i");
  if (recipe.canCook) {
    badge.className = "recipe-badge badge-ok";
    icon.className = "bi bi-check-circle-fill";
    badge.append(icon, " Puoi prepararla!");
  } else {
    badge.className = "recipe-badge badge-missing";
    icon.className = "bi bi-basket";
    badge.append(icon, " Hai " + recipe.matchedCount + " ingredienti su " + recipe.requiredCount);
  }
  content.appendChild(badge);

  // elenco ingredienti mancanti (solo se ce ne sono)
  if (recipe.missingIngredients.length > 0) {
    const subtitle = document.createElement("h4");
    subtitle.className = "recipe-subtitle";
    subtitle.textContent = "Ti manca";
    content.appendChild(subtitle);

    const list = document.createElement("ul");
    list.className = "recipe-missing";
    recipe.missingIngredients.forEach((name) => {
      const li = document.createElement("li");
      li.textContent = name;
      list.appendChild(li);
    });
    content.appendChild(list);
  }

  // pulsante "Come si prepara": il dettaglio si chiede al backend solo al primo clic
  const detailsBtn = document.createElement("button");
  detailsBtn.type = "button";
  detailsBtn.className = "recipe-btn";
  detailsBtn.textContent = "Come si prepara";

  const details = document.createElement("div");
  details.className = "recipe-details";
  details.hidden = true;

  let detailsLoaded = false;
  detailsBtn.addEventListener("click", () => {
    if (!details.hidden) {
      details.hidden = true;
      detailsBtn.textContent = "Come si prepara";
      return;
    }
    if (detailsLoaded) {
      details.hidden = false;
      detailsBtn.textContent = "Nascondi";
      return;
    }
    getJson(API_URL + "/recipes/" + recipe.recipeId)
      .then((detail) => {
        fillDetails(details, detail);
        detailsLoaded = true;
      })
      .catch((error) => {
        console.log(error);
        details.textContent = "Errore nel caricamento del dettaglio.";
      })
      .finally(() => {
        details.hidden = false;
        detailsBtn.textContent = "Nascondi";
      });
  });

  content.append(detailsBtn, details);
  card.append(imageBox, content);
  return card;
}

// RIEMPIE IL PANNELLO "COME SI PREPARA" CON DATI, INGREDIENTI E PASSI
function fillDetails(box, detail) {
  box.textContent = "";

  const meta = document.createElement("p");
  meta.className = "recipe-meta";
  meta.textContent =
    (DIFFICULTY_LABELS[detail.difficulty] || detail.difficulty) +
    " · " + detail.totalTimeMinutes + " min" +
    " · " + detail.servings + " porzioni" +
    (detail.caloriesPerServing != null ? " · " + detail.caloriesPerServing + " kcal" : "") +
    (detail.rating != null ? " · voto " + detail.rating : "");
  box.appendChild(meta);

  const ingredientsTitle = document.createElement("h4");
  ingredientsTitle.className = "recipe-subtitle";
  ingredientsTitle.textContent = "Ingredienti";
  const ingredientsList = document.createElement("ul");
  ingredientsList.className = "recipe-ingredients";
  detail.ingredients.forEach((line) => {
    const li = document.createElement("li");
    li.textContent = line.quantity ? line.name + " — " + line.quantity : line.name;
    ingredientsList.appendChild(li);
  });

  const stepsTitle = document.createElement("h4");
  stepsTitle.className = "recipe-subtitle";
  stepsTitle.textContent = "Preparazione";
  const stepsList = document.createElement("ol");
  stepsList.className = "recipe-steps";
  detail.instructions.forEach((step) => {
    const li = document.createElement("li");
    li.textContent = step.instruction;
    stepsList.appendChild(li);
  });

  box.append(ingredientsTitle, ingredientsList, stepsTitle, stepsList);
}

// ---------------------------------------------------------------------------
// SIMULATORE DI GUASTO DEL DATABASE PRINCIPALE (solo backend ikary)
// ---------------------------------------------------------------------------
let simulated = false; // true = guasto simulato attivo

// mostra quale database ha servito l'ultima lettura
function showOrigin(origin) {
  const isReserve = origin === "RESERVE";
  sourceBadge.className = "source-badge " + (isReserve ? "source-reserve" : "source-primary");
  sourceBadge.textContent = isReserve
    ? "Dati dalla copia di riserva (altro_db) - sola lettura"
    : "Dati dal database principale (ikary_db, Docker)";
}

// aggiorna pulsante e note in base allo stato restituito da /api/failover
function showFailoverStatus(status) {
  simulated = status.simulated;
  failoverBtn.textContent = simulated
    ? "Ripristina il database principale"
    : "Simula guasto del database principale";
  failoverBtn.classList.toggle("failover-active", simulated);
  failoverNote.textContent = simulated
    ? "Guasto simulato: le letture arrivano dalla riserva, i salvataggi sono disattivati (risposta 503)."
    : "";
  showOrigin(status.activeSource);
}

function refreshFailoverStatus() {
  return getJson(API_URL + "/failover")
    .then(showFailoverStatus)
    .catch((error) => console.log(error));
}

// CLICK SUL PULSANTE: attiva o disattiva il guasto simulato, poi ricarica i dati per vederne l'effetto
failoverBtn.addEventListener("click", () => {
  fetch(API_URL + "/failover/simulation", {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ primaryDown: !simulated }),
  })
    .then((response) => {
      if (!response.ok) {
        throw new Error("Simulazione fallita: " + response.status);
      }
      return response.json();
    })
    .then((status) => {
      showFailoverStatus(status);
      readOnlyNotice.textContent = "";
      if (customerSelect.value) {
        return loadCustomerData();
      }
    })
    .catch(showBackendError);
});

refreshFailoverStatus();
