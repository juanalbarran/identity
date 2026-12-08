# Phase 04: Login

**Status:** Closed
**Started:** 2026-12-08
**Closed:** 2026-12-08

## Goal

Let a tenant's users sign in to the tenant's applications through `identity`, using
the OAuth 2.0 (Open Authorization) authorization code flow with Proof Key for Code
Exchange (PKCE) and OpenID Connect (OIDC), with Single Sign-On (SSO) across the
tenant's applications. Let tenant administrators sign in to the admin console. This
is the first phase that runs Spring Security and Spring Authorization Server, and the
first feature built through the hexagonal layers (domain, ports, adapters) on top of
the phase 03 repositories.

## Scope

### In scope

- **Authorization server:** Spring Authorization Server with the authorization code
  flow (Proof Key for Code Exchange (PKCE) required for public clients), refresh
  tokens, and OpenID Connect (OIDC): discovery, ID tokens, the user info endpoint,
  and RP-initiated logout (`/connect/logout`). A single issuer for all tenants.
- **Clients from `applications`:** a `RegisteredClientRepository` adapter that builds
  each `RegisteredClient` from `applications` and `application_redirect_uris`.
- **Authorizations and consents:** `JdbcOAuth2AuthorizationService` and
  `JdbcOAuth2AuthorizationConsentService` on the phase 02 tables.
- **Signing keys:** a `JWKSource` over `signing_keys`, with the private key
  encrypted at rest. An active key is generated on startup if there is none.
- **User sign-in page:** a server-rendered login page (Thymeleaf + Bootstrap) that
  resolves the tenant from the `client_id` of the authorization request, and
  authenticates the user within that tenant.
- **Access rules at sign-in:** the user must be enabled and have access to the
  application; a session of one tenant never signs in to another tenant's
  application.
- **Token contents:** `sub` is the user's id; tokens carry the tenant id, the
  username, and the user's permissions in the requesting application.
- **Admin console sign-in:** a separate login page and session for tenant
  administrators, protecting `/admin/**`, with a placeholder home page.
- **Development data:** a demo tenant, application, user, and administrator for local
  sign-in, loaded only in development.
- **Tests:** integration tests of the full flows against PostgreSQL in a container.

### Out of scope

- **Service-to-service authentication** (client credentials grant and the
  `application_calls` rules): its own phase.
- **Per-application token and consent settings:** they need the schema phase (see
  the phase 03 follow-ups). This phase uses global defaults from configuration.
- **Consent screen:** consent is not required, since all applications are the
  tenant's own (first-party) applications. Added with the per-application settings.
- Multi-Factor Authentication (MFA), password reset, email verification,
  self-registration, remember-me, and account lockout.
- Back-channel logout and lifecycle notifications to applications.
- Signing key rotation (scheduled or manual) and cleanup of expired authorizations:
  follow-ups, the tables already support them.
- The admin console itself (managing applications, users, roles): only its sign-in
  and an empty home page.
- Removing authorizations and consents when an application or user is deleted: there
  is no deletion use case yet.

## Tasks

### Dependencies and configuration

- [x] Add `spring-boot-starter-oauth2-authorization-server` (it brings Spring
  Security) and `spring-boot-starter-security-test`.
- [x] Add Bootstrap as a WebJar with `webjars-locator-lite`.
- [x] Add configuration keys to `application.yaml` and `.env.example`:
  `IDENTITY_ISSUER` (e.g. `http://localhost:8082`), `SIGNING_KEY_ENCRYPTION_KEY`
  (Base64, 256 bits), and the token lifetimes (`identity.tokens.*`).
- [x] Bind them to a `@ConfigurationProperties` record, validated at startup.

### Domain, ports, and persistence adapters

- [x] `application`: domain model `Application` (id, tenant id, client id, secret
  hash, client type, protocol, Single Sign-On (SSO) flag, redirect URIs); outbound
  port `LoadApplicationPort` (`findById`, `findByClientId`); its persistence adapter.
- [x] `user`: domain model `User`; outbound port `LoadUserPort`
  (`findById`, `findByTenantIdAndUsername`); its persistence adapter.
- [x] `access`: outbound port `LoadAccessPort` (`hasAccess(userId, applicationId)`,
  `permissionNames(userId, applicationId)`); its persistence adapter.
- [x] `administrator`: domain model `TenantAdministrator`; outbound port
  `LoadTenantAdministratorPort` (`findByUsername`); its persistence adapter.
- [x] `signingkey`: domain model `SigningKey`; outbound ports to load the active and
  published keys and to save a new key; its persistence adapter.
