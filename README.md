\# ChaosLab — API Contract \& Chaos Sandbox



\### Monitor your API performance and test resilience in real time.



ChaosLab is a developer-focused API testing and resilience platform designed to help developers inspect API behavior, simulate failures, validate API contracts, monitor request traffic, and track regression test results.



The platform combines API request forwarding, chaos engineering, JSON schema validation, real-time traffic monitoring, and resilience analytics into a centralized dashboard.



\*\*Live Demo:\*\* \[ChaosLab](https://chaoslab-api-sandbox.vercel.app/)



\*\*Backend API:\*\* \[Spring Boot Backend](https://api-chaos-sandbox.onrender.com)



\*\*Backend Health:\*\* \[Health Check](https://api-chaos-sandbox.onrender.com/actuator/health)



\---



\## Project Overview



Testing an API under normal conditions does not always reveal how it behaves when failures, latency, or unexpected responses occur.



ChaosLab addresses this by providing an environment where developers can:



\- Forward requests to external APIs through a configurable proxy.

\- Introduce simulated latency, failures, and timeout conditions.

\- Define API contracts using JSON schemas.

\- Validate API responses against expected structures.

\- Execute regression tests and review historical results.

\- Monitor API traffic and analyze performance metrics.



The goal is to make API behavior and resilience easier to inspect, test, and understand.



\---



\## Key Features



\### 1. API Request Proxy



\- Forward requests to configured target APIs.

\- Support GET, POST, PUT, PATCH, and DELETE methods.

\- Inspect API responses and HTTP status codes.

\- Capture request activity and response latency.

\- Maintain request history for monitoring and analysis.



\### 2. Chaos Engineering



\- Configure artificial response latency.

\- Simulate API request failures.

\- Configure failure rates.

\- Simulate timeout scenarios.

\- Observe API behavior under different failure conditions.



\### 3. API Contract Validation



\- Create and manage API contracts.

\- Configure expected HTTP status codes.

\- Define JSON response schemas.

\- Validate actual API responses against expected structures.

\- Detect missing required properties and schema mismatches.



\### 4. Regression Testing



\- Execute individual API contract validations.

\- Run multiple enabled contracts together.

\- Track passed and failed validations.

\- Calculate regression test pass percentages.

\- Maintain regression execution history.

\- Inspect previous test results.



\### 5. Real-Time Traffic Monitoring



\- Monitor API request activity.

\- View successful and failed requests.

\- Filter traffic by HTTP method and status.

\- Inspect endpoint information and response details.

\- Receive traffic updates using Server-Sent Events (SSE).



\### 6. Analytics Dashboard



\- View total API requests.

\- Analyze successful and failed request percentages.

\- Monitor average response latency.

\- Inspect HTTP status distributions.

\- Analyze request methods.

\- Compare response-time performance.



\### 7. Resilience Reports



\- Evaluate API reliability.

\- View successful and failed request counts.

\- Monitor average response latency.

\- Track simulated failures and timeouts.

\- Display overall API health status.



\### 8. Authentication and Security



\- User registration and login.

\- JWT-based authentication.

\- Protected application endpoints.

\- Password hashing.

\- Target URL validation.

\- Restrictions against localhost, private, reserved, and internal IP addresses.

\- DNS validation and address pinning for outbound API requests.

\- Redirect following disabled for proxied requests.



\---



\## Technology Stack



| Category | Technologies |

|---|---|

| Frontend | React 19 |

| Frontend Build Tool | Vite 8 |

| Routing | React Router |

| HTTP Client | Axios |

| Charts | Recharts |

| Icons | Lucide React |

| Backend | Java 21 |

| Backend Framework | Spring Boot 4.2.1 |

| API Development | Spring Web MVC, Spring WebFlux |

| Security | Spring Security, JWT |

| ORM | Spring Data JPA, Hibernate |

| Database | MySQL / TiDB Cloud |

| Schema Validation | JSON Schema Validator |

| Real-Time Communication | Server-Sent Events |

| Backend Build Tool | Maven |

| Frontend Hosting | Vercel |

| Backend Hosting | Render |



\---



\## Application Architecture



ChaosLab uses a frontend-backend architecture.



```text

&#x20;                  Developer

&#x20;                      |

&#x20;                      v

&#x20;               React Frontend

&#x20;                   Vercel

&#x20;                      |

&#x20;                      v

&#x20;             Spring Boot Backend

&#x20;                   Render

&#x20;                      |

&#x20;         +------------+------------+

&#x20;         |            |            |

&#x20;         v            v            v

&#x20;      API Proxy   Chaos Engine   Contract

&#x20;                                Validation

&#x20;         |            |            |

&#x20;         +------------+------------+

&#x20;                      |

&#x20;                      v

&#x20;               Target External API

&#x20;                      |

&#x20;                      v

&#x20;               Response Processing

&#x20;                      |

&#x20;            +---------+---------+

&#x20;            |                   |

&#x20;            v                   v

&#x20;       Traffic Logs        Analytics

&#x20;            |

&#x20;            v

&#x20;       MySQL / TiDB Cloud

```



\### Backend Responsibilities



\- Handles authentication and authorization.

\- Manages sandbox configurations.

\- Forwards API requests to target endpoints.

\- Applies configured chaos conditions.

\- Validates API response contracts.

\- Records traffic and regression test results.

\- Provides analytics and resilience reports.

\- Streams traffic updates to the frontend.



\### Frontend Responsibilities



\- Provides the application dashboard.

\- Manages API sandbox configurations.

\- Allows developers to execute API requests.

\- Displays traffic activity and analytics.

\- Provides contract management and validation interfaces.

\- Displays regression history and resilience reports.



\---



\## Project Structure



```text

api-chaos-sandbox/

│

├── backend/

│   ├── .mvn/

│   │   └── wrapper/

│   │

│   ├── src/

│   │   ├── main/

│   │   │   ├── java/com/chaossandbox/

│   │   │   │   ├── ApiChaosSandboxApplication.java

│   │   │   │   │

│   │   │   │   ├── chaos/

│   │   │   │   │   └── ChaosEngineService.java

│   │   │   │   │

│   │   │   │   ├── config/

│   │   │   │   │   ├── CorsConfig.java

│   │   │   │   │   ├── PasswordConfig.java

│   │   │   │   │   ├── SecurityConfig.java

│   │   │   │   │   └── WebClientConfig.java

│   │   │   │   │

│   │   │   │   ├── controller/

│   │   │   │   │   ├── ApiContractController.java

│   │   │   │   │   ├── AuthController.java

│   │   │   │   │   ├── ContractValidationController.java

│   │   │   │   │   ├── ProxyController.java

│   │   │   │   │   ├── RegressionHistoryController.java

│   │   │   │   │   ├── ResilienceReportController.java

│   │   │   │   │   ├── SandboxController.java

│   │   │   │   │   ├── TrafficLogController.java

│   │   │   │   │   └── TrafficStreamController.java

│   │   │   │   │

│   │   │   │   ├── dto/

│   │   │   │   ├── entity/

│   │   │   │   ├── exception/

│   │   │   │   ├── forwarding/

│   │   │   │   ├── repository/

│   │   │   │   ├── security/

│   │   │   │   ├── service/

│   │   │   │   └── sse/

│   │   │   │

│   │   │   └── resources/

│   │   │       └── application.properties

│   │   │

│   │   └── test/

│   │       └── java/com/chaossandbox/

│   │           ├── controller/

│   │           ├── forwarding/

│   │           ├── security/

│   │           ├── service/

│   │           └── ApiChaosSandboxApplicationTests.java

│   │

│   ├── Dockerfile

│   ├── pom.xml

│   ├── mvnw

│   └── mvnw.cmd

│

├── frontend/

│   ├── src/

│   │   ├── assets/

│   │   ├── components/

│   │   │   ├── AuthGate.jsx

│   │   │   └── TrafficChart.jsx

│   │   │

│   │   ├── pages/

│   │   │   ├── Analytics.jsx

│   │   │   ├── APIConsole.jsx

│   │   │   ├── Contracts.jsx

│   │   │   ├── Documentation.jsx

│   │   │   ├── Login.jsx

│   │   │   ├── ResilienceReport.jsx

│   │   │   ├── SandboxManagement.jsx

│   │   │   ├── Settings.jsx

│   │   │   └── TrafficMonitor.jsx

│   │   │

│   │   ├── services/

│   │   │   └── api.js

│   │   │

│   │   ├── App.css

│   │   ├── App.jsx

│   │   ├── index.css

│   │   └── main.jsx

│   │

│   └── package.json

│

├── .github/

└── .gitignore

```



\---



\## Getting Started



Follow these steps to run the project locally.



\### Prerequisites



Make sure the following tools are installed:



\- Java Development Kit (JDK) 21

\- Node.js

\- npm

\- MySQL 8.0 or compatible database

\- Git



\### 1. Clone the Repository



```bash

git clone https://github.com/DarillynDarsha/api-chaos-sandbox.git



cd api-chaos-sandbox

```



\### 2. Backend Configuration



Navigate to the backend directory:



```bash

cd backend

```



Create a MySQL database:



```sql

CREATE DATABASE api\_chaos\_sandbox;

```



Configure the following environment variables:



| Environment Variable | Description |

|---|---|

| `DB\_URL` | Database JDBC connection URL |

| `DB\_USERNAME` | Database username |

| `DB\_PASSWORD` | Database password |

| `JWT\_SECRET` | JWT signing secret |

| `CORS\_ALLOWED\_ORIGINS` | Allowed frontend origins |

| `PORT` | Backend server port |



Example configuration using PowerShell:



```powershell

$env:DB\_URL="jdbc:mysql://localhost:3306/api\_chaos\_sandbox"

$env:DB\_USERNAME="root"

$env:DB\_PASSWORD="your\_database\_password"

$env:JWT\_SECRET="your\_secure\_jwt\_secret"

$env:CORS\_ALLOWED\_ORIGINS="http://localhost:5173"

$env:PORT="8080"

```



Run the Spring Boot application:



```powershell

.\\mvnw.cmd spring-boot:run

```



The backend will start at:



```text

http://localhost:8080

```



\### 3. Frontend Configuration



Open another terminal and navigate to the frontend directory:



```bash

cd frontend

```



Install the dependencies:



```bash

npm install

```



Create a `.env` file inside the frontend directory:



```env

VITE\_API\_BASE\_URL=http://localhost:8080/api

```



Start the frontend development server:



```bash

npm run dev

```



The frontend will be available at:



```text

http://localhost:5173

```



\---



\## Testing



Automated backend tests cover application functionality, authentication, request forwarding, URL validation, DNS resolution, and security-related behavior.



\### Backend Test Results



\*\*Latest successful test execution:\*\*



| Test Metric | Result |

|---|---:|

| Total Tests | 98 |

| Passed | 98 |

| Failures | 0 |

| Errors | 0 |

| Skipped | 0 |

| Build Status | SUCCESS |



Run backend tests:



```powershell

cd backend



$env:JWT\_SECRET="LocalTestingOnly\_ChaosLab\_2026\_Secret\_Key\_123456789"



.\\mvnw.cmd test

```



The example secret above is intended only for local testing. Use a separate secure secret in production.



\### Frontend Validation



Run ESLint:



```bash

npm run lint

```



Create a production build:



```bash

npm run build

```



Both frontend checks completed successfully.



\---



\## Deployment



The application is deployed using the following services:



| Component | Hosting Platform |

|---|---|

| React Frontend | Vercel |

| Spring Boot Backend | Render |

| Production Database | TiDB Cloud |



\### Production URLs



| Service | URL |

|---|---|

| Application | https://chaoslab-api-sandbox.vercel.app/ |

| Backend | https://api-chaos-sandbox.onrender.com |

| Health Check | https://api-chaos-sandbox.onrender.com/actuator/health |



The frontend communicates with the deployed backend through the configured `VITE\_API\_BASE\_URL`.



\---



\## Future Enhancements



Potential areas for further development include:



\- Expanded API contract testing capabilities.

\- Additional performance analysis metrics.

\- Enhanced regression reporting.

\- More advanced resilience testing scenarios.

\- Extended API documentation and reporting features.



\---



\## Author



\*\*Darillyn Darsha\*\*



B.Tech — Information Technology



GitHub: \[DarillynDarsha](https://github.com/DarillynDarsha)



Repository: \[API Contract \& Chaos Sandbox](https://github.com/DarillynDarsha/api-chaos-sandbox)



\---



\### Project Purpose



ChaosLab is an internship and portfolio project developed to demonstrate practical skills in full-stack development, REST API integration, Spring Boot backend development, authentication, API contract validation, automated testing, and chaos engineering concepts.



\*\*Explore More. Test Better. Build Resilient APIs.\*\*

