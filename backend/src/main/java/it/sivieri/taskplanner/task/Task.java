package it.sivieri.taskplanner.task;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Un'attività del planner. Le regole (campi obbligatori, limiti di lunghezza, passaggi di stato)
 * stanno qui e non nei controller, così valgono per qualunque ingresso: form, drag & drop, import.
 */
@Entity
@Table(name = "task")
public class Task {

    // SQLite non fa rispettare varchar(n): i limiti li controlla l'entità.
    public static final int TITLE_MAX = 200;
    public static final int PROJECT_MAX = 200;
    public static final int URL_MAX = 1000;
    public static final int EXTERNAL_ID_MAX = 64;

    // SQLite vuole INTEGER per le chiavi autoincrement; senza columnDefinition
    // la validazione dello schema di Hibernate si aspetterebbe BIGINT.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "integer")
    private Long id;

    /** Id del task nel sistema di origine, null per i task creati a mano. È la chiave della deduplica in import. */
    @Column(name = "external_id", unique = true, length = EXTERNAL_ID_MAX)
    private String externalId;

    @Column(name = "external_url", length = URL_MAX)
    private String externalUrl;

    @Column(nullable = false, length = TITLE_MAX)
    private String title;

    @Column(length = PROJECT_MAX)
    private String project;

    /** Giorno pianificato; null significa non schedulato. */
    @Convert(converter = LocalDateTextConverter.class)
    @Column(length = 10)
    private LocalDate day;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Convert(converter = InstantMillisConverter.class)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    // Dalla più recente: la prima è quella mostrata sulla card.
    @OrderBy("createdAt DESC, id DESC")
    private List<ProgressNote> notes = new ArrayList<>();

    protected Task() {
    }

    /** Con un giorno il task nasce DA_FARE, senza giorno NON_SCHEDULATO. */
    public Task(String title, String project, LocalDate day, Instant createdAt) {
        rename(title, project);
        requireWorkday(day);
        this.day = day;
        this.status = day == null ? TaskStatus.NON_SCHEDULATO : TaskStatus.DA_FARE;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    /**
     * Un task arrivato dal gestionale, sempre non schedulato. Il link viene tenuto solo se è http o
     * https: finisce in un {@code href}, e un {@code javascript:} verrebbe eseguito al click.
     */
    public static Task importedFrom(String externalId, String externalUrl, String title, String project,
            Instant createdAt) {
        if (externalId.length() > EXTERNAL_ID_MAX) {
            throw new IllegalArgumentException("L'id non può superare " + EXTERNAL_ID_MAX + " caratteri");
        }
        Task task = new Task(title, project, null, createdAt);
        task.externalId = externalId;
        task.externalUrl = isWebUrl(externalUrl) ? externalUrl : null;
        return task;
    }

    private static boolean isWebUrl(String url) {
        if (url == null || url.length() > URL_MAX) {
            return false;
        }
        try {
            String scheme = URI.create(url).getScheme();
            return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Un progetto vuoto diventa null, così non compare né come badge né tra i suggerimenti. */
    public void rename(String title, String project) {
        String newTitle = title == null ? "" : title.strip();
        if (newTitle.isEmpty()) {
            throw new IllegalArgumentException("Il titolo è obbligatorio");
        }
        if (newTitle.length() > TITLE_MAX) {
            throw new IllegalArgumentException("Il titolo non può superare " + TITLE_MAX + " caratteri");
        }
        String newProject = project == null || project.isBlank() ? null : project.strip();
        if (newProject != null && newProject.length() > PROJECT_MAX) {
            throw new IllegalArgumentException("Il progetto non può superare " + PROJECT_MAX + " caratteri");
        }
        this.title = newTitle;
        this.project = newProject;
    }

    /** Cambia solo il giorno: un task già in lavorazione o fatto mantiene il suo stato. */
    public void scheduleOn(LocalDate date) {
        Objects.requireNonNull(date);
        requireWorkday(date);
        this.day = date;
        if (status == TaskStatus.NON_SCHEDULATO) {
            status = TaskStatus.DA_FARE;
        }
    }

    // La vista Settimana non ha sabato e domenica: un task lì non sarebbe visibile da nessuna parte.
    private static void requireWorkday(LocalDate day) {
        if (day != null && Workdays.isWeekend(day)) {
            throw new IllegalArgumentException("Si pianifica solo da lunedì a venerdì");
        }
    }

    public void unschedule() {
        this.day = null;
        this.status = TaskStatus.NON_SCHEDULATO;
    }

    /**
     * Il click sul cerchio della card: DA_FARE → IN_LAVORAZIONE → FATTO, e da FATTO di nuovo DA_FARE
     * per riaprire un task chiuso per sbaglio. Un task non schedulato prima va messo in un giorno.
     */
    public void advanceStatus() {
        status = switch (status) {
            case DA_FARE -> TaskStatus.IN_LAVORAZIONE;
            case IN_LAVORAZIONE -> TaskStatus.FATTO;
            case FATTO -> TaskStatus.DA_FARE;
            case NON_SCHEDULATO -> throw new IllegalStateException("Un task non schedulato non può avanzare di stato");
        };
    }

    /** Scaduto: pianificato in un giorno passato e non ancora fatto. */
    public boolean isOverdue(LocalDate today) {
        return day != null && day.isBefore(today) && status != TaskStatus.FATTO;
    }

    public ProgressNote addNote(String text, Instant at) {
        ProgressNote note = new ProgressNote(this, text, at);
        // In testa, come l'@OrderBy: la lista resta ordinata anche prima di essere riletta dal db.
        notes.addFirst(note);
        return note;
    }

    public Optional<ProgressNote> latestNote() {
        return notes.stream().findFirst();
    }

    public Long getId() {
        return id;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getExternalUrl() {
        return externalUrl;
    }

    public String getTitle() {
        return title;
    }

    public String getProject() {
        return project;
    }

    public LocalDate getDay() {
        return day;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<ProgressNote> getNotes() {
        return Collections.unmodifiableList(notes);
    }
}
