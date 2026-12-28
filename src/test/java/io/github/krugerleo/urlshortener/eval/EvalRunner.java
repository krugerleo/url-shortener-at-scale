package io.github.krugerleo.urlshortener.eval;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reads a JSONL file, runs a ModelClient, compares with the expected output, and applies thresholds.
 * Exit code 1 when any threshold is violated: the gate for make eval and CI.
 */
public final class EvalRunner {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private EvalRunner() {
    }

    public static void main(String[] args) throws Exception {
        Path dataset = Path.of(env("EVAL_DATASET", "eval/datasets/smoke.jsonl"));
        Path thresholdsFile = Path.of(env("EVAL_THRESHOLDS", "eval/thresholds.json"));
        Path outDir = Path.of(env("EVAL_OUT", "eval/results"));

        JsonNode thresholds = MAPPER.readTree(thresholdsFile);
        double minPassRate = thresholds.path("min_pass_rate").asDouble(1.0);
        long maxP95Ms = thresholds.path("max_p95_ms").asLong(Long.MAX_VALUE);
        double maxCostUsd = thresholds.path("max_cost_usd").asDouble(Double.MAX_VALUE);

        ModelClient client = new UppercaseClient();
        List<Long> latencies = new ArrayList<>();
        ArrayNode cases = MAPPER.createArrayNode();
        int passed = 0;
        int total = 0;
        double cost = 0.0;

        for (String line : Files.readAllLines(dataset, StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            total++;
            JsonNode testCase = MAPPER.readTree(line);
            String input = testCase.path("input").asString();
            String expected = testCase.path("expected").asString();

            boolean ok;
            String actual;
            long latencyMs;
            try {
                Completion completion = client.complete(input);
                actual = completion.output();
                latencyMs = completion.latencyMs();
                cost += completion.costUsd();
                ok = actual.equals(expected);
            } catch (RuntimeException ex) {
                actual = "ERROR: " + ex.getMessage();
                latencyMs = 0L;
                ok = false;
            }

            if (ok) {
                passed++;
            }
            latencies.add(latencyMs);

            ObjectNode result = MAPPER.createObjectNode();
            result.put("id", testCase.path("id").asString());
            result.put("input", input);
            result.put("expected", expected);
            result.put("actual", actual);
            result.put("passed", ok);
            result.put("latency_ms", latencyMs);
            cases.add(result);
        }

        double passRate = total == 0 ? 0.0 : (double) passed / total;
        long p50 = percentile(latencies, 0.50);
        long p95 = percentile(latencies, 0.95);

        ArrayNode violations = MAPPER.createArrayNode();
        if (passRate < minPassRate) {
            violations.add("pass_rate " + passRate + " < min_pass_rate " + minPassRate);
        }
        if (p95 > maxP95Ms) {
            violations.add("p95 " + p95 + "ms > max_p95_ms " + maxP95Ms + "ms");
        }
        if (cost > maxCostUsd) {
            violations.add("cost_usd " + cost + " > max_cost_usd " + maxCostUsd);
        }

        ObjectNode summary = MAPPER.createObjectNode();
        summary.put("dataset", dataset.toString().replace('\\', '/'));
        summary.put("client", client.name());
        summary.put("total", total);
        summary.put("passed", passed);
        summary.put("pass_rate", passRate);
        summary.put("p50_ms", p50);
        summary.put("p95_ms", p95);
        summary.put("cost_usd", cost);
        summary.set("thresholds", thresholds);
        summary.set("violations", violations);
        summary.set("cases", cases);

        Files.createDirectories(outDir);
        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
                .withZone(ZoneOffset.UTC)
                .format(Instant.now());
        Path output = outDir.resolve(stamp + ".json");
        Files.writeString(output,
                MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(summary),
                StandardCharsets.UTF_8);

        System.out.printf(
                "eval=%s cases=%d pass_rate=%.3f p50=%dms p95=%dms cost=US$%.4f -> %s%n",
                dataset.getFileName(), total, passRate, p50, p95, cost, output);

        if (!violations.isEmpty()) {
            for (JsonNode violation : violations) {
                System.err.println("VIOLATED: " + violation.asString());
            }
            System.exit(1);
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static long percentile(List<Long> values, double p) {
        if (values.isEmpty()) {
            return 0L;
        }
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int index = (int) Math.ceil(p * sorted.size()) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }
}
