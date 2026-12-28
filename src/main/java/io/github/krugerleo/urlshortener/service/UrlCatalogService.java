package io.github.krugerleo.urlshortener.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.krugerleo.urlshortener.api.ShortUrlResponse;
import io.github.krugerleo.urlshortener.domain.ShortUrl;
import io.github.krugerleo.urlshortener.repository.ShortUrlRepository;

@Service
public class UrlCatalogService {

    private static final int OWNER_URL_PAGE_SIZE = 50;

    private final ShortUrlRepository repository;

    public UrlCatalogService(ShortUrlRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ShortUrlResponse> listUrls() {
        return repository.findAllByOrderByIdAsc()
                .stream()
                .map(UrlCatalogService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ShortUrlResponse> listUrlsByOwner(String ownerName, int page) {
        return repository.findPageByOwnerName(ownerName, PageRequest.of(page, OWNER_URL_PAGE_SIZE))
                .stream()
                .map(UrlCatalogService::toResponse)
                .toList();
    }

    private static ShortUrlResponse toResponse(ShortUrl url) {
        return new ShortUrlResponse(url.getCode(), url.getTargetUrl(), url.getOwner().getName());
    }
}
