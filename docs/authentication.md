# identity: authentication

How a tenant's users sign in to the tenant's applications, what the issued tokens
contain, and how tenant administrators sign in to the admin console. Built in
[phase 04](phases/phase-04-login.md), on the tables of [phase 02](phases/phase-02-authentication-tables.md)
and the persistence layer described in [`persistence.md`](persistence.md).

## Overview

`identity` runs Spring Authorization Server with a single issuer for all tenants.
Applications are its clients: each row of `applications` is a registered client whose
id is the application's id.

A user signs in with the OAuth 2.0 (Open Authorization) authorization code flow:

1. The application sends the browser to `/oauth2/authorize?client_id=...`.
2. Without a session, `identity` saves the request and redirects to `/login`.
3. The login page reads the saved request's `client_id`, so it knows the application
   and therefore the tenant. Usernames are only unique within a tenant.
4. On success, the browser goes back to the authorization endpoint, which redirects
   to the application with a code.
5. The application exchanges the code at `/oauth2/token` for tokens.

Public clients (browser and mobile applications) must use Proof Key for Code Exchange
(PKCE) and get no refresh token. Confidential clients authenticate with their secret
(`client_secret_basic` or `client_secret_post`) and get a refresh token.

## Endpoints

| Endpoint | Purpose |
|---|---|
| `/.well-known/openid-configuration` | OpenID Connect (OIDC) discovery |
| `/.well-known/oauth-authorization-server` | OAuth 2.0 (Open Authorization) server metadata |
| `/oauth2/authorize` | Authorization endpoint (browser) |
| `/oauth2/token` | Token endpoint: `authorization_code` and `refresh_token` grants |
| `/oauth2/jwks` | JSON Web Key Set (JWKS): the public signing keys |
| `/userinfo` | OpenID Connect (OIDC) user info, with a bearer access token |
| `/connect/logout` | OpenID Connect (OIDC) RP-initiated logout |
| `/oauth2/revoke`, `/oauth2/introspect` | Token revocation and introspection |
| `/login` | User login page |
| `/admin/login`, `/admin`, `/admin/logout` | Admin console sign-in, home, and sign-out |

## Sign-in rules

- The user is looked up in the tenant of the requesting application. A user of
  another tenant with the same username cannot sign in.
- Unknown username and wrong password give the same message, and the password check
  runs in both cases, so the response does not reveal which usernames exist.
- A disabled user, or a user without access to the application
  (`user_application_access`), is refused after the password check.
- Opening `/login` without an authorization request shows a message asking the user
  to start from an application.

## Sessions and Single Sign-On (SSO)

The browser session remembers the user and the application the session signed in
for. When an authorization request arrives with a session, a guard before the
authorization endpoint reuses the session only if:

- the user still exists, is enabled, and has access to the requested application;
- the application belongs to the user's tenant;
- it is the same application, or both applications have Single Sign-On (SSO) enabled.

Otherwise the session's authentication is discarded and the user signs in again. A
browser holds one user session at a time: signing in to another tenant replaces it.

## Tokens

Access tokens and ID tokens are JSON Web Tokens (JWTs) signed with `RS256`.

| Claim | Access token | ID token | Value |
|---|---|---|---|
| `sub` | yes | yes | The user's id (a Universally Unique Identifier (UUID)) |
| `tenant_id` | yes | yes | The user's tenant id |
| `preferred_username` | yes | yes | The username |
| `permissions` | yes | no | Names of the permissions the user holds in the requesting application, through their roles, sorted |
| `aud` | yes | yes | The application's client id |
| `scope` | yes | no | Granted scopes |

- OpenID Connect (OIDC) applications may request `openid`, `profile`, and `email`.
  OAuth 2.0 (Open Authorization) applications have no scopes and get no ID token.
- No consent screen: every application is the tenant's own.
- A user disabled, or without access, since signing in gets no new tokens: the
  refresh fails with `invalid_grant`.
- User info returns `sub`, `preferred_username`, and, with the `email` scope,
  `email` and `email_verified`.

Lifetimes are the same for every application until applications get their own
settings:

| Token | Lifetime | Property |
|---|---|---|
| Authorization code | 5 minutes | `identity.tokens.authorization-code` |
| Access token | 15 minutes | `identity.tokens.access-token` |
| ID token | 15 minutes | `identity.tokens.id-token` |
| Refresh token | 30 days, rotated on each use | `identity.tokens.refresh-token` |

## Signing keys

- On startup, if `signing_keys` has no `ACTIVE` key, an RSA 2048-bit key pair is
  generated and stored. Restarts reuse it.
- The public key is stored as a JSON Web Key (JWK). The private key is stored as a
  JSON Web Key (JWK) encrypted with AES-GCM (Advanced Encryption Standard in
  Galois/Counter Mode) using `SIGNING_KEY_ENCRYPTION_KEY`.
- Every token's header names the active key (`kid`). The JSON Web Key Set (JWKS)
  publishes the active and retired public keys.
