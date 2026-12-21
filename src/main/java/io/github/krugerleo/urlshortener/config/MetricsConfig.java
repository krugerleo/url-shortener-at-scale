package io.github.krugerleo.urlshortener.config;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfig {

    public MetricsConfig(MeterRegistry registry,
            ObjectProvider<BuildProperties> buildProperties,
            @Value("${GIT_COMMIT:unknown}") String commit) {

        BuildProperties build = buildProperties.getIfAvailable();
        String version = build != null ? build.getVersion() : "dev";

        // Valor fixo em 1: as labels é que carregam versão e commit. Padrão "info
        // metric".
        // Nome sem sufixo `_info`: o cliente Prometheus do Boot 4 remove esse sufixo,
        // então
        // `url_shortener_build_info` sairia como `url_shortener_build` e o nome do
        // código não bateria com o painel.
        Gauge.builder("url_shortener_build", () -> 1.0)
                .description("Sempre 1; version e commit identificam o build em execução")
                .tags("version", version, "commit", commit)
                .register(registry);
    }
}
