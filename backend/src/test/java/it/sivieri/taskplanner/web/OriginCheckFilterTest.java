package it.sivieri.taskplanner.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.sivieri.taskplanner.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class OriginCheckFilterTest extends IntegrationTest {

    @ParameterizedTest
    @ValueSource(strings = {"http://evil.example", "http://localhost:9999", "null", "not a url"})
    void aPostFromAnotherOriginIsForbidden(String origin) throws Exception {
        mvc.perform(createTask("Intruso")
                        .header("Host", "localhost:8080")
                        .header("Origin", origin))
                .andExpect(status().isForbidden());
        assertThat(tasks.count()).isZero();
    }

    @Test
    void aPostFromThePlannerItselfIsAccepted() throws Exception {
        mvc.perform(createTask("Mio")
                        .header("Host", "localhost:8080")
                        .header("Origin", "http://LOCALHOST:8080"))
                .andExpect(status().isCreated());
        assertThat(tasks.count()).isEqualTo(1);
    }

    @Test
    void aPostWithoutOriginIsAccepted() throws Exception {
        mvc.perform(createTask("Da curl").header("Host", "localhost:8080"))
                .andExpect(status().isCreated());
    }

    @Test
    void aGetWithAForeignHostIsForbidden() throws Exception {
        mvc.perform(get("/api/week").header("Host", "evil.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aPostWithAForeignHostIsForbiddenEvenIfOriginMatches() throws Exception {
        mvc.perform(createTask("Intruso")
                        .header("Host", "evil.example")
                        .header("Origin", "http://evil.example"))
                .andExpect(status().isForbidden());
        assertThat(tasks.count()).isZero();
    }

    @Test
    void theLoopbackAddressIsAcceptedOnAnyPort() throws Exception {
        mvc.perform(get("/api/week").header("Host", "127.0.0.1:8080")).andExpect(status().isOk());
        mvc.perform(get("/api/week").header("Host", "localhost:3000")).andExpect(status().isOk());
    }

    @Test
    void readsFromAnotherOriginAreNeverBlocked() throws Exception {
        mvc.perform(get("/api/week").header("Host", "localhost:8080").header("Origin", "http://evil.example"))
                .andExpect(status().isOk());
    }

    private static MockHttpServletRequestBuilder createTask(String title) {
        return post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"" + title + "\"}");
    }
}
