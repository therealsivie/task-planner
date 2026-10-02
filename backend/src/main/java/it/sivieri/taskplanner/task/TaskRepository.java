package it.sivieri.taskplanner.task;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data genera le query dal nome dei metodi: {@code findByDayIsNull} diventa {@code where day is null}. */
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByDayBetween(LocalDate from, LocalDate to);

    List<Task> findByDay(LocalDate day);

    List<Task> findByDayIsNull();

    /** I task scaduti: è la stessa regola di {@link Task#isOverdue}, eseguita dal db. */
    List<Task> findByDayBeforeAndStatusNot(LocalDate today, TaskStatus status);

    boolean existsByExternalId(String externalId);

    /** I progetti già usati, suggeriti nei form. */
    @Query("select distinct t.project from Task t where t.project is not null order by t.project")
    List<String> findProjects();
}
