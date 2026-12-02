package dev.ferryman.fix;

import static dev.ferryman.fix.SecretMasker.PLACEHOLDER;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ferryman.errors.BuildError;
import dev.ferryman.errors.MavenErrorParser;
import dev.ferryman.fix.SecretMasker.Masked;
import dev.ferryman.runstore.RunStore;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * All keys and passwords below are made up. Key-shaped values are built at runtime from parts, so secret scanners
 * don't flag this file.
 */
class SecretMaskerTest {

    private static final String ANTHROPIC_KEY = "sk-" + "ant-api03-" + "FAKE".repeat(5) + "00";
    private static final String AWS_KEY = "AKIA" + "ABCDEFGHIJKLMNOP";
    private static final String GITHUB_TOKEN = "ghp" + "_ABCDEFGHIJKLMNOPQRSTUVWXYZabcdef0123";
    private static final String SLACK_TOKEN = "xox" + "b-1234567890-abcdefghij";
    private static final String GOOGLE_KEY = "AIza" + "SyA1234567890abcdefghijklmnopqrstuv";
    private static final String JWT = "eyJ" + "hbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyIn0.c2lnbmF0dXJlLXZhbHVl";
    private static final String PRIVATE_KEY_LABEL = "PRIVATE" + " KEY";
    private static final String OPENAI_KEY = "sk-" + "proj-ABCDEFGHIJKLMNOPQRSTUVWX";

    private final SecretMasker masker = new SecretMasker();

    @TempDir
    Path tempDir;

    @Test
    void masksSecretPropertiesButNotReferencesOrOtherKeys() {
        String properties = """
                # database
                spring.datasource.url=jdbc:postgresql://localhost:5432/app
                spring.datasource.password=hunter2
                app.jwt.secret: very-secret-value
                payment.api-key = abc123
                spring.datasource.username=${DB_USER}
                spring.mail.password=${MAIL_PASSWORD}
                server.port=8080
                empty.token=
                """;

        Masked masked = masker.maskFile("src/main/resources/application.properties", properties);

        assertThat(masked.count()).isEqualTo(3);
        assertThat(masked.text())
                .contains("spring.datasource.password=" + PLACEHOLDER)
                .contains("app.jwt.secret: " + PLACEHOLDER)
                .contains("payment.api-key = " + PLACEHOLDER)
                .contains("spring.mail.password=${MAIL_PASSWORD}")
                .contains("server.port=8080")
                .contains("empty.token=\n")
                .doesNotContain("hunter2")
                .doesNotContain("very-secret-value");
    }

    @Test
    void masksYamlValuesAndUrlPasswords() {
        String yaml = """
                spring:
                  datasource:
                    url: jdbc:postgresql://app:s3cr3t@db:5432/app
                    password: hunter2
                  security:
                    oauth2:
                      client-secret: "quoted-secret"
                    token: ${TOKEN}
                server:
                  port: 8080
                """;

        Masked masked = masker.maskFile("application.yml", yaml);

        assertThat(masked.text())
                .contains("url: jdbc:postgresql://app:" + PLACEHOLDER + "@db:5432/app")
                .contains("    password: " + PLACEHOLDER)
                .contains("      client-secret: " + PLACEHOLDER)
                .contains("token: ${TOKEN}")
                .contains("port: 8080")
                .doesNotContain("hunter2")
                .doesNotContain("s3cr3t")
                .doesNotContain("quoted-secret");
        assertThat(masked.count()).isEqualTo(3);
    }

    @Test
    void masksSecretElementsInXml() {
        String pom = """
                <server><id>repo</id><username>deploy</username><password>s3cret</password></server>
                <artifactId>spring-boot-starter-web</artifactId>
                <password>${env.REPO_PASSWORD}</password>
                """;

        Masked masked = masker.maskFile("pom.xml", pom);

        assertThat(masked.text())
                .contains("<password>" + PLACEHOLDER + "</password>")
                .contains("<artifactId>spring-boot-starter-web</artifactId>")
                .contains("<password>${env.REPO_PASSWORD}</password>");
        assertThat(masked.count()).isEqualTo(1);
    }

    @Test
    void masksKeysInCodeButNotCodeThatMentionsTokens() {
        String java = """
                class Clients {
                    private static final String API_KEY = "%s";
                    private static final String PASSWORD = "hunter2";
                    String token = tokenService.next();
                    Map<String, String> headers = Map.of("Authorization", "Bearer " + token);
                }
                """.formatted(ANTHROPIC_KEY);

        Masked masked = masker.maskFile("src/main/java/Clients.java", java);

        assertThat(masked.text())
                .contains("API_KEY = \"" + PLACEHOLDER + "\"")
                .contains("PASSWORD = \"" + PLACEHOLDER + "\"")
                .contains("String token = tokenService.next();")
                .doesNotContain("FAKEFAKE")
                .doesNotContain("hunter2");
    }

