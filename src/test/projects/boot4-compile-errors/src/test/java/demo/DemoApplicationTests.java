package demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class DemoApplicationTests {

    @MockBean
    Clock clock;

    @Autowired
    GreetingService greetingService;

    @Test
    void contextLoads() {
        assertThat(greetingService).isNotNull();
    }
}
