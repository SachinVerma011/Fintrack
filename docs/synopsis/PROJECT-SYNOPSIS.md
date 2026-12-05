# PROJECT SYNOPSIS

# FinTrack

## Intelligent Personal Finance Platform

**Financial Clarity. Smarter Decisions.**

### Master of Computer Applications (MCA)

**Developed by:** Sachin Verma

**Institution:** [Institution Name]

**University:** [University Name]

**Enrollment Number:** [Enrollment Number]

**Project Guide:** [Guide Name]

**Academic Session:** [Academic Session]

---

## 1. Project Title

FinTrack - Intelligent Personal Finance Platform

Project Domain: Financial Technology (FinTech)

Project Category: Full-Stack Web Application

The project focuses on personal financial management,
financial analytics, budgeting and secure financial
record management.

## 2. Abstract

FinTrack is a web-based personal finance management
platform designed to simplify income tracking, expense
management, budget planning and financial analysis.

The application combines secure user authentication,
financial transaction management, interactive dashboards,
rule-based financial insights and downloadable reports
within a unified system.

Developed using Java 21 and the Spring ecosystem, FinTrack
follows a layered architecture to separate presentation,
business logic, security and database operations.

The application includes 699 automated tests covering
multiple application layers and integration workflows.

The complete abstract is available in:

[Project Abstract](ABSTRACT.md)

## 3. Introduction

Financial management plays an important role in the daily
lives of individuals. Effective financial planning
requires accurate records of income, expenses, savings
and spending commitments.

Many individuals use notebooks or spreadsheets to maintain
financial records. Although these approaches can be
effective, they often require manual calculations and
continuous maintenance.

FinTrack provides a centralized digital platform that
helps individuals organize financial information and
evaluate their financial activities.

The system combines transaction management, budgeting,
financial analytics and automated rule-based insights
to support informed financial decisions.

## 4. Problem Statement

Individuals may experience difficulties in:

- Maintaining organized financial records.
- Monitoring income from multiple sources.
- Identifying unnecessary expenditure.
- Tracking monthly and category-specific budgets.
- Calculating savings and financial performance.
- Understanding historical spending patterns.
- Preparing financial reports.
- Protecting personal financial information.

The project aims to address these challenges through
an integrated personal finance management application.

## 5. Existing System

Common approaches to personal financial management include:

- Paper-based financial records.
- Manual expense diaries.
- Spreadsheet-based tracking.
- Basic expense tracking applications.
- Independent budgeting and reporting tools.

These approaches provide varying levels of functionality
and may require additional manual effort or separate tools.

## 6. Limitations of Existing Approaches

Potential limitations include:

- Manual data entry and calculations.
- Inconsistent financial record organization.
- Limited financial visualization.
- Difficulty monitoring budget utilization.
- Limited integration between income and expense records.
- Time-consuming report preparation.
- Limited automated financial recommendations.

These limitations vary according to the tools used.

## 7. Proposed System

FinTrack proposes an integrated web-based platform
for managing personal financial activities.

The proposed system provides:

- Secure account registration and authentication.
- User-specific financial records.
- Income and expense management.
- Monthly budget planning.
- Interactive financial dashboards.
- Financial performance analysis.
- Rule-based financial insights.
- PDF and CSV report generation.
- Authenticated REST API access.
- Responsive light and dark user interfaces.

The system uses a centralized persistence layer and
structured business services to manage financial data.

## 8. Project Objectives

The primary objectives of FinTrack are:

1. Develop a full-stack personal finance application.
2. Provide secure user authentication.
3. Maintain user-specific financial records.
4. Simplify income and expense tracking.
5. Support monthly and category-specific budgets.
6. Calculate savings and financial performance.
7. Visualize financial information through charts.
8. Generate rule-based financial recommendations.
9. Provide searchable and filterable transactions.
10. Generate downloadable financial reports.
11. Expose authenticated REST APIs.
12. Maintain software quality through automated testing.

## 9. Scope of the Project

### Included Scope

- Individual user account management.
- Personal income and expense recording.
- Financial transaction classification.
- Budget creation and monitoring.
- Financial dashboard and analytics.
- Financial health assessment.
- Rule-based spending recommendations.
- PDF and CSV financial reports.
- REST API integration.
- Local database persistence.
- Automated testing and source control.

