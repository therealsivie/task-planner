package it.sivieri.taskplanner.importer;

import static org.assertj.core.api.Assertions.assertThat;

import it.sivieri.taskplanner.support.IntegrationTest;
import it.sivieri.taskplanner.task.Task;
import it.sivieri.taskplanner.task.TaskStatus;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;

class TaskImportServiceTest extends IntegrationTest {

    @Autowired
    TaskImportService importer;

    @Test
    void theFirstImportCreatesOpenTasksAndExcludesClosedOnes() throws IOException {
        ImportResult result = importFixture();

        assertThat(result).isEqualTo(new ImportResult(2, 0, 2, java.util.List.of()));
        Task task = tasks.findAll().stream().filter(t -> "22867".equals(t.getExternalId())).findFirst().orElseThrow();
        assertThat(task.getTitle()).isEqualTo("Aggiornare la pagina dei contatti");
        assertThat(task.getProject()).isEqualTo("Demo");
        assertThat(task.getExternalUrl())
                .isEqualTo("https://gestionale.example.com/project/demo/tasks/aggiornare-la-pagina-dei-contatti");
        assertThat(task.getStatus()).isEqualTo(TaskStatus.NON_SCHEDULATO);
        assertThat(task.getDay()).isNull();
        assertThat(tasks.findAll()).extracting(Task::getProject).containsExactlyInAnyOrder("Demo", null);
    }

    @Test
    void theSecondImportSkipsWhatIsAlreadyThereWithoutTouchingIt() throws IOException {
        importFixture();
        Task existing = tasks.findAll().getFirst();
        existing.rename("Rinominato a mano", null);
        tasks.save(existing);

        ImportResult result = importFixture();

        assertThat(result.imported()).isZero();
        assertThat(result.skipped()).isEqualTo(2);
        assertThat(result.excluded()).isEqualTo(2);
        assertThat(tasks.count()).isEqualTo(2);
        assertThat(tasks.findById(existing.getId()).orElseThrow().getTitle()).isEqualTo("Rinominato a mano");
    }

    @Test
    void aSingleObjectIsAccepted() {
        ImportResult result = importJson("{\"id\": 1, \"title\": \"Singolo\", \"status\": \"todo\"}");

        assertThat(result.imported()).isEqualTo(1);
    }

