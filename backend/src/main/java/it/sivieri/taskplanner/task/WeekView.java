package it.sivieri.taskplanner.task;

import java.time.LocalDate;
import java.util.List;

/** Corpo di GET /api/week: i cinque giorni lavorativi più i task non schedulati. */
public record WeekView(LocalDate monday, LocalDate today, List<DayColumn> days, List<TaskCard> unscheduled) {
}
