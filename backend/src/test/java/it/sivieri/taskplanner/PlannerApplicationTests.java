package it.sivieri.taskplanner;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class PlannerApplicationTests {

    private static final Path DB = createDbPath();

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("planner.db-path", DB::toString);
    }

    @Test
    void startsAndCreatesTheDatabaseInAMissingFolder() {
        assertThat(DB).exists();
    }

    private static Path createDbPath() {
        try {
            return Files.createTempDirectory("planner-test").resolve("nested/planner.db");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
