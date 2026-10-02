package it.sivieri.taskplanner.task;

/**
 * La richiesta è sensata ma lo stato attuale del task non la permette (409). Dalla UI capita solo
 * con dati vecchi, per esempio se il task è stato tolto dalla pianificazione in un'altra scheda.
 */
public class TaskNotScheduledException extends RuntimeException {

    public TaskNotScheduledException(long id) {
        super("Il task " + id + " non è schedulato: assegnagli un giorno prima di avanzarne lo stato");
    }
}