- [x] Make the phase 03 repositories package-private where an adapter now sits beside
  them.

### Authentication feature

- [x] New feature `authentication`.
- [x] Inbound port `AuthenticateUserUseCase`: authenticate `(clientId, username,
  password)`; returns an `AuthenticatedUser` (user id, tenant id, username) or a
  failure reason (unknown client, bad credentials, disabled, no access).
- [x] Its service: resolve the application by client id, look up the user within the
  application's tenant, verify the password, check `enabled` and application access.
  Unknown user and wrong password produce the same failure, and the password check
  runs even for an unknown user, so the response does not reveal which usernames
  exist.
- [x] Spring Security adapter: an `AuthenticationProvider` that reads the `client_id`
  of the saved authorization request and calls the use case. The authenticated
  principal's name is the user's id.
- [x] Authorization request validator: reject (and force a new sign-in) when the
  session's user belongs to another tenant, is disabled, or has lost access to the
  application.

### Authorization server

- [x] Security filter chain for the authorization server endpoints, with OpenID
  Connect (OIDC) enabled.
- [x] Security filter chain for the user login page, form login at `/login`.
- [x] `RegisteredClientRepository` adapter over `LoadApplicationPort`:
  - confidential client: `client_secret_basic` and `client_secret_post`;
  - public client: authentication method `none`, Proof Key for Code Exchange (PKCE)
    required;
  - grants: `authorization_code` and `refresh_token`;
  - scopes: `openid`, `profile`, and `email` for OpenID Connect (OIDC) applications;
    none for OAuth 2.0 (Open Authorization) applications;
  - token lifetimes from configuration; refresh tokens rotated on use; consent not
    required.
- [x] `JdbcOAuth2AuthorizationService` and `JdbcOAuth2AuthorizationConsentService`
  beans.
- [x] `JWKSource` adapter over the signing key ports: publish the active and retired
  keys, sign with the active one. On startup, create an RSA key if none is active.
- [x] Private key encryption: AES-GCM (Advanced Encryption Standard in
  Galois/Counter Mode) with `SIGNING_KEY_ENCRYPTION_KEY`; startup fails if the key is
  missing or of the wrong length.
- [x] Token customizer: add `tenant_id`, `preferred_username`, and (access token
  only) `permissions` for the requesting application.
- [x] User info: return `sub`, `preferred_username`, and `email` /
  `email_verified` when the `email` scope was granted.
- [x] Single Sign-On (SSO): when an application has Single Sign-On (SSO) disabled,
  require a fresh sign-in for it even if the session is already authenticated.

### Admin console sign-in

- [x] Security filter chain for `/admin/**`: form login at `/admin/login`, backed by
  `tenant_administrators`; a session attribute separate from the user sign-in.
- [x] Login page and an empty `/admin` home page showing the administrator and their
  tenant.

### Pages

- [x] Layout template with Bootstrap.
- [x] User login page: username, password, the application's name, and generic error
  messages.
- [x] Admin login page.
- [x] Error page for an authorization request that cannot be served (unknown client,
  invalid redirect URI).

### Development data

- [x] A Liquibase change set with context `dev`: tenant `demo`, an OpenID Connect
  (OIDC) public application `demo-app` with a local redirect URI, user `alice`
  with access to it and one role with two permissions, and administrator `admin`.
  Passwords documented in the README, hashed with bcrypt.
- [x] `spring.liquibase.contexts` read from `LIQUIBASE_CONTEXTS`; set to `dev` in
  `.env.example`, `default` when unset and `test` in tests (see the decision on
  Liquibase contexts).

### Tests

- [x] Full authorization code flow with Proof Key for Code Exchange (PKCE) through
  MockMvc: authorize, sign in, receive the code, exchange it, check the access
  token, ID token, and refresh token claims (`sub`, `tenant_id`, `permissions`).
- [x] Refresh token rotation.
- [x] Rejections: wrong password, unknown user (same message), disabled user, user
  without access, user of another tenant with the same username, unknown client,
  unregistered redirect URI.
- [x] A session for tenant A does not sign in to an application of tenant B.
- [x] Single Sign-On (SSO): a second application of the same tenant gets a code
  without a new sign-in; an application with Single Sign-On (SSO) disabled asks
  again.
- [x] Discovery, JSON Web Key Set (JWKS), and user info endpoints.
- [x] Signing key bootstrap: a key is created when none exists, its private key is
  stored encrypted, and the same key is reused on restart.
