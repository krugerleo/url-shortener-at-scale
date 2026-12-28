package io.github.krugerleo.urlshortener.eval;

import java.util.Locale;

/**
 * Deterministic template stub: does not call an LLM, use the network, or incur costs.
 * In AI POCs, replace it with a real client while preserving the interface.
 */
public final class UppercaseClient implements ModelClient {

    @Override
    public String name() {
        return "uppercase-stub-v1";
    }

    @Override
    public Completion complete(String input) {
        long start = System.nanoTime();
        String output = input.toUpperCase(Locale.ROOT);
        long latencyMs = (System.nanoTime() - start) / 1_000_000;
        return new Completion(output, latencyMs, 0.0);
    }
}
