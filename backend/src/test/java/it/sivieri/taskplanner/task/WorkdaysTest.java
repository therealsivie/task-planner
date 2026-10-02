package it.sivieri.taskplanner.task;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class WorkdaysTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 9, 28);
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 9, 30);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 10, 2);
    private static final LocalDate SATURDAY = LocalDate.of(2026, 10, 3);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 10, 4);
    private static final LocalDate NEXT_MONDAY = LocalDate.of(2026, 10, 5);

    @Test
    void recognisesTheWeekend() {
        assertThat(Workdays.isWeekend(FRIDAY)).isFalse();
        assertThat(Workdays.isWeekend(SATURDAY)).isTrue();
        assertThat(Workdays.isWeekend(SUNDAY)).isTrue();
    }

    @Test
    void mondayOfIsTheMondayOfTheSameWeek() {
        assertThat(Workdays.mondayOf(MONDAY)).isEqualTo(MONDAY);
        assertThat(Workdays.mondayOf(WEDNESDAY)).isEqualTo(MONDAY);
        assertThat(Workdays.mondayOf(SUNDAY)).isEqualTo(MONDAY);
    }

    @Test
    void weekStartMovesTheWeekendToTheFollowingWeek() {
        assertThat(Workdays.weekStart(WEDNESDAY)).isEqualTo(MONDAY);
        assertThat(Workdays.weekStart(FRIDAY)).isEqualTo(MONDAY);
        assertThat(Workdays.weekStart(SATURDAY)).isEqualTo(NEXT_MONDAY);
        assertThat(Workdays.weekStart(SUNDAY)).isEqualTo(NEXT_MONDAY);
    }

    @Test
    void weekOfReturnsMondayToFriday() {
        assertThat(Workdays.weekOf(WEDNESDAY)).containsExactly(
                MONDAY, MONDAY.plusDays(1), WEDNESDAY, MONDAY.plusDays(3), FRIDAY);
        assertThat(Workdays.weekOf(SUNDAY)).first().isEqualTo(NEXT_MONDAY);
        assertThat(Workdays.weekOf(SUNDAY)).hasSize(5);
    }

    @Test
    void overdueTasksMoveToTodayOnWorkdaysAndToMondayOnWeekends() {
        assertThat(Workdays.targetForOverdue(FRIDAY)).isEqualTo(FRIDAY);
        assertThat(Workdays.targetForOverdue(SATURDAY)).isEqualTo(NEXT_MONDAY);
        assertThat(Workdays.targetForOverdue(SUNDAY)).isEqualTo(NEXT_MONDAY);
    }
}