- Losing `SIGNING_KEY_ENCRYPTION_KEY` makes the stored keys unusable: delete them and
  restart to generate a new one, which invalidates the tokens already issued.

## Admin console sign-in

Tenant administrators (`tenant_administrators`) sign in at `/admin/login` with a
username that is unique across all tenants. The admin console has its own security
filter chain and keeps its sign-in under its own session attribute, so:

- a user's session does not open `/admin`, and an administrator's session does not
  satisfy an authorization request;
- signing out of the admin console keeps the user's session.

## Administrator registration

When `ADMIN_REGISTRATION_ENABLED=true`, anyone can create a tenant at
`/admin/register` ([phase 05](phases/phase-05-administrator-registration.md)):

- the form asks for a tenant name, a username, an email, and a password with its
  confirmation;
- one transaction creates the tenant and its first, enabled administrator; the
  administrator is then signed in (with a new session id) and sent to `/admin`;
- the tenant name is trimmed, and the username and email are lowercased;
- rules: tenant name 3 to 100 characters; username 3 to 100 characters of lowercase
  letters, digits, `.`, `-`, and `_`; a valid email; a password of 12 to 72 bytes
  (bcrypt ignores anything longer);
- a taken tenant name or username is reported on its field, also when two
  registrations race (the unique constraints `uq_tenants_name` and
  `uq_tenant_administrators_username` decide);
- passwords are never shown again on the form.

When disabled (the default), `/admin/register` answers 404 Not Found and the admin
login page does not link to it. Email addresses are not verified yet.

## Configuration

| Variable | Property | Purpose |
|---|---|---|
| `IDENTITY_ISSUER` | `identity.issuer` | The issuer in tokens and discovery. Defaults to `http://localhost:${server.port}` |
| `SIGNING_KEY_ENCRYPTION_KEY` | `identity.signing-key-encryption-key` | 256 bits in Base64 (`openssl rand -base64 32`). Required: startup fails without it or with the wrong length |
| `LIQUIBASE_CONTEXTS` | `spring.liquibase.contexts` | `dev` loads the demo data. Never in production |
| `ADMIN_REGISTRATION_ENABLED` | `identity.admin.registration-enabled` | Opens `/admin/register`. Defaults to `false` |

## Development data

With `LIQUIBASE_CONTEXTS=dev`, Liquibase loads:

- tenant `demo`;
- application `Demo app`: client id `demo-app`, public, OpenID Connect (OIDC), Single
  Sign-On (SSO) enabled, redirect URI `http://127.0.0.1:3000/callback`;
- user `alice` / `alice-password`, with access to `demo-app` and the role `member`
  (`notes:read`, `notes:write`);
- administrator `admin` / `admin-password`.

## Code

The code is split over three bounded contexts (see
[Directory structure](identity.md#directory-structure)):

| Package | Contents |
|---|---|
| `authentication.domain` | Sign-in results and rejections, `UserSession` (the Single Sign-On (SSO) session reuse rule), and sign-in's own view of users, applications and administrators |
| `authentication.application` | `AuthenticateUserUseCase`, `SignInSessionQuery`, `AuthenticateAdministratorUseCase`, `SignInAdministratorUseCase`, `UserSessionGuard`, and their services |
| `authentication.infrastructure.in.web` | User sign-in and admin console security filter chains, authentication providers, admin sessions, session reuse guard, `/login` and `/admin/login` |
| `authentication.infrastructure.out.directory` | Reads users, applications, access and administrators through the directory's query ports |
| `issuance.domain` | `TokenSubject`, `ClientApplication`, and the signing keys |
| `issuance.application` | `TokenSubjectQuery`, key creation on startup and key loading |
| `issuance.infrastructure.in.oauth2` | Authorization server security filter chain, `RegisteredClientRepository`, JSON Web Key (JWK) source, token customizer, user info mapper, and the filter that runs the session reuse guard before the authorization endpoint |
| `issuance.infrastructure.out.crypto` | RSA key generation and AES-GCM encryption |
| `issuance.infrastructure.out.directory` | Reads applications, users and permissions through the directory's query ports |
| `directory.domain.user` | `User.accessTo`: whether a user may use an application (enabled, and granted access); creating, disabling and changing users |
| `directory.domain.application` | `Application` and `ApplicationSettings`: the client type and secret, Single Sign-On (SSO) and redirect URI rules (`RedirectUriRule`), and `ClientSecret` generation |
| `directory.application` | `RegisterTenantUseCase`; the admin console's management ports (`ApplicationManagementQuery`, `ManageApplicationsUseCase`, `UserManagementQuery`, `ManageUsersUseCase`, `ManageAccessUseCase`); and the query ports the other contexts read the directory through |
| `directory.infrastructure.in.web` | Admin console pages: overview, registration, applications and users |

The chains are tried in order: authorization server endpoints, then `/admin/**`, then
everything else (`SecurityChainOrder`).
