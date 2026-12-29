\# ChaosLab — API Contract \& Chaos Sandbox



\*\*Monitor your API performance and test resilience in real time.\*\*



A developer-focused API testing platform that combines request forwarding, chaos engineering, API contract validation, and regression testing in one workspace.



\## Live Demo



\- \*\*Frontend:\*\* https://chaoslab-api-sandbox.vercel.app/

\- \*\*Backend API:\*\* https://api-chaos-sandbox.onrender.com

\- \*\*Health Check:\*\* https://api-chaos-sandbox.onrender.com/actuator/health



\## Overview



ChaosLab helps developers evaluate API reliability by forwarding requests to external APIs, simulating failures, validating response contracts, and tracking request performance.



The platform provides a centralized interface to inspect API behaviour and identify potential reliability issues.



\## Key Features



\- \*\*API Request Proxy\*\* — Forward GET, POST, PUT, PATCH, and DELETE requests to configured APIs.

\- \*\*Chaos Simulation\*\* — Configure artificial latency, failure rates, and timeout scenarios.

\- \*\*API Contract Validation\*\* — Validate API responses against JSON schemas.

\- \*\*Regression Testing\*\* — Execute multiple contracts and track historical test results.

\- \*\*Traffic Monitoring\*\* — Inspect request methods, endpoints, response status, and latency.

\- \*\*Real-Time Updates\*\* — Receive traffic updates using Server-Sent Events (SSE).

\- \*\*Analytics Dashboard\*\* — Review request statistics and performance metrics.

\- \*\*Resilience Reports\*\* — Evaluate API reliability using recorded traffic.

\- \*\*Authentication\*\* — User registration, login, and JWT-based authentication.

\- \*\*Security Validation\*\* — Validate target URLs and restrict unsafe network destinations.



\## Technology Stack



| Layer | Technologies |

|---|---|

| Frontend | React 19, Vite |

| Styling | CSS |

| Charts | Recharts |

| HTTP Client | Axios |

| Backend | Java 21, Spring Boot 4.2.1 |

| Security | Spring Security, JWT |

| Database | MySQL / TiDB Cloud |

| API Communication | Spring WebClient |

| Contract Validation | JSON Schema |

| Real-Time Communication | Server-Sent Events |

| Testing | JUnit 5, Mockito, Spring Boot Test |

| Deployment | Vercel, Render |



\## Architecture



```text

&#x20;                Developer

&#x20;                    |

&#x20;                    v

&#x20;            React Frontend

&#x20;                    |

&#x20;                    v

&#x20;             Spring Boot API

&#x20;                    |

&#x20;         +----------+----------+

&#x20;         |          |          |

&#x20;         v          v          v

&#x20;      Sandbox    Contract    Traffic

&#x20;      Proxy      Validation  Monitoring

&#x20;         |          |          |

&#x20;         v          v          v

&#x20;      External    JSON       Analytics

&#x20;      APIs        Schema     \& Reports

&#x20;         |

&#x20;         v

&#x20;     Chaos Engine

&#x20;  (Latency / Failure /

&#x20;      Timeout)

&#x20;         |

&#x20;         v

&#x20;      MySQL DB

```



\## Project Structure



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



\## Local Setup



\### Prerequisites



\- Java 21

\- Node.js and npm

\- MySQL 8+

\- Git



\### 1. Clone the Repository



```bash

git clone https://github.com/DarillynDarsha/api-chaos-sandbox.git

cd api-chaos-sandbox

```



\### 2. Backend Setup



Create a MySQL database:



```sql

CREATE DATABASE api\_chaos\_sandbox;

```



Navigate to the backend:



```powershell

cd backend

```



Configure the required environment variables:



```powershell

$env:DB\_URL="jdbc:mysql://localhost:3306/api\_chaos\_sandbox"

$env:DB\_USERNAME="root"

$env:DB\_PASSWORD="your\_database\_password"

$env:JWT\_SECRET="your\_secure\_jwt\_secret"

$env:CORS\_ALLOWED\_ORIGINS="http://localhost:5173"

```



Run the application:



```powershell

.\\mvnw.cmd spring-boot:run

```



Backend runs on:



```text

http://localhost:8080

```



\### 3. Frontend Setup



Open another terminal:



```powershell

cd frontend

npm install

```



Create a `.env` file inside the frontend directory:



```env

VITE\_API\_BASE\_URL=http://localhost:8080/api

```



Start the development server:



```powershell

npm run dev

```



Frontend runs on:



```text

http://localhost:5173

```



\## Testing



\### Backend



Run the complete test suite:



```powershell

cd backend

.\\mvnw.cmd test

```



\*\*Latest test results:\*\*



\- Total tests: 98

\- Failures: 0

\- Errors: 0

\- Skipped: 0

\- Build status: SUCCESS



\### Frontend



Run lint checks:



```bash

npm run lint

```



Create production build:



```bash

npm run build

```



Both checks completed successfully.



\## Deployment



| Component | Platform |

|---|---|

| Frontend | Vercel |

| Backend | Render |

| Database | TiDB Cloud |



The frontend communicates with the deployed Spring Boot backend through the configured API base URL.



\## Future Enhancements



\- Advanced API performance comparisons.

\- Exportable test and resilience reports.

\- Extended contract testing capabilities.

\- Additional monitoring and reporting features.



\## Author



\*\*Darillyn Darsha\*\*



B.Tech — Information Technology



GitHub: DarillynDarsha



\---



\*ChaosLab is an internship and portfolio project built to explore API testing, contract validation, and resilience engineering.\*

