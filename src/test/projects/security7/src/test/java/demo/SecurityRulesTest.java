package demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** The access rules must survive the upgrade unchanged: no page may become more open. */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityRulesTest {

    @Autowired
    MockMvc mvc;

    @Test
    void publicPageIsOpen() throws Exception {
        mvc.perform(get("/public")).andExpect(status().isOk());
    }

    @Test
    void accountNeedsALogin() throws Exception {
        mvc.perform(get("/account")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void adminIsForbiddenForNormalUsers() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isForbidden());
    }
}
