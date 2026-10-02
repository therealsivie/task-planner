package it.sivieri.taskplanner.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.sivieri.taskplanner.support.IntegrationTest;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class TaskControllerTest extends IntegrationTest {

    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 9, 30);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 10, 2);

    @Autowired
    TaskService service;

    @Test
    void createsATaskAndReturnsItsLocation() throws Exception {
        MvcResult result = mvc.perform(json(post("/api/tasks"), """
                        {"title": "Nuovo", "project": "Demo", "day": "2026-09-30"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Nuovo"))
                .andExpect(jsonPath("$.project").value("Demo"))
                .andExpect(jsonPath("$.day").value("2026-09-30"))
                .andExpect(jsonPath("$.status").value("DA_FARE"))
                .andReturn();

        Task saved = tasks.findAll().getFirst();
        assertThat(result.getResponse().getHeader("Location")).isEqualTo("/api/tasks/" + saved.getId());
    }

    @Test
    void aTaskWithoutDayIsUnscheduled() throws Exception {
        mvc.perform(json(post("/api/tasks"), """
                        {"title": "Senza giorno", "project": null, "day": null}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NON_SCHEDULATO"))
                .andExpect(jsonPath("$.day").value(nullValue()));
    }

    @Test
    void aBlankTitleIsRejectedWithTheDomainMessage() throws Exception {
        mvc.perform(json(post("/api/tasks"), """
                        {"title": "  ", "day": "2026-09-30"}
                        """))
                .andExpect(problem(HttpStatus.BAD_REQUEST, "Il titolo è obbligatorio"));

        assertThat(tasks.count()).isZero();
    }

    @Test
    void aTaskCannotBeCreatedOnTheWeekend() throws Exception {
        mvc.perform(json(post("/api/tasks"), """
                        {"title": "Sabato", "day": "2026-10-03"}
                        """))
                .andExpect(problem(HttpStatus.BAD_REQUEST, "Si pianifica solo da lunedì a venerdì"));
    }

    @Test
    void aMalformedBodyIsABadRequest() throws Exception {
        mvc.perform(json(post("/api/tasks"), "{\"title\": "))
                .andExpect(problem(HttpStatus.BAD_REQUEST));

        assertThat(tasks.count()).isZero();
    }

    @Test
    void advancesTheStatus() throws Exception {
        long id = service.create("Task", null, FRIDAY);

        mvc.perform(post("/api/tasks/{id}/advance", id)).andExpect(status().isNoContent());

        assertThat(tasks.findById(id).orElseThrow().getStatus()).isEqualTo(TaskStatus.IN_LAVORAZIONE);
    }

    @Test
    void advancingAnUnscheduledTaskIsAConflict() throws Exception {
        long id = service.create("Task", null, null);

        mvc.perform(post("/api/tasks/{id}/advance", id)).andExpect(problem(HttpStatus.CONFLICT));
    }

    @Test
    void aMissingTaskIsNotFound() throws Exception {
        mvc.perform(get("/api/tasks/999")).andExpect(problem(HttpStatus.NOT_FOUND, "Task 999 non trovato"));
        mvc.perform(post("/api/tasks/999/advance")).andExpect(problem(HttpStatus.NOT_FOUND));
        mvc.perform(json(put("/api/tasks/999/day"), "{\"day\": \"2026-09-30\"}"))
                .andExpect(problem(HttpStatus.NOT_FOUND));
    }

    @Test
    void schedulesAndUnschedulesATask() throws Exception {
        long id = service.create("Task", null, FRIDAY);

        mvc.perform(json(put("/api/tasks/{id}/day", id), "{\"day\": \"2026-09-30\"}"))
                .andExpect(status().isNoContent());
        assertThat(tasks.findById(id).orElseThrow().getDay()).isEqualTo(WEDNESDAY);

        mvc.perform(json(put("/api/tasks/{id}/day", id), "{\"day\": null}"))
                .andExpect(status().isNoContent());
        Task unscheduled = tasks.findById(id).orElseThrow();
        assertThat(unscheduled.getDay()).isNull();
        assertThat(unscheduled.getStatus()).isEqualTo(TaskStatus.NON_SCHEDULATO);
    }

    @Test
    void schedulingOnTheWeekendIsRejectedAndChangesNothing() throws Exception {
        long id = service.create("Task", null, FRIDAY);

        mvc.perform(json(put("/api/tasks/{id}/day", id), "{\"day\": \"2026-10-03\"}"))
                .andExpect(problem(HttpStatus.BAD_REQUEST, "Si pianifica solo da lunedì a venerdì"));

        assertThat(tasks.findById(id).orElseThrow().getDay()).isEqualTo(FRIDAY);
    }

    @Test
    void anInvalidDayIsABadRequest() throws Exception {
        long id = service.create("Task", null, FRIDAY);

        mvc.perform(json(put("/api/tasks/{id}/day", id), "{\"day\": \"30/09/2026\"}"))
                .andExpect(problem(HttpStatus.BAD_REQUEST));
        mvc.perform(json(post("/api/tasks"), "{\"title\": \"T\", \"day\": \"30/09/2026\"}"))
                .andExpect(problem(HttpStatus.BAD_REQUEST));

        assertThat(tasks.findById(id).orElseThrow().getDay()).isEqualTo(FRIDAY);
        assertThat(tasks.count()).isEqualTo(1);
    }

    @Test
    void theDetailListsNotesFromTheNewestWithLocalTime() throws Exception {
        long id = service.create("Task", "Demo", FRIDAY);
        service.addNote(id, "Prima nota");
        clock.advance(Duration.ofMinutes(5));
        service.addNote(id, "<b>Seconda</b>");

        mvc.perform(get("/api/tasks/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Task"))
                .andExpect(jsonPath("$.notes[0].text").value("<b>Seconda</b>"))
                .andExpect(jsonPath("$.notes[0].createdAt").value("2026-10-02T10:05:00"))
                .andExpect(jsonPath("$.notes[1].text").value("Prima nota"));
    }

    @Test
    void notesAreAddedAndBlankNotesRejected() throws Exception {
        long id = service.create("Task", null, FRIDAY);

        mvc.perform(json(post("/api/tasks/{id}/notes", id), "{\"text\": \"Fatta l'analisi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes[0].text").value("Fatta l'analisi"));
        mvc.perform(json(post("/api/tasks/{id}/notes", id), "{\"text\": \" \"}"))
                .andExpect(problem(HttpStatus.BAD_REQUEST, "La nota non può essere vuota"));
    }

    @Test
    void renamesATaskAndClearsAnEmptyProject() throws Exception {
        long id = service.create("Vecchio", "Demo", FRIDAY);

        mvc.perform(json(patch("/api/tasks/{id}", id), "{\"title\": \"Nuovo\", \"project\": \"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Nuovo"))
                .andExpect(jsonPath("$.project").value(nullValue()));
    }

    @Test
    void renamingToABlankTitleIsRejected() throws Exception {
        long id = service.create("Vecchio", null, FRIDAY);

        mvc.perform(json(patch("/api/tasks/{id}", id), "{\"title\": \"\"}"))
                .andExpect(problem(HttpStatus.BAD_REQUEST, "Il titolo è obbligatorio"));

        assertThat(tasks.findById(id).orElseThrow().getTitle()).isEqualTo("Vecchio");
    }

    @Test
    void deletesATask() throws Exception {
        long id = service.create("Task", null, FRIDAY);

        mvc.perform(delete("/api/tasks/{id}", id)).andExpect(status().isNoContent());

        assertThat(tasks.count()).isZero();
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
