# POC 8 — PostgreSQL query tuning and composite index

## Question

Is a single-column index on `owner_id` enough to list an owner's most recent URLs,
paginated in deterministic order? Or does an index that also follows the ordering
reduce PostgreSQL's work?

## Query under test

The `GET /api/v1/owners/{ownerName}/urls?page=0` endpoint returns a page of 50 URLs,
ordered by `created_at DESC, id DESC`. The second field breaks ties to keep pages stable
when two URLs have the same timestamp.

The query resolves the owner's name to its ID using a scalar subquery and uses that ID
to filter the URLs. The candidate index has the same ordering as the query:

```sql
CREATE INDEX short_url_owner_created_id_idx
    ON short_url (owner_id, created_at DESC, id DESC);
```

The V1 index on `owner_id` was removed by migration V2 rather than keeping two indexes
with the same prefix. The query and migration are in
[ShortUrlRepository.java](../src/main/java/io/github/krugerleo/urlshortener/repository/ShortUrlRepository.java)
and [V2__index_owner_url_timeline.sql](../src/main/resources/db/migration/V2__index_owner_url_timeline.sql).

## What we expect to observe

- **Single-column index:** finds all URLs for the owner and, since the index has no
  ordering, must sort the results before applying `LIMIT 50`.
- **Composite index:** scans that owner's range in the requested order; it can stop
  after finding 50 rows without sorting the hot account's 50,000 results.
- **Trade-off:** the composite index stores more keys and must be maintained on inserts
  and updates. A faster query alone does not prove that the index is worthwhile for a
  predominantly write-heavy workload.

In the first exploratory test, filtering by name via a `JOIN` led the planner to use a
bitmap heap scan and sort even with the composite index. The scalar subquery form
produced an `InitPlan` to resolve the ID and an ordered index scan that honors `LIMIT`.
This is the observed behavior for this version, PostgreSQL, and dataset—not a rule that
subqueries are always better than joins. The selectivity estimate remained low (4,717
rows versus 50,000 URLs for the hot account), so the subquery did not fix the statistics;
the query shape allowed the index ordering to be used.

## Methodology

- Deterministic dataset of 1,000,000 URLs and 1,000 owners, with an uneven distribution:
  `bench-owner-0001` has 50,000 URLs; `bench-owner-0999` has 1,020.
- Page 0, size 50, same endpoint, application version, database, and dataset for both
  variants.
- For each variant: switch the index in the isolated database, run `ANALYZE` and
  `EXPLAIN (ANALYZE, BUFFERS)` for both owners; then run k6 at 50 req/s for 30 s. The
  plan executed before k6 warms that variant's query.
- One k6 run per index/profile combination, 1,501 requests, and zero failures or dropped
  iterations. Results are from a local machine with 16 CPUs, WSL2, Docker Desktop,
  PostgreSQL 18.6, Java 21 in the container, and k6 0.57.0.
- We measured API latency and database plans. We did not measure write throughput,
  concurrent writes, replication, cold cache, or production behavior.

## Results

| Profile | Owner URLs | Single-column index p95 | Composite index p95 | Observed reduction |
| --- | ---: | ---: | ---: | ---: |
| Hot (`bench-owner-0001`) | 50,000 | 36.11 ms | 4.12 ms | 88.6% |
| Long-tail (`bench-owner-0999`) | 1,020 | 5.58 ms | 3.73 ms | 33.0% |

In the hot query plan, the single-column index read 13,375 buffers and took 34.52 ms;
the composite plan read 59 buffers and took 0.20 ms. The single-column plan performed a
bitmap heap scan, processed all 50,000 URLs, and applied a top-N sort. The composite
plan performed an ordered index scan and stopped at the 50-row page. These timings are
from one `EXPLAIN ANALYZE` run, not the API p95.

| Variant | Timeline index size |
| --- | ---: |
| Single-column (`owner_id`) | 6,840 kB |
| Composite (`owner_id, created_at, id`) | 39 MB |

Final run artifacts:

- k6 hot: [single-column index](../benchmarks/postgres-tuning/20261221T230031Z-uncommitted)
  and [composite index](../benchmarks/postgres-tuning/20261221T230113Z-uncommitted).
- k6 long-tail: [single-column index](../benchmarks/postgres-tuning/20261221T230201Z-uncommitted)
  and [composite index](../benchmarks/postgres-tuning/20261221T230237Z-uncommitted).
- Full plans: [single-column](../benchmarks/postgres-tuning/plans/20261221T230158Z-single-column.txt)
  and [composite](../benchmarks/postgres-tuning/plans/20261221T230235Z-compound.txt).

## Trade-offs and when not to use it

The composite index is appropriate when the frequent query filters by equality on
`owner_id`, paginates by `created_at DESC, id DESC`, and the savings from sorting many
rows are worth the additional space. This sample shows that pattern clearly for the hot
account; the difference was smaller for the long-tail account.

The index may not be worthwhile when the table is small, the query returns a large
portion of the rows, the ordering differs, the filter does not start with `owner_id`, or
writes are frequent enough that maintenance and storage costs dominate. Index composition
must be validated against real queries: a composite B-tree follows the order of its
columns and is not a universal optimization.

Do not extrapolate the p95 reduction as a production guarantee. Each combination had one
local run, the test used a warmed cache, and concurrent writers were not included. The
composite index was approximately 5.7 times larger; write impact was not quantified.

## Reproduce

Use an isolated Compose project and volume so other local data is not changed. With
`.env` configured as described in the README:

```bash
export COMPOSE_PROJECT_NAME=poc8-isolated
make up
make seed-postgres-tuning

# For each variant, capture the plan and run the corresponding k6 scenario.
export POC8_ALLOW_INDEX_SWITCH=1
make switch-postgres-tuning-index INDEX_VARIANT=single-column
INDEX_VARIANT=single-column bash ./scripts/explain-postgres-tuning.sh
INDEX_VARIANT=single-column OWNER_NAME=bench-owner-0001 bash ./scripts/bench.sh postgres-tuning

make switch-postgres-tuning-index INDEX_VARIANT=compound
INDEX_VARIANT=compound bash ./scripts/explain-postgres-tuning.sh
INDEX_VARIANT=compound OWNER_NAME=bench-owner-0001 bash ./scripts/bench.sh postgres-tuning
```

Change `OWNER_NAME` to `bench-owner-0999` to repeat the long-tail profile. Manual index
switching should only be used in the disposable POC database. Migration V2 represents
the final state with the composite index; restore that variant when finished. `make down`
stops the containers without deleting volumes; do not use `make reset` if you want to
preserve the dataset.

## Tools

| Tool | Use |
| --- | --- |
| PostgreSQL `EXPLAIN ANALYZE, BUFFERS` | Inspect the plan, sorting, reads, and time inside the database. |
| Flyway | Version the index change in the schema. |
| Spring Data JPA | Run the endpoint query with pagination. |
| k6 | Compare API latency and errors at a fixed arrival rate. |
| Docker Compose | Keep the application, PostgreSQL, and Redis reproducible and isolated. |
