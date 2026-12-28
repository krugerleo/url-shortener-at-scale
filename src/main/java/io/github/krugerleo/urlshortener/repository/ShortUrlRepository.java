package io.github.krugerleo.urlshortener.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import io.github.krugerleo.urlshortener.domain.ShortUrl;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, Long> {

    @EntityGraph(attributePaths = "owner")
    List<ShortUrl> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "owner")
    @Query("""
            select url
            from ShortUrl url
            where url.owner.id = (
                select owner.id from UrlOwner owner where owner.name = :ownerName
            )
            order by url.createdAt desc, url.id desc
            """)
    List<ShortUrl> findPageByOwnerName(@Param("ownerName") String ownerName, Pageable pageable);
}
