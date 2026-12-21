package io.github.krugerleo.urlshortener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.krugerleo.urlshortener.api.ShortUrlResponse;
import io.github.krugerleo.urlshortener.service.UrlCatalogService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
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
class UrlShortenerApplicationTests {

    // Imagem fixa, igual à do compose; o @ServiceConnection injeta a URL no datasource.
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    UrlCatalogService service;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void clearDomainData() {
        jdbc.execute("truncate table short_url, url_owner restart identity cascade");
        statistics().clear();
    }

    @Test
    void flywayAppliesDomainMigration() {
        Integer versao = jdbc.queryForObject(
                "select max(version::int) from flyway_schema_history", Integer.class);
        assertThat(versao).isEqualTo(1);

        Long owners = jdbc.queryForObject("select count(*) from url_owner", Long.class);
        Long urls = jdbc.queryForObject("select count(*) from short_url", Long.class);
        assertThat(owners).isZero();
        assertThat(urls).isZero();
    }

    @Test
    void entityGraphLoadsOwnersWithOneStatement() {
        for (int i = 1; i <= 100; i++) {
            Long ownerId = jdbc.queryForObject(
                    "insert into url_owner (name) values (?) returning id",
                    Long.class,
                    "owner-" + i);
            jdbc.update(
                    "insert into short_url (code, target_url, owner_id) values (?, ?, ?)",
                    "link-" + i,
                    "https://example.com/" + i,
                    ownerId);
        }

        Statistics statistics = statistics();
        statistics.clear();

        var urls = service.listUrls();

        assertThat(urls).hasSize(100);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1L);
    }

    private Statistics statistics() {
        return entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }
}
