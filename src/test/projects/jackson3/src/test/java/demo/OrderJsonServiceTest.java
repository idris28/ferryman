package demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class OrderJsonServiceTest {

    @Autowired
    OrderJsonService service;

    @Test
    void usesTheAppsJacksonSettings() {
        String json = service.toJson(new Order(7, LocalDate.of(2026, 12, 1), new Money(new BigDecimal("3"), "USD"), null));

        assertThat((Integer) JsonPath.read(json, "$.id")).isEqualTo(7);
        assertThat((String) JsonPath.read(json, "$.total")).isEqualTo("3.00 USD");
        assertThat((String) JsonPath.read(json, "$.placedOn")).isEqualTo("2026-12-01");
        assertThat(json).doesNotContain("note");
    }
}
