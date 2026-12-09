import { useEffect, useRef, useState, useTransition, type KeyboardEvent } from "react";
import { Link } from "react-router";
import {
  chatPath,
  chatStatusPath,
  EXAMPLE_QUESTIONS,
  MAX_MESSAGE_LENGTH,
  type ChatRecipe,
  type ChatReply,
  type ChatStatus,
} from "../api/chat";
import { apiDelete, apiPost } from "../api/client";
import { COURSE_LABELS } from "../api/recipes";
import { RecipeImage } from "../components/RecipeImage";
import { ErrorMessage, Loading } from "../components/StatusMessage";
import { useApi } from "../hooks/useApi";

interface Turn {
  id: number;
  role: "user" | "assistant";
  text: string;
  recipes?: ChatRecipe[];
  /** risposta "fuori tema" o errore: stile attenuato */
  muted?: boolean;
  error?: boolean;
}

/**
 * "Cosa cucino oggi?": chatbot che risponde SOLO su ricette e ingredienti del catalogo.
 * La memoria della conversazione sta sul backend (legata a utente + sessione):
 * qui si tiene solo quello che si vede a schermo.
 */
export function ChatPage() {
  const status = useApi<ChatStatus>(chatStatusPath);
  const [turns, setTurns] = useState<Turn[]>([]);
  const [draft, setDraft] = useState("");
  const [remaining, setRemaining] = useState<number | null>(null);
  const [isPending, startTransition] = useTransition();
  const nextId = useRef(1);
  const endRef = useRef<HTMLDivElement>(null);

  // Ogni nuovo messaggio (o l'indicatore "sta scrivendo") porta la vista in fondo alla conversazione.
  useEffect(() => {
    endRef.current?.scrollIntoView({ block: "end" });
  }, [turns.length, isPending]);

  const enabled = status.status === "success" && status.data.enabled;
  const left = remaining ?? (status.status === "success" ? status.data.remainingToday : null);

  function addTurn(turn: Omit<Turn, "id">) {
    const id = nextId.current++;
    setTurns((prev) => [...prev, { ...turn, id }]);
  }

  function send(text: string) {
    const message = text.trim();
    if (!message || isPending || !enabled) return;
    addTurn({ role: "user", text: message });
    setDraft("");
    startTransition(async () => {
      try {
        const { data } = await apiPost<ChatReply>(chatPath, { message });
        addTurn({ role: "assistant", text: data.answer, recipes: data.recipes, muted: data.outOfScope });
        setRemaining(data.remainingToday);
      } catch (err) {
        const text =
          err instanceof TypeError
            ? "Backend non raggiungibile: controlla che il servizio sia avviato."
            : err instanceof Error
              ? err.message
              : "Errore sconosciuto";
        addTurn({ role: "assistant", text, error: true });
      }
    });
  }

  function newConversation() {
    startTransition(async () => {
      await apiDelete<void>(chatPath).catch(() => undefined);
      setTurns([]);
    });
  }

  /** Invio = manda, Maiusc+Invio = a capo. */
  function handleKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      send(draft);
    }
  }

  return (
    <>
      <title>Cosa cucino oggi? · Ikary</title>
      <div className="page-head">
        <div>
          <h1>Cosa cucino oggi?</h1>
          <p className="muted">
            Chiedi delle ricette e degli ingredienti del catalogo: l'assistente risponde solo su quelli.
          </p>
        </div>
        {turns.length > 0 && (
          <button type="button" className="btn btn-ghost" onClick={newConversation} disabled={isPending}>
            Nuova conversazione
          </button>
        )}
      </div>

      {status.status === "loading" && <Loading label="Verifica del chatbot…" />}
      {status.status === "error" && <ErrorMessage error={status.error} onRetry={status.reload} />}
      {status.status === "success" && !status.data.enabled && (
        <p className="readonly-notice" role="alert">
          Il chatbot non è configurato: manca la chiave OpenAI sul server (variabile OPENAI_API_KEY). Il
          catalogo funziona normalmente.
        </p>
      )}

      <section className="chat" aria-label="Conversazione">
        <div className="chat-log" role="log" aria-live="polite" aria-relevant="additions">
          {turns.length === 0 && enabled && (
            <div className="chat-empty">
              <p>Prova a chiedere:</p>
              <ul className="chat-examples">
                {EXAMPLE_QUESTIONS.map((q) => (
                  <li key={q}>
                    <button type="button" className="chip" onClick={() => send(q)} disabled={isPending}>
                      {q}
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          )}
          {turns.map((turn) => (
            <ChatBubble key={turn.id} turn={turn} />
          ))}
          {isPending && turns.length > 0 && (
            <div className="chat-bubble chat-assistant chat-typing" role="status">
              <span className="spinner" aria-hidden="true" /> L'assistente sta cercando nel catalogo…
            </div>
          )}
          <div ref={endRef} />
        </div>

        <form
          className="chat-form"
          onSubmit={(e) => {
            e.preventDefault();
            send(draft);
          }}
        >
          <label htmlFor="chat-input" className="visually-hidden">
            Scrivi la tua domanda
          </label>
          <textarea
            id="chat-input"
            className="chat-input"
            rows={2}
            maxLength={MAX_MESSAGE_LENGTH}
            placeholder={enabled ? "Es. cosa preparo con patate e rosmarino?" : "Chatbot non disponibile"}
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            onKeyDown={handleKeyDown}
            disabled={!enabled}
          />
          <div className="chat-form-foot">
            <span className="muted chat-counter">
              {draft.length}/{MAX_MESSAGE_LENGTH}
              {left !== null && ` · messaggi rimasti oggi: ${left}`}
            </span>
            <button type="submit" className="search-btn" disabled={!enabled || isPending || !draft.trim()}>
              {isPending ? "Attendi…" : "Invia"}
            </button>
          </div>
        </form>
      </section>
    </>
  );
}

function ChatBubble({ turn }: { turn: Turn }) {
  const classes = [
    "chat-bubble",
    turn.role === "user" ? "chat-user" : "chat-assistant",
    turn.muted ? "chat-muted" : "",
    turn.error ? "chat-error" : "",
  ].join(" ");

  return (
    <div className={classes}>
      <span className="visually-hidden">{turn.role === "user" ? "Tu: " : "Assistente: "}</span>
      <p className="chat-text">{turn.text}</p>
      {turn.recipes && turn.recipes.length > 0 && (
        <ul className="chat-recipes" aria-label="Ricette citate">
          {turn.recipes.map((recipe) => (
            <li key={recipe.id}>
              <Link to={`/recipes/${recipe.id}`} className="chat-recipe">
                <RecipeImage src={recipe.imageUrl} alt="" className="chat-recipe-img" />
                <span>
                  <strong>{recipe.name}</strong>
                  {recipe.course && <span className="muted"> · {COURSE_LABELS[recipe.course]}</span>}
                </span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
