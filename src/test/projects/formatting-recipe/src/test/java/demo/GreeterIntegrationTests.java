package demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

/**
 * Like petclinic's CrashControllerIntegrationTests: Boot 3 property names and
 * TestRestTemplate. The recipe renames the properties, moves TestRestTemplate and adds an
 * annotation, rewriting this annotation's layout.
 */
@SpringBootTest(webEnvironment = RANDOM_PORT,
		properties = { "server.error.include-message=ALWAYS", "management.endpoints.enabled-by-default=false" })
class GreeterIntegrationTests {

	@Autowired
	TestRestTemplate rest;

	@Test
	void greetsOverHttp() {
		assertThat(rest.getForObject("/greet?name=Ada", String.class)).isEqualTo("Hello, Ada!");
	}

}
