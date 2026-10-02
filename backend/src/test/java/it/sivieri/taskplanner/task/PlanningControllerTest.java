package it.sivieri.taskplanner.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.sivieri.taskplanner.support.IntegrationTest;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

class PlanningControllerTest extends IntegrationTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 9, 28);
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 9, 30);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 10, 2);

    @Autowired
    TaskService service;

    @Test
    void theCurrentWeekWithItsTasks() throws Exception {
        service.create("Task di mercoledì", "Demo", WEDNESDAY);
        service.create("Task senza giorno", null, null);

        mvc.perform(get("/api/week"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monday").value("2026-09-28"))
                .andExpect(jsonPath("$.today").value("2026-10-02"))
                .andExpect(jsonPath("$.days", hasSize(5)))
                .andExpect(jsonPath("$.days[2].date").value("2026-09-30"))
                .andExpect(jsonPath("$.days[2].tasks[0].title").value("Task di mercoledì"))
                .andExpect(jsonPath("$.days[2].tasks[0].project").value("Demo"))
                .andExpect(jsonPath("$.days[2].tasks[0].status").value("DA_FARE"))
                .andExpect(jsonPath("$.days[4].today").value(true))
                .andExpect(jsonPath("$.days[0].today").value(false))
                .andExpect(jsonPath("$.unscheduled[0].title").value("Task senza giorno"))
                .andExpect(jsonPath("$.unscheduled[0].day").value(nullValue()));
    }

    @Test
    void cardsAreFlaggedOverdueRelativeToToday() throws Exception {
        service.create("Scaduto", null, WEDNESDAY);
        service.create("Di oggi", null, FRIDAY);

        mvc.perform(get("/api/week"))
                .andExpect(jsonPath("$.days[2].tasks[0].overdue").value(true))
                .andExpect(jsonPath("$.days[4].tasks[0].overdue").value(false));
    }

    @Test
    void onTheWeekendTheDefaultWeekIsTheNextOne() throws Exception {
        clock.setToday(LocalDate.of(2026, 10, 3));

        mvc.perform(get("/api/week")).andExpect(jsonPath("$.monday").value("2026-10-05"));
    }

    @Test
    void anyDayShowsItsWeek() throws Exception {
        mvc.perform(get("/api/week").param("date", "2026-10-07"))
                .andExpect(jsonPath("$.monday").value("2026-10-05"))
                .andExpect(jsonPath("$.today").value("2026-10-02"));
    }

    @Test
    void anInvalidWeekDateIsABadRequest() throws Exception {
        mvc.perform(get("/api/week").param("date", "abc")).andExpect(problem(HttpStatus.BAD_REQUEST));
    }

    @Test
    void projectsListsTheKnownProjects() throws Exception {
        service.create("Task", "Demo", null);

        mvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", contains("Demo")));
    }

    @Test
    void aDayIsGroupedByStatus() throws Exception {
        long doing = service.create("Task in corso", null, WEDNESDAY);
        service.advance(doing);

        mvc.perform(get("/api/day").param("date", "2026-09-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-09-30"))
                .andExpect(jsonPath("$.today").value("2026-10-02"))
                .andExpect(jsonPath("$.createDay").value("2026-09-30"))
                .andExpect(jsonPath("$.groups[*].status", contains("DA_FARE", "IN_LAVORAZIONE", "FATTO")))
                .andExpect(jsonPath("$.groups[0].tasks", hasSize(0)))
                .andExpect(jsonPath("$.groups[1].tasks[0].title").value("Task in corso"))
                .andExpect(jsonPath("$.groups[2].tasks", hasSize(0)));
    }

    @Test
    void onAWeekendDayNewTasksGoToMonday() throws Exception {
        mvc.perform(get("/api/day").param("date", "2026-10-03"))
                .andExpect(jsonPath("$.createDay").value("2026-10-05"));
    }

    @Test
    void theDefaultDayIsToday() throws Exception {
        mvc.perform(get("/api/day")).andExpect(jsonPath("$.date").value("2026-10-02"));
    }

    @Test
    void anInvalidDayDateIsABadRequest() throws Exception {
        mvc.perform(get("/api/day").param("date", "2026-13-01")).andExpect(problem(HttpStatus.BAD_REQUEST));
    }

    @Test
    void overdueTasksAreRelativeToTodayNotToTheShownDay() throws Exception {
        service.create("Task di mercoledì", null, WEDNESDAY);

        mvc.perform(get("/api/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.today").value("2026-10-02"))
                .andExpect(jsonPath("$.target").value("2026-10-02"))
                .andExpect(jsonPath("$.tasks[0].title").value("Task di mercoledì"))
                .andExpect(jsonPath("$.tasks[0].overdue").value(true));
    }

    @Test
    void onTheWeekendOverdueTasksTargetMonday() throws Exception {
        service.create("Task di venerdì", null, FRIDAY);
        clock.setToday(LocalDate.of(2026, 10, 3));

        mvc.perform(get("/api/overdue"))
                .andExpect(jsonPath("$.target").value("2026-10-05"))
                .andExpect(jsonPath("$.tasks", hasSize(1)));
    }

    @Test
    void withoutOverdueTasksTheListIsEmpty() throws Exception {
        service.create("Task di oggi", null, FRIDAY);

        mvc.perform(get("/api/overdue")).andExpect(jsonPath("$.tasks", hasSize(0)));
    }

    @Test
    void movesAllOverdueTasksWithoutABody() throws Exception {
        service.create("Uno", null, MONDAY);
        service.create("Due", null, WEDNESDAY);

        mvc.perform(post("/api/overdue/move"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moved").value(2));

        assertThat(tasks.findAll()).extracting(Task::getDay).containsOnly(FRIDAY);
    }

    @Test
    void movesASingleOverdueTask() throws Exception {
        long first = service.create("Uno", null, MONDAY);
        long second = service.create("Due", null, WEDNESDAY);

        mvc.perform(post("/api/overdue/move").contentType(MediaType.APPLICATION_JSON).content("{\"id\": " + first + "}"))
                .andExpect(jsonPath("$.moved").value(1));

        assertThat(tasks.findById(first).orElseThrow().getDay()).isEqualTo(FRIDAY);
        assertThat(tasks.findById(second).orElseThrow().getDay()).isEqualTo(WEDNESDAY);
    }

    @Test
    void onTheWeekendOverdueTasksMoveToMonday() throws Exception {
        long id = service.create("Uno", null, FRIDAY);
        clock.setToday(LocalDate.of(2026, 10, 4));

        mvc.perform(post("/api/overdue/move")).andExpect(jsonPath("$.moved").value(1));

        assertThat(tasks.findById(id).orElseThrow().getDay()).isEqualTo(LocalDate.of(2026, 10, 5));
    }

    @Test
    void movingAMissingTaskIsNotFound() throws Exception {
        mvc.perform(post("/api/overdue/move").contentType(MediaType.APPLICATION_JSON).content("{\"id\": 999}"))
                .andExpect(problem(HttpStatus.NOT_FOUND, "Task 999 non trovato"));
    }

    @Test
    void aNonWebExternalUrlNeverReachesTheClient() throws Exception {
        tasks.save(Task.importedFrom("1", "javascript:alert(2)", "Importato", null, Instant.now()));

        mvc.perform(get("/api/week"))
                .andExpect(jsonPath("$.unscheduled[0].title").value("Importato"))
                .andExpect(jsonPath("$.unscheduled[0].externalUrl").value(nullValue()));
    }
}
