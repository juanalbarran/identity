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
2. Start PostgreSQL in one terminal:
   ```
   devenv up
   ```
3. Start the application in another terminal; it waits for the database and listens
   on <http://localhost:8082>:
   ```
   devenv shell
   server
   ```
4. With `LIQUIBASE_CONTEXTS=dev`, demo data is loaded (see
   [Development data](docs/authentication.md#development-data)).

### Pages

| Page | URL | How to use it |
|---|---|---|
| Admin console login | <http://localhost:8082/admin/login> | Sign in as `admin` / `admin-password`; you land on <http://localhost:8082/admin> |
| Tenant registration | <http://localhost:8082/admin/register> | Creates a tenant and its first administrator, then signs them in. Needs `ADMIN_REGISTRATION_ENABLED=true`; otherwise it answers 404 Not Found |
| Applications | <http://localhost:8082/admin/applications> | Register and edit the tenant's applications. A confidential client's secret is shown once, after registering |
| Users | <http://localhost:8082/admin/users> | Create users, set their password, enable or disable them, and grant them access to applications |
| User login | <http://localhost:8082/login> | Reached through an authorization request, see below. Opened directly, it only asks you to start from an application |

To see the user login page, start an authorization request for `demo-app`, for
example with an OpenID Connect (OIDC) client library or by opening:

```
http://localhost:8082/oauth2/authorize?response_type=code&client_id=demo-app&redirect_uri=http://127.0.0.1:3000/callback&scope=openid&code_challenge=E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM&code_challenge_method=S256
```

It redirects to `/login`. Sign in as `alice` / `alice-password`, and the browser is
redirected to `http://127.0.0.1:3000/callback?code=...`; the page does not load
unless something listens there, but the code is in the address bar. The matching
Proof Key for Code Exchange (PKCE) verifier is
`dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk`.

To try it with your own data instead, sign in to the admin console, register an
application with the redirect URI `http://127.0.0.1:3000/callback`, create a user,
grant them access to the application, and use the application's client id in the
request above. For a confidential client, exchange the code at `/oauth2/token` with
the client id and the secret shown after registering.

Tests need Docker: `./mvnw test`.

## Documentation

- [Domain overview](docs/identity.md)
- [Database structure](docs/database.md)
- [Persistence layer](docs/persistence.md)
- [Authentication](docs/authentication.md)
- [Development phases](docs/phases/)