    @Test
    void numericAndTextualIdsAreTheSameTask() {
        ImportResult result = importJson("[{\"id\": 5, \"title\": \"Primo\"}, {\"id\": \" 5 \", \"title\": \"Doppione\"}]");

        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.skipped()).isEqualTo(1);
        assertThat(tasks.findAll()).extracting(Task::getTitle).containsExactly("Primo");
    }

    @Test
    void closedStatusesAreExcludedIgnoringCase() {
        ImportResult result = importJson("[{\"id\": 1, \"title\": \"A\", \"status\": \"DONE\"},"
                + "{\"id\": 2, \"title\": \"B\", \"status\": \"Canceled\"}]");

        assertThat(result.excluded()).isEqualTo(2);
        assertThat(tasks.count()).isZero();
    }

    @Test
    void invalidRowsAreReportedAndTheOthersImported() {
        ImportResult result = importJson("["
                + "{\"title\": \"Senza id\"},"
                + "{\"id\": 2},"
                + "{\"id\": 3, \"title\": \"Progetto sbagliato\", \"project\": \"abc\"},"
                + "{\"id\": 4, \"title\": \"" + "x".repeat(201) + "\"},"
                + "\"non un oggetto\","
                + "{\"id\": 6, \"title\": \"Valido\"}"
                + "]");

        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.errors()).containsExactly(
                "Elemento 1: id mancante",
                "Elemento 2: titolo mancante",
                "Elemento 3: formato non valido",
                "Elemento 4: Il titolo non può superare 200 caratteri",
                "Elemento 5: formato non valido");
        assertThat(tasks.findAll()).extracting(Task::getTitle).containsExactly("Valido");
    }

    @Test
    void nonWebUrlsAreDropped() {
        importJson("[{\"id\": 1, \"title\": \"A\", \"url\": \"javascript:alert(1)\"}]");

        assertThat(tasks.findAll().getFirst().getExternalUrl()).isNull();
    }

    @Test
    void invalidJsonImportsNothing() {
        ImportResult result = importJson("[{\"id\": 1, \"title\": \"A\"},");

        assertThat(result).isEqualTo(ImportResult.failed("Il file non è un JSON valido"));
        assertThat(tasks.count()).isZero();
    }

    @Test
    void aScalarIsNotATaskList() {
        assertThat(importJson("42").errors())
                .containsExactly("Il file deve contenere un array di task o un singolo task");
        assertThat(importJson("").errors())
                .containsExactly("Il file deve contenere un array di task o un singolo task");
    }

    @Test
    void aNullElementIsAnErrorOnItsRow() {
        ImportResult result = importJson("[null, {\"id\": 1, \"title\": \"A\"}]");

        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.errors()).containsExactly("Elemento 1: formato non valido");
    }

    @Test
    void csvRowsBecomeUnscheduledTasksWithTheSameRulesAsJson() {
        ImportResult result = importCsv("""
                id;title;project;status;url
                101;Aggiornare la pagina dei contatti;Sito aziendale;doing;https://example.com/tasks/101
                102;Analisi della nuova area riservata;;todo;
                103;Correggere il footer;Sito aziendale;DONE;
                """);

        assertThat(result).isEqualTo(new ImportResult(2, 0, 1, java.util.List.of()));
        Task task = tasks.findAll().stream().filter(t -> "101".equals(t.getExternalId())).findFirst().orElseThrow();
        assertThat(task.getTitle()).isEqualTo("Aggiornare la pagina dei contatti");
        assertThat(task.getProject()).isEqualTo("Sito aziendale");
        assertThat(task.getExternalUrl()).isEqualTo("https://example.com/tasks/101");
        assertThat(task.getStatus()).isEqualTo(TaskStatus.NON_SCHEDULATO);
        Task bare = tasks.findAll().stream().filter(t -> "102".equals(t.getExternalId())).findFirst().orElseThrow();
        assertThat(bare.getProject()).isNull();
        assertThat(bare.getExternalUrl()).isNull();
    }

    @Test
    void aQuotedCsvValueMayContainTheSeparator() {
        importCsv("id;title\n1;\"Titolo; con punto e virgola\"\n");

        assertThat(tasks.findAll()).extracting(Task::getTitle).containsExactly("Titolo; con punto e virgola");
    }

    @Test
    void csvColumnsMayBeInAnyOrderAndExtraOnesAreIgnored() {
        ImportResult result = importCsv("title;priority;id\nA;high;7;\n");

        assertThat(result.imported()).isEqualTo(1);
        assertThat(tasks.findAll().getFirst().getExternalId()).isEqualTo("7");
    }

    @Test
    void anExcelCsvWithBomAndWindowsLineEndingsIsAccepted() {
        ImportResult result = importCsv("\uFEFFid;title\r\n1;Attività è già pronta\r\n");

        assertThat(result.imported()).isEqualTo(1);
        assertThat(tasks.findAll().getFirst().getTitle()).isEqualTo("Attività è già pronta");
    }

    @Test
    void csvRowErrorsReportTheFileLineAndDoNotStopTheOthers() {
        ImportResult result = importCsv("id;title\n;Senza id\n\n2;\n3;" + "x".repeat(201) + "\n4;Valido\n");

        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.errors()).containsExactly(
                "Riga 2: id mancante",
                "Riga 4: titolo mancante",
                "Riga 5: Il titolo non può superare 200 caratteri");
    }

    @Test
    void aCsvWithoutIdAndTitleColumnsImportsNothing() {
        ImportResult result = importCsv("1;Senza intestazione\n2;Altro\n");

        assertThat(result).isEqualTo(
                ImportResult.failed("La prima riga del CSV deve contenere i nomi delle colonne, almeno id e title"));
        assertThat(tasks.count()).isZero();
    }

    @Test
    void aMalformedCsvImportsNothing() {
        ImportResult result = importCsv("id;title\n1;A\n2;\"virgolette non chiuse\n");

        assertThat(result).isEqualTo(ImportResult.failed("Il file non è un CSV valido"));
        assertThat(tasks.count()).isZero();
    }

    @Test
    void aTaskImportedFromJsonIsSkippedWhenItComesBackInACsv() {
        importJson("[{\"id\": 5, \"title\": \"Da JSON\"}]");

        ImportResult result = importCsv("id;title\n5;Da CSV\n");

        assertThat(result.skipped()).isEqualTo(1);
        assertThat(tasks.findAll()).extracting(Task::getTitle).containsExactly("Da JSON");
    }

    private ImportResult importFixture() throws IOException {
        try (InputStream json = new ClassPathResource("import/gestionale-tasks.json").getInputStream()) {
            return importer.importJson(json);
        }
    }

    private ImportResult importJson(String json) {
        return importer.importJson(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    private ImportResult importCsv(String csv) {
        return importer.importCsv(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
    }
}
