# Guia completo da POC 0 — `lab-template`

> Histórico da POC 0: este guia descreve o template original. O schema e a métrica
> citados abaixo não representam o domínio atual deste repositório; para a POC 3, use
> o README e o código de `url-shortener-at-scale`.

## 1. Para que serve

`lab-template` é a base comum para pequenos projetos de backend e IA. A POC demonstra
que alguém consegue clonar o repositório, configurar uma senha local, subir a aplicação
com banco e cache, criar o schema, inserir dados, testar, medir e avaliar um comportamento
sem preparar manualmente cada ferramenta.

Ela é infraestrutura de partida, não uma aplicação de negócio completa. O endpoint
`/api/ping` é propositalmente simples: permite validar a API e medir a stack sem misturar
os resultados com regras de domínio. O Redis está pronto e monitorado, mas ainda não
implementa cache de negócio. O harness de avaliação também é local e determinístico; ele
não chama um LLM nem representa qualidade de um modelo real.

## 2. Mapa da arquitetura

```text
Pessoa desenvolvedora
  └─ make up / make seed / make bench / make eval / make verify
       ├─ Docker Compose
       │    ├─ app: Spring Boot / Java 21
       │    │    ├─ GET /api/ping
       │    │    ├─ Actuator: health, info e Prometheus
       │    │    ├─ Flyway: aplica migrations SQL
       │    │    ├─ PostgreSQL: datasource e schema
       │    │    └─ Redis: dependência pronta e verificada
       │    ├─ postgres:18-alpine
       │    └─ redis:8-alpine
       ├─ k6: carga HTTP contra /api/ping
       ├─ EvalRunner: dataset JSONL + cliente substituível + thresholds
       └─ Maven/Surefire/Testcontainers: testes locais e no CI
```

O fluxo normal é:

1. Compose inicia Postgres e Redis, espera os healthchecks e só então inicia a aplicação.
2. No startup, Flyway aplica as migrations; Hibernate apenas valida o schema.
3. O seed é executado por comando explícito e insere mil linhas reproduzíveis.
4. O healthcheck da aplicação consulta o Actuator, que agrega a saúde do serviço e das
   dependências configuradas.
5. k6 mede `/api/ping`; o script grava o sumário e os metadados daquela execução.
6. Maven roda testes; Testcontainers inicia um Postgres real isolado para a integração.
7. O harness offline executa casos do JSONL, mede latência/custo e pode bloquear por
   thresholds.

## 3. Ferramentas: o que fazem e por que estão aqui

| Ferramenta | O que faz nesta POC | O que aprender observando |
| --- | --- | --- |
| Java 21 | Linguagem e runtime da aplicação e dos testes. | Compilação, JVM, versões LTS e configuração por ambiente. |
| Spring Boot 4.1.2 | Inicializa o serviço, injeta dependências e integra web, banco e Actuator. | Como starters ativam recursos e como profiles separam configuração. |
| Maven Wrapper 3.9.9 | Baixa/seleciona Maven fixado pelo projeto e executa o ciclo de build. | Fases como `test`, `package` e `verify`; `verify` inclui os testes. |
| Surefire | Plugin Maven que descobre e executa os testes JUnit durante `test`. | Relatórios em `target/surefire-reports` e diferença entre falha e erro. |
| Docker Compose | Cria os containers, rede, portas, volumes e dependências da stack local. | Diferença entre container, imagem, volume e healthcheck. |
| PostgreSQL 18 | Banco relacional usado no runtime e nos testes de integração. | SQL real, constraints, JSONB, índices e persistência por volume. |
| Redis 8 | Serviço de cache disponível no Compose e incluído no health. | Como a aplicação configura e verifica uma dependência de cache. |
| Flyway | Aplica migrations SQL versionadas na inicialização. | Evolução de schema ordenada e imutável; mudanças futuras recebem V2, V3 etc. |
| `scripts/seed.sql` | Popula 1.000 linhas previsíveis quando alguém executa `make seed`. | Seed é dado de demonstração e não é migration nem roda no startup. |
| Actuator | Expõe endpoints operacionais da aplicação. | Health responde “está funcionando?”; info dá contexto; métricas expõem medidas. |
| Micrometer + Prometheus registry | Converte métricas da aplicação para o formato consumido pelo Prometheus. | `/actuator/prometheus` é um endpoint de scrape, não um servidor Prometheus. |
| Testcontainers | Sobe um Postgres descartável em Docker para o teste de integração. | Testar contra o banco real evita diferenças escondidas por banco em memória. |
| k6 0.57.0 | Gera tráfego HTTP concorrente e calcula métricas de latência/erro. | VUs, rampas, checks, thresholds, p95 e variabilidade de benchmark. |
| EvalRunner | Executa entradas JSONL por meio da interface `ModelClient` e aplica limites. | Separar dataset, implementação avaliada, medição e critério de aprovação. |
| GitHub Actions | Automatiza build/testes, verificação de segredos e eval; agenda benchmark. | Jobs independentes, artifacts, gatilhos de PR e execução agendada. |
| gitleaks | Procura padrões de segredos no histórico/diff do Git no CI. | Um scanner ajuda, mas não substitui não colocar credenciais no repositório. |
| GNU Make | Oferece uma interface curta e repetível para operações comuns. | Cada alvo é um contrato que encadeia comandos já documentados. |

