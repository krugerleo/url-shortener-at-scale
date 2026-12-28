package io.github.krugerleo.urlshortener.eval;

public interface ModelClient {

    /** Versioned implementation name; included in the result for comparison. */
    String name();

    /** Receives dataset input and returns output, latency, and cost. */
    Completion complete(String input);
}
