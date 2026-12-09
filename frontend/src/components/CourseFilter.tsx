import { COURSE_ORDER, COURSE_PLURAL_LABELS, type Course } from "../api/recipes";

interface CourseFilterProps {
  /** null = tutte le ricette */
  value: Course | null;
  /** Quante ricette per tipo (già filtrate dalla ricerca testuale), per mostrare il numero sui pulsanti. */
  counts: Record<Course, number>;
  total: number;
  onChange: (course: Course | null) => void;
}

/** Pulsanti "Tutte · Antipasti · Primi · …" del catalogo. aria-pressed indica quello attivo. */
export function CourseFilter({ value, counts, total, onChange }: CourseFilterProps) {
  return (
    <div className="course-filter" role="group" aria-label="Tipo di piatto">
      <button
        type="button"
        className="course-btn"
        aria-pressed={value === null}
        onClick={() => onChange(null)}
      >
        Tutte <span className="course-count">{total}</span>
      </button>
      {COURSE_ORDER.map((course) => (
        <button
          key={course}
          type="button"
          className="course-btn"
          aria-pressed={value === course}
          onClick={() => onChange(course)}
          disabled={counts[course] === 0 && value !== course}
        >
          {COURSE_PLURAL_LABELS[course]} <span className="course-count">{counts[course]}</span>
        </button>
      ))}
    </div>
  );
}
