package demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GreetingServiceTest {

    @Test
    void greetsByName() {
        assertThat(new GreetingService().greet("Ada")).isEqualTo("Hello, Ada!");
    }
}
