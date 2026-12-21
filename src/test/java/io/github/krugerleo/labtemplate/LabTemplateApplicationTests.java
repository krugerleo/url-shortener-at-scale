package io.github.krugerleo.labtemplate;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers
class LabTemplateApplicationTests {

    // Imagem fixa, igual à do compose; o @ServiceConnection injeta a URL no datasource.
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void flywayAplicaMigrationEOConsultaFunciona() {
        Integer versao = jdbc.queryForObject(
                "select max(version::int) from flyway_schema_history", Integer.class);
        assertThat(versao).isEqualTo(1);

        Long total = jdbc.queryForObject("select count(*) from lab_item", Long.class);
        assertThat(total).isZero();
    }
}
