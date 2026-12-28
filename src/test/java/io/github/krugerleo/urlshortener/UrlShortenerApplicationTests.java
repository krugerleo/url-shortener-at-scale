package io.github.krugerleo.urlshortener;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Instant;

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

    // Pinned image, matching Compose; @ServiceConnection injects its URL into the datasource.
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
    void flywayAppliesDomainAndOwnerTimelineIndexMigrations() {
        Integer versao = jdbc.queryForObject(
                "select max(version::int) from flyway_schema_history", Integer.class);
        assertThat(versao).isEqualTo(2);

        Long owners = jdbc.queryForObject("select count(*) from url_owner", Long.class);
        Long urls = jdbc.queryForObject("select count(*) from short_url", Long.class);
        assertThat(owners).isZero();
        assertThat(urls).isZero();

        Long compoundIndex = jdbc.queryForObject(
                "select count(*) from pg_indexes where indexname = 'short_url_owner_created_id_idx'",
                Long.class);
        Long oldIndex = jdbc.queryForObject(
                "select count(*) from pg_indexes where indexname = 'short_url_owner_id_idx'",
                Long.class);
        assertThat(compoundIndex).isEqualTo(1L);
        assertThat(oldIndex).isZero();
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

    @Test
    void ownerListingUsesOneStatementAndOrdersPagesNewestFirst() {
        Long ownerId = jdbc.queryForObject(
                "insert into url_owner (name) values (?) returning id",
                Long.class,
                "owner-paged");
        Instant firstCreatedAt = Instant.parse("2025-01-01T00:00:00Z");
        for (int i = 0; i <= 50; i++) {
            insertUrl("page-" + i, ownerId, firstCreatedAt.plusSeconds(i));
        }

        Statistics statistics = statistics();
        statistics.clear();

        var firstPage = service.listUrlsByOwner("owner-paged", 0);

        assertThat(firstPage).hasSize(50);
        assertThat(firstPage.get(0).code()).isEqualTo("page-50");
        assertThat(firstPage.get(49).code()).isEqualTo("page-1");
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1L);

        statistics.clear();
        var secondPage = service.listUrlsByOwner("owner-paged", 1);

        assertThat(secondPage).extracting(ShortUrlResponse::code)
                .containsExactly("page-0");
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1L);
    }

    private void insertUrl(String code, Long ownerId, Instant createdAt) {
        jdbc.update(
                "insert into short_url (code, target_url, owner_id, created_at) values (?, ?, ?, ?)",
                code,
                "https://example.com/" + code,
                ownerId,
                Timestamp.from(createdAt));
    }

    private Statistics statistics() {
        return entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }
}
