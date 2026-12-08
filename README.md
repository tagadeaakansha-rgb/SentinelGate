# 🚀 SentinelGate – API Rate Limiter & Real-Time Monitoring System

A full-stack **API Rate Limiting and Real-Time Monitoring System** built using Java 17, Spring Boot 3, Redis, MySQL, WebSockets, and React.js.

SentinelGate helps control API traffic, prevent excessive requests, enforce concurrency limits, and monitor API performance through a real-time analytics dashboard.

## ✨ Key Features

### 1. Distributed API Rate Limiting
- Implements an atomic Redis Token Bucket algorithm using Lua scripts.
- Controls request bursts and continuous token refill.
- Applies rate limits based on API clients and endpoint policies.
- Prevents race conditions during simultaneous requests.

### 2. Concurrent Request Enforcement
- Tracks active requests per API client using Redis.
- Uses Redis INCR/DECR operations with lease TTL.
- Restricts excessive simultaneous requests.
- Returns HTTP 429 when concurrency limits are exceeded.

### 3. Real-Time Monitoring Dashboard
- Displays live API traffic and request statistics.
- Streams request events using WebSocket (STOMP).
- Tracks Requests Per Second (RPS) and latency.
- Provides visual Token Bucket monitoring and traffic analytics.

### 4. Request Logging & Analytics
- Stores API request logs in MySQL.
- Uses asynchronous request logging with Spring's @Async.
- Provides searchable request logs and violation tracking.
- Displays P95 latency metrics and supports CSV exports.

### 5. Interactive Traffic Simulator
- Simulates API traffic bursts and concurrent requests.
- Displays allowed and blocked requests.
- Provides HTTP rate-limit headers.
- Helps observe rate-limiting behavior under simulated traffic.

### 6. Resilient Fallback Mode
- Supports an in-memory rate-limiting engine.
- Provides a development profile using H2 in MySQL compatibility mode.
- Allows local testing without requiring Redis and MySQL.

---

## 🛠️ Tech Stack

| Category | Technologies |
|---|---|
| Backend | Java 17, Spring Boot 3 |
| Frontend | React.js, Vite, Tailwind CSS |
| Database | MySQL 8, H2 |
| Caching & Rate Limiting | Redis 7, Lua Scripts |
| Real-Time Communication | WebSocket, STOMP |
| Architecture | REST APIs, MVC |
| Containerization | Docker, Docker Compose |
| Build Tool | Maven |
| Algorithms | Token Bucket, Concurrency Control |

---

## 🏗️ System Architecture

```text
              React Dashboard
              (Vite + Tailwind)
                     |
          ------------------------
          |          |           |
       Live       Traffic    Management
      Monitor    Simulator    Console
          |          |           |
          -----------|-----------
                     |
               Spring Boot
               Gateway API
                  :8080
                     |
              RateLimitFilter
                     |
              RuleMatchingService
                     |
             Redis Rate Limiter
                /          \
         Token Bucket   Concurrency
           Lua Script    Lua Script
                     |
              Request Logging
                     |
                  MySQL
                     |
             WebSocket STOMP
                     |
             Real-Time Dashboard
```

---

## 📊 Dashboard Modules

- **Live Monitor:** Real-time API traffic, request statistics, and latency monitoring.
- **Traffic Simulator:** Generate simulated API traffic and test rate-limiting behavior.
- **Request Logs:** View API request history and blocked requests.
- **Rate Limit Rules:** Manage API rate-limiting policies.
- **API Clients:** Manage API consumers and their rate-limit configurations.

---

## 📸 Dashboard Preview

Add your actual dashboard screenshots here after creating a `screenshots` folder in the repository.

Suggested screenshots:
- Live Monitoring Dashboard
- Traffic Simulator
- Request Logs
- Rate Limit Rules
- API Clients

---

## ⚙️ Getting Started

### Prerequisites

Install the following before running the project:

- Java 17
- Node.js and npm
- Docker Desktop
- Git

### Option 1: Run Using Docker Compose (Recommended)

**Step 1: Clone the repository**

```bash
git clone https://github.com/tagadeaakansha-rgb/SentinelGate.git
```

**Step 2: Navigate to the project**

```bash
cd SentinelGate
```

**Step 3: Start all services**

```bash
docker compose up --build
```

Docker Compose starts:

- MySQL 8
- Redis 7
- Spring Boot Backend
- React Frontend

**Step 4: Open the application**

| Service | URL |
|---|---|
| Frontend Dashboard | http://localhost:3000 |
| Backend | http://localhost:8080 |

### Option 2: Run Locally

**Step 1: Start the Backend**

Open a terminal:

```bash
cd backend
```

Run the Spring Boot application using the development profile:

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```

The development profile uses H2 in MySQL compatibility mode and the in-memory Token Bucket engine.

**Step 2: Start the Frontend**

Open another terminal:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm run dev
```

**Step 3: Open the dashboard**

```text
http://localhost:5173
```

---

## 📡 API Rate-Limit Response Headers

Every gateway response under `/api/v1/gateway/**` includes the following headers:

| Header | Description |
|---|---|
| X-Request-Id | Unique request identifier |
| X-RateLimit-Limit | Maximum allowed request limit |
| X-RateLimit-Remaining | Remaining available requests |
| X-RateLimit-Reset | Rate-limit reset information |
| X-RateLimit-Policy | Applied rate-limit policy |
| X-Concurrent-Active | Currently active requests |
| X-Concurrent-Limit | Maximum concurrent requests |
| Retry-After | Retry information for blocked requests |

---

## 📁 Project Structure

```text
SentinelGate/
│
├── backend/
│   ├── src/
│   ├── .mvn/
│   ├── Dockerfile
│   ├── pom.xml
│   └── mvnw.cmd
│
├── frontend/
│   ├── src/
│   ├── public/
│   ├── Dockerfile
│   └── package.json
│
├── docker-compose.yml
├── .gitignore
└── README.md
```

---

## 🔮 Future Enhancements

- JWT-based authentication and authorization.
- Advanced API performance analytics.
- Automated load testing and benchmarking.
- Cloud deployment and production monitoring.
- Enhanced security and API key management.

---

## 👩‍💻 Author

**Aakansha Tagade**

- GitHub: [@tagadeaakansha-rgb](https://github.com/tagadeaakansha-rgb)
- Project: [SentinelGate](https://github.com/tagadeaakansha-rgb/SentinelGate)

---

⭐ If you find this project interesting, consider giving the repository a star!

**SentinelGate – Smarter API Traffic Control.**
