# Graduate Project Management System - FIET

> Plataforma integral de microservicios que gestiona todo el ciclo de trabajos de grado en la FIET (Universidad del Cauca): desde el Formato A hasta la evaluación del anteproyecto.

**🇪🇸 Español:** JavaFX como cliente de escritorio, 6 microservicios Spring Boot (auth, usuarios, Formato A, anteproyecto, evaluación, notificaciones), cada uno con su PostgreSQL, comunicación asíncrona por RabbitMQ y autenticación JWT vía Gateway. Desplegable con Docker Compose.

**🇺🇸 English:** Spring Boot microservices with a JavaFX desktop client, per-service PostgreSQL databases, RabbitMQ async messaging and JWT auth through an API Gateway. Deployable with a single Docker Compose command.

---

<div align="center">

[![CI](https://github.com/Julianste15/ProcessManagement/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/Julianste15/ProcessManagement/actions/workflows/ci.yml)
[![Docker](https://github.com/Julianste15/ProcessManagement/actions/workflows/docker.yml/badge.svg?branch=develop)](https://github.com/Julianste15/ProcessManagement/actions/workflows/docker.yml)
[![Security](https://github.com/Julianste15/ProcessManagement/actions/workflows/security.yml/badge.svg?branch=develop)](https://github.com/Julianste15/ProcessManagement/actions/workflows/security.yml)

![Java](https://img.shields.io/badge/Java-17-orange?style=for-the-badge&logo=java)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen?style=for-the-badge&logo=spring)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-blue?style=for-the-badge&logo=postgresql)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-Messaging-orange?style=for-the-badge&logo=rabbitmq)
![Microservices](https://img.shields.io/badge/Architecture-Microservices-blueviolet?style=for-the-badge)

**Comprehensive system for managing the graduate project process at the Faculty of Electronics and Telecommunications Engineering (FIET) of the University of Cauca**

[Features](#-main-features) •
[Architecture](#-system-architecture) •
[Technologies](#-technology-stack) •
[Installation](#-installation-and-configuration) •
[Team](#-development-team)

</div>

---

## Project Description

The **Graduate Project Management System** is a complete platform designed to digitalize and optimize the workflow of degree projects at FIET. The system allows teachers, students, coordinators, and department heads to efficiently manage the entire lifecycle of a degree project, from the initial submission of Format A to the evaluation of the anteproject.

### Objectives

- **Digitalize** the graduate project management process
- **Automate** notifications and approval flows
- **Centralize** project information in a single platform
- **Facilitate** communication between all process actors
- **Guarantee** traceability and tracking of each project

---

## Main Features

### For Teachers
- Registration in the system with institutional credential validation
- Submission of Format A with complete project information
- Resubmission of rejected Format A (up to 3 attempts)
- Anteproject upload once Format A is approved
- Project status visualization

### For Students
- Real-time consultation of their project status
- Reception of notifications about evaluations
- Project progress tracking

### For Program Coordinators
- Evaluation of submitted Format A
- Approval or rejection with detailed observations
- Complete list of projects and their statuses
- Automatic notifications of new submissions

### For Department Heads
- Visualization of submitted anteprojects
- Assignment of department evaluators
- Automatic notification to designated evaluators

---

## System Architecture

The system is built following a **microservices architecture**, ensuring scalability, maintainability, and decoupling of responsibilities.

### Architecture Diagram

```mermaid
graph TB
    subgraph "Presentation Layer"
        UI[JavaFX Desktop Application]
    end
    
    subgraph "API Gateway Layer"
        GW[Gateway Service<br/>Port: 8080<br/>JWT Authentication]
    end
    
    subgraph "Service Discovery"
        EUREKA[Eureka Server<br/>Port: 8761<br/>Service Registry]
    end
    
    subgraph "Business Microservices"
        AUTH[Auth Service<br/>Port: 8081<br/>Authentication & JWT]
        USER[User Service<br/>Port: 8082<br/>User Management]
        FORMATA[Format-A Service<br/>Port: 8083<br/>Format A Workflow]
        ANTE[Anteproject Service<br/>Port: 8086<br/>Anteproject Management]
        EVAL[Evaluation Service<br/>Port: 8085<br/>Evaluator Assignment]
        NOTIF[Notification Service<br/>Port: 8084<br/>Email Notifications]
    end
    
    subgraph "Message Broker"
        RABBIT[RabbitMQ<br/>Asynchronous Events]
    end
    
    subgraph "Databases"
        DB1[(PostgreSQL<br/>Auth DB)]
        DB2[(PostgreSQL<br/>Users DB)]
        DB3[(PostgreSQL<br/>Format-A DB)]
        DB5[(PostgreSQL<br/>Anteproject DB)]
        DB6[(PostgreSQL<br/>Evaluation DB)]
        DB7[(PostgreSQL<br/>Notification DB)]
    end
    
    UI -->|HTTP/REST| GW
    GW --> EUREKA
    GW --> AUTH
    GW --> USER
    GW --> FORMATA
    GW --> ANTE
    GW --> EVAL
    
    AUTH --> EUREKA
    USER --> EUREKA
    FORMATA --> EUREKA
    ANTE --> EUREKA
    EVAL --> EUREKA
    NOTIF --> EUREKA
    
    FORMATA -.->|Events| RABBIT
    ANTE -.->|Events| RABBIT
    EVAL -.->|Events| RABBIT
    RABBIT -.->|Consume| NOTIF
    
    AUTH --> DB1
    USER --> DB2
    FORMATA --> DB3
    ANTE --> DB5
    EVAL --> DB6
    NOTIF --> DB7
    
    FORMATA -->|Feign Client| USER
    ANTE -->|Feign Client| FORMATA
    EVAL -->|Feign Client| USER

    style UI fill:#e1f5ff
    style GW fill:#fff4e1
    style EUREKA fill:#ffe1f5
    style RABBIT fill:#f5e1ff
    style AUTH fill:#e1ffe1
    style USER fill:#e1ffe1
    style FORMATA fill:#e1ffe1
    style ANTE fill:#e1ffe1
    style EVAL fill:#e1ffe1
    style NOTIF fill:#e1ffe1
```

### System Components

#### 1. **Presentation Layer** (JavaFX)
- Desktop application developed with JavaFX 21
- Intuitive graphical interface for all user roles
- Communication with microservices via API Gateway

#### 2. **API Gateway** (Spring Cloud Gateway)
- Single entry point for all requests
- Authentication and authorization with JWT
- Dynamic routing to microservices
- Identity header hardening and role-based route filtering

#### 3. **Service Discovery** (Eureka)
- Service registration and discovery
- Automatic load balancing
- High availability of services

#### 4. **Business Microservices**

| Service | Port | Responsibility |
|----------|--------|-----------------|
| **auth-service** | 8081 | User authentication, JWT token generation |
| **user-service** | 8082 | User management (teachers, students, coordinators) |
| **format-a-service** | 8083 | Format A management, validations, attempt control, coordinator approval |
| **anteproject-service** | 8086 | Anteproject management, document upload |
| **evaluation-service** | 8085 | Evaluator assignment, evaluation management |
| **notification-service** | 8084 | Email sending (asynchronous, event-driven) |

#### 5. **Message Broker** (RabbitMQ)
- Asynchronous communication between microservices
- Event pattern for notifications
- Service decoupling

#### 6. **Databases** (PostgreSQL)
- Independent database per microservice
- Data isolation and service autonomy

---

## Technology Stack

### Backend
- **Java 17** - Programming language
- **Spring Boot 3.2.0** - Main framework
- **Spring Cloud 2023.0.0** - Microservices and cloud-native patterns
  - Spring Cloud Gateway - API Gateway
  - Spring Cloud Netflix Eureka - Service Discovery
  - Spring Cloud OpenFeign - Declarative HTTP Client
- **Spring Data JPA** - Data persistence
- **Spring AMQP** - RabbitMQ integration
- **Spring Security** - Security
- **Hexagonal Architecture** - Ports & Adapters in anteproject-service

### Frontend
- **JavaFX 21** - Framework for desktop applications
- **Jackson** - JSON serialization/deserialization

### Databases
- **PostgreSQL** - Relational database

### Messaging
- **RabbitMQ** - Message broker for asynchronous communication

### Authentication
- **JWT (JSON Web Tokens)** - Stateless authentication
- **JJWT 0.11.5** - Library for JWT handling

### Containerization and Deployment
- **Docker** - Service containerization
- **Docker Compose** - Container orchestration for development

### Development Tools
- **Maven** - Dependency management and build
- **Git** - Version control
- **Lombok** - Boilerplate code reduction

---

## Functional Requirements

The system implements the following high-value functional requirements:

### FR-01: Teacher Registration
**As a** teacher **I need** to register in the system **to** start a degree project flow.

**Required data:**
- Names and surnames
- Mobile phone (optional)
- Academic program (Systems Engineering, Electronics and Telecommunications Engineering, Industrial Automation, Telematics Technology)
- Institutional email
- Password (minimum 6 characters, at least one digit, one special character, and one uppercase letter)

### FR-02: Format A Submission
**As a** teacher **I need** to upload Format A **to** begin the degree project process.

**Form data:**
- Project title
- Modality (Research, Professional Practice)
- Current date
- Project director
- Project codirector
- General objective
- Specific objectives
- Attached PDF file
- Company acceptance letter (if Professional Practice)

> **Note:** The system sends an asynchronous notification to the coordinator upon Format A submission.

### FR-03: Format A Evaluation
**As a** coordinator **I need** to evaluate a Format A **to** approve, reject, or leave observations.

**Functionalities:**
- List of projects with their status
- Evaluation with options: Approved, Rejected
- Observations field
- Automatic notification to involved teachers and students

### FR-04: Format A Resubmission
**As a** teacher **I need** to upload a new version of Format A **to** continue the process after a rejection.

**Business rules:**
- Attempt control (maximum 3)
- Definitive rejection after the third attempt
- Asynchronous notification to the coordinator on each resubmission

### FR-05: Status Consultation (Student)
**As a** student **I need** to view the status of my project **to** track the process.

**Possible statuses:**
- In first Format A evaluation
- In second Format A evaluation
- In third Format A evaluation
- Format A accepted
- Format A rejected

### FR-06: Anteproject Upload
**As a** teacher **I need** to upload the anteproject **to** continue the process after Format A approval.

**Functionalities:**
- Upload of anteproject document
- Submission date registration
- Asynchronous notification to the department head

### FR-07: Anteproject List
**As a** department head **I need** to view submitted anteprojects **to** proceed with evaluator assignment.

**Functionalities:**
- Visualization of pending anteprojects
- Project information and director teacher

### FR-08: Evaluator Assignment
**As a** department head **I need** to delegate two evaluator teachers **to** evaluate an anteproject.

**Functionalities:**
- Selection of two evaluators from the department
- Automatic notification to designated evaluators

---

## Installation and Configuration

### Prerequisites

- **Docker Desktop** installed and running
- **Java 17** (to run the desktop application)
- **Maven** (to run the desktop application)

### 1. Clone the Repository

```bash
git clone https://github.com/Julianste15/ProcessManagement.git
cd ProcessManagement
```

### 2. Configure secrets and run with Docker Compose

Docker Compose requires a `JWT_SECRET` (there is no default). Copy the template and set a random value of at least 32 characters:

```bash
cp .env.example .env        # Windows: copy .env.example .env
openssl rand -base64 48     # paste the output as JWT_SECRET in .env
```

Then build and start all services:

```bash
docker compose up -d --build
```

**Verify services are running:**
- **Eureka Dashboard:** `http://localhost:8761`
- **Gateway:** `http://localhost:8080`
- **RabbitMQ:** `http://localhost:15672` (guest/guest)

### 3. Run Desktop Application

Once the microservices are up, open a new terminal and run the presentation layer:

```bash
cd ProccesManagementMicroservices/presentation
mvn javafx:run
```

### 4. Seed demo data (optional)

A fresh stack starts empty. To populate users and a full project flow, run:

```bash
docker compose --profile seed run --rm seed-demo
```

Or, from the host (Python 3 required, no extra dependencies):

```bash
python scripts/seed-demo.py        # Windows: .\scripts\seed-demo.ps1 (or ./scripts/seed-demo.sh)
```

The script is **idempotent** (a second run does not duplicate records), waits for
the gateway to be ready, and **refuses to run** if a production profile is
detected in `SPRING_PROFILES_ACTIVE`, `APP_ENV`, `ENVIRONMENT` or `NODE_ENV`.

It creates users for all four roles and three Formato A records: one accepted,
one under evaluation and one rejected after two attempts. The accepted format is
linked to an anteproject with two evaluators assigned by the department head.
All demo users share the password `Demo123!`:

| Role | Email |
|---|---|
| Coordinator | `coordinador.demo@unicauca.edu.co` |
| Department head / director (teacher) | `director.demo@unicauca.edu.co` |
| Evaluator 1 (teacher) | `evaluador1.demo@unicauca.edu.co` |
| Evaluator 2 (teacher) | `evaluador2.demo@unicauca.edu.co` |
| Administrator | `administrador.demo@unicauca.edu.co` |
| Students (one per Formato A state) | `estudiante1.demo@unicauca.edu.co`, `estudiante2.demo@unicauca.edu.co`, `estudiante3.demo@unicauca.edu.co` |

To override the target, set `DEMO_SEED_BASE_URL` (default `http://localhost:8080`),
`DEMO_SEED_WAIT_SECONDS` (default `120`) or pass `--base-url` / `--wait-seconds`.
**Do not use these credentials outside a local demo stack.**

---

## 🐳 Dockerization

The project is fully dockerized to ensure a consistent development environment.

### Dockerized Services

All components are containerized:
- **Infrastructure:**
    - PostgreSQL (Database)
    - RabbitMQ (Message Broker)
    - Eureka Server (Service Discovery)
    - API Gateway
- **Microservices:**
    - Auth Service
    - User Service
    - Format-A Service
    - Anteproject Service
    - Evaluation Service
    - Notification Service

### Docker Commands

```bash
# Start all services
docker compose up -d

# View logs
docker compose logs -f

# View logs of specific service
docker compose logs -f user-service

# Stop services
docker compose down

# Rebuild images
docker compose up --build

# Stop and remove volumes (database reset)
docker compose down -v
```

### Docker Configuration

The `docker-compose.yml` file handles:
- **Network:** `microservices-network` for internal communication.
- **Ports:** only the Gateway (`8080`), Eureka (`8761`) and the RabbitMQ console (`15672`) are published. Databases and internal services are not reachable from the host.
- **Volúmenes:** Persistent storage for PostgreSQL (`postgres-data`) and file uploads (`./storage`).
- **init.sql:** Automatic creation of all required databases on startup.
- **Environment Variables:** DB credentials and service URLs are injected by Compose. `JWT_SECRET` and `CORS_ALLOWED_ORIGINS` come from your local `.env` (see `.env.example`); `.env` is ignored by Git.

### Dockerization Status

- [x] format-a-service
- [x] anteproject-service
- [x] evaluation-service
- [x] notification-service
- [x] gateway-service
- [x] discovery-service
- [x] RabbitMQ
- [x] auth-service
- [x] application.yml configuration for Docker profiles

---

## Project Structure

```
ProccesManagementMicroservices/
├── discovery-service/          # Eureka Server
├── gateway-service/            # API Gateway
├── auth-service/               # Authentication
├── user-service/               # User Management
├── format-a-service/           # Format A Management
├── anteproject-service/        # Anteproject Management
├── evaluation-service/         # Evaluator Assignment
├── notification-service/       # Notifications
├── presentation/               # JavaFX Application
└── storage/                    # File Storage
```

---

## Security

The system implements the following security measures:

- **JWT Authentication:** Secure tokens for stateless authentication
- **Password Validation:** Complexity requirements (minimum 6 characters, uppercase, digits, special characters)
- **API Gateway:** Single entry point with token validation
- **Roles and Permissions:** Role-based access control (TEACHER, COORDINATOR, DEPARTMENT_HEAD, STUDENT), re-validated in each service
- **Secrets:** `JWT_SECRET` is mandatory and has no fallback; if it is missing the service fails to start with an explicit error. No credentials are committed.
- **Email:** notifications are simulated (written to logs) by `EmailServiceSimulado`. No SMTP credentials are used. A real SMTP integration would read its credentials from environment variables.
- **Secret scanning:** a GitHub Actions workflow runs `gitleaks` over the current tree on every push and pull request.
- **CORS:** centralized allowlist in the gateway (`CORS_ALLOWED_ORIGINS`). The JavaFX desktop client does not send `Origin` headers, so it does not need a wide CORS policy.
- **Identity headers:** the gateway removes any client-supplied `X-User-*` header and rebuilds it from the validated JWT.
- **Network exposure:** only the gateway (`8080`), Eureka (`8761`) and the RabbitMQ console (`15672`) are published by Docker Compose.

---

## Patterns and Best Practices

### Architectural Patterns
- **API Gateway Pattern:** Single entry point
- **Service Discovery Pattern:** Dynamic service registration
- **Event-Driven Architecture:** Asynchronous communication with events
- **Defense in Depth:** the gateway validates the JWT and each service re-validates its own role rules
- **Database per Service:** Data autonomy per microservice
- **Hexagonal Architecture (Ports & Adapters):** Implemented in anteproject-service

### Design Patterns Implemented

The project implements **6 classic design patterns**. For detailed documentation, see [DESIGN_PATTERNS.md](./DESIGN_PATTERNS.md).

| Pattern | Microservice | Purpose |
|--------|---------------|----------|
| **State** | format-a-service | FormatA lifecycle management |
| **Builder** | user-service | User object construction with validation |
| **Adapter** | anteproject-service | Hexagonal architecture - input/output adapters |
| **Decorator** | notification-service | Decorated logging in email service |
| **Factory** | notification-service | Centralized email message creation |
| **Facade** | presentation | Simplification of backend interactions |

**Distribution by category:**
- **Behavioral Patterns:** State (1)
- **Creational Patterns:** Builder, Factory (2)
- **Structural Patterns:** Adapter, Decorator, Facade (3)

### Hexagonal Architecture

The **anteproject-service** implements full hexagonal architecture:

```
domain/
  ├── model/              # Domain entities
  └── ports/
      ├── in/             # Use cases (input ports)
      └── out/            # Output interfaces
application/
  └── service/            # Use case implementation
infrastructure/
  ├── input/              # Input adapters (REST, Events)
  └── output/             # Output adapters (DB, Clients, Events)
```

**Benefits:**
- ✅ Domain independent of frameworks
- ✅ Improved testability with port mocks
- ✅ Flexibility to change infrastructure technologies

### SOLID Principles
- **Single Responsibility:** Each microservice has a unique responsibility
- **Open/Closed:** Extensible through new microservices and patterns
- **Dependency Inversion:** Use of interfaces, ports, and abstractions

---

## Testing

```bash
# Run unit tests
mvn test

# Run unit tests and generate the JaCoCo coverage report
cd [service-name]
mvn verify
```

### Unit and integration tests

Each business module keeps fast unit tests (Mockito, MockMvc standalone) next
to the production code. The critical flows are additionally covered by
integration tests that run against **real PostgreSQL and RabbitMQ** instances
started with Testcontainers, with a real Spring context and `@ServiceConnection`
wiring. External HTTP dependencies are replaced by a lightweight local stub
(`com.sun.net.httpserver.HttpServer`) configured through discovery or OpenFeign
properties, so no WireMock or running Eureka is needed.

| Module | Integration test | What it proves |
|---|---|---|
| `user-service` | `UserRegistrationIntegrationTest` | A teacher can register and later validate credentials against PostgreSQL. |
| `format-a-service` | `FormatoAFlowIntegrationTest` | A teacher submits a Formato A (200, `FORMATO_A_EN_EVALUACION`), the coordinator approves it (`FORMATO_A_ACEPTADO`) and the state is persisted; a student cannot approve their own project (403). |
| `anteproject-service` | `AnteprojectFlowIntegrationTest` | Create, submit document and assign two evaluators by the department head; the anteproject ends `UNDER_EVALUATION` and the assignment request reaches `evaluation-service` (HTTP stub). |
| `evaluation-service` | `EvaluationAssignmentIntegrationTest` | The department head assignment persists one `EvaluationAssignment` and two `Evaluation` rows; a teacher without the department-head role gets 403 and nothing is stored. |

Integration tests are named `*IntegrationTest` so Surefire runs them during
`mvn verify`, which requires a running Docker daemon (Testcontainers). Pull
requests run them in GitHub Actions, where Docker is available.

### Code coverage

All nine modules apply the JaCoCo Maven plugin: the agent is prepared for the
test phase and the HTML/CSV report is written to
`target/site/jacoco/` during `verify`. The CI workflow publishes each module's
report as the `jacoco-<module>` artifact, so coverage can be reviewed from the
Actions run page. No coverage threshold is enforced yet; the current line
coverage (measured locally after issue #41) is:

| Module | Line coverage | Notes |
|---|---|---|
| `gateway-service` | 95% | Routing and security filters fully tested |
| `auth-service` | 81% | JWT, password policy, sessions and controller covered |
| `format-a-service` | 77% | Unit tests + end-to-end integration test |
| `anteproject-service` | 69% | Hexagonal domain, services and integration test |
| `user-service` | 49% | Registration/login covered against PostgreSQL |
| `notification-service` | 48% | Factory, templates and service orchestration |
| `evaluation-service` | 39% | Assignment flow covered; remaining CRUD pending |
| `discovery-service` | 33% | Thin Eureka server, 3 executable lines |
| `presentation` | 2% | Legacy Swing client, tests cover only the transport layer |

The next testing efforts should target `evaluation-service`,
`notification-service` and the `presentation` client.

### Encoding check

All source files are UTF-8 without a BOM. Before committing, verify the tracked
text files:

```bash
python scripts/check-utf8.py
```

The script fails if a file is not valid UTF-8, contains a BOM, has replacement
characters (`U+FFFD`) or shows mojibake sequences. All Maven modules declare
`project.build.sourceEncoding=UTF-8`, so accents compile and compare the same on
every machine.

### Continuous integration

Three GitHub Actions workflows run on every pull request and on pushes to
`main` and `develop`:

| Workflow | Check name | What it does |
|---|---|---|
| `CI` | `build` | Java 17 (Temurin) + Maven cache and `mvn -B verify` for each of the 9 modules. |
| `Docker` | `docker-build` | Builds every service image with `docker compose build` and validates the optional seed profile. |
| `Security` | `secret-scan` | Runs `gitleaks` over the current tree with the repository allowlist. |

The status badges at the top of this README point to the `develop` branch. The
three checks (`build`, `docker-build`, `secret-scan`) are required on the
protected branches, so a red test or a broken image blocks the merge.

---

## API Documentation

The project includes interactive documentation generated with **Swagger/OpenAPI**.

### Accessing Documentation

Once microservices are started, you can access the Swagger UI interface to explore and test endpoints:

| Service | Swagger UI URL |
|----------|-------------------|
| **format-a-service** | `http://localhost:8083/swagger-ui/index.html` |
| *Other services* | *Coming soon* |

---

## Roadmap and Future Improvements

### Completed ✅
- [x] API Documentation with Swagger/OpenAPI (Implemented in format-a-service)
- [x] Containerization with Docker (All services)
- [x] GitHub Actions CI: Java 17/Maven verify, Docker build and secret scanning ([#40](https://github.com/Julianste15/ProcessManagement/issues/40))
- [x] Integration tests with Testcontainers (PostgreSQL + RabbitMQ) and JaCoCo coverage reports ([#41](https://github.com/Julianste15/ProcessManagement/issues/41))
- [x] Idempotent demo seed script with production guard ([#45](https://github.com/Julianste15/ProcessManagement/issues/45))
- [x] Implementation of design patterns (6 patterns implemented)
- [x] Hexagonal Architecture (anteproject-service)

### In Progress 🚧
- [ ] Real resilience: HTTP timeouts, circuit breakers and fallbacks ([#56](https://github.com/Julianste15/ProcessManagement/issues/56))

### Planned 📋
- [ ] Metrics and monitoring with Prometheus and Grafana
- [ ] Orchestration with Kubernetes
- [ ] Continuous deployment to a shared environment (CI is already in place)

---

## Process Documentation

The requirements engineering and product-evolution artifacts are documented in
Spanish under [`docs/proceso/`](./docs/proceso/):

| Artifact | Description |
|---|---|
| [`docs/user-stories.md`](./docs/user-stories.md) | 6 epics, 21 user stories, 63 acceptance criteria and 68 story points. |
| [`docs/proceso/trazabilidad.md`](./docs/proceso/trazabilidad.md) | Traceability matrix: user story → acceptance criterion → endpoint → test. |
| [`docs/proceso/guia-historias-de-usuario.md`](./docs/proceso/guia-historias-de-usuario.md) | Standard for writing user stories and BDD acceptance criteria. |
| [`docs/proceso/usabilidad.md`](./docs/proceso/usabilidad.md) | Usability test with two participants, results and findings. |
| [`docs/proceso/demo.md`](./docs/proceso/demo.md) | First-cut demo video (Swing version, 2025-09-29) and product evolution. |
| [`docs/proceso/prototipo.md`](./docs/proceso/prototipo.md) | Navigable Figma prototype and its mapping to the implementation. |
| [`docs/adr/0003-arquitectura-inicial.md`](./docs/adr/0003-arquitectura-inicial.md) | Initial architecture decision: modular monolith with a Swing client. |
| [`docs/proceso/historias-de-usuario.xlsx`](./docs/proceso/historias-de-usuario.xlsx) | Spreadsheet version of the backlog and traceability matrix. |

The backlog follows a canonical format (`As a [role] / I want [single verb] /
so that [verifiable benefit]`), BDD criteria (`Given / When / Then`) and a
**2 positive + 1 negative** balance per story. Coverage gaps are reported
honestly in the traceability matrix and tracked as GitHub issues.

---

## Development Team

This project was developed by Systems Engineering students at the University of Cauca as part of the Software II course:

| Name | Role | GitHub |
|--------|-----|--------|
| **Julian Camacho** | Full Stack Developer | [@Julianste15](https://github.com/Julianste15) |
| **Oscar Cabezas** | Backend Developer | [@Oscar-cm14](https://github.com/Oscar-cm14) |
| **Santiago Hurtado** | Backend Developer | - |

### Academic Context

**University:** University of Cauca
**Faculty:** Faculty of Electronics and Telecommunications Engineering (FIET)
**Program:** Systems Engineering
**Course:** Software II
**Year:** 2025

---

## License

This project is open source and available under the MIT license.

---

## Contact and Support

For questions, suggestions, or to report issues:

- **Issues:** [GitHub Issues](https://github.com/Julianste15/ProcessManagement/issues)
- **Email:** [Contact team]

---

<div align="center">

**⭐ If this project was useful to you, consider giving it a star on GitHub ⭐**

Developed by students of the University of Cauca

</div>
