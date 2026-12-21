package io.github.krugerleo.urlshortener.eval;

public interface ModelClient {

    /** Nome versionado da implementação; entra no resultado para comparação. */
    String name();

    /** Recebe o input do dataset e devolve saída, latência e custo. */
    Completion complete(String input);
}
