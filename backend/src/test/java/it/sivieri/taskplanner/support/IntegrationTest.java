package it.sivieri.taskplanner.support;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.sivieri.taskplanner.task.TaskRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

/**
 * Base dei test di integrazione: un database SQLite vero su un file temporaneo, condiviso
 * da tutte le sottoclassi (stesso contesto Spring in cache) e svuotato prima di ogni test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestClockConfig.class)
public abstract class IntegrationTest {

    private static final Path DB = createDbPath();

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected TaskRepository tasks;

    @Autowired
    protected TestClock clock;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("planner.db-path", DB::toString);
    }

    @BeforeEach
    void resetState() {
        tasks.deleteAll();
        clock.reset();
    }

    private static Path createDbPath() {
        try {
            return Files.createTempDirectory("planner-it").resolve("planner.db");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Una risposta d'errore RFC 9457 con lo status indicato. */
    protected static ResultMatcher problem(HttpStatus expected) {
        return ResultMatcher.matchAll(
                status().is(expected.value()),
                content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    protected static ResultMatcher problem(HttpStatus expected, String detail) {
        return ResultMatcher.matchAll(problem(expected), jsonPath("$.detail").value(detail));
    }
}