- [x] `JdbcOAuth2AuthorizationService` reads and writes the phase 02 tables (closes
  the phase 02 follow-up).
- [x] Admin sign-in: success, wrong password, and that a user session does not open
  `/admin` and vice versa.
- [x] Service tests for `AuthenticateUserUseCase` with the ports stubbed.

### Documentation

- [x] A `docs/authentication.md` describing the flows, endpoints, token claims, and
  configuration.
- [x] README: how to sign in locally with the development data.

## Decisions

Record each decision as it is made, newest last.

### 2026-12-08: Tenant resolved from the authorization request's `client_id`

- **Context:** usernames are only unique within a tenant, so the login page must know
  the tenant before looking up the user. The browser reaches the login page from an
  authorization request (`/oauth2/authorize?client_id=...`), which Spring Security
  saves before redirecting.
- **Decision:** the authentication provider reads `client_id` from the saved
  authorization request, finds the application, and authenticates the user in that
  application's tenant. Signing in at `/login` without an authorization request is
  not possible; the page explains that the user should start from an application.
- **Alternatives considered:** a tenant field on the login form, rejected because
  users should not need to know their tenant; a tenant in the URL or host name
  (issuer per tenant), deferred, as decided in phase 01.
- **Consequences:** the login page shows which application the user is signing in to.
  The admin console, which has no client, uses its own login (administrator usernames
  are globally unique).

### 2026-12-08: Principal name is the user's id

- **Context:** decided in phase 02: `principal_name` in the authorization tables must
  be the user's id.
- **Decision:** the authenticated principal is an `AuthenticatedUser` whose name is
  the user's id. The username travels as the `preferred_username` claim.
- **Alternatives considered:** none; this implements the phase 02 decision.
- **Consequences:** `sub` in every token is the user's id, and changing a username
  does not affect tokens, authorizations, or consents.

### 2026-12-08: Sessions never cross tenants

- **Context:** Single Sign-On (SSO) never spans tenants, but a browser can hold an
  authenticated session from tenant A and then open an application of tenant B.
- **Decision:** the authorization request validator compares the session user's
  tenant with the application's tenant. On a mismatch, it discards the
  authentication and sends the browser to the login page again.
- **Alternatives considered:** refusing the request with an error, rejected because a
  person may legitimately use applications of two tenants with two accounts.
- **Consequences:** a browser holds one user session at a time; switching tenants
  means signing in again.

### 2026-12-08: Admin console sign-in in the same application, separate session

- **Context:** administrators and users are separate tables, and both sign in on the
  same origin. One `HttpSession` holds a single Spring Security context by default,
  so the two sign-ins would overwrite each other.
- **Decision:** a separate security filter chain for `/admin/**` with its own login
  page, its own `AuthenticationProvider` over `tenant_administrators`, and a
  `HttpSessionSecurityContextRepository` with a different session attribute name.
- **Alternatives considered:** a separate application or port for the admin console,
  rejected as more to deploy; administrators signing in through the authorization
  server as a client of their own, rejected for now as more complex.
- **Consequences:** a user's session does not grant access to `/admin`, and an
  administrator's session does not satisfy an authorization request.

### 2026-12-08: Global token settings until the schema phase

- **Context:** `RegisteredClient` needs token lifetimes and client settings, but
  `applications` has no columns for them yet.
- **Decision:** global defaults in configuration: authorization code 5 minutes,
  access token and ID token 15 minutes, refresh token 30 days and rotated on each
  use, consent not required, Proof Key for Code Exchange (PKCE) required for public
  clients.
- **Alternatives considered:** adding the columns in this phase, rejected to keep this
  phase about sign-in; the schema phase will add them and the adapter will read them.
- **Consequences:** every application gets the same lifetimes until the schema phase.

### 2026-12-08: Scopes derived from the protocol

- **Context:** there is no scopes table yet.
- **Decision:** OpenID Connect (OIDC) applications allow `openid`, `profile`, and
  `email`; OAuth 2.0 (Open Authorization) applications allow no scopes. What a user
  may do in an application is carried by the `permissions` claim, not by scopes.
- **Alternatives considered:** a scopes table now, deferred to the schema phase.
- **Consequences:** applications authorize on `permissions`. Custom scopes can be
  added later without changing the claim.

### 2026-12-08: Permissions in the access token

- **Context:** applications need to know what the user may do in them, and the
  domain overview keeps roles and permissions in `identity`.
- **Decision:** the access token carries a `permissions` claim with the permission
  names the user holds in the requesting application, through their roles. Roles
  themselves are not included. ID tokens do not carry permissions.
