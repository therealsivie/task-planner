package it.sivieri.taskplanner.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.sivieri.taskplanner.support.IntegrationTest;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class TaskServiceTest extends IntegrationTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 9, 28);
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 9, 30);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 10, 2);
    private static final LocalDate NEXT_MONDAY = LocalDate.of(2026, 10, 5);

    @Autowired
    TaskService service;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void todayComesFromTheClock() {
        assertThat(service.today()).isEqualTo(FRIDAY);
    }

    @Test
    void weekHasFiveColumnsWithTodayMarked() {
        service.create("Mercoledì", null, WEDNESDAY);

        var week = service.week(WEDNESDAY);

        assertThat(week).extracting(DayColumn::date)
                .containsExactly(MONDAY, MONDAY.plusDays(1), WEDNESDAY, MONDAY.plusDays(3), FRIDAY);
        assertThat(week).extracting(DayColumn::today).containsExactly(false, false, false, false, true);
        assertThat(week.get(2).tasks()).extracting(TaskCard::title).containsExactly("Mercoledì");
        assertThat(week.get(0).tasks()).isEmpty();
    }

    @Test
    void columnsAreOrderedByStatusThenCreation() {
        long first = service.create("Primo", null, FRIDAY);
        clock.advance(Duration.ofMinutes(1));
        service.create("Secondo", null, FRIDAY);
        clock.advance(Duration.ofMinutes(1));
        long third = service.create("Terzo", null, FRIDAY);
        service.advance(first);
        service.advance(first);
        service.advance(third);

        assertThat(service.week(FRIDAY).get(4).tasks()).extracting(TaskCard::title)
                .containsExactly("Secondo", "Terzo", "Primo");
    }

    @Test
    void unscheduledListsEveryTaskWithoutDay() {
        service.create("Senza giorno", null, null);
        service.create("Con giorno", null, FRIDAY);

        assertThat(service.unscheduled()).extracting(TaskCard::title).containsExactly("Senza giorno");
    }

    @Test
    void dayGroupsTasksByStatus() {
        long doing = service.create("In corso", null, FRIDAY);
        service.create("Da fare", null, FRIDAY);
        service.create("Altro giorno", null, MONDAY);
        service.advance(doing);

        var groups = service.day(FRIDAY);

        assertThat(groups).extracting(StatusGroup::status)
                .containsExactly(TaskStatus.DA_FARE, TaskStatus.IN_LAVORAZIONE, TaskStatus.FATTO);
        assertThat(groups.get(0).tasks()).extracting(TaskCard::title).containsExactly("Da fare");
        assertThat(groups.get(1).tasks()).extracting(TaskCard::title).containsExactly("In corso");
        assertThat(groups.get(2).tasks()).isEmpty();
    }

    @Test
    void advancingAnUnscheduledTaskIsAConflict() {
        long id = service.create("Senza giorno", null, null);

        assertThatThrownBy(() -> service.advance(id)).isInstanceOf(TaskNotScheduledException.class);
    }

    @Test
    void aMissingTaskIsNotFound() {
        assertThatThrownBy(() -> service.advance(999)).isInstanceOf(TaskNotFoundException.class);
        assertThatThrownBy(() -> service.detail(999)).isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void scheduleAndUnschedule() {
        long id = service.create("Report", null, null);

        service.schedule(id, MONDAY);
        assertThat(tasks.findById(id)).get()
                .returns(MONDAY, Task::getDay)
                .returns(TaskStatus.DA_FARE, Task::getStatus);

        service.schedule(id, null);
        assertThat(tasks.findById(id)).get()
                .returns(null, Task::getDay)
                .returns(TaskStatus.NON_SCHEDULATO, Task::getStatus);
    }

    @Test
    void notesAreShownFromTheNewestInLocalTime() {
        long id = service.create("Report", null, FRIDAY);
        service.addNote(id, "Prima");
        clock.advance(Duration.ofMinutes(5));
        service.addNote(id, "Seconda");

        TaskDetail detail = service.detail(id);

        assertThat(detail.notes()).extracting(TaskDetail.NoteView::text).containsExactly("Seconda", "Prima");
        assertThat(detail.notes().getFirst().createdAt()).isEqualTo(LocalDateTime.of(2026, 10, 2, 10, 5));
        assertThat(service.week(FRIDAY).get(4).tasks().getFirst().latestNote()).isEqualTo("Seconda");
    }

    @Test
    void deletingATaskDeletesItsNotes() {
        long id = service.create("Report", null, FRIDAY);
        service.addNote(id, "Nota");

        service.delete(id);

        assertThat(tasks.count()).isZero();
        assertThat(jdbc.queryForObject("select count(*) from progress_note", Integer.class)).isZero();
    }

    @Test
    void projectsAreDistinctAndSorted() {
        service.create("A", "Zeta", null);
        service.create("B", "Alfa", null);
        service.create("C", "Zeta", null);
        service.create("D", null, null);

        assertThat(service.projects()).containsExactly("Alfa", "Zeta");
    }

    @Test
    void overdueIsComputedAgainstToday() {
        service.create("Mercoledì", null, WEDNESDAY);
        long done = service.create("Fatto", null, WEDNESDAY);
        service.create("Oggi", null, FRIDAY);
        service.advance(done);
        service.advance(done);

        assertThat(service.overdue()).extracting(TaskCard::title).containsExactly("Mercoledì");
        assertThat(service.overdue().getFirst().overdue()).isTrue();
    }

    @Test
    void moveAllOverdueOnAWorkdayMovesToToday() {
        service.create("Lunedì", null, MONDAY);
        service.create("Mercoledì", null, WEDNESDAY);

        assertThat(service.moveOverdue(null)).isEqualTo(2);

        assertThat(tasks.findAll()).extracting(Task::getDay).containsOnly(FRIDAY);
        assertThat(service.overdue()).isEmpty();
    }

    @Test
    void moveOverdueOnTheWeekendMovesToNextMonday() {
        long id = service.create("Venerdì", null, FRIDAY);
        clock.setToday(LocalDate.of(2026, 10, 4));

        assertThat(service.moveOverdue(id)).isEqualTo(1);

        assertThat(tasks.findById(id)).get().returns(NEXT_MONDAY, Task::getDay);
    }

    @Test
    void movingASingleTaskThatIsNotOverdueDoesNothing() {
        long id = service.create("Oggi", null, FRIDAY);

        assertThat(service.moveOverdue(id)).isZero();
        assertThatThrownBy(() -> service.moveOverdue(999L)).isInstanceOf(TaskNotFoundException.class);
    }
}
