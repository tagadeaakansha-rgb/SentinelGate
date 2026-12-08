# SentinelGate — API Rate Limiter and Real-Time Monitoring System

An industry-grade, full-stack **API Rate Limiter and Real-Time Monitoring System** built with **Java 17, Spring Boot 3, Redis (Lua Token Bucket & Concurrency Guard), MySQL 8, WebSocket (STOMP), and React.js + Tailwind CSS**.

---

## Core Capabilities

- **Atomic Redis Token Bucket Rate Limiting (`token_bucket.lua`)**: Controls burst capacity and continuous token refill per second per client & endpoint policy without race conditions.
- **Per-User Concurrent Request Enforcement (`concurrency.lua`)**: Tracks active in-flight requests per API consumer in Redis (`INCR`/`DECR` with lease TTL) and guarantees release on completion, rejecting excess simultaneous requests with `429 BLOCKED_CONCURRENCY`.
- **Resilient Fallback Mode**: Automatically falls back to thread-safe `InMemoryTokenBucketEngine` when configured (`app.rate-limiter.fallback-to-in-memory=true`), and includes a `dev` Spring profile (H2 MySQL compatibility mode) for zero-dependency local testing.
- **Real-Time WebSocket Telemetry**: Streams every request event (`/topic/traffic`) and 1-second RPS/latency snapshots (`/topic/metrics`) to the React dashboard.
- **MySQL Audit Logs & Analytics**: Non-blocking async persistence (`@Async`) into indexed `request_logs`, `rate_limit_rules`, and `api_clients` tables, powering searchable logs, violation tracking, P95 latency metrics, and CSV exports.
- **Interactive Traffic Simulator**: Built-in burst & concurrency stress tester in the UI with live animated Token Bucket gauges and HTTP `X-RateLimit-*` / `Retry-After` header inspection.

---

## Architecture Overview

```text
React Dashboard (Vite + Tailwind + STOMP WebSocket)
   │   ├── Live Monitor (/topic/traffic, /topic/metrics)
   │   ├── Traffic Simulator -> /api/v1/gateway/**
   │   └── Management Console -> /api/v1/{analytics,logs,rules,clients}
   ▼
Spring Boot Gateway & Control Plane (:8080)
   ├── RateLimitFilter (OncePerRequestFilter on /api/v1/gateway/**)
   │      ├── RuleMatchingService (AntPathMatcher + Tier Multiplier + Overrides)
   │      └── RedisTokenBucketEngine
   │             ├── concurrency.lua (Per-user active request cap)
   │             └── token_bucket.lua (Atomic Token Bucket refill & consume)
   ├── TelemetryPublisher (STOMP WebSocket /ws & /ws-native)
   └── RequestLoggingService (@Async -> MySQL request_logs)
```

---

## Quick Start

### Option 1: Full Stack with Docker (MySQL 8 + Redis 7 + Spring Boot + React)

```bash
docker compose up --build
```
- Dashboard: `http://localhost:3000`
- Backend API: `http://localhost:8080`

### Option 2: Local Development (Spring `dev` Profile + Vite)

**1. Start Backend (`dev` profile uses H2 in MySQL mode & in-memory Token Bucket, or default profile if MySQL & Redis are running locally):**
```bash
cd backend
./mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```

**2. Start React Frontend:**
```bash
cd frontend
npm install
npm run dev
```
- Open `http://localhost:5173`

---

## Standard Rate-Limit Headers Returned

Every gateway response under `/api/v1/gateway/**` includes:
- `X-Request-Id`
- `X-RateLimit-Limit`
- `X-RateLimit-Remaining`
- `X-RateLimit-Reset`
- `X-RateLimit-Policy`
- `X-Concurrent-Active`
- `X-Concurrent-Limit`
- `Retry-After` (included on `429 Too Many Requests`)
