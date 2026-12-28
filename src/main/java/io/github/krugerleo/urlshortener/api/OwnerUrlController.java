package io.github.krugerleo.urlshortener.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.github.krugerleo.urlshortener.service.UrlCatalogService;

@RestController
@RequestMapping("/api/v1/owners")
public class OwnerUrlController {

    private final UrlCatalogService service;

    public OwnerUrlController(UrlCatalogService service) {
        this.service = service;
    }

    @GetMapping("/{ownerName}/urls")
    public List<ShortUrlResponse> listUrls(
            @PathVariable String ownerName,
            @RequestParam(defaultValue = "0") int page) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be non-negative");
        }
        return service.listUrlsByOwner(ownerName, page);
    }
}
