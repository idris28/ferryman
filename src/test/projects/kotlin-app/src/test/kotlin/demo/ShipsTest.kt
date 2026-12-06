package demo

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.http.HttpStatus
import org.assertj.core.api.Assertions.assertThat

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ShipsTest(@Autowired val rest: TestRestTemplate) {

    @Test
    fun `lists ships by name`() {
        assertThat(rest.getForObject("/ships", String::class.java)).isEqualTo(
            """[{"name":"Orca","berth":4},{"name":"Tern","berth":7}]""")
    }

    @Test
    fun `finds one ship`() {
        assertThat(rest.getForObject("/ships/tern", String::class.java)).isEqualTo("""{"name":"Tern","berth":7}""")
    }

    @Test
    fun `an unknown ship is not found`() {
        assertThat(rest.getForEntity("/ships/gull", String::class.java).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }

    @Test
    fun `error bodies name the service`() {
        assertThat(rest.getForObject("/ships/gull", String::class.java)).contains("\"service\":\"harbour\"")
    }

    @Test
    fun `error bodies keep the status`() {
        assertThat(rest.getForObject("/ships/gull", String::class.java)).contains("\"status\":404")
    }
}
