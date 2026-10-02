package it.sivieri.taskplanner.task;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Calcoli sulla settimana lavorativa (lunedì–venerdì). Non legge l'orologio: "oggi" lo passa
 * chi chiama, così le regole si provano con date fisse.
 */
public final class Workdays {

    private Workdays() {
    }

    public static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    public static LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** Il lunedì della settimana da mostrare: di sabato e domenica quella corrente è finita, si passa alla prossima. */
    public static LocalDate weekStart(LocalDate date) {
        return isWeekend(date) ? date.with(TemporalAdjusters.next(DayOfWeek.MONDAY)) : mondayOf(date);
    }

    public static List<LocalDate> weekOf(LocalDate date) {
        LocalDate monday = weekStart(date);
        return IntStream.range(0, 5).mapToObj(monday::plusDays).toList();
    }

    /** Dove vanno i task scaduti: oggi, o lunedì se è weekend, perché la vista non ha sabato e domenica. */
    public static LocalDate targetForOverdue(LocalDate today) {
        return isWeekend(today) ? today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)) : today;
    }
}
