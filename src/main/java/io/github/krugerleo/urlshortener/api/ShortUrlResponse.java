package io.github.krugerleo.urlshortener.api;

public record ShortUrlResponse(String code, String targetUrl, String ownerName) {
}
