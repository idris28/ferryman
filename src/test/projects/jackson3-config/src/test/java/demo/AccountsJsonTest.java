package demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** The JSON contract clients rely on. */
@SpringBootTest
@AutoConfigureMockMvc
class AccountsJsonTest {

    @Autowired
    MockMvc mvc;

    @Test
    void writesAmountsAsStrings() throws Exception {
        mvc.perform(get("/accounts/a1")).andExpect(jsonPath("$.balance").value("1234567890.12"));
    }

    @Test
    void writesTheStatusByName() throws Exception {
        mvc.perform(get("/accounts/zz")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("NOT_FOUND"));
    }

    @Test
    void writesAConflictByName() throws Exception {
        mvc.perform(get("/accounts/a1/close")).andExpect(jsonPath("$.status").value("CONFLICT"));
    }

    @Test
    void leavesOutEmptyFields() throws Exception {
        mvc.perform(get("/accounts/zz")).andExpect(jsonPath("$.hint").doesNotExist());
    }

    @Test
    void keepsFilledFields() throws Exception {
        mvc.perform(get("/accounts/a1/close")).andExpect(jsonPath("$.hint").value("transfer it first"));
    }
}