### Excluded from Current Implementation

- Direct bank account synchronization.
- Real-time banking transactions.
- Automated investment execution.
- Payment gateway processing.
- Machine learning-based financial predictions.
- Certified financial advisory services.
- Production cloud hosting.

These capabilities are not claimed as implemented features.

## 10. Major Application Modules

### 10.1 User Authentication Module

Responsible for user registration, login, logout,
password hashing and authenticated application access.

### 10.2 Expense Management Module

Allows users to create, view, update and delete expenses.

Expense records contain transaction titles, amounts,
categories, dates and payment methods.

### 10.3 Income Management Module

Allows users to manage income records and income sources.

The module supports income classification, total income
calculation and savings analysis.

### 10.4 Budget Management Module

Supports monthly and category-specific financial budgets.

Budget utilization is evaluated through status indicators:

- SAFE
- WARNING
- LIMIT_REACHED
- EXCEEDED

### 10.5 Financial Dashboard Module

Displays financial summaries, income, expenses,
savings and relevant financial indicators.

### 10.6 Financial Analytics Module

Provides category-wise expenditure analysis,
income distribution and monthly financial trends.

### 10.7 Transaction Management Module

Supports keyword searching, category filters,
payment method filters, date ranges, amount ranges,
pagination and sorting.

### 10.8 Smart Financial Insights Module

Evaluates financial records using deterministic rules.

The module provides financial health assessments,
monthly comparisons, alerts and recommendations.

The insights engine is rule-based and does not use
an external artificial intelligence service.

### 10.9 Reports and Export Module

Supports downloadable financial reports in PDF
and CSV formats.

### 10.10 REST API Module

Provides authenticated programmatic access to
supported financial management operations.

Swagger and OpenAPI provide API documentation.

### 10.11 User Interface Module

Provides responsive application pages with
light and dark theme support.

## 11. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Core application development |
| Spring Boot | Application framework |
| Spring MVC | Web request handling |
| Spring Security | Authentication and access control |
| BCrypt | Password hashing |
| Spring Data JPA | Data access abstraction |
| Hibernate | Object-relational mapping |
| H2 Database | Local financial data persistence |
| Thymeleaf | Server-side template rendering |
| HTML5 | Web page structure |
| CSS3 | Interface styling |
| Bootstrap | Responsive interface components |
| JavaScript | Client-side interaction |
| Chart.js | Financial data visualization |
| Swagger/OpenAPI | REST API documentation |
| OpenPDF | PDF report generation |
| Maven | Dependency and build management |
| JUnit | Automated testing |
| Mockito | Mock-based testing |
| MockMvc | Web and API testing |
| JaCoCo | Code coverage analysis |
| Git | Version control |
| GitHub | Source code hosting |

## 12. System Architecture

FinTrack follows a layered application architecture.

```mermaid
flowchart TD
    U[User] --> B[Web Browser]
    B --> S[Spring Security]
    A[REST API Client] --> S
    S --> C[MVC Controllers]
    S --> R[REST Controllers]
    C --> V[Business Service Layer]
    R --> V
    V --> P[Repository Layer]
    P --> J[Spring Data JPA and Hibernate]
    J --> D[(H2 Database)]
    V --> F[Financial Insights]
    V --> E[Report Generation]
    C --> T[Thymeleaf Templates]
    T --> B
```

### Presentation Layer

Handles application pages, user interactions
and financial data visualization.

### Controller Layer

Processes web and REST requests and coordinates
application operations.

### Service Layer

Implements financial calculations, validation
and application business logic.

### Repository Layer

Handles database queries and persistence operations.

### Security Layer

Controls authentication, access protection,
CSRF protection and session management.

### Database Layer

Stores user accounts, expenses, income and budgets.

## 13. Hardware Requirements

The following are suggested development requirements,
not formally benchmarked minimum specifications.

| Component | Suggested Configuration |
|---|---|
| Processor | Modern dual-core or better |
| RAM | 8 GB recommended |
| Storage | 5 GB available development space |
| Display | 1366 x 768 or higher |
| Network | Internet for dependency downloads |

Production hosting requirements will depend on
traffic, database size and deployment configuration.

## 14. Software Requirements

