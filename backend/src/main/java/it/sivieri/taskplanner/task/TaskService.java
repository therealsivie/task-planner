package it.sivieri.taskplanner.task;

import static java.util.stream.Collectors.groupingBy;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Il punto da cui passano tutte le operazioni sui task: apre la transazione, legge l'ora dal
 * {@link Clock} e converte le entità nei record per le viste. Le regole vere stanno in {@link Task}.
 *
 * <p>Dentro una transazione le modifiche alle entità caricate vengono scritte da sole al commit
 * (dirty checking di JPA): per questo rename, advance e schedule non chiamano {@code save}.
 */
@Service
@Transactional
public class TaskService {

    // Per stato (ordine dell'enum), poi dal più vecchio; l'id decide a parità di istante.
    private static final Comparator<Task> BOARD_ORDER = Comparator.comparing(Task::getStatus)
            .thenComparing(Task::getCreatedAt)
            .thenComparing(Task::getId);

    private static final Comparator<Task> OVERDUE_ORDER = Comparator.comparing(Task::getDay)
            .thenComparing(BOARD_ORDER);

    // NON_SCHEDULATO manca: un task che ha un giorno non può esserlo.
    private static final List<TaskStatus> DAY_GROUPS =
            List.of(TaskStatus.DA_FARE, TaskStatus.IN_LAVORAZIONE, TaskStatus.FATTO);

    private final TaskRepository tasks;
    private final Clock clock;

    public TaskService(TaskRepository tasks, Clock clock) {
        this.tasks = tasks;
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    /** Le colonne lunedì–venerdì della settimana di {@code anyDay}, caricate con una sola query. */
    @Transactional(readOnly = true)
    public List<DayColumn> week(LocalDate anyDay) {
        List<LocalDate> days = Workdays.weekOf(anyDay);
        LocalDate today = today();
        Map<LocalDate, List<TaskCard>> byDay = cards(tasks.findByDayBetween(days.getFirst(), days.getLast()),
                BOARD_ORDER).stream().collect(groupingBy(TaskCard::day));
        return days.stream()
                .map(day -> new DayColumn(day, day.equals(today), byDay.getOrDefault(day, List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskCard> unscheduled() {
        return cards(tasks.findByDayIsNull(), BOARD_ORDER);
    }

    @Transactional(readOnly = true)
    public List<StatusGroup> day(LocalDate date) {
        Map<TaskStatus, List<TaskCard>> byStatus = cards(tasks.findByDay(date), BOARD_ORDER).stream()
                .collect(groupingBy(TaskCard::status));
        return DAY_GROUPS.stream()
                .map(status -> new StatusGroup(status, byStatus.getOrDefault(status, List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskCard> overdue() {
        return cards(tasks.findByDayBeforeAndStatusNot(today(), TaskStatus.FATTO), OVERDUE_ORDER);
    }

    @Transactional(readOnly = true)
    public List<String> projects() {
        return tasks.findProjects();
    }

    @Transactional(readOnly = true)
    public TaskDetail detail(long id) {
        return TaskDetail.of(find(id), clock.getZone());
    }

    public long create(String title, String project, LocalDate day) {
        return tasks.save(new Task(title, project, day, clock.instant())).getId();
    }

    public void rename(long id, String title, String project) {
        find(id).rename(title, project);
    }

    public void delete(long id) {
        tasks.delete(find(id));
    }

    public void advance(long id) {
        Task task = find(id);
        // Controllato qui per rispondere 409 invece del 500 dell'IllegalStateException di Task.
        if (task.getStatus() == TaskStatus.NON_SCHEDULATO) {
            throw new TaskNotScheduledException(id);
        }
        task.advanceStatus();
    }

    /** {@code day} null: la card è stata trascinata tra i non schedulati. */
    public void schedule(long id, LocalDate day) {
        Task task = find(id);
        if (day == null) {
            task.unschedule();
        } else {
            task.scheduleOn(day);
        }
    }

    public void addNote(long id, String text) {
        find(id).addNote(text, clock.instant());
    }

    /**
     * Sposta su {@link Workdays#targetForOverdue} il task indicato, o tutti i task scaduti se
     * {@code id} è null. Restituisce quanti task sono stati spostati.
     */
    public int moveOverdue(Long id) {
        LocalDate today = today();
        List<Task> candidates = id == null
                ? tasks.findByDayBeforeAndStatusNot(today, TaskStatus.FATTO)
                : List.of(find(id));
        int moved = 0;
        for (Task task : candidates) {
            // Per il singolo id: da una pagina vecchia può arrivare un task non più scaduto.
            if (task.isOverdue(today)) {
                task.scheduleOn(Workdays.targetForOverdue(today));
                moved++;
            }
        }
        return moved;
    }

    private Task find(long id) {
        return tasks.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }

    private List<TaskCard> cards(List<Task> found, Comparator<Task> order) {
        LocalDate today = today();
        return found.stream().sorted(order).map(task -> TaskCard.of(task, today)).toList();
    }
}
