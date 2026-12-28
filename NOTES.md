# NOTES

Brief record of hypothesis → baseline → change → result → decision. Record numbers only
after measuring them, and link to the run in `benchmarks/`.

## POC 3 — baseline and EntityGraph

**Hypothesis:** listing 100 links and accessing each link's lazy owner, with 100
distinct owners, executes 101 statements: one for the list and one per owner.

**Experiment:** the initial baseline counted Hibernate statements after inserting
the test data. The current version verifies the behavior in
`UrlShortenerApplicationTests.entityGraphLoadsOwnersWithOneStatement`.

**Baseline:** 101 statements. k6 made 2,493 requests with 2 VUs over 30 s; p95
**28.69 ms**, p99 **47.03 ms**, 83.06 requests/s, and 0% failures. Evidence:
[`benchmarks/jpa-n-plus-one/20261220T234701Z-unknown`](benchmarks/jpa-n-plus-one/20261220T234701Z-unknown).

**Change:** `@EntityGraph(attributePaths = "owner")` on the repository query.

**Result:** the test passed with 1 statement. Under the same k6 load, 16,285 requests;
p95 **3.98 ms**, p99 **6.53 ms**, 542.84 requests/s, and 0% failures. Evidence:
[`benchmarks/jpa-n-plus-one/20261221T004435Z-unknown`](benchmarks/jpa-n-plus-one/20261221T004435Z-unknown).

**Interpretation:** local p95 dropped by 86.1%, but the 100-row dataset is small and
there was only one run per strategy. The integration test proves the SQL statement
count; k6 measures HTTP latency, not database queries per second. Maven/tests ran on
JDK 25 embedded in VS Code with `--release 21`; the benchmarked application ran on Java
21.0.13.1. PostgreSQL 18.6, k6 0.57.0, Docker 29.9.1, and Windows with 16 reported CPUs.

**Observed trade-off:** `EntityGraph` declares the loading plan in the repository and
works well for this to-one relationship. We still need to inspect the generated SQL and
compare pagination/collections; `JOIN FETCH`, batch fetch, and DTO projection may be
better for other query shapes.
