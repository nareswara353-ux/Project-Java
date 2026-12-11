.PHONY: help build test verify coverage run clean docker-up docker-down docker-logs psql logs info

help:
	@echo "Java Enterprise Portfolio - Available targets:"
	@echo "  build        - Compile + package (skip tests)"
	@echo "  test         - Run all tests"
	@echo "  verify       - Full quality gate (test + coverage + spotbugs)"
	@echo "  coverage     - Open JaCoCo report in browser"
	@echo "  run          - Run application locally"
	@echo "  clean        - Remove target/ directory"
	@echo "  docker-up    - Start full stack (app + monitoring)"
	@echo "  docker-down  - Stop full stack"
	@echo "  docker-logs  - Tail logs from all containers"
	@echo "  psql         - Connect to H2 console in browser"
	@echo "  logs         - Tail application logs (when running via mvn)"

build:
	mvn clean package -DskipTests

test:
	mvn test

verify:
	mvn clean verify

coverage: verify
	@open target/site/jacoco/index.html || xdg-open target/site/jacoco/index.html || echo "Open target/site/jacoco/index.html"

run:
	mvn spring-boot:run

clean:
	mvn clean

docker-up:
	docker compose up -d --build

docker-down:
	docker compose down

docker-logs:
	docker compose logs -f

psql:
	@open http://localhost:8080/api/h2-console || xdg-open http://localhost:8080/api/h2-console || echo "Open http://localhost:8080/api/h2-console"

logs:
	@echo "Tail logs from running Spring Boot process (Ctrl-C to stop)"

info:
	@echo "App:      http://localhost:8080/api"
	@echo "Swagger:  http://localhost:8080/api/swagger-ui.html"
	@echo "Health:   http://localhost:8080/api/actuator/health"
	@echo "Grafana:  http://localhost:3000 (admin/admin)"
	@echo "Prometheus: http://localhost:9090"
	@echo "H2:       http://localhost:8080/api/h2-console (sa / empty password)"
