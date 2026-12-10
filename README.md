# Habit Tracker

> A backend engineering playground disguised as a habit tracking app.

This isn't just a CRUD app with a habit list bolted on. It's a deliberately
over-engineered (in the good sense) Spring Boot backend, built step by step
to explore real production concerns: security, event-driven architecture,
resilience, and the journey from a modular monolith to microservices.

The domain (habits) is almost incidental. The real subject is **how backend
systems are actually built.**

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language / Runtime | Java 21 |
| Framework | Spring Boot, Spring Security, Spring Cloud Gateway |
| Auth | JWT (access + refresh tokens) |
| Relational DB | PostgreSQL, JPA / Hibernate, Flyway |
| Document DB | MongoDB (audit logs, in-app notifications) |
| Caching / Rate Limiting | Redis |
| Messaging | Apache Kafka (with Dead Letter Topics) |
| Testing | JUnit, Testcontainers |
| Infra | Docker, Docker Compose, Kubernetes (Kustomize) |

---

## Architecture

The project started as a modular monolith and has now been **split into
microservices**. Module boundaries were strict from day one, so the split was
a migration, not a rewrite.

```text
habit_tracker
├── gateway                  → single entry point, routing, request filters
├── user-service
│   ├── auth                 → deployable: authentication, JWT, token management, lockout
│   └── user                 → library: profile, account, password management
├── notification-service
│   ├── notification         → deployable: Kafka consumers, channel engine, DLT handling
│   └── inapp_notification   → library: in-app notification storage and API
├── audit                    → deployable: security event logging, change tracking
├── common
│   ├── audit_events         → audit event contracts and producer
│   ├── notification_events  → notification event contracts and producer
│   └── common-web           → shared web utilities
├── k8s                      → Kubernetes manifests (Kustomize)
└── docs                     → flow documentation
```

**Identity service.** `auth` and `user` are intentionally packaged together
as one deployable. Login, password changes and account closure all touch both
sides, so splitting them would only add network calls and distributed
transactions. Inside the service they stay separate modules with clear
boundaries.

**Communication.**
- Client → services: REST through the gateway.
- Service → service: asynchronous domain events over Kafka
  (e.g. user registered → notification, security events → audit).
- Synchronous service-to-service calls (planned gRPC) will be introduced
  together with the Habit service, where the first real need appears.

**Data ownership.** Each service owns its data store: PostgreSQL for
identity and notification channel configuration, MongoDB for audit logs and
in-app notifications, Redis for lockout tracking and token state.

---

## Current Features

### Authentication & Session Management
- JWT-based authentication with access & refresh tokens
- Redis-backed failed-login tracking with automatic account lockout
- Refresh tokens persisted per device, supports "logout everywhere"
- Token chain revocation

### Profile & Account
- View / update profile with field-level protection
- Change password and forgot/reset password flow
- Soft-delete account with recovery grace period

### Notifications
- Channel-agnostic engine using the `NotificationChannel` abstraction
- Email and in-app notifications
- Kafka-driven consumption of domain events
- Retry with backoff, Dead Letter Topic handling, and reprocessing job

### Audit / Security Events
- Centralized, event-driven security event logging
- Generic event model with metadata or before/after snapshots
- Automatic change detection
- Decoupled from business logic

### Infrastructure
- Dockerized local environment (Postgres, Mongo, Redis, Kafka)
- Kubernetes manifests for all services and dependencies (Kafka UI included)
- Integration tests using Testcontainers

Detailed auth flow documentation lives in [`docs/auth`](user-service/docs/auth).

---

## Roadmap

```text
Authentication & Authorization      ✅
            ↓
Profile & Account                   ✅
            ↓
Notification                        ✅
            ↓
Audit                               ✅
            ↓
Modular Monolith → Microservices    ✅
            ↓
Production Hardening                ← YOU ARE HERE :)
            ↓
Habit Management
            ↓
Habit Sharing / Social
            ↓
Payment
            ↓
Subscription
            ↓
Admin / Backoffice
            ↓
Import / Export
            ↓
Search
```

### Production Hardening (in progress)

- [ ] Clean up duplicated classes across shared modules
- [ ] Lock internal services behind the gateway (NetworkPolicy)
- [ ] Observability: trace IDs across HTTP and Kafka, Actuator, Prometheus, Grafana
- [ ] Outbox pattern for reliable event publishing
- [ ] Idempotent consumers
- [ ] Rate limiting on sensitive endpoints (login, forgot-password, refresh)
- [ ] Kubernetes probes, resource limits, secret management
- [ ] CI/CD pipeline per service

### Next up

Habit Management introduces the first synchronous service-to-service call,
which is where gRPC, timeouts, retries and circuit breakers get tried
against a real need.

Future areas include payment idempotency and reconciliation, subscription
state management, asynchronous imports, event-driven search, distributed
locking, contract testing, and more resilience patterns.

Each stage is meant to introduce a genuinely new class of problem,
not just more endpoints.

---

## Getting Started

Prerequisites: Docker Desktop with Kubernetes enabled, kubectl, JDK 21.

### 1. Configure environment

Create `k8s/.env` with the required variables. It is not committed.

### 2. Build images (from the repo root)

```bash
docker build -f gateway/Dockerfile -t gateway-service:dev .
docker build -f user-service/auth/Dockerfile -t user-service:dev .
docker build -f audit/Dockerfile -t audit:dev .
docker build -f notification-service/notification/Dockerfile -t notification:dev .
```

### 3. Deploy

```bash
kubectl apply -k k8s/
kubectl get pods -n habit-tracker
```

Wait until all pods are `Running`.

### 4. Redeploy after code changes

Rebuild the image, then restart the deployment:

```bash
kubectl rollout restart deployment/audit -n habit-tracker
# or everything:
kubectl rollout restart deployment -n habit-tracker
```

### Accessing the API

The gateway runs on `http://localhost:8080`.
Swagger UI: `http://localhost:8080/swagger-ui/index.html`

---

## Status

🚧 Work in progress

The split into services is done. The current focus is making it reliable:
cleaning up shared modules, observability, and the outbox pattern, before
moving into the Habit domain.

---

## Why this project exists

This is a learning project, built openly and iteratively, including the
mistakes, the refactors, and the "wait, why did I do it that way" moments.

If you're browsing the commit history expecting a linear, perfectly
planned build: you won't find one. You'll find something closer to how
backend systems actually get built.