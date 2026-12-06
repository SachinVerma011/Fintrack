<div align="center">

# FinTrack

### Intelligent Personal Finance Platform

**Financial Clarity. Smarter Decisions.**

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-green)
![Spring Security](https://img.shields.io/badge/Spring-Security-green)
![Maven](https://img.shields.io/badge/Build-Maven-red)
![Database](https://img.shields.io/badge/Database-H2-blue)
![Tests](https://img.shields.io/badge/Automated%20Tests-699-brightgreen)
![REST API](https://img.shields.io/badge/API-REST-blue)
![Status](https://img.shields.io/badge/Status-Active%20Development-success)

A full-stack personal finance management application designed
to help individuals track expenses, manage income, plan budgets,
understand spending patterns and make informed financial decisions.

[Features](#key-features) |
[Architecture](#system-architecture) |
[Installation](#getting-started) |
[Testing](#testing-and-quality-assurance) |
[API](#rest-api)

</div>

---

## Project Overview

FinTrack is a Java-based full-stack personal finance platform
that combines financial transaction management, budgeting,
interactive analytics, downloadable reports and rule-based
financial insights in a single application.

The application provides individual user accounts and
user-specific financial records through Spring Security.

## Problem Statement

Managing personal finances manually can make it difficult
to understand spending habits, monitor monthly budgets
and evaluate savings.

FinTrack addresses these challenges by providing:

- Centralized financial record management.
- Income and expense tracking.
- Monthly and category-based budgeting.
- Financial performance visualization.
- Automated rule-based financial recommendations.
- Downloadable financial reports.

## Key Features

### User Authentication and Security

- User registration and login.
- BCrypt password hashing.
- Spring Security authentication.
- User-specific financial data isolation.
- CSRF protection.
- Session management.
- Protected REST API endpoints.

### Expense Management

- Add, view, update and delete expenses.
- Category-based expense classification.
- Payment method tracking.
- Date-based expense records.
- Expense totals and summaries.

### Income Management

- Add, view, update and delete income records.
- Multiple income categories.
- Income source tracking.
- Total income calculation.
- Net savings calculation.
- Savings rate analysis.

### Budget Management

- Monthly budget planning.
- Overall and category-specific budgets.
- Budget utilization tracking.
- Remaining budget calculation.
- Budget warning and exceeded-limit indicators.

### Financial Analytics

- Income versus expense comparison.
- Monthly financial trends.
- Category-wise spending analysis.
- Income source distribution.
- Savings rate calculation.
- Financial status indicators.
- Interactive charts.

### Transaction Management

- Keyword search.
- Category filters.
- Payment method filters.
- Date range filters.
- Amount range filters.
- Pagination and sorting.

### Smart Financial Insights

- Rule-based financial recommendations.
- Financial health score.
- Monthly financial comparisons.
- Budget alerts.
- Spending pattern insights.
- Savings recommendations.

The insights engine uses deterministic financial rules.
It does not depend on an external AI or machine learning service.

### Reports and Export

- Monthly financial PDF reports.
- Expense CSV export.
- Income CSV export.
- Budget CSV export.
- Financial summary CSV export.

### Modern User Interface

- Responsive web interface.
- Financial dashboard.
- Light and dark themes.
- Interactive charts.
- Consistent application navigation.

## Technology Stack

| Layer | Technologies |
|---|---|
| Programming Language | Java 21 |
| Backend | Spring Boot |
| Security | Spring Security, BCrypt |
| Persistence | Spring Data JPA, Hibernate |
| Database | H2 |
| Frontend | HTML5, CSS3, JavaScript |
| Template Engine | Thymeleaf |
| UI Framework | Bootstrap |
| Data Visualization | Chart.js |
| API | REST, JSON |
| API Documentation | Swagger, OpenAPI |
| PDF Generation | OpenPDF |
| Build Tool | Maven |
| Testing | JUnit, Mockito, MockMvc |
| Code Coverage | JaCoCo |
| Version Control | Git, GitHub |

## System Architecture

```mermaid
flowchart TD
    U[User] --> B[Web Browser]
    B --> S[Spring Security]
    A[REST API Client] --> S
    S --> C[MVC Controllers]
    S --> R[REST Controllers]
    C --> V[Service Layer]
    R --> V
    V --> P[Repository Layer]
    P --> J[Spring Data JPA and Hibernate]
    J --> D[(H2 Database)]
    V --> F[Financial Insights Engine]
    V --> E[PDF and CSV Reports]
    C --> T[Thymeleaf Templates]
    T --> B
```

The application follows a layered architecture that separates
presentation, business logic, persistence and security.

## Project Structure

```text
Fintrack/
|
|-- .mvn/
|-- mvnw
|-- mvnw.cmd
|-- pom.xml
|-- README.md
|-- .gitignore
|
|-- src/
|   |-- main/
|   |   |-- java/com/expensetracker/
|   |   |   |-- config/
|   |   |   |-- controller/
|   |   |   |   |-- api/
|   |   |   |-- dto/
|   |   |   |-- entity/
|   |   |   |-- exception/
|   |   |   |-- repository/
|   |   |   |-- service/
|   |   |   |-- specification/
|   |   |
|   |   |-- resources/
|   |       |-- static/
|   |       |   |-- css/
|   |       |   |-- js/
|   |       |-- templates/
|   |       |-- application.properties
|   |
|   |-- test/
|       |-- java/com/expensetracker/
|       |-- resources/
|
|-- data/       (local only, excluded from Git)
|-- target/     (generated, excluded from Git)
```

## Database Design

The core financial domain consists of four entities.

```mermaid
erDiagram
    USER ||--o{ EXPENSE : owns
    USER ||--o{ INCOME : owns
    USER ||--o{ BUDGET : defines
```

| Entity | Responsibility |
|---|---|
| User | Account information and authentication |
| Expense | Individual expense records |
| Income | Individual income records |
| Budget | Monthly financial limits |

Financial records are associated with individual users
to support account-specific data access.

## Getting Started

### Prerequisites

- Java Development Kit 21.
- Git.
- Internet access for initial Maven dependency downloads.
- A modern web browser.

The Maven Wrapper is included in the repository.

### 1. Clone the repository

```bash
git clone https://github.com/SachinVerma011/Fintrack.git
cd Fintrack
```

### 2. Run the application

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux or macOS:

```bash
./mvnw spring-boot:run
```

### 3. Open the application

Visit:

http://localhost:8080

Register a new account and log in to access the financial dashboard.

### 4. Build the application

Windows:

```powershell
.\mvnw.cmd package
```

Linux or macOS:

```bash
./mvnw package
```

## Database Configuration

The local development version uses a file-based H2 database.

The database is created locally when the application runs.

```text
data/expensedb.mv.db
```

Personal database files and backups are intentionally excluded
from version control.

Automated tests use isolated in-memory H2 databases.

## REST API

FinTrack provides authenticated REST APIs for financial operations.

Base path:

```text
/api/v1
```

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/v1/expenses | Retrieve expenses |
| POST | /api/v1/expenses | Create expense |
| GET | /api/v1/expenses/{id} | Retrieve expense |
| PUT | /api/v1/expenses/{id} | Update expense |
| DELETE | /api/v1/expenses/{id} | Delete expense |
| GET | /api/v1/incomes | Retrieve income records |
| POST | /api/v1/incomes | Create income record |
| GET | /api/v1/incomes/{id} | Retrieve income record |
| PUT | /api/v1/incomes/{id} | Update income record |
| DELETE | /api/v1/incomes/{id} | Delete income record |
| GET | /api/v1/insights | Financial insights |
| GET | /api/v1/insights/health-score | Financial health score |
| GET | /api/v1/insights/recommendations | Recommendations |
| GET | /api/v1/insights/comparison | Monthly comparison |
| GET | /api/v1/insights/alerts | Financial alerts |
| GET | /api/v1/csrf | Obtain CSRF token |

Additional APIs support budgets, analytics and financial summaries.

### Swagger Documentation

After starting the application:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI specification: http://localhost:8080/v3/api-docs

Authentication is required.

REST API clients must provide valid authentication and
the required CSRF token for state-changing requests.

## Testing and Quality Assurance

FinTrack includes a comprehensive automated testing suite.

| Testing Category | Tests |
|---|---:|
| Application Foundation | 4 |
| Service Layer | 150 |
| Repository Layer | 60 |
| MVC Controllers | 135 |
| REST APIs | 160 |
| Spring Security | 90 |
| Integration Testing | 100 |
| **Total** | **699** |

Testing covers business logic, validation, persistence,
authentication, authorization, CSRF protection, user data
isolation and end-to-end financial workflows.

### Run Automated Tests

Windows:

```powershell
.\mvnw.cmd test
```

Linux or macOS:

```bash
./mvnw test
```

### Generate Code Coverage

Windows:

```powershell
.\mvnw.cmd test jacoco:report
```

Linux or macOS:

```bash
./mvnw test jacoco:report
```

The generated JaCoCo report is available at:

```text
target/site/jacoco/index.html
```

### Recorded Coverage Baseline

The previously recorded 689-test coverage run produced:

| Coverage Metric | Coverage |
|---|---:|
| Instruction Coverage | 96.33% |
| Line Coverage | 95.96% |
| Branch Coverage | 85.17% |
| Method Coverage | 99.29% |
| Class Coverage | 100% |

The suite was subsequently expanded to 699 tests.
Regenerate the coverage report for the latest exact metrics.

## Security and Privacy

Implemented security measures include:

- BCrypt password hashing.
- Authenticated application access.
- User-scoped financial queries.
- CSRF protection.
- Input validation.
- Session-based web authentication.
- Protected REST API operations.
- Isolated automated test databases.
- Exclusion of local databases and backups from Git.

The current application is a development version.
Production deployment requires additional security review,
HTTPS, production database configuration and operational safeguards.

## Application Screenshots

The following screenshots demonstrate FinTrack's application
interface and major financial management features.

### Login Page

![Login Page](docs/screenshots/01-login.png)

### User Registration

![User Registration](docs/screenshots/02-register.png)

### Dashboard - Dark Mode

![Dashboard - Dark Mode](docs/screenshots/03-dashboard-dark.png)

### Dashboard - Light Mode

![Dashboard - Light Mode](docs/screenshots/04-dashboard-light.png)

### Expense Management

![Expense Management](docs/screenshots/05-add-expense.png)

### Income Management

![Income Management](docs/screenshots/06-income.png)

### Budget Management

![Budget Management](docs/screenshots/07-budgets.png)

### Financial Analytics

![Financial Analytics](docs/screenshots/08-analytics.png)

### Transaction Search and Filters

![Transaction Search and Filters](docs/screenshots/09-transactions.png)

### Smart Financial Insights

![Smart Financial Insights](docs/screenshots/10-insights.png)

### Reports and Export

![Reports and Export](docs/screenshots/11-reports.png)

### Swagger REST API Documentation

![Swagger REST API Documentation](docs/screenshots/12-swagger.png)

## Deployment Status

Local development version: Available.

Public cloud deployment: Planned.

A public application URL will be added after production
configuration, deployment and security verification.

## Future Enhancements

- Production cloud database integration.
- Public cloud deployment.
- Email verification and password recovery.
- Automated CI/CD workflows.
- Additional production monitoring.
- Enhanced financial planning features.

## Author

**Sachin Verma**

Java Full-Stack Development Project

GitHub: https://github.com/SachinVerma011

---

<div align="center">

**FinTrack**

Financial Clarity. Smarter Decisions.

</div>

<!-- FINTRACK-LIVE-START -->

## Live Deployment

[![Live Application](https://img.shields.io/badge/FinTrack-Live-success)](https://fintrack-59ko.onrender.com)
[![CI](https://github.com/SachinVerma011/Fintrack/actions/workflows/fintrack-ci.yml/badge.svg)](https://github.com/SachinVerma011/Fintrack/actions)

**Live Application:** https://fintrack-59ko.onrender.com

### Production Infrastructure

| Component | Technology |
|---|---|
| Hosting | Render |
| Database | Neon PostgreSQL 18 |
| Backend | Java 21 and Spring Boot |
| Containerization | Docker |
| CI/CD | GitHub Actions |
| Database Migration | Flyway |
| Email Delivery | Gmail API |
| Transport Security | HTTPS |

### Deployment Verification

- Public registration and email verification tested
- Secure login and password recovery tested
- Multi-user data isolation tested
- All 11 core live features verified
- 920 automated tests and 7 additional Gmail tests passed in separate runs
- Production database backup created and archive readability verified
- Privacy Policy and Terms of Service available

### Important Notes

- Free hosting may require additional startup time after inactivity.
- Backup restoration testing and detailed production security review remain outstanding.
- Gmail API usage is subject to Google policies and sending limits.

[Privacy Policy](https://fintrack-59ko.onrender.com/privacy) |
[Terms of Service](https://fintrack-59ko.onrender.com/terms)

<!-- FINTRACK-LIVE-END -->
