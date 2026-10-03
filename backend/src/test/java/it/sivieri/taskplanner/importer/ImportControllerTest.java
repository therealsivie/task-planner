package it.sivieri.taskplanner.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.sivieri.taskplanner.support.IntegrationTest;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

class ImportControllerTest extends IntegrationTest {

    @Test
    void importsTheFileAndReturnsTheSummary() throws Exception {
        mvc.perform(multipart("/api/imports").file(json("[{\"id\": 1, \"title\": \"A\"}, {\"title\": \"B\"}]")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(1))
                .andExpect(jsonPath("$.skipped").value(0))
                .andExpect(jsonPath("$.excluded").value(0))
                .andExpect(jsonPath("$.errors", contains("Elemento 2: id mancante")));

        assertThat(tasks.count()).isEqualTo(1);
    }

    @Test
    void anInvalidJsonIsReportedInTheSummaryNotAsAnHttpError() throws Exception {
        mvc.perform(multipart("/api/imports").file(json("non è json")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(0))
                .andExpect(jsonPath("$.errors", hasSize(1)));
    }

    @Test
    void aFileWithCsvExtensionIsReadAsCsv() throws Exception {
        MockMultipartFile csv = new MockMultipartFile(
                "file", "Tasks.CSV", "application/vnd.ms-excel", "id;title\n1;A\n;B\n".getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/api/imports").file(csv))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(1))
                .andExpect(jsonPath("$.errors", contains("Riga 3: id mancante")));
    }

    @Test
    void anEmptyOrMissingFileIsABadRequest() throws Exception {
        mvc.perform(multipart("/api/imports").file(new MockMultipartFile("file", "vuoto.json", "application/json", new byte[0])))
                .andExpect(problem(HttpStatus.BAD_REQUEST, "Seleziona un file JSON o CSV da importare"));
        mvc.perform(multipart("/api/imports"))
                .andExpect(problem(HttpStatus.BAD_REQUEST, "Seleziona un file JSON o CSV da importare"));
    }

    private static MockMultipartFile json(String content) {
        return new MockMultipartFile("file", "tasks.json", "application/json", content.getBytes(StandardCharsets.UTF_8));
    }
}
