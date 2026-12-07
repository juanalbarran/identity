# identity: domain overview

`identity` is a multi-tenant identity server that provides authentication and
authorization for all of my applications.

## Glossary

### Tenant

The owner of one or more applications. For example, a tenant may own both a
`fitness-app` and a `personal-finances-app`, each delegating identity to `identity`.

### Application

A client registered by a tenant. It relies on `identity` to authenticate users,
to authenticate itself when calling other applications, or both, depending on how
the tenant configures it.

### User

A person who signs in through `identity` to use one or more of a tenant's
applications. Users are scoped to a tenant: each tenant has its own pool of users,
and the same person registered under two tenants has two separate accounts. Within
a tenant, a user can only access the applications they have been granted.

### Role and permission

A permission is a specific action a user may perform within an application. A role
groups permissions and is assigned to users. Roles and permissions are defined per
application.

## Core capabilities

### Single Sign-On (SSO)

A user signs in once through `identity` and receives a credential (e.g. a token)
that is valid for every Single Sign-On (SSO)-enabled application of the tenant the
user has access to. No additional login is required when moving between those
applications. Single Sign-On (SSO) never spans tenants.

### Service-to-service authentication

An application, acting on its own behalf with no user involved, requests a
credential from `identity` to call another application of the same tenant. For
example, `fitness-app` calling `personal-finances-app` to retrieve data.

### Authorization

`identity` handles authorization at two levels:

- **Application access:** which of a tenant's applications a user may access, and
  which applications may call each other through service-to-service authentication.
- **Roles and permissions:** what a user may do within each application.

### Configurable protocol

The tenant chooses the protocol separately for each application. The supported
protocols are:

- **OAuth 2.0 (Open Authorization):** authorization; the application receives an
  access token to call protected resources.
- **OpenID Connect (OIDC):** an identity layer on top of OAuth 2.0 (Open
  Authorization); the application also receives an ID token describing who the
  user is.

## Data ownership

User data is managed in a hybrid way: identity data is centralized in `identity`,
while application data stays in each application.

### Owned by `identity`

`identity` is the single source of truth for who a user is and what they may do:

- tenants, applications, and their configuration;
- users and their credentials (password hashes, sessions, refresh tokens);
- application access grants;
- roles and permissions per application, and their assignment to users.

### Owned by each application

- **Domain data:** each application stores its own data (e.g. workouts in
  `fitness-app`) in its own database, keyed by the user's stable identifier, the
  `sub` (subject) claim of the token.
- **Local user projection (optional):** an application may keep a minimal record per
  user (the `sub`, cached display fields, application-specific preferences) to
  support foreign keys and joins. It never stores credentials, and it is not the
  source of truth for roles.
- **Resource-level authorization:** rules about specific records (e.g. "this user
  owns this workout") belong to the application. `identity`'s roles and permissions
  cover what a user may do in the application in general.

### Rules

- Applications never access `identity`'s database directly. They rely on token
  claims, or on `identity`'s endpoints (such as user info or token introspection).
- The `sub` is an opaque, permanent identifier (a Universally Unique Identifier
  (UUID)), never the email, so a user can change their email without breaking
  application data.
- Changes to a user's lifecycle (disabled, deleted, or access to an application
  revoked) must reach the applications, through short token lifetimes,
  back-channel logout, or notifications from `identity`.
- Within `identity`, data is isolated per tenant.

## Admin console

`identity` includes an admin console where tenants sign in and manage their users
and applications. The tenant configures:

- for each application:
  - its protocol: OAuth 2.0 (Open Authorization) or OpenID Connect (OIDC);
  - whether it participates in Single Sign-On (SSO);
  - whether it participates in service-to-service authentication, and which other
    applications it may call (an application may use both capabilities at once);
  - its roles and permissions, and which roles each user has.

### Configuration constraints

- **Single Sign-On (SSO) requires OpenID Connect (OIDC).** OAuth 2.0 (Open
  Authorization) alone grants access but does not identify the user, so Single
  Sign-On (SSO) can only be enabled for an application that uses OpenID Connect
  (OIDC).
- **Service-to-service authentication uses OAuth 2.0 (Open Authorization).** It
  relies on the client credentials flow, where no user is involved, so it is
  available regardless of the protocol chosen for user sign-in.

## Frontend

All of `identity`'s pages are server-rendered by the Spring Boot application itself
(Spring MVC + Thymeleaf), with htmx for interactivity and Bootstrap for styling and
components. There is no separate frontend project.

### Pages

- **Sign-in pages:** login, consent, and Multi-Factor Authentication (MFA). The
  OAuth 2.0 (Open Authorization) and OpenID Connect (OIDC) flows redirect the browser
  to these pages, which must share the server's origin, session cookie, and
  Cross-Site Request Forgery (CSRF) protection.
- **Admin console:** forms and lists for managing tenants' applications, users,
  roles, and permissions, protected by Spring Security sessions.

### Rationale

- Server-rendered sign-in pages are the model Spring Authorization Server and Spring
  Security are built around.
- One application to deploy and secure: no second runtime (Node.js), no
  Cross-Origin Resource Sharing (CORS) configuration, and no tokens stored in the
  browser for the admin console.
- The admin console is mostly create, read, update, and delete screens, which
  Thymeleaf and htmx cover without a JavaScript build step.
- Bootstrap provides ready-made components for the admin console (tables, forms,
  modals, navigation) and needs no build step. Its JavaScript components work
  alongside htmx.
- In the hexagonal architecture, the web user interface (UI) is one more inbound
  adapter that calls the same application ports as the protocol endpoints.

### Alternatives considered

- **Separate Next.js frontend:** rejected for now because of the added runtime,
  deployment, and token handling. If the admin console later needs a rich
  client-side experience, an admin REST API can be added as another inbound adapter
  with a separate frontend on top of it. The sign-in pages stay server-rendered
  either way.
- **Other CSS frameworks:** Pico.css (classless and minimal, but few components),
  Bulma, UIkit, Simple.css / Water.css (too basic for an admin console), and
  Tailwind CSS (requires a build step). Bootstrap was chosen for its component
  coverage and documentation.

## Development phases

The project is delivered in incremental phases. Each phase is documented in
[`docs/phases/`](phases/).
