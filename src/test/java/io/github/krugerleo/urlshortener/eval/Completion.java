package io.github.krugerleo.urlshortener.eval;

public record Completion(String output, long latencyMs, double costUsd) {
}
