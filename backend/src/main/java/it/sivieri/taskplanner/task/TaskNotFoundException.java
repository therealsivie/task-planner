package it.sivieri.taskplanner.task;

public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(long id) {
        super("Task " + id + " non trovato");
    }
}