| Component | Requirement |
|---|---|
| Operating System | Windows, Linux or macOS |
| Java Development Kit | JDK 21 |
| IDE | VS Code or compatible Java IDE |
| Build Tool | Maven Wrapper |
| Database | H2 |
| Browser | Modern web browser |
| Version Control | Git |
| Source Hosting | GitHub |

## 15. Development Methodology

The project follows an incremental development approach.

```mermaid
flowchart TD
    A[Requirement Analysis] --> B[System Design]
    B --> C[Core Application Development]
    C --> D[Security Implementation]
    D --> E[Financial Modules]
    E --> F[Analytics and Reporting]
    F --> G[User Interface Enhancement]
    G --> H[Automated Testing]
    H --> I[Documentation]
    I --> J[Deployment Planning]
```

Each major module is developed and integrated
progressively with the existing application.

Testing and verification are performed during
development and after major feature integration.

## 16. Feasibility Study

### 16.1 Technical Feasibility

The application uses established Java technologies
and development tools.

Spring Boot, Spring Data JPA and Spring Security
provide application development infrastructure.

The Maven Wrapper supports repeatable build operations.

### 16.2 Economic Feasibility

The local development implementation primarily uses
freely available development tools and libraries.

Production hosting, managed databases, domain names
and operational services may introduce additional costs.

### 16.3 Operational Feasibility

The application provides a browser-based interface
for personal financial management.

Users can register accounts and manage their financial
records without requiring programming knowledge.

### 16.4 Schedule Feasibility

Incremental development allows the project to be
organized into manageable functional modules.

Testing, documentation and deployment preparation
are handled as separate development activities.

## 17. Testing Strategy

FinTrack includes the following automated test categories.

| Test Category | Number of Tests |
|---|---:|
| Application Foundation | 4 |
| Service Layer | 150 |
| Repository Layer | 60 |
| MVC Controllers | 135 |
| REST APIs | 160 |
| Spring Security | 90 |
| Integration Testing | 100 |
| **Total** | **699** |

Testing covers:

- Application initialization.
- Financial business logic.
- Input validation.
- Database persistence.
- Controller operations.
- REST API responses.
- Authentication and authorization.
- CSRF protection.
- User data isolation.
- Integrated financial workflows.

Automated tests use isolated in-memory H2 databases.

### Recorded Code Coverage Baseline

An earlier 689-test JaCoCo run recorded:

| Coverage Metric | Coverage |
|---|---:|
| Instruction Coverage | 96.33% |
| Line Coverage | 95.96% |
| Branch Coverage | 85.17% |
| Method Coverage | 99.29% |
| Class Coverage | 100% |

The automated suite was subsequently expanded to
699 tests. The latest coverage percentages should
be obtained from a newly verified JaCoCo report.

## 18. Expected Outcomes

The project is expected to provide:

- Organized personal financial records.
- Improved visibility into income and expenses.
- Convenient budget monitoring.
- Financial performance summaries.
- Accessible spending visualizations.
- Rule-based financial recommendations.
- Downloadable financial reports.
- A maintainable full-stack application architecture.
- Demonstrable automated testing practices.

The application supports financial awareness but does
not guarantee financial improvement or replace
professional financial advice.

## 19. Future Enhancements

Potential future enhancements include:

- Production cloud deployment.
- Managed PostgreSQL or MySQL database integration.
- HTTPS and production security configuration.
- Email verification.
- Password recovery.
- Automated database backups.
- Continuous integration and deployment.
- Recurring transaction management.
- Financial goal planning.
- Additional monitoring and operational safeguards.
- Optional predictive analytics after suitable validation.

These enhancements are proposed future work and
are not represented as completed functionality.

## 20. Conclusion

FinTrack demonstrates the practical application of
Java full-stack development in the personal finance
management domain.

The project integrates financial record management,
budgeting, analytics, reporting, security and automated
testing within a unified application.

Its layered architecture supports maintainability
and provides a foundation for future enhancements.

The project also demonstrates practical knowledge of
software engineering, database management, web application
development, API design, testing and version control.

## Project Repository

https://github.com/SachinVerma011/Fintrack

## Deployment Status

Local development application: Implemented.

Public cloud deployment: Planned.

---

**FinTrack - Intelligent Personal Finance Platform**

Financial Clarity. Smarter Decisions.