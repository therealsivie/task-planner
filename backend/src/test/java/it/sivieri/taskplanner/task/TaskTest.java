package it.sivieri.taskplanner.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TaskTest {

    private static final Instant NOW = Instant.parse("2026-10-02T08:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 2);

    @Test
    void aTaskWithoutDayIsUnscheduled() {
        Task task = new Task("Scrivere il report", null, null, NOW);

        assertThat(task.getStatus()).isEqualTo(TaskStatus.NON_SCHEDULATO);
        assertThat(task.getDay()).isNull();
    }

    @Test
    void aTaskWithDayIsToDo() {
        Task task = new Task("Scrivere il report", null, TODAY, NOW);

        assertThat(task.getStatus()).isEqualTo(TaskStatus.DA_FARE);
        assertThat(task.getDay()).isEqualTo(TODAY);
    }

    @Test
    void schedulingAnUnscheduledTaskMakesItToDo() {
        Task task = new Task("Report", null, null, NOW);

        task.scheduleOn(TODAY);

        assertThat(task.getStatus()).isEqualTo(TaskStatus.DA_FARE);
        assertThat(task.getDay()).isEqualTo(TODAY);
    }

    @Test
    void reschedulingKeepsTheCurrentStatus() {
        Task task = new Task("Report", null, TODAY, NOW);
        task.advanceStatus();

        task.scheduleOn(TODAY.plusDays(3));

        assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_LAVORAZIONE);
        assertThat(task.getDay()).isEqualTo(TODAY.plusDays(3));
    }

    @Test
    void aTaskCannotBeCreatedOnTheWeekend() {
        assertThatThrownBy(() -> new Task("Report", null, LocalDate.of(2026, 10, 3), NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Si pianifica solo da lunedì a venerdì");
    }

    @Test
    void aTaskCannotBeScheduledOnTheWeekend() {
        Task task = new Task("Report", null, TODAY, NOW);

        assertThatThrownBy(() -> task.scheduleOn(LocalDate.of(2026, 10, 3)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Si pianifica solo da lunedì a venerdì");
        assertThatThrownBy(() -> task.scheduleOn(LocalDate.of(2026, 10, 4)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(task.getDay()).isEqualTo(TODAY);
    }

    @Test
    void unschedulingClearsDayAndStatus() {
        Task task = new Task("Report", null, TODAY, NOW);
        task.advanceStatus();

        task.unschedule();

        assertThat(task.getDay()).isNull();
        assertThat(task.getStatus()).isEqualTo(TaskStatus.NON_SCHEDULATO);
    }

    @Test
    void advanceCyclesThroughTheScheduledStatuses() {
        Task task = new Task("Report", null, TODAY, NOW);

        task.advanceStatus();
        assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_LAVORAZIONE);
        task.advanceStatus();
        assertThat(task.getStatus()).isEqualTo(TaskStatus.FATTO);
        task.advanceStatus();
        assertThat(task.getStatus()).isEqualTo(TaskStatus.DA_FARE);
    }

    @Test
    void anUnscheduledTaskCannotAdvance() {
        Task task = new Task("Report", null, null, NOW);

        assertThatThrownBy(task::advanceStatus)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Un task non schedulato non può avanzare di stato");
    }

    @Test
    void aTaskIsOverdueOnlyIfScheduledInThePastAndNotDone() {
        Task yesterday = new Task("Ieri", null, TODAY.minusDays(1), NOW);
        Task today = new Task("Oggi", null, TODAY, NOW);
        Task unscheduled = new Task("Senza giorno", null, null, NOW);
        Task done = new Task("Fatto", null, TODAY.minusDays(1), NOW);
        done.advanceStatus();
        done.advanceStatus();

        assertThat(yesterday.isOverdue(TODAY)).isTrue();
        assertThat(today.isOverdue(TODAY)).isFalse();
        assertThat(unscheduled.isOverdue(TODAY)).isFalse();
        assertThat(done.isOverdue(TODAY)).isFalse();
    }

    @Test
    void renameStripsAndTurnsABlankProjectIntoNull() {
        Task task = new Task("Report", "Demo", null, NOW);

        task.rename("  Nuovo titolo  ", "   ");

        assertThat(task.getTitle()).isEqualTo("Nuovo titolo");
        assertThat(task.getProject()).isNull();
    }

    @Test
    void theTitleIsRequiredAndLimited() {
        assertThatThrownBy(() -> new Task("   ", null, null, NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Il titolo è obbligatorio");
        assertThatThrownBy(() -> new Task("x".repeat(201), null, null, NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Il titolo non può superare 200 caratteri");
        assertThat(new Task("x".repeat(200), null, null, NOW).getTitle()).hasSize(200);
    }

    @Test
    void aFailedRenameLeavesTheTaskUnchanged() {
        Task task = new Task("Report", "Demo", null, NOW);

        assertThatThrownBy(() -> task.rename("Nuovo", "p".repeat(201)))
                .hasMessage("Il progetto non può superare 200 caratteri");

        assertThat(task.getTitle()).isEqualTo("Report");
        assertThat(task.getProject()).isEqualTo("Demo");
    }

    @Test
    void theLatestNoteIsTheLastOneAdded() {
        Task task = new Task("Report", null, TODAY, NOW);
        assertThat(task.latestNote()).isEmpty();

        task.addNote("Prima", NOW);
        task.addNote("  Seconda  ", NOW.plusSeconds(60));

        assertThat(task.latestNote()).get().extracting(ProgressNote::getText).isEqualTo("Seconda");
        assertThat(task.getNotes()).extracting(ProgressNote::getText).containsExactly("Seconda", "Prima");
    }

    @Test
    void aNoteCannotBeBlankOrTooLong() {
        Task task = new Task("Report", null, TODAY, NOW);

        assertThatThrownBy(() -> task.addNote("  ", NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La nota non può essere vuota");
        assertThatThrownBy(() -> task.addNote("x".repeat(4001), NOW))
                .hasMessage("La nota non può superare 4000 caratteri");
        assertThat(task.getNotes()).isEmpty();
    }

    @Test
    void importedTasksKeepOnlyWebUrls() {
        Task https = Task.importedFrom("1", "https://gestionale.example.com/t/1", "A", null, NOW);
        Task script = Task.importedFrom("2", "javascript:alert(1)", "B", null, NOW);
        Task tooLong = Task.importedFrom("3", "https://example.com/" + "a".repeat(1000), "C", null, NOW);
        Task broken = Task.importedFrom("4", "https://exa mple.com", "D", null, NOW);

        assertThat(https.getExternalUrl()).isEqualTo("https://gestionale.example.com/t/1");
        assertThat(https.getExternalId()).isEqualTo("1");
        assertThat(https.getStatus()).isEqualTo(TaskStatus.NON_SCHEDULATO);
        assertThat(script.getExternalUrl()).isNull();
        assertThat(tooLong.getExternalUrl()).isNull();
        assertThat(broken.getExternalUrl()).isNull();
    }

    @Test
    void theExternalIdIsLimited() {
        assertThatThrownBy(() -> Task.importedFrom("1".repeat(65), null, "Titolo", null, NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("L'id non può superare 64 caratteri");
        assertThat(Task.importedFrom("1".repeat(64), null, "Titolo", null, NOW).getExternalId()).hasSize(64);
    }
}
