# Changelog

All notable changes to this project will be documented in this file.

Format based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.0.0] - 2026-11-25

### Added

#### Core Domain
- Product CRUD with Java 21 records and immutable domain model
- Clean Architecture (Ports & Adapters) with strict layer boundaries
- Domain events (sealed interface hierarchy) for product lifecycle
- Custom validation annotations (`@UniqueProductName`, `@PriceRange`)
- Global exception handler with semantic HTTP status codes

#### Authentication & Authorization
- JWT-based stateless authentication (access + refresh tokens)
- BCrypt password hashing
- Role-Based Access Control (`ADMIN`, `USER`)
- Rate limiting (5 req/min per IP) for auth endpoints
- Self-service password change
- User management endpoints (list, disable, enable) for admins

#### Data Management
- Paginated listing (`GET /api/products`) with sort support
- Advanced multi-criteria filtering (`GET /api/products/filter`) via JPA Specification
- Bulk creation with all-or-nothing transaction
- CSV export and import with per-row validation
- Soft delete with audit trail preservation and restore
- Idempotency-Key support for POST endpoints

#### Reliability
- Transactional Outbox pattern for guaranteed event delivery
- ShedLock for distributed scheduler coordination (multi-replica safe)
- Retry with exponential backoff for event processing
- Circuit breaker (Resilience4j) for EventPublisher
- Webhook registration with HMAC-SHA256 signature verification

#### Observability
- Prometheus metrics (`/actuator/prometheus`) with custom counters
- Grafana dashboards (JVM, Logs, Tracing) auto-provisioned
- Loki + Promtail for centralized JSON log aggregation
- OpenTelemetry + Tempo for distributed tracing
- Correlation ID propagation via MDC and response headers
- Custom health indicators (JWT config validation, ProductRepository)

#### API Maturity
- API versioning (`/api/v1/*` + legacy `/api/*` with Sunset header)
- HTTP caching (ETag, 304 Not Modified, Cache-Control)
- Correlation ID in every response
- OpenAPI / Swagger UI documentation with bearer auth

#### Database
- PostgreSQL 16 as primary (via Flyway migrations V1-V6)
- H2 in-memory for development
- Versioned schema migration (Flyway) with test verification

#### Testing
- 3-tier testing pyramid (~100 tests total)
- Unit tests (JUnit 5 + Mockito + AssertJ)
- Integration tests (H2 with `@SpringBootTest`)
- PostgreSQL integration tests (Testcontainers)
- Contract tests (WireMock for webhooks)
- Coverage gate at 70% line (JaCoCo)
- Static analysis (SpotBugs + FindSecBugs)

#### DevOps
- GitHub Actions CI (build, test, quality gates, Docker push to GHCR)
- Docker multi-stage build with Alpine JRE
- Kubernetes manifests (deployment, service, HPA, ingress, kustomize)
- Docker Compose stack (app + Prometheus + Grafana + Loki + Tempo + Alertmanager)
- Prometheus alert rules (5 critical alerts)
- Dependabot for dependency updates

#### Documentation
- 6 Architecture Decision Records (`docs/adr/`)
- Webhook integration guide (`docs/webhooks.md`)
- Kubernetes deployment guide (`k8s/README.md`)
- Contributing guide with Conventional Commits
- OpenAPI schema (live at `/api/swagger-ui.html`)

### Security
- All endpoints require authentication except `/api/auth/*` and health checks
- RBAC enforced at controller, service, and endpoint levels
- HMAC-SHA256 signature for webhooks
- Rate limiting on auth endpoints
- Password strength validation (min 8 chars)
- No secrets committed (env var fallback with `JWT_SECRET` override)

### Infrastructure
- All migrations versioned with Flyway (V1-V6)
- Zero-downtime deploys via rolling update strategy
- HPA auto-scaling (2-5 replicas on CPU/memory)
- Health probes (startup, readiness, liveness)

## Deployment

| Environment | URL | Notes |
|-------------|-----|-------|
| Local (Docker Compose) | `http://localhost:8080/api` | Full stack with monitoring |
| Kubernetes | Configured for `portfolio.example.com` | See `k8s/README.md` |

## Roadmap (v2.0.0)

- Multi-tenancy support (schema-per-tenant)
- OAuth2/OIDC with Keycloak integration
- GraphQL API (alongside REST)
- Event sourcing with CQRS
- Feature flags (Unleash/LaunchDarkly)
- Cloud deployment (AWS EKS / GCP GKE)
- Redis-backed distributed rate limiting
- Webhook delivery history + retry queue
- OpenTelemetry metrics unified pipeline

[Unreleased]: https://github.com/nareswara353-ux/Project-Java/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/nareswara353-ux/Project-Java/releases/tag/v1.0.0