- **Alternatives considered:** roles in the token, rejected because applications
  should check permissions, not role names; looking permissions up through an
  endpoint, rejected as an extra call on every request.
- **Consequences:** permission changes take effect when the access token is renewed
  (at most 15 minutes).

### 2026-12-08: Signing key created on startup, encrypted with a key from the environment

- **Context:** the authorization server needs a signing key on its first start, and
  phase 02 decided private keys are stored encrypted.
- **Decision:** on startup, if there is no `ACTIVE` key, generate an RSA 2048-bit
  key pair (`RS256`), encrypt the private key with AES-GCM (Advanced Encryption
  Standard in Galois/Counter Mode) using `SIGNING_KEY_ENCRYPTION_KEY`, and save it.
  Public keys are stored as JSON Web Keys (JWKs).
- **Alternatives considered:** generating the key with a command before the first
  start, rejected as an extra manual step; elliptic curve keys (`ES256`), deferred
  because RSA is the most widely supported by client libraries.
- **Consequences:** losing `SIGNING_KEY_ENCRYPTION_KEY` makes the stored keys
  unusable: a new key must be generated, which invalidates issued tokens. Rotation is
  a follow-up.

### 2026-12-08: Development data through a Liquibase context

- **Context:** with no admin console yet, there is no way to create a tenant,
  application, or user to sign in with.
- **Decision:** a change set with `context: dev` inserts demo data, applied only when
  `LIQUIBASE_CONTEXTS=dev`. Tests and production run without that context.
- **Alternatives considered:** a startup runner under a Spring profile, rejected
  because it runs on every start and must check for existing data; inserting by hand
  in `psql`, rejected as not repeatable.
- **Consequences:** a database that ran the `dev` context keeps the demo data; it must
  never be enabled in production.

### 2026-12-08: Bootstrap through WebJars

- **Context:** the login pages are the first pages, and the frontend decision chose
  Bootstrap without a build step.
- **Decision:** Bootstrap as a WebJar, served by Spring from the classpath, with
  `webjars-locator-lite` so templates do not hard-code its version.
- **Alternatives considered:** a Content Delivery Network (CDN), rejected because the
  sign-in pages should not depend on, or leak visits to, a third party; copying the
  files into `static/`, rejected because upgrades become manual.
- **Consequences:** Bootstrap's version is managed in `pom.xml`. htmx is not needed
  yet and is added with the admin console.

### 2026-12-08: The stored principal is a plain token with the user's id

- **Context:** the planned principal was an `AuthenticatedUser`. While implementing,
  `JdbcOAuth2AuthorizationService` turned out to store the authenticated principal as
  JSON with Jackson 3, and to refuse on reading any class not on Spring Security's
  allowlist. The token exchange failed with "Could not resolve type id".
- **Decision:** the user's authentication is a `UsernamePasswordAuthenticationToken`
  whose principal is the user's id (a string) and whose details are the client id the
  user signed in for (also a string). Tenant, username, and permissions are read from
  the database by the token customizer.
- **Alternatives considered:** registering Jackson mixins for custom types, rejected as
  more code tied to Spring Security's serialization; a separate session attribute for
  the client id, rejected because the details already travel with the
  authentication.
- **Consequences:** this keeps the phase 02 rule (principal name = user id). Claims
  stored in the authorization must also be plain types, so `permissions` is an
  `ArrayList`, not an immutable list.

### 2026-12-08: The password factor carries the sign-in time

- **Context:** Spring Security 7 reads the ID token's `auth_time` from a
  `FactorGrantedAuthority` on the authentication; without one, the token endpoint
  failed with "authenticationTime cannot be null".
- **Decision:** the user and administrator providers add
  `FactorGrantedAuthority.PASSWORD_AUTHORITY`, as Spring's own providers do.
- **Alternatives considered:** none.
- **Consequences:** a future Multi-Factor Authentication (MFA) phase adds its own
  factor authority next to it.

### 2026-12-08: ID token lifetime set by the token customizer

- **Context:** `TokenSettings` has no ID token lifetime.
- **Decision:** the token customizer sets `iat` and `exp` of ID tokens from
  `identity.tokens.id-token`.
- **Alternatives considered:** keeping Spring's built-in default, rejected because the
  lifetime should be configured in one place with the others.
- **Consequences:** none beyond the property.

### 2026-12-08: Liquibase contexts default to `default`, not empty

- **Context:** the plan left `spring.liquibase.contexts` empty outside development.
  Liquibase runs every change set when no context is given, including ones with a
  context, so an empty value would load the demo data everywhere.
