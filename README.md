# API Chaos Sandbox

**Monitor your API performance and test resilience in real time.**

A developer-focused API testing platform that combines API request forwarding, chaos engineering, contract validation, and regression testing in one workspace.

## Live Demo

- **Frontend:** https://chaoslab-api-sandbox.vercel.app/
- **Backend API:** https://api-chaos-sandbox.onrender.com
- **Health Check:** https://api-chaos-sandbox.onrender.com/actuator/health

## Overview

API Chaos Sandbox helps developers evaluate API reliability by forwarding requests to external APIs, simulating failures, validating response contracts, and tracking request performance.

It provides a centralized workspace to test API behaviour and monitor potential reliability issues.

## Key Features

- **API Request Proxy:** Forward GET, POST, PUT, PATCH, and DELETE requests to configured APIs.
- **Chaos Simulation:** Configure artificial latency, failure rates, and timeout scenarios.
- **API Contract Validation:** Validate API responses against JSON schemas.
- **Regression Testing:** Execute multiple contracts and track historical results.
- **Traffic Monitoring:** Inspect request methods, endpoints, response status, and latency.
- **Real-Time Updates:** Receive traffic updates using Server-Sent Events (SSE).
- **Analytics Dashboard:** Review request statistics and performance metrics.
- **Resilience Reports:** Evaluate API reliability using recorded traffic.
- **JWT Authentication:** User registration, login, and secure authentication.
- **Security Validation:** Validate target URLs and restrict unsafe network destinations.

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, Vite |
| Styling | CSS |
| Charts | Recharts |
| HTTP Client | Axios |
| Backend | Java 21, Spring Boot 4.2.1 |
| Security | Spring Security, JWT |
| Database | MySQL, TiDB Cloud |
| API Communication | Spring WebClient |
| Contract Validation | JSON Schema |
| Real-Time Communication | Server-Sent Events |
| Testing | JUnit 5, Mockito, Spring Boot Test |
| Deployment | Vercel, Render |

## Architecture

```text
                 Developer
                     |
                     v
              React Frontend
                     |
                     v
              Spring Boot API
                     |
          +----------+----------+
          |          |          |
          v          v          v
       Sandbox    Contract    Traffic
        Proxy    Validation  Monitoring
          |          |          |
          v          v          v
      External     JSON      Analytics
        APIs       Schema    & Reports
          |
          v
      Chaos Engine
   (Latency / Failure /
       Timeout)
          |
          v
        MySQL
```

## Project Structure

```text
api-chaos-sandbox/
|
|-- backend/
|   |-- src/main/java/com/chaossandbox/
|   |   |-- chaos/
|   |   |-- config/
|   |   |-- controller/
|   |   |-- dto/
|   |   |-- entity/
|   |   |-- exception/
|   |   |-- forwarding/
|   |   |-- repository/
|   |   |-- security/
|   |   |-- service/
|   |   |-- sse/
|   |
|   |-- src/main/resources/
|   |-- src/test/java/
|   |-- Dockerfile
|   |-- pom.xml
|
|-- frontend/
|   |-- src/
|   |   |-- assets/
|   |   |-- components/
|   |   |-- pages/
|   |   |-- services/
|   |   |-- App.jsx
|   |   |-- App.css
|   |
|   |-- package.json
|
|-- README.md
```

## Local Setup

### Prerequisites

- Java 21
- Node.js and npm
- MySQL 8+
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/DarillynDarsha/api-chaos-sandbox.git
cd api-chaos-sandbox
```

### 2. Backend Setup

Create a MySQL database:

```sql
CREATE DATABASE api_chaos_sandbox;
```

Navigate to the backend:

```powershell
cd backend
```

Configure environment variables:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/api_chaos_sandbox"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_database_password"
$env:JWT_SECRET="your_secure_jwt_secret"
$env:CORS_ALLOWED_ORIGINS="http://localhost:5173"
```

Run the backend:

```powershell
.\mvnw.cmd spring-boot:run
```

Backend URL: `http://localhost:8080`

### 3. Frontend Setup

Open another terminal:

```powershell
cd frontend
npm install
```

Create a `.env` file inside the frontend directory:

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

Start the frontend:

```powershell
npm run dev
```

Frontend URL: `http://localhost:5173`

## Testing

### Backend Tests

Run:

```powershell
cd backend
.\mvnw.cmd test
```

**Latest test results:**

| Metric | Result |
|---|---:|
| Total Tests | 98 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build Status | SUCCESS |

### Frontend Checks

Lint:

```bash
npm run lint
```

Production build:

```bash
npm run build
```

Both checks completed successfully.

## Deployment

| Component | Platform |
|---|---|
| Frontend | Vercel |
| Backend | Render |
| Database | TiDB Cloud |

The deployed frontend communicates with the Spring Boot backend through the configured API base URL.

## Future Enhancements

- Advanced API performance comparisons.
- Exportable test and resilience reports.
- Extended contract testing capabilities.
- Additional monitoring and reporting features.

## Author

**Darillyn Darsha**

B.Tech — Information Technology

GitHub: [DarillynDarsha](https://github.com/DarillynDarsha)

---

*API Chaos Sandbox is an internship and portfolio project focused on API testing, contract validation, and resilience engineering.*
