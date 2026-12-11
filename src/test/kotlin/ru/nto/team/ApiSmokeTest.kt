
package ru.nto.team

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiSmokeTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    private val testCode = "T9Q7"

    private fun url(path: String) =
        "http://localhost:$port$path"

    @BeforeEach
    fun setUp() {
        jdbcTemplate.update(
            "INSERT INTO staff (code, full_name) VALUES (?, ?)",
            testCode,
            "Тестовый Сотрудник"
        )
        @Test
fun `creating request returns created request`() {
    val headers = HttpHeaders().apply {
        contentType = MediaType.APPLICATION_JSON
        
@Test
fun `overlapping request with same phone is rejected`() {
    val headers = HttpHeaders().apply {
        contentType = MediaType.APPLICATION_JSON
    }

    val body = """
        {
            "fullName": "Иванов Иван",
            "phone": "+79991234567",
            "organization": "Тестовая организация",
            "purpose": "Рабочая встреча",
            "validFrom": "2099-01-01T10:00:00",
            "validTo": "2099-01-01T12:00:00"
        }
    """.trimIndent()

    val request = HttpEntity(body, headers)

    val first = restTemplate.postForEntity(
        url("/api/$testCode/requests"),
        request,
        String::class.java
    )

    assertEquals(HttpStatus.CREATED, first.statusCode)

    val second = restTemplate.postForEntity(
        url("/api/$testCode/requests"),
        request,
        String::class.java
    )

    assertEquals(HttpStatus.CONFLICT, second.statusCode)
    assertEquals(
        """{"error":"Duplicate request"}""",
        second.body
    )
}

    }

    val body = """
        {
            "fullName": "Иванов Иван",
            "phone": "+79991234567",
            "organization": "Тестовая организация",
            "purpose": "Рабочая встреча",
            "validFrom": "2099-01-01T10:00:00",
            "validTo": "2099-01-01T12:00:00"
        }
    """.trimIndent()

    val response = restTemplate.postForEntity(
        url("/api/$testCode/requests"),
        HttpEntity(body, headers),
        String::class.java
    )

    assertEquals(HttpStatus.CREATED, response.statusCode)
    assertEquals(true, response.body!!.contains("\"status\":\"PENDING\""))
    assertEquals(true, response.body!!.contains("\"fullName\":\"Иванов Иван\""))
}
    }

    @AfterEach
    fun cleanUp() {
        jdbcTemplate.update(
            """
            DELETE FROM pass_request
            WHERE host_id = (SELECT id FROM staff WHERE code = ?)
            """.trimIndent(),
            testCode
        )

        jdbcTemplate.update(
            "DELETE FROM staff WHERE code = ?",
            testCode
        )
    }

    @Test
    fun `authentication endpoints return correct responses`() {
        val profile = restTemplate.getForEntity(
            url("/api/$testCode/auth"),
            String::class.java
        )

        assertEquals(HttpStatus.OK, profile.statusCode)
        assertEquals(
            """{"name":"Тестовый Сотрудник"}""",
            profile.body
        )

        val invalidCode = restTemplate.getForEntity(
            url("/api/ABC/auth"),
            String::class.java
        )

        assertEquals(HttpStatus.BAD_REQUEST, invalidCode.statusCode)
        assertEquals(
            """{"error":"Invalid code format"}""",
            invalidCode.body
        )

        val unknownCode = restTemplate.getForEntity(
            url("/api/Q7W9/auth"),
            String::class.java
        )

        assertEquals(HttpStatus.UNAUTHORIZED, unknownCode.statusCode)
        assertEquals(
            """{"error":"Unauthorized"}""",
            unknownCode.body
        )
    }
}
