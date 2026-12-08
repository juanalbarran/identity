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

## Running locally

1. Copy `.env.example` to `.env` and `.env.local`, fill in the database credentials,
   and set `SIGNING_KEY_ENCRYPTION_KEY` in `.env.local` (`openssl rand -base64 32`).
2. Start PostgreSQL and the application with devenv.
3. With `LIQUIBASE_CONTEXTS=dev`, demo data is loaded (see
   [Development data](docs/authentication.md#development-data)):
   - sign in to the admin console at <http://localhost:8082/admin> as `admin` /
     `admin-password`, or, with `ADMIN_REGISTRATION_ENABLED=true`, create a new tenant
     at <http://localhost:8082/admin/register>;
   - sign in as a user by starting an authorization request for `demo-app`, for
     example with an OpenID Connect (OIDC) client library or by opening
     `http://localhost:8082/oauth2/authorize?response_type=code&client_id=demo-app&redirect_uri=http://127.0.0.1:3000/callback&scope=openid&code_challenge=E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM&code_challenge_method=S256`,
     then signing in as `alice` / `alice-password`. The browser is redirected to the
     callback with a code; the matching Proof Key for Code Exchange (PKCE) verifier
     is `dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk`.

Tests need Docker: `./mvnw test`.

## Documentation

- [Domain overview](docs/identity.md)
- [Database structure](docs/database.md)
- [Persistence layer](docs/persistence.md)
- [Authentication](docs/authentication.md)
- [Development phases](docs/phases/)
