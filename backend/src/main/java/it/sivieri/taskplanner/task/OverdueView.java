package it.sivieri.taskplanner.task;

import java.time.LocalDate;
import java.util.List;

/** Corpo di GET /api/overdue. {@code target} è dove li sposta "Sposta": oggi, o lunedì nel weekend. */
public record OverdueView(LocalDate today, LocalDate target, List<TaskCard> tasks) {
}
