package it.sivieri.taskplanner.task;

import java.time.LocalDate;
import java.util.List;

/** Corpo di GET /api/day. {@code createDay} è il giorno precompilato nel form: lunedì se {@code date} è nel weekend. */
public record DayView(LocalDate date, LocalDate today, LocalDate createDay, List<StatusGroup> groups) {
}
