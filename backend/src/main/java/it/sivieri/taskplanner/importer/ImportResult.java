package it.sivieri.taskplanner.importer;

import java.util.List;

public record ImportResult(int imported, int skipped, int excluded, List<String> errors) {

    public ImportResult {
        errors = List.copyOf(errors);
    }

    static ImportResult failed(String error) {
        return new ImportResult(0, 0, 0, List.of(error));
    }
}
