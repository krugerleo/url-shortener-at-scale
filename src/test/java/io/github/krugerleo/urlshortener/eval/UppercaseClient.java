package io.github.krugerleo.urlshortener.eval;

import java.util.Locale;

/**
 * Stub determinístico do template: não chama LLM, não usa rede e custa zero.
 * Nas POCs de IA, troque por um cliente real mantendo a interface.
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
