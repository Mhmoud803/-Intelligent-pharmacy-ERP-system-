# ── Pharmacy Forecast — Make targets ─────────────────────────────────────────
# Thin wrappers around the canonical commands so MLOps / CI has a single
# well-known invocation surface.
#
# Usage:
#     make help
#     make run
#     make run-docker

PYTHON ?= python

.PHONY: help run run-docker

help:
	@echo "Targets:"
	@echo "  run           Local: uvicorn app.main:app --reload"
	@echo "  run-docker    docker compose up -d"

run:
	$(PYTHON) -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload

run-docker:
	docker compose up -d
