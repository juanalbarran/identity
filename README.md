# identity

A centralized identity server for my applications.

## Motivation

I'm building a growing number of applications, most of them multi-user. Implementing
authentication and authorization separately in each one is repetitive and error-prone.
`identity` solves this once: a single multi-tenant service that every application
delegates authentication and authorization to, supporting both Single Sign-On (SSO)
for users and service-to-service authentication between applications.

## Tech stack

### Backend

- Java
- Spring Boot
- PostgreSQL
- Liquibase (schema migrations)

#### Architecture

The project follows a hexagonal (ports and adapters) architecture: domain logic is
isolated from frameworks, persistence, and transport concerns.

### Frontend

- Thymeleaf (server-rendered pages)
- htmx (interactivity, no JavaScript build step)
- Bootstrap (styling and components)

The user interface (UI) is server-rendered by the same Spring Boot application, with
no separate frontend project. See [Frontend](docs/identity.md#frontend).

## Documentation

- [Domain overview](docs/identity.md)
- [Database structure](docs/database.md)
- [Persistence layer](docs/persistence.md)
- [Development phases](docs/phases/)
