package it.sivieri.taskplanner.task;

import java.time.LocalDate;

/**
 * Una card della board. Ai controller arrivano record come questo e mai le entità: con open-in-view
 * disattivato, leggere le note lazy di un Task fuori dal servizio darebbe errore.
 */
public record TaskCard(
        long id,
        String title,
        String project,
        TaskStatus status,
        LocalDate day,
        String latestNote,
        String externalUrl,
        boolean overdue) {

    static TaskCard of(Task task, LocalDate today) {
        return new TaskCard(
                task.getId(),
                task.getTitle(),
                task.getProject(),
                task.getStatus(),
                task.getDay(),
                task.latestNote().map(ProgressNote::getText).orElse(null),
                task.getExternalUrl(),
                task.isOverdue(today));
    }
}