- **Decision:** `contexts: ${LIQUIBASE_CONTEXTS:default}`. Change sets without a
  context always run; `dev` adds the demo data. Tests set `test`.
- **Alternatives considered:** a separate changelog for the demo data, rejected as a
  second Liquibase run to configure.
- **Consequences:** production must never set `LIQUIBASE_CONTEXTS=dev`.
  `SchemaValidationTest` counts only the schema change sets under `changes/`.

### 2026-12-08: Session guard before the authorization endpoint

- **Context:** the plan said "authorization request validator". Spring's validator
  can only reject the request with an error to the application, while the decision
  above requires sending the browser back to the login page.
- **Decision:** a filter before the authorization endpoint (`UserSessionGuardFilter`)
  discards the session's authentication when it may not be reused; the endpoint then
  sends the browser to the login page as for any anonymous request.
- **Alternatives considered:** the authorization code request validator, rejected for
  the reason above.
- **Consequences:** the same filter covers tenant changes, disabled users, lost
  access, and applications with Single Sign-On (SSO) disabled.

## Closed

- **Summary:** a tenant's users sign in to the tenant's applications with the
  authorization code flow, Proof Key for Code Exchange (PKCE), and OpenID Connect
  (OIDC), with Single Sign-On (SSO) between applications of the same tenant, and get
  tokens carrying their id, tenant, username, and permissions. Tenant administrators
  sign in to an empty admin console. Signing keys are created on startup and stored
  encrypted. 66 automated tests pass (31 new).
- **Changes:**
  - `pom.xml`: `spring-boot-starter-oauth2-authorization-server`, `webjars-locator-lite`,
    Bootstrap 5.3.8 (WebJar); test dependencies `spring-boot-starter-webmvc-test` and
    `spring-boot-starter-security-test`.
  - Domain records and outbound ports with persistence adapters for `tenant`,
    `application`, `user`, `access`, `administrator`, and `signingkey`; the phase 03
    repositories are now package-private.
  - New feature `authentication`: use case, queries, service, security filter chains,
    `RegisteredClientRepository`, JSON Web Key (JWK) source, token customizer, user
    info mapper, session guard, and login page.
  - `administrator`: sign-in use case, admin security filter chain, login and home
    pages. `signingkey`: key creation on startup, RSA generation, AES-GCM encryption.
  - `common`: `IdentityProperties` (`identity.*`), `PasswordHasher` and its adapter,
    the `PasswordEncoder` bean, and `SecurityChainOrder`.
  - Templates: layout, user login, admin login and home, error page.
  - Liquibase: `dev/20261208-insert-demo-data.yaml` (context `dev`);
    `spring.liquibase.contexts` from `LIQUIBASE_CONTEXTS`.
  - Configuration: `IDENTITY_ISSUER`, `SIGNING_KEY_ENCRYPTION_KEY`,
    `LIQUIBASE_CONTEXTS`, and `identity.tokens.*`.
  - Tests: `@IntegrationTest`, `IntegrationFixtures`, the authorization server and
    admin sign-in integration tests, the signing key bootstrap test, the cipher test,
    and the authentication service test.
  - Documentation: new [`docs/authentication.md`](../authentication.md); README
    (running locally); `database.md` and `persistence.md` updated.
- **Verification:**
  - `./mvnw test`: 66 tests, 0 failures.
  - Against the local database: the demo data loads; signing in as `alice` through
    `demo-app` with `curl` returns an access token with
    `permissions: ["notes:read", "notes:write"]`, an ID token with `auth_time`, and
    user info with the email; a second authorization request in the same session
    gets a code without signing in again; `admin` signs in to `/admin`, and a user
    session alone is sent to `/admin/login`.
- **Deviations:**
  - The principal, the factor authority, the ID token lifetime, the Liquibase
    default context, and the session guard differ from the plan; each is recorded as
    a decision above.
  - OpenID Connect (OIDC) logout (`/connect/logout`) invalidates the whole HTTP
    session, so it also signs the administrator out of the admin console when both
    use the same browser. Accepted for now.
- **Follow-ups:**
  - Service-to-service authentication (client credentials).
  - Per-application token and consent settings, scopes, and the other schema gaps
    listed in phase 03.
  - Signing key rotation and cleanup of expired authorizations.
  - Back-channel logout and lifecycle notifications.
  - Removing authorizations when an application or user is deleted.
  - [Phase 05](phase-05-administrator-registration.md): administrator registration.
  - The admin console screens.
