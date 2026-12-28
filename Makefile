ifeq ($(OS),Windows_NT)
SHELL := sh.exe
else
SHELL := /bin/bash
endif
COMPOSE := docker compose

.DEFAULT_GOAL := help

.PHONY: help up down logs seed seed-postgres-tuning switch-postgres-tuning-index explain-postgres-tuning bench bench-jpa bench-postgres-tuning eval verify ci reset

help: ## list targets
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | sort | \
	  awk 'BEGIN {FS = ":.*?## "}; {printf "%-10s %s\n", $$1, $$2}'

up: ## start app + database + cache and wait for health
	$(COMPOSE) up -d --build
	./scripts/wait-for.sh http://localhost:$${APP_PORT:-8080}/actuator/health 180

down: ## stop containers (preserves volumes)
	$(COMPOSE) down

logs: ## follow logs
	$(COMPOSE) logs -f --tail=100

seed: ## populate deterministic data (idempotent)
	$(COMPOSE) exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$$POSTGRES_USER" -d "$$POSTGRES_DB"' < scripts/seed.sql

seed-postgres-tuning: up ## populate the tuning dataset (URL_COUNT=1000000 by default)
	bash ./scripts/seed-postgres-tuning.sh

switch-postgres-tuning-index: ## switch index (INDEX_VARIANT=single-column|compound; requires POC8_ALLOW_INDEX_SWITCH=1)
	bash ./scripts/switch-postgres-tuning-index.sh "$(INDEX_VARIANT)"

explain-postgres-tuning: up ## show and save plans for hot and long-tail owners
	bash ./scripts/explain-postgres-tuning.sh

bench: up seed ## run the smoke benchmark and save it in benchmarks/
	bash ./scripts/bench.sh smoke

bench-jpa: up seed ## measure the JPA listing with the N+1 scenario
	bash ./scripts/bench.sh jpa-n-plus-one

bench-postgres-tuning: up seed-postgres-tuning ## measure paginated owner listings
	bash ./scripts/bench.sh postgres-tuning

eval: ## run the offline evaluation harness
	bash ./scripts/eval.sh

verify: ## build + tests + Testcontainers
	bash ./mvnw -B verify

ci: verify eval bench ## full workflow (run before opening a PR)

reset: ## delete volumes and recreate from scratch
	$(COMPOSE) down -v
	$(COMPOSE) up -d --build
	./scripts/wait-for.sh http://localhost:$${APP_PORT:-8080}/actuator/health 180
