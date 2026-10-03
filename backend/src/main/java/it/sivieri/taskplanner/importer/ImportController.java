package it.sivieri.taskplanner.importer;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/imports")
public class ImportController {

    private final TaskImportService importer;

    public ImportController(TaskImportService importer) {
        this.importer = importer;
    }

    /**
     * Il formato si sceglie dall'estensione: il content-type di un CSV cambia da browser a browser
     * (Windows lo manda come application/vnd.ms-excel). Un file non valido non è un errore HTTP: il
     * motivo finisce in ImportResult.errors.
     */
    @PostMapping
    ImportResult upload(@RequestParam(required = false) MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Seleziona un file JSON o CSV da importare");
        }
        try (InputStream content = file.getInputStream()) {
            return isCsv(file) ? importer.importCsv(content) : importer.importJson(content);
        } catch (IOException e) {
            return ImportResult.failed("Impossibile leggere il file caricato");
        }
    }

    private static boolean isCsv(MultipartFile file) {
        String name = file.getOriginalFilename();
        return name != null && name.toLowerCase(Locale.ROOT).endsWith(".csv");
    }
}
