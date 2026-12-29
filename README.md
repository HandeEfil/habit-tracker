# Habit Tracker

> A learning-focused backend, disguised as a habit tracking app.

Java 21 / Spring Boot microservices built step by step to explore real production
concerns: security, event-driven communication and resilience. The habit domain
comes next; the current focus is the foundation underneath it.

## What works today

- JWT authentication with refresh tokens, lockout and "logout everywhere"
- Profile management, password change/reset, account soft-delete
- Email and in-app notifications over Kafka, with retries and Dead Letter Topics
- Event-driven security audit logging with change detection
- Integration tests with Testcontainers

## Tech Stack

| Layer | Technology |
|---|---|
| Language / Framework | Java 21, Spring Boot, Spring Security, Spring Cloud Gateway |
| Data | PostgreSQL (JPA, Flyway), MongoDB, Redis |
| Messaging | Apache Kafka |
| Testing | JUnit, Testcontainers |
| Infra | Docker, Docker Compose, Kubernetes (Kustomize) |

## Architecture

The project started as a modular monolith with strict module boundaries and was
then split into services.

```text
habit_tracker
├── gateway                  → single entry point, routing, request filters
├── user-service
│   ├── auth                 → deployable: authentication, tokens, lockout
│   ├── user                 → library: profile and account management
│   └── outbox               → library: transactional outbox
├── notification-service
│   ├── notification         → deployable: Kafka consumers, channels, DLT handling
│   └── inapp_notification   → library: in-app notification storage and API
├── audit                    → deployable: security event logging
├── common
│   ├── audit_events         → audit event contracts and producer
│   ├── notification_events  → notification event contracts and producer
│   ├── idempotency_jpa      → processed-event tracking (PostgreSQL)
│   ├── idempotency_mongo    → processed-event tracking (MongoDB)
│   └── common-web           → shared web utilities
├── k8s                      → Kubernetes manifests
└── user-service/docs        → flow documentation
```

### Key decisions

- **`auth` and `user` ship as one deployable.** Login, password changes and account
  closure touch both, so splitting them would only add network calls and
  distributed transactions. They remain separate modules.
- **Services communicate asynchronously** through domain events over Kafka.
  Clients reach them over REST via the gateway.
- **Each service owns its data.** PostgreSQL for identity and channel
  configuration, MongoDB for audit logs and in-app notifications, Redis for
  lockout tracking and token state.

Auth flows are documented in [`user-service/docs/auth`](user-service/docs/auth).

## Getting Started

Prerequisites: JDK 21 and Docker Desktop. Kubernetes and kubectl are needed only
for cluster deployment.

### Local dependencies and tests

```bash
docker compose up -d   # local infrastructure
./mvnw test            # requires Docker for Testcontainers
```

### Kubernetes

Create `k8s/.env` with the required variables (not committed), then from the repo root:

```bash
docker build -f gateway/Dockerfile -t gateway-service:dev .
docker build -f user-service/auth/Dockerfile -t user-service:dev .
docker build -f audit/Dockerfile -t audit:dev .
docker build -f notification-service/notification/Dockerfile -t notification:dev .

kubectl apply -k k8s/
kubectl get pods -n habit-tracker
```

After code changes, rebuild the image and restart:

```bash
kubectl rollout restart deployment -n habit-tracker
```

Gateway: `http://localhost:8080`
Swagger UI: `http://localhost:8080/swagger-ui/index.html`

## Roadmap

**Production hardening (in progress)**

- [ ] Outbox pattern: implemented, reliability under failure being verified
- [ ] Idempotent consumers: in progress
- [ ] Rate limiting on login, forgot-password and refresh: in progress
- [ ] Clean up duplicated classes across shared modules
- [ ] Restrict internal services to gateway traffic (NetworkPolicy)
- [ ] Observability: tracing, Actuator, Prometheus, Grafana
- [ ] Kubernetes probes, resource limits, secret management
- [ ] CI/CD pipeline per service

**Next:** habit management, including the first synchronous service-to-service
call (gRPC, timeouts, retries, circuit breakers). Further ideas will follow once
that is in place.

## About

This is a learning project, built openly and iteratively, including the
mistakes and refactors.