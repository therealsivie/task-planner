package it.sivieri.taskplanner.task;

import java.time.LocalDate;
import java.util.List;

/** Una colonna della vista Settimana. */
public record DayColumn(LocalDate date, boolean today, List<TaskCard> tasks) {
}
