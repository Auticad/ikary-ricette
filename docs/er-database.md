# Schema ER del database

Le tabelle sono generate da Hibernate (`ddl-auto: update`) a partire dalle entity JPA in
`backend/src/main/java/com/ikary/multidb/entity/`. Nomi di tabelle, colonne e vincoli sono quelli
dichiarati nelle annotazioni `@Table`, `@Column`, `@JoinColumn` e `@UniqueConstraint`. La strategia
`CamelCaseToUnderscoresNamingStrategy` converte i campi Java in snake_case (`createdAt` → `created_at`).

## Diagramma

```mermaid
erDiagram
    customers ||--o{ customer_ingredients : "ha in dispensa"
    ingredients ||--o{ customer_ingredients : "è nella dispensa di"
    recipes ||--|{ recipe_ingredients : "richiede"
    ingredients ||--o{ recipe_ingredients : "usato in"
    recipes ||--o{ recipe_instructions : "si prepara con"

    customers {
        bigint id PK "AUTO_INCREMENT"
        varchar first_name "80, NOT NULL"
        varchar last_name "80, NOT NULL"
        varchar email UK "150, NOT NULL - uk_customers_email"
    }

    ingredients {
        bigint id PK "AUTO_INCREMENT"
        varchar name UK "100, NOT NULL - uk_ingredients_name"
    }

    customer_ingredients {
        bigint customer_id PK, FK "fk_customer_ingredients_customer"
        bigint ingredient_id PK, FK "fk_customer_ingredients_ingredient"
    }

    recipes {
        bigint id PK "AUTO_INCREMENT"
        varchar name "150, NOT NULL"
        varchar image_url "500, NULL"
        varchar cuisine "50, NOT NULL"
        varchar course "12, NULL - ANTIPASTO, PRIMO, SECONDO, CONTORNO, DESSERT, LIEVITATO"
        varchar difficulty "10, NOT NULL - EASY, MEDIUM, HARD"
        int servings "NOT NULL, min 1"
        int prep_time_minutes "NOT NULL, min 0"
        int cook_time_minutes "NOT NULL, min 0"
        int calories_per_serving "NULL, min 0"
        decimal rating "2,1 NULL - da 0.0 a 5.0"
    }

    recipe_ingredients {
        bigint id PK "AUTO_INCREMENT"
        bigint recipe_id FK "NOT NULL - fk_recipe_ingredients_recipe"
        bigint ingredient_id FK "NOT NULL - fk_recipe_ingredients_ingredient"
        varchar quantity "50, NULL - es. 200 g"
    }

    recipe_instructions {
        bigint id PK "AUTO_INCREMENT"
        bigint recipe_id FK "NOT NULL - fk_recipe_instructions_recipe"
        int step_number "NOT NULL"
        varchar instruction "1000, NOT NULL"
    }

    app_users {
        bigint id PK "AUTO_INCREMENT"
        varchar username UK "50, NOT NULL"
        varchar password_hash "100, NOT NULL - BCrypt, mai la password in chiaro"
        varchar role "10, NOT NULL - ADMIN, USER"
        boolean enabled "NOT NULL"
        datetime created_at "NOT NULL"
    }

    demo_note {
        bigint id PK "AUTO_INCREMENT"
        varchar text "200, NOT NULL"
        datetime created_at "NOT NULL"
    }
```

`demo_note` non ha relazioni: appartiene alla demo `NoteService` e serve solo a mostrare come scrivere in
uno o nell'altro database.

## Tabelle

| Tabella | Entity | Contenuto | Vincoli univoci |
|---|---|---|---|
| `customers` | `Customer` | clienti | `uk_customers_email (email)` |
| `ingredients` | `Ingredient` | anagrafica degli ingredienti | `uk_ingredients_name (name)` |
| `customer_ingredients` | nessuna, è la `@JoinTable` di `Customer.pantry` | dispensa: ingredienti posseduti dal cliente | PK composta `(customer_id, ingredient_id)` |
| `recipes` | `Recipe` | dati della card della ricetta | nessuno |
| `recipe_ingredients` | `RecipeIngredient` | ingredienti della ricetta con quantità | `uk_recipe_ingredients_recipe_ingredient (recipe_id, ingredient_id)` |
| `recipe_instructions` | `RecipeInstruction` | passi della ricetta, in ordine | `uk_recipe_instructions_recipe_step (recipe_id, step_number)` |
| `demo_note` | `PrimaryNote` / `SecondaryNote` | note della demo a due database | nessuno |

