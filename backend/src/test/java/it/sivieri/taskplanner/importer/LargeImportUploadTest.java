package it.sivieri.taskplanner.importer;

import static org.assertj.core.api.Assertions.assertThat;

import it.sivieri.taskplanner.task.TaskRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;

/**
 * MockMvc non passa dal parser multipart di Tomcat, quindi non applica i limiti di upload:
 * qui serve un server vero. Un export reale del gestionale supera facilmente il default di 1MB.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LargeImportUploadTest {

    private static final Path DB;

    static {
        try {
            DB = Files.createTempDirectory("planner-upload").resolve("planner.db");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("planner.db-path", DB::toString);
    }

    @Autowired
    TestRestTemplate http;

    @Autowired
    TaskRepository tasks;

    @Test
    void aTwoMegabyteExportIsAccepted() {
        String description = "x".repeat(2_000);
        String json = IntStream.rangeClosed(1, 1_000)
                .mapToObj(i -> "{\"id\": " + i + ", \"title\": \"Task " + i + "\", \"description\": \"" + description + "\"}")
                .collect(Collectors.joining(",", "[", "]"));
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        assertThat(bytes.length).isGreaterThan(2_000_000);

        ResponseEntity<String> response = http.postForEntity("/api/imports", multipart(bytes), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(tasks.count()).isEqualTo(1_000);
    }

    private static HttpEntity<LinkedMultiValueMap<String, Object>> multipart(byte[] bytes) {
        LinkedMultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return "export.json";
            }
        });
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return new HttpEntity<>(body, headers);
    }
}
