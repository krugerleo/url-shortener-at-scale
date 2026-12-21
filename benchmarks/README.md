# Benchmarks

Um diretório por execução, nunca sobrescrito:

    benchmarks/<cenário>/<timestamp-utc>-<commit>/
      summary.json
      metadata.txt

`summary.json` (gerado pelo k6) traz `http_reqs`, `http_req_failed`,
`http_req_duration` (p50/p90/p95/p99) e `checks`.

`metadata.txt` traz: cenário, data, commit, branch, comando, URL, imagem do k6, SO, número
de CPUs, versão do Java, do Docker e do Postgres. No Git Bash, o script tenta localizar o
Java em `JAVA_HOME` quando ele não está no `PATH`; ferramentas ausentes ficam como
`unknown`.

Regras:

- Todo resultado precisa de `metadata.txt`; sem ele o número não é comparável.
- Não edite `summary.json` à mão.
- Compare só execuções do mesmo cenário e do mesmo hardware declarado.
- Resultado com threshold violado é útil: registre no `NOTES.md` e explique.
