package io.github.krugerleo.urlshortener.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import io.github.krugerleo.urlshortener.domain.ShortUrl;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, Long> {

    @EntityGraph(attributePaths = "owner")
    List<ShortUrl> findAllByOrderByIdAsc();
}
