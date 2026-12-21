package io.github.krugerleo.urlshortener.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.krugerleo.urlshortener.service.UrlCatalogService;

@RestController
@RequestMapping("/api/v1/urls")
public class UrlCatalogController {

    private final UrlCatalogService service;

    public UrlCatalogController(UrlCatalogService service) {
        this.service = service;
    }

    @GetMapping
    public List<ShortUrlResponse> listUrls() {
        return service.listUrls();
    }
}
