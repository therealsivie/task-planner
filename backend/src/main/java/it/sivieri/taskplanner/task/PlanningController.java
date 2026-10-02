package it.sivieri.taskplanner.task;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Le viste d'insieme: settimana, giorno, scaduti e l'elenco dei progetti per l'autocompletamento. */
@RestController
@RequestMapping("/api")
public class PlanningController {

    private final TaskService service;

    public PlanningController(TaskService service) {
        this.service = service;
    }

    /** {@code id} null, o corpo assente: tutti gli scaduti. */
    record MoveOverdueRequest(Long id) {
    }

    record MoveOverdueResult(int moved) {
    }

    @GetMapping("/week")
    WeekView week(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate today = service.today();
        List<DayColumn> days = service.week(date != null ? date : today);
        return new WeekView(days.getFirst().date(), today, days, service.unscheduled());
    }

    @GetMapping("/day")
    DayView day(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate today = service.today();
        LocalDate day = date != null ? date : today;
        return new DayView(day, today, Workdays.targetForOverdue(day), service.day(day));
    }

    @GetMapping("/overdue")
    OverdueView overdue() {
        LocalDate today = service.today();
        return new OverdueView(today, Workdays.targetForOverdue(today), service.overdue());
    }

    @GetMapping("/projects")
    List<String> projects() {
        return service.projects();
    }

    @PostMapping("/overdue/move")
    MoveOverdueResult moveOverdue(@RequestBody(required = false) MoveOverdueRequest request) {
        return new MoveOverdueResult(service.moveOverdue(request == null ? null : request.id()));
    }
}
