package demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class GreetingServiceTests {

    @MockBean
    Clock clock;

    @Autowired
    GreetingService greetingService;

    @Test
    void greetsWithPartOfDay() {
        given(clock.partOfDay()).willReturn("Good morning");
        assertThat(greetingService.greet("Ada")).isEqualTo("Good morning, Ada!");
    }
}
