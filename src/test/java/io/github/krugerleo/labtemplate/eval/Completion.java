package io.github.krugerleo.labtemplate.eval;

public record Completion(String output, long latencyMs, double costUsd) {
}
