package it.sivieri.taskplanner.importer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvParser;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import it.sivieri.taskplanner.task.Task;
import it.sivieri.taskplanner.task.TaskRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Importa i task da un file JSON o CSV.
 *
 * <p>Il file viene letto per intero prima di salvare: un errore di sintassi non importa niente.
 * Poi ogni task si valuta da solo: uno sbagliato finisce tra gli errori senza fermare gli altri.
 * Un task già presente (stesso id esterno) viene saltato, quindi reimportare lo stesso file non
 * crea doppioni.
 */
@Service
public class TaskImportService {

    // Stati per cui il task non serve più nel planner.
    private static final Set<String> CLOSED_STATUSES = Set.of("done", "canceled");

    // Intestazione obbligatoria e separatore ';', quello di Excel con le impostazioni italiane.
    private static final ObjectReader CSV_READER = new CsvMapper()
            .readerForMapOf(String.class)
            .with(CsvSchema.emptySchema().withHeader().withColumnSeparator(';'))
            .with(CsvParser.Feature.SKIP_EMPTY_LINES)
            .with(CsvParser.Feature.IGNORE_TRAILING_UNMAPPABLE);

    private final ObjectMapper mapper;
    private final TaskRepository tasks;
    private final Clock clock;

    public TaskImportService(ObjectMapper mapper, TaskRepository tasks, Clock clock) {
        this.mapper = mapper;
        this.tasks = tasks;
        this.clock = clock;
    }

    @Transactional
    public ImportResult importJson(InputStream json) {
        JsonNode root;
        try {
            root = mapper.readTree(json);
        } catch (IOException e) {
            return ImportResult.failed("Il file non è un JSON valido");
        }
        if (root == null || !(root.isArray() || root.isObject())) {
            return ImportResult.failed("Il file deve contenere un array di task o un singolo task");
        }
        // Un array JSON si scorre elemento per elemento; un task singolo diventa una lista di uno.
        Iterable<JsonNode> nodes = root.isArray() ? root : List.of(root);

        List<Row> rows = new ArrayList<>();
        int position = 0;
        for (JsonNode node : nodes) {
            position++;
            rows.add(new Row("Elemento " + position, fromJson(node)));
        }
        return importRows(rows);
    }

    @Transactional
    public ImportResult importCsv(InputStream csv) {
        List<Row> rows = new ArrayList<>();
        try (MappingIterator<Map<String, String>> lines = CSV_READER.readValues(csv)) {
            // L'intestazione si legge insieme alla prima riga: prima di hasNextValue() le colonne non ci sono.
            boolean hasRows = lines.hasNextValue();
            CsvSchema columns = (CsvSchema) lines.getParserSchema();
            if (columns.column("id") == null || columns.column("title") == null) {
                return ImportResult.failed(
                        "La prima riga del CSV deve contenere i nomi delle colonne, almeno id e title");
            }
            while (hasRows) {
                int line = lines.getCurrentLocation().getLineNr();
                rows.add(new Row("Riga " + line, fromCsv(lines.nextValue())));
                hasRows = lines.hasNextValue();
            }
        } catch (IOException | RuntimeException e) {
            return ImportResult.failed("Il file non è un CSV valido");
        }
        return importRows(rows);
    }

    /** Null se l'elemento non ha la forma di un task: anche un {@code null} nell'array. */
    private GestionaleTask fromJson(JsonNode node) {
        try {
            return mapper.treeToValue(node, GestionaleTask.class);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            return null;
        }
    }

    /** Il CSV è piatto: la colonna project contiene direttamente il nome del progetto. */
    private static GestionaleTask fromCsv(Map<String, String> values) {
        return new GestionaleTask(values.get("id"), values.get("title"),
                new GestionaleTask.Project(values.get("project")), values.get("status"), values.get("url"));
    }

    private ImportResult importRows(List<Row> rows) {
        int imported = 0;
        int skipped = 0;
        int excluded = 0;
        List<String> errors = new ArrayList<>();

        for (Row row : rows) {
            String prefix = row.label() + ": ";
            GestionaleTask item = row.task();
            if (item == null) {
                errors.add(prefix + "formato non valido");
                continue;
            }
            // id è una String: Jackson accetta sia 5 sia "5", e con strip() anche " 5 " è lo stesso task.
            String id = item.id() == null ? "" : item.id().strip();
            if (id.isEmpty()) {
                errors.add(prefix + "id mancante");
                continue;
            }
            if (item.title() == null || item.title().isBlank()) {
                errors.add(prefix + "titolo mancante");
                continue;
            }
            if (item.status() != null && CLOSED_STATUSES.contains(item.status().toLowerCase(Locale.ROOT))) {
                excluded++;
                continue;
            }
            // Con gli id IDENTITY il save esegue subito l'INSERT: la query vede anche i task salvati
            // poco prima in questo import, quindi copre pure i doppioni dentro lo stesso file.
            if (tasks.existsByExternalId(id)) {
                skipped++;
                continue;
            }
            try {
                tasks.save(Task.importedFrom(id, item.url(), item.title(), item.projectName(), clock.instant()));
                imported++;
            } catch (IllegalArgumentException e) {
                // Titolo o id troppo lunghi: il messaggio è quello di Task.
                errors.add(prefix + e.getMessage());
            }
        }
        return new ImportResult(imported, skipped, excluded, errors);
    }

    /** Un task letto dal file, con la sua posizione per i messaggi; task null se illeggibile. */
    private record Row(String label, GestionaleTask task) {
    }
}
