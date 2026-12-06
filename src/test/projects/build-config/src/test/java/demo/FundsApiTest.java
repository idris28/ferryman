package demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class FundsApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void findsAKnownFund() throws Exception {
        mvc.perform(get("/funds/EUR")).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Euro fund"));
    }

    @Test
    void anUnknownFundIsNotFound() throws Exception {
        mvc.perform(get("/funds/USD")).andExpect(status().isNotFound());
    }

    @Test
    void createsAFund() throws Exception {
        mvc.perform(post("/funds").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"GBP\",\"name\":\"Pound fund\",\"amount\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("GBP"));
    }

    @Test
    void validatesTheGeneratedConstraints() throws Exception {
        mvc.perform(post("/funds").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"gbp\",\"name\":\"\",\"amount\":-1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aCreatedFundCanBeReadBack() throws Exception {
        mvc.perform(post("/funds").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CHF\",\"name\":\"Franc fund\",\"amount\":7}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/funds/CHF")).andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(7));
    }
}
