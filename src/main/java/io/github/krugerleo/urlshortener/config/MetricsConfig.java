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

        // Fixed value of 1: the labels carry the version and commit. The default "info
        // metric" name has no `_info` suffix: Boot 4's Prometheus client removes it,
        // so `url_shortener_build_info` would become `url_shortener_build` and no longer
        // match the name used by the dashboard.
        Gauge.builder("url_shortener_build", () -> 1.0)
                .description("Always 1; version and commit identify the running build")
                .tags("version", version, "commit", commit)
                .register(registry);
    }
}
