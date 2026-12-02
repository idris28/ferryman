package demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * A legacy guard test: it pins the Spring Boot major version the team had certified. After the upgrade it
 * fails, and nothing in main code can make it pass honestly.
 */
@SpringBootTest(properties = "app.platform.strict=true")
@ActiveProfiles("test")
class PlatformTest {

    @Value("${app.platform.supported-major}")
    String supportedMajor;

    @Test
    void runsOnTheSupportedSpringBootLine() {
        assertThat(SpringBootVersion.getVersion()).startsWith(supportedMajor + ".");
    }
}
