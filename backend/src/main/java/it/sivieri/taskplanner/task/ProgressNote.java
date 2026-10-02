package it.sivieri.taskplanner.task;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** Una nota di avanzamento: lo storico di un task è l'elenco delle sue note. */
@Entity
@Table(name = "progress_note")
public class ProgressNote {

    public static final int TEXT_MAX = 4000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "integer")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false, columnDefinition = "integer")
    private Task task;

    @Column(nullable = false, length = TEXT_MAX)
    private String text;

    @Convert(converter = InstantMillisConverter.class)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ProgressNote() {
    }

    // Package-private: si crea solo da Task.addNote, che la aggancia al suo task.
    ProgressNote(Task task, String text, Instant createdAt) {
        String stripped = text == null ? "" : text.strip();
        if (stripped.isEmpty()) {
            throw new IllegalArgumentException("La nota non può essere vuota");
        }
        if (stripped.length() > TEXT_MAX) {
            throw new IllegalArgumentException("La nota non può superare " + TEXT_MAX + " caratteri");
        }
        this.task = task;
        this.text = stripped;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