O Maven Wrapper fixa a distribuição em `.mvn/wrapper/maven-wrapper.properties`; as
dependências são gerenciadas pelo parent do Spring Boot. No Spring Boot 4, Flyway precisa
do `spring-boot-starter-flyway` para a auto-configuração, além de
`flyway-database-postgresql` para reconhecer o banco. Adicionar apenas `flyway-core` não
faz a migration ser executada automaticamente.

O nome da métrica customizada é `lab_build`, com valor constante `1` e labels `version`
e `commit`. Isso identifica a versão implantada sem transformar versão e commit em
métricas numéricas. O sufixo `_info` é reservado/tratado pelo registry Prometheus do
Micrometer; por isso o código registra `lab_build` diretamente, não `lab_build_info`.

## 4. Arquivos e suas responsabilidades

- `pom.xml`: versões, dependências, plugins e o profile Maven `eval`.
- `mvnw`, `mvnw.cmd`, `.mvn/`: Maven Wrapper.
- `docker-compose.yml`: app, Postgres, Redis, portas, healthchecks e volumes nomeados.
- `Dockerfile`: build multi-stage; compila com JDK 21, executa em JRE e usuário não-root.
- `.env.example`: nomes/configuração local sem senha preenchida; `.env` real é ignorado
  pelo Git.
- `src/main/java/.../PingController.java`: implementação de `GET /api/ping`.
- `src/main/java/.../MetricsConfig.java`: métrica `lab_build`.
- `src/main/resources/application.yml`: configuração comum, datasource, Redis, Actuator
  e validação de schema pelo Hibernate.
- `src/main/resources/application-docker.yml`: detalhes do profile Docker.
- `src/main/resources/db/migration/V1__baseline.sql`: schema inicial `lab_item`.
- `scripts/seed.sql`: carga idempotente, separada do ciclo da aplicação.
- `bench/k6/smoke.js`: cenário de carga, checks e thresholds do k6.
- `scripts/bench.sh`: execução do k6 em container e gravação do resultado/metadados.
- `benchmarks/<cenário>/<execução>/`: evidência de cada corrida; não sobrescrever
  resultados anteriores.
- `eval/datasets/`, `eval/thresholds.json`: casos de avaliação e limites de aprovação.
- `src/test/java/.../eval/`: contrato `ModelClient`, stub e runner offline.
- `scripts/eval.sh`: compila as classes de teste e inicia o runner.
- `.github/workflows/ci.yml`: verify, gitleaks e eval em push/PR.
- `.github/workflows/bench.yml`: benchmark manual ou semanal e upload de artifacts.
- `Makefile`: interface operacional `make`.
- `docs/adr/0001-template-stack.md`: registra decisões e alternativas.
- `NOTES.md`: caderno de hipóteses, medições e decisões experimentais.

## 5. Configurar e executar

### Requisitos

Instale Git, Docker Desktop com o engine iniciado, Java 21 e GNU Make. No Windows, use
Git Bash ou WSL. O Makefile seleciona `sh.exe` no Windows e Bash em Linux/WSL; os
scripts são executados explicitamente para não depender de como o shell do Make lança
arquivos POSIX.

### Primeiro uso

```bash
git clone URL_DO_REPOSITORIO_CRIADO
cd NOME_DO_REPOSITORIO
cp .env.example .env
```

Defina `POSTGRES_PASSWORD` em `.env`; nunca copie uma senha real para o README ou Git.
Então:

```bash
make help
make up
make seed
make bench
```

`make bench` depende de `up` e `seed`, então também pode ser usado como fluxo composto.
O primeiro `up` pode levar mais tempo porque baixa imagens e dependências. `make seed`
pode ser executado novamente: a chave `code` é única e o SQL atualiza conflitos para
manter o estado determinístico.

### Endpoints

| Endpoint | Uso |
| --- | --- |
| `GET /api/ping` | Resposta mínima usada pelo teste e pelo k6. |
| `GET /actuator/health` | Saúde da aplicação e dependências configuradas; usado como healthcheck. |
| `GET /actuator/info` | Informações de build e valores configurados em `info`. |
| `GET /actuator/prometheus` | Métricas do Micrometer no formato Prometheus, incluindo `lab_build`. |

### Alvos Make

| Comando | Efeito |
| --- | --- |
| `make help` | Lista os alvos disponíveis. |
| `make up` | Constrói/inicia a stack e aguarda o endpoint de health. |
| `make seed` | Executa `scripts/seed.sql` pelo `psql` dentro do container PostgreSQL. |
| `make bench` | Executa `up`, `seed` e o cenário smoke do k6. |
| `make eval` | Executa a avaliação offline e falha se algum threshold for violado. |
| `make verify` | Executa `./mvnw -B verify`: build e testes, incluindo Testcontainers. |
| `make ci` | Encadeia verify, eval e bench. Use quando quiser executar o caminho completo. |
| `make logs` | Acompanha os logs dos serviços. |
| `make down` | Para e remove containers, preservando volumes. |
| `make reset` | Remove containers e volumes e recria a stack; apaga os dados locais do banco/cache. |

## 6. Como ler os testes e as medições

### Testes Maven

`PingControllerTest` valida o formato básico da resposta sem subir a aplicação. O teste
de integração inicializa Spring Boot e um Postgres 18 em Testcontainers; verifica que
Flyway registrou a versão 1 e que a migration criou `lab_item`. O banco do teste é
isolado e começa sem os dados do seed. O CI publica os relatórios Surefire mesmo quando
há falha, para facilitar o diagnóstico.

Não há H2: usar o mesmo tipo de banco no teste ajuda a detectar incompatibilidade de SQL
antes de integrar com um ambiente real.

### Carga k6

O cenário usa 10 VUs no máximo: 30 segundos de aquecimento, 60 segundos de medição e 10
segundos de rampa de saída. Cada request tem timeout de 5 segundos. O teste verifica HTTP
200 e `status: ok`; os thresholds são `http_req_failed < 1%` e p95 abaixo de 200 ms.

O sumário JSON traz requisições, taxa de falha, latências e checks. `metadata.txt` guarda
cenário, instante, commit, branch, URL, imagem k6, sistema, CPUs e versões das ferramentas.
O diretório é exclusivo por timestamp/commit: não edite `summary.json` nem compare
execuções de cenários ou máquinas diferentes como se fossem equivalentes. Um notebook é
útil para regressões aproximadas, não para prometer capacidade de produção.

### Avaliação offline

Cada linha de `eval/datasets/smoke.jsonl` descreve uma entrada e sua saída esperada. O
runner invoca um `ModelClient`; o `UppercaseClient` é um stub determinístico e gratuito
para demonstrar a estrutura. O resultado registra casos, saída, latência e custo. O
processo encerra com código 1 quando pass rate, p95 ou custo ultrapassa
`eval/thresholds.json`.

Para avaliar um modelo de verdade, implemente a interface `ModelClient` com o cliente
apropriado, revise dataset/thresholds e proteja credenciais com o mecanismo de secrets do
CI. Não coloque chave de API em dataset, código, `.env.example` ou artefatos públicos.

## 7. Integração contínua e proteção

Em push para `main` e pull request, `ci.yml` executa três jobs:

1. `verify`: configura Java 21, roda Maven `verify` e publica relatórios Surefire.
2. `secrets`: faz checkout do histórico completo para o gitleaks procurar segredos.
3. `eval`: roda o dataset offline e publica os resultados.

`bench.yml` pode ser iniciado manualmente ou roda semanalmente. Um passo gera uma senha
aleatória para o Postgres e a exporta via `GITHUB_ENV`, que a disponibiliza aos passos
seguintes; assim todos os comandos `docker compose` recebem a variável sem armazenar
credenciais estáticas no workflow. Resultado e logs são publicados como artifacts.

