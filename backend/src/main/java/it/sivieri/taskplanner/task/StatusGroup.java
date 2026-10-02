package it.sivieri.taskplanner.task;

import java.util.List;

/** Un gruppo della vista Giorno: i task di quel giorno in un certo stato. */
public record StatusGroup(TaskStatus status, List<TaskCard> tasks) {
}
