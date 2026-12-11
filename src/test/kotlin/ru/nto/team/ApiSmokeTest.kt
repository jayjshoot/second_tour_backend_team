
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