## Relazioni

| Relazione | Cardinalità | Mappatura JPA | Perché |
|---|---|---|---|
| Cliente ↔ Ingrediente (dispensa) | N : M | `@ManyToMany` + `@JoinTable` su `Customer.pantry` | la tabella ponte non ha attributi propri, quindi non serve un'entity |
| Ricetta → Ingrediente | N : M con attributo | `Recipe.ingredients` (`@OneToMany`, `Set`) → `RecipeIngredient` → `@ManyToOne Ingredient` | la quantità ("200 g") è un attributo della relazione, quindi la tabella ponte diventa un'entity |
| Ricetta → Passi | 1 : N | `Recipe.instructions` (`@OneToMany`, `List`, `@OrderBy("stepNumber ASC")`) | passi ordinati, salvati e cancellati insieme alla ricetta (`cascade = ALL`, `orphanRemoval = true`) |

Note di progetto:

- `Recipe.ingredients` è un `Set`, non una `List`. Caricare insieme due collezioni `List` (passi e
  ingredienti) farebbe lanciare a Hibernate `MultipleBagFetchException`.
- Il tempo totale (`totalTimeMinutes`) non è una colonna: lo calcola `Recipe.getTotalTimeMinutes()`,
  annotato `@Transient`, come `prep_time_minutes + cook_time_minutes`.
- `difficulty` è salvata come testo (`@Enumerated(EnumType.STRING)`). Aggiungere un valore all'enum
  `Difficulty` non altera quindi i dati esistenti.

## Dove stanno le tabelle

Il backend usa **due database** con lo **stesso schema** per le tabelle dell'esercizio:

| Database | Ruolo | Tabelle |
|---|---|---|
| `ikary_db` (primario) | lettura e scrittura | tutte le tabelle sopra + `demo_note` (`PrimaryNote`) |
| `altro_db` (secondario) | copia di riserva, **sola lettura** per l'API | stesse tabelle dell'esercizio + `demo_note` (`SecondaryNote`) |

Le entity del package `entity` sono registrate in entrambe le `EntityManagerFactory`
(`PrimaryDataSourceConfig`, `SecondaryDataSourceConfig`): Hibernate crea le stesse tabelle in tutti e due
i database. All'avvio `DataSeeder` carica lo stesso catalogo (9 ricette, 29 ingredienti, un cliente demo)
in entrambi.

> La riserva **non è una replica**. Dopo l'avvio clienti e dispense nuovi esistono solo sul primario,
> quindi dalla riserva si leggono i dati del seed.

Con `docker compose` entrambi i database stanno sullo **stesso server MySQL 9** (servizio `mysql_9`).
In locale, senza Docker, il primario è su `localhost:3310` e la riserva su `localhost:3306`; vedi
[docker.md](docker.md).

## Interrogazioni di esempio

Ricette con il numero di ingredienti, come nel catalogo:

```sql
SELECT
    r.id AS recipe_id,
    r.name AS recipe_name,
    r.difficulty AS difficulty,
    r.prep_time_minutes + r.cook_time_minutes AS total_time_minutes,
    COUNT(ri.id) AS ingredient_count
FROM recipes AS r
LEFT JOIN recipe_ingredients AS ri ON ri.recipe_id = r.id
GROUP BY r.id, r.name, r.difficulty, r.prep_time_minutes, r.cook_time_minutes
ORDER BY r.name;
```

Ingredienti mancanti a un cliente per ogni ricetta, la stessa logica di `RecipeMatcher`
(sostituire `1` con l'id del cliente):

```sql
SELECT
    r.name AS recipe_name,
    i.name AS missing_ingredient
FROM recipes AS r
INNER JOIN recipe_ingredients AS ri ON ri.recipe_id = r.id
INNER JOIN ingredients AS i ON i.id = ri.ingredient_id
LEFT JOIN customer_ingredients AS ci
    ON ci.ingredient_id = ri.ingredient_id
   AND ci.customer_id = 1
WHERE ci.customer_id IS NULL
ORDER BY r.name, i.name;
```
