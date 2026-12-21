ifeq ($(OS),Windows_NT)
SHELL := sh.exe
else
SHELL := /bin/bash
endif
COMPOSE := docker compose

.DEFAULT_GOAL := help

.PHONY: help up down logs seed bench bench-jpa eval verify ci reset

help: ## lista os alvos
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | sort | \
	  awk 'BEGIN {FS = ":.*?## "}; {printf "%-10s %s\n", $$1, $$2}'

up: ## sobe app + banco + cache e espera o health
	$(COMPOSE) up -d --build
	./scripts/wait-for.sh http://localhost:$${APP_PORT:-8080}/actuator/health 180

down: ## derruba os containers (mantém volumes)
	$(COMPOSE) down

logs: ## acompanha os logs
	$(COMPOSE) logs -f --tail=100

seed: ## popula dados determinísticos (idempotente)
	$(COMPOSE) exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$$POSTGRES_USER" -d "$$POSTGRES_DB"' < scripts/seed.sql

bench: up seed ## roda o benchmark smoke e salva em benchmarks/
	bash ./scripts/bench.sh smoke

bench-jpa: up seed ## mede a listagem JPA com o cenário N+1
	bash ./scripts/bench.sh jpa-n-plus-one

eval: ## roda o harness de avaliação offline
	bash ./scripts/eval.sh

verify: ## build + testes + Testcontainers
	bash ./mvnw -B verify

ci: verify eval bench ## caminho completo (rode antes de abrir PR)

reset: ## apaga volumes e recria do zero
	$(COMPOSE) down -v
	$(COMPOSE) up -d --build
	./scripts/wait-for.sh http://localhost:$${APP_PORT:-8080}/actuator/health 180