As versões de imagens, dependências e ferramentas são declaradas sem a tag `latest`.
O banco não usa H2. Segredos locais vivem em `.env`, que está ignorado; no CI só devem
ser fornecidos por variáveis/secrets apropriados.

## 8. Decisões importantes

- **“Use this template”, não fork:** projetos novos devem nascer da opção de template no
  GitHub; isso evita herdar o histórico e o vínculo de fork. O repositório precisa ser
  marcado como template nas configurações do GitHub para exibir a opção.
- **Seed explícito:** o SQL só roda com `make seed`; não se mistura com migrations nem
  executa automaticamente em cada startup.
- **Postgres real nos testes:** Testcontainers evita que H2 esconda diferenças do banco
  usado no runtime.
- **Schema gerido pelo Flyway:** Hibernate usa `ddl-auto: validate`, não `update`.
- **Métrica de build com valor constante:** labels descrevem a versão/commit; o valor 1
  indica que essa combinação está ativa.
- **Imagem k6 fixa e evidência preservada:** cada resultado informa a versão e fica em
  um diretório próprio para comparação.
- **Harness Java no classpath de teste:** não adiciona um segundo runtime de produção;
  o profile Maven `eval` o executa separado da aplicação.

## 9. Aprender usando a POC

Não é necessário estudar todas as ferramentas antes de começar. Use o ciclo:

1. **Conceito curto:** leia a documentação da ferramenta para entender o que resolve.
2. **Execute:** rode um alvo (`make up`, `make verify`, `make bench`) e observe os
   artefatos/logs que ele produz.
3. **Experimente com segurança:** em uma branch ou cópia descartável, altere uma coisa
   por vez — por exemplo, um threshold ou uma migration — e veja qual validação detecta
   a mudança. Não teste `make reset` em dados que queira preservar.
4. **Explique com suas palavras:** descreva por que essa ferramenta existe, que problema
   resolve aqui e o que ela não resolve.

Ordem sugerida:

1. Docker/Compose: container, porta, volume, rede e healthcheck.
2. Maven/Surefire: dependências, fases e relatórios de teste.
3. Spring Boot/Actuator: configuração, profiles, health e métrica.
4. SQL/Flyway/seed: migration versionada versus carga de dados repetível.
5. Testcontainers: infraestrutura temporária para teste de integração.
6. k6: VUs, duração, percentis, checks e limites de falha.
7. Eval: dataset, cliente, pass rate, latência, custo e gate.
8. GitHub Actions/gitleaks: automação, artifacts e prevenção de segredos.

Ao investigar uma falha, procure primeiro o relatório da ferramenta que a detectou:
Surefire em `target/surefire-reports`, avaliação em `eval/results/`, benchmark em
`benchmarks/` e logs em `docker compose logs`.

## 10. Evidências, limites e fechamento

As verificações do ambiente de desenvolvimento desta entrega incluem build/testes,
Testcontainers, seed repetível, eval e benchmark. No clone limpo usado para o ensaio,
o primeiro benchmark foi concluído em 7 min 41 s, com os caches locais de Docker e Maven
já aquecidos. O smoke registrou 220.996 requests, p95 de 1,962 ms, taxa de falha de
0,0434% e 99,9566% de checks aprovados. Os thresholds passaram. O [resultado e seus
metadados](../benchmarks/smoke/20261214T164513Z-9b78e5d) permitem conferir a execução.
Na execução final de `make ci`, os 2 testes passaram, o eval aprovou 3/3 casos e o smoke
registrou 276.379 requests, p95 de 1,850 ms e 0,0286% de falhas; veja o [artefato da
validação final](../benchmarks/smoke/20261214T165129Z-1e2a111).
Esses valores dependem da máquina; registre a evidência específica em `NOTES.md` e não
trate um benchmark local como garantia de produção.

A POC não demonstra alta disponibilidade, deploy, autenticação, autorização, cache de
negócio, escalabilidade horizontal, segurança completa nem custo/qualidade de um LLM.
Também não transforma um benchmark local em SLA. São temas para projetos posteriores.

O último passo de publicação é operacional: marcar o repositório como **Template
repository** no GitHub e, ao iniciar cada projeto novo, clicar em **Use this template**
— nunca em **Fork**.
