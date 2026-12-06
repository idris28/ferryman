package demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.support.PersistenceExceptionTranslator;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class FrameworkBehaviourTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    RequestLoggingFilter filter;

    @Autowired
    ApplicationContext context;

    @Test
    void itemsAnswersWithoutATrailingSlash() throws Exception {
        mvc.perform(get("/items")).andExpect(status().isOk()).andExpect(jsonPath("$[0]").value("anchor"));
    }

    @Test
    void itemsStillAnswersWithATrailingSlash() throws Exception {
        mvc.perform(get("/items/")).andExpect(status().isOk()).andExpect(jsonPath("$[1]").value("rope"));
    }

    @Test
    void theAuditLogKeepsTheRequestBody() throws Exception {
        mvc.perform(post("/items").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"buoy\"}"))
                .andExpect(status().isOk());
        assertThat(filter.log()).anySatisfy(line -> assertThat(line).startsWith("POST /items {\"name\":\"buoy\"}"));
    }

    @Test
    void theAuditLogKeepsOnlyCustomHeaders() throws Exception {
        mvc.perform(get("/items").header("X-Trace", "t-1").header("Accept-Language", "en")).andExpect(status().isOk());
        assertThat(filter.log()).anySatisfy(line -> assertThat(line).isEqualTo("GET /items  x-trace=[t-1]"));
    }

    @Test
    void hibernateExceptionsAreTranslated() {
        assertThat(context.getBeansOfType(PersistenceExceptionTranslator.class)).isNotEmpty();
    }
}
