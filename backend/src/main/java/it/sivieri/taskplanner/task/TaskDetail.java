package it.sivieri.taskplanner.task;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** La pagina di dettaglio: il task con lo storico completo delle note, già all'ora locale. */
public record TaskDetail(
        long id,
        String title,
        String project,
        TaskStatus status,
        LocalDate day,
        String externalUrl,
        List<NoteView> notes) {

    public record NoteView(String text, LocalDateTime createdAt) {
    }

    static TaskDetail of(Task task, ZoneId zone) {
        List<NoteView> notes = task.getNotes().stream()
                .map(note -> new NoteView(note.getText(), LocalDateTime.ofInstant(note.getCreatedAt(), zone)))
                .toList();
        return new TaskDetail(task.getId(), task.getTitle(), task.getProject(), task.getStatus(), task.getDay(),
                task.getExternalUrl(), notes);
    }
}
