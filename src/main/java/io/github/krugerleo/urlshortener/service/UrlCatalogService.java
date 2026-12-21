package io.github.krugerleo.urlshortener.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.krugerleo.urlshortener.api.ShortUrlResponse;
import io.github.krugerleo.urlshortener.repository.ShortUrlRepository;

@Service
public class UrlCatalogService {

    private final ShortUrlRepository repository;

    public UrlCatalogService(ShortUrlRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ShortUrlResponse> listUrls() {
        return repository.findAllByOrderByIdAsc()
                .stream()
                .map(url -> new ShortUrlResponse(
                        url.getCode(),
                        url.getTargetUrl(),
                        url.getOwner().getName()))
                .toList();
    }
}
