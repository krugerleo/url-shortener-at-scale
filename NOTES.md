# NOTES

Registro curto de hipótese → baseline → mudança → resultado → decisão. Números só são
registrados depois de medidos e devem apontar para a execução em `benchmarks/`.

## POC 3 — baseline e EntityGraph

**Hipótese:** listar 100 links e acessar o proprietário lazy de cada link, com 100
proprietários distintos, executa 101 statements: um para a lista e um por proprietário.

**Experimento:** o baseline inicial contou os statements do Hibernate depois de inserir
os dados de teste. A versão atual verifica a correção em
`UrlShortenerApplicationTests.entityGraphLoadsOwnersWithOneStatement`.

**Baseline:** 101 statements. O k6 fez 2.493 requests com 2 VUs durante 30 s; p95
**28,69 ms**, p99 **47,03 ms**, 83,06 requests/s e 0% de falhas. Evidência:
[`benchmarks/jpa-n-plus-one/20261220T234701Z-unknown`](benchmarks/jpa-n-plus-one/20261220T234701Z-unknown).

**Mudança:** `@EntityGraph(attributePaths = "owner")` na consulta do repositório.

**Resultado:** o teste passou com 1 statement. Na mesma carga k6, 16.285 requests;
p95 **3,98 ms**, p99 **6,53 ms**, 542,84 requests/s e 0% de falhas. Evidência:
[`benchmarks/jpa-n-plus-one/20261221T004435Z-unknown`](benchmarks/jpa-n-plus-one/20261221T004435Z-unknown).

**Leitura:** o p95 local caiu 86,1%, mas o dataset de 100 linhas é pequeno e a medição
é de uma execução por estratégia. O teste de integração prova a contagem de SQL; o k6
mede latência HTTP, não consultas/segundo no banco. Maven/testes rodaram no JDK 25
embutido no VS Code com `--release 21`; a aplicação benchmarked rodou em Java 21.0.13.1.
PostgreSQL 18.6, k6 0.57.0, Docker 29.9.1 e Windows com 16 CPUs reportadas.

**Trade-off observado:** `EntityGraph` declara o plano de carregamento no repositório e
resolve bem esta relação to-one. Ainda precisamos verificar o SQL gerado e comparar
paginação/coleções; `JOIN FETCH`, batch fetch e DTO projection podem ser melhores em
outros formatos de consulta.