    @Test
    void masksCredentialLookingValuesInAnyText() {
        String log = String.join("\n",
                "aws key " + AWS_KEY + " used",
                "token " + GITHUB_TOKEN + " rejected",
                "slack " + SLACK_TOKEN + " posted",
                "google " + GOOGLE_KEY + " ok",
                "jwt " + JWT + " ok",
                "-----BEGIN " + PRIVATE_KEY_LABEL + "-----", "MIIEvQIBADANBg", "-----END " + PRIVATE_KEY_LABEL + "-----",
                "openai " + OPENAI_KEY + " done");

        Masked masked = masker.maskText(log);

        assertThat(masked.count()).isEqualTo(7);
        assertThat(masked.text())
                .doesNotContain(AWS_KEY)
                .doesNotContain(GITHUB_TOKEN)
                .doesNotContain(SLACK_TOKEN)
                .doesNotContain(GOOGLE_KEY)
                .doesNotContain(JWT)
                .doesNotContain("MIIEvQ")
                .doesNotContain(OPENAI_KEY)
                .contains("aws key " + PLACEHOLDER + " used");
    }

    @ParameterizedTest
    @CsvSource({
        "snakeyaml.version, false", "keycloak.url, false", "monkey.count, false", "tokenizer.mode, false",
        "api-key, true", "jwt.secret, true", "keystore-password, true", "apiKey, true", "API_KEY, true",
        "client_credentials, true", "dbPassword, true", "accesstoken, true", "app.apikey, true",
        "spring.security.token, true", "'\"client-secret\"', true"})
    void secretNamesMatchWholeNameParts(String name, boolean secret) {
        assertThat(SecretMasker.isSecretName(name)).as(name).isEqualTo(secret);
    }

    @Test
    void versionAndUrlPropertiesWhoseNamesContainKeyStayUnmasked() {
        // jag-scss in the first bench run: <snakeyaml.version> was masked, so every pom patch was blocked.
        String pom = """
                <properties>
                  <snakeyaml.version>2.0</snakeyaml.version>
                  <keycloak.url>https://auth.example.org</keycloak.url>
                  <monkey.count>3</monkey.count>
                  <keystore-password>changeit</keystore-password>
                </properties>
                """;

        Masked masked = masker.maskFile("pom.xml", pom);

        assertThat(masked.count()).isEqualTo(1);
        assertThat(masked.text()).contains("<snakeyaml.version>2.0</snakeyaml.version>")
                .contains("<keycloak.url>https://auth.example.org</keycloak.url>")
                .contains("<monkey.count>3</monkey.count>")
                .contains("<keystore-password>" + PLACEHOLDER + "</keystore-password>");
        assertThat(masker.maskFile("application.properties", "snakeyaml.version=2.0\napi-key=abc\n").text())
                .isEqualTo("snakeyaml.version=2.0\napi-key=" + PLACEHOLDER + "\n");
        assertThat(masker.maskText("String monkeyName = \"bobo\"; String apiKey = \"abc123\";"))
                .isEqualTo(new Masked("String monkeyName = \"bobo\"; String apiKey = \"" + PLACEHOLDER + "\";", 1));
    }

    @Test
    void maskingTwiceChangesNothing() {
        Masked once = masker.maskFile("app.properties", "db.password=hunter2\nurl=https://u:p@host/x\n");
        Masked twice = masker.maskFile("app.properties", once.text());

        assertThat(twice.text()).isEqualTo(once.text());
        assertThat(twice.count()).isZero();
    }

    @Test
    void theRealJackson3FixPromptHasNothingToMask() throws IOException {
        BuildError error;
        try (InputStream in = getClass().getResourceAsStream("/maven-output/jackson3-after-recipe.txt")) {
            error = new MavenErrorParser().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).get(1);
        }
        ContextBuilder contexts = new ContextBuilder(Path.of("src/test/projects/jackson3").toAbsolutePath(),
                RunStore.create(tempDir), new EditPolicy(false));
        FixContext context = contexts.build(error, FailureClasses.bundled().get("JACKSON_3").orElseThrow());
        String prompt = new FixAgent().request(context).prompt();

        assertThat(context.secretsMasked()).isZero();
        assertThat(masker.maskText(prompt).count()).isZero();
        assertThat(masker.maskText(new Classifier(FailureClasses.bundled())
                .request(error, contexts.sourceExcerpt(error), "not a test").prompt()).count()).isZero();
    }
}
