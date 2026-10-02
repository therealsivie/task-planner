package it.sivieri.taskplanner.task;

import java.net.URI;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Le modifiche ai singoli task. Le operazioni della pagina di dettaglio restituiscono il TaskDetail
 * aggiornato; i comandi della board (avanza, sposta) rispondono 204 e la board rilegge i suoi dati.
 * Gli errori di validazione di {@link Task} arrivano come IllegalArgumentException e diventano 400
 * in ApiExceptionHandler.
 */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService service;

    public TaskController(TaskService service) {
        this.service = service;
    }

    record CreateTaskRequest(String title, String project, LocalDate day) {
    }

    record RenameTaskRequest(String title, String project) {
    }

    /** {@code day} null: il task torna tra i non schedulati. */
    record ScheduleRequest(LocalDate day) {
    }

    record NoteRequest(String text) {
    }

    @GetMapping("/{id}")
    TaskDetail detail(@PathVariable long id) {
        return service.detail(id);
    }

    @PostMapping
    ResponseEntity<TaskDetail> create(@RequestBody CreateTaskRequest request) {
        long id = service.create(request.title(), request.project(), request.day());
        return ResponseEntity.created(URI.create("/api/tasks/" + id)).body(service.detail(id));
    }

    @PatchMapping("/{id}")
    TaskDetail rename(@PathVariable long id, @RequestBody RenameTaskRequest request) {
        service.rename(id, request.title(), request.project());
        return service.detail(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        service.delete(id);
    }

    @PutMapping("/{id}/day")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void schedule(@PathVariable long id, @RequestBody ScheduleRequest request) {
        service.schedule(id, request.day());
    }

    @PostMapping("/{id}/advance")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void advance(@PathVariable long id) {
        service.advance(id);
    }

    @PostMapping("/{id}/notes")
    TaskDetail addNote(@PathVariable long id, @RequestBody NoteRequest request) {
        service.addNote(id, request.text());
        return service.detail(id);
    }
}
