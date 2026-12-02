package demo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GreeterTests {

	@Test
	void greets() {
		assertThat(new Greeter().greet("Ada")).isEqualTo("Hello, Ada!");
	}

}
