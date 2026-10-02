package it.sivieri.taskplanner.task;

/**
 * Gli stati di un task. L'ordine delle costanti conta: è anche l'ordine delle card in colonna.
 * Sul db si salva il nome della costante, quindi rinominarne una richiede una migrazione.
 */
public enum TaskStatus {
    NON_SCHEDULATO("Non schedulato"),
    DA_FARE("Da fare"),
    IN_LAVORAZIONE("In lavorazione"),
    FATTO("Fatto");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
