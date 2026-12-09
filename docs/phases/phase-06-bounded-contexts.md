# Phase 06: Bounded contexts

**Status:** Closed
**Started:** 2026-12-08
**Closed:** 2026-12-09

## Goal

Reorganize the code from packages that follow the database tables into bounded
contexts that follow business capabilities. Each context owns its rules and talks to
the others only through ports, so the admin console, sign-in and token phases that
come next each grow inside one context. Behaviour does not change.

## Scope

### In scope

- Three bounded contexts under `com.jarsolutions.identity`, plus `common` (see
  [Bounded contexts](#2026-12-08-bounded-contexts-instead-of-table-packages)):
  - `directory`: tenant administration. What exists in a tenant and who has
    access to what.
  - `authentication`: proving who someone is. User and administrator sign-in,
    sessions, and Single Sign-On (SSO).
  - `issuance`: tokens and the keys that sign them.
- Inside each context, the domain is grouped by aggregate (`domain/tenant`,
  `domain/user`, ...).
- Ports between contexts, so that no context imports another context's domain,
  outbound ports or infrastructure (see
  [Communication between contexts](#2026-12-08-communication-between-contexts)).
- Moving rules that now live in services or adapters into domain objects, where
  they belong to one aggregate.
- Removing the duplicated `ClientType`, `Protocol` and `SigningKeyStatus` enums.
- An architecture test that enforces the boundaries.
- Moving the tests and updating the documentation to match.

### Out of scope

- Any change to behaviour, endpoints, templates, configuration or the database
  schema. Liquibase changelogs stay as they are.
- New features, such as user and application management in the admin console.
- Splitting the contexts into separate Maven modules or services.

## Target layout

```
com.jarsolutions.identity
├── directory/
│   ├── domain/
│   │   ├── tenant/           Tenant, TenantAdministrator, name and username conflicts
│   │   ├── user/             User
│   │   ├── application/      Application, ClientType, Protocol
│   │   └── access/           access grants, roles, permissions
│   ├── application/
│   │   ├── port/in/          RegisterTenantUseCase, RegisterTenantCommand,
│   │   │                     directory queries used by the other contexts
│   │   ├── port/out/         load and save ports for each aggregate
│   │   └── service/          TenantRegistrationService, query services
│   └── infrastructure/
│       ├── in/web/           admin console pages: /admin, /admin/register
│       └── out/persistence/  every entity and repository except signing keys
├── authentication/
│   ├── domain/               AuthenticatedUser, SignInRejection, AuthenticationResult,
│   │                         SignedInAdministrator, session reuse rule
│   ├── application/
│   │   ├── port/in/          AuthenticateUserUseCase, AuthenticateAdministratorUseCase,
│   │   │                     SignInSessionQuery
│   │   ├── port/out/         what sign-in needs from the directory
│   │   └── service/          AuthenticationService, AdministratorAuthenticationService
│   └── infrastructure/
│       ├── in/web/           /login, /admin/login, sign-in security chains,
│       │                     authentication providers, sessions, session guard filter
│       └── out/directory/    adapters from the directory's query ports
├── issuance/
│   ├── domain/
│   │   ├── token/            TokenSubject
│   │   └── signingkey/       SigningKey, SigningKeyStatus, KeyMaterial
│   ├── application/
│   │   ├── port/in/          TokenSubjectQuery, EnsureActiveSigningKeyUseCase,
│   │   │                     GetSigningKeysQuery
│   │   ├── port/out/         what tokens need from the directory, signing key ports
│   │   └── service/          token subject service, SigningKeyService
│   └── infrastructure/
│       ├── in/oauth2/        authorization server chain, registered clients, claims
│       │                     customizer, user info mapper, JSON Web Key (JWK) source
│       ├── in/startup/       SigningKeyBootstrap
│       ├── out/crypto/       RsaKeyPairGenerator, AesGcmPrivateKeyCipher
│       ├── out/persistence/  signing key entity, repository and adapter
│       └── out/directory/    adapters from the directory's query ports
└── common/                   unchanged: properties, password hashing, chain order,
                              constraint helpers
```

## Where the current code goes

| Current package | New place |
|---|---|
| `tenant` | `directory` (`domain/tenant`, persistence) |
| `administrator` domain, ports, persistence | `directory` (`domain/tenant`, persistence) |
| `administrator` registration (service, command, controller, form) | `directory` |
| `administrator` home page (`AdminController#home`) | `directory/infrastructure/in/web` |
| `administrator` sign-in (use case, service, provider, principal, sessions, security chain, `/admin/login`) | `authentication` |
| `user` | `directory` (`domain/user`, persistence) |
| `application` | `directory` (`domain/application`, persistence) |
| `access` | `directory` (`domain/access`, persistence) |
| `authentication` sign-in (service, filter, provider, `/login`, user sign-in chain) | `authentication` |
| `authentication` token parts (`TokenSubjectQuery`, claims customizer, user info mapper, registered clients, JWK source, authorization server chain) | `issuance` |
| `signingkey` | `issuance` (`domain/signingkey`) |

## Tasks

- [x] Add the architecture test dependency (ArchUnit) and write the rules first, so
      they fail on the current layout and pass at the end (see
      [Enforce boundaries with a test](#2026-12-08-enforce-boundaries-with-a-test)).
- [x] Create `directory` and move `tenant`, `administrator` (except sign-in),
      `user`, `application` and `access` into it, grouping the domain by aggregate.
      Persistence classes move as a whole, so repositories stay package-private.
      The admin console pages (`/admin`, `/admin/register`) stay in
      `administrator.infrastructure.in.web` until the sign-in code they use moves
      (tasks 4 and 7), so `AdminSessions` and `AdminPrincipal` need not become public.
- [x] Add the directory's query ports (`port/in`) used by the other contexts, and
      their services: `ApplicationQuery`, `UserQuery`, `AccessQuery` and
      `TenantAdministratorQuery`.
- [x] Create `authentication` sign-in: move the user sign-in code and the
      administrator sign-in code, and give it its own outbound port to the
      directory, implemented in `infrastructure/out/directory`. Done together with
      the registration task below. `TokenSubjectQuery` now has its own
      `TokenSubjectService`, ready to move to `issuance`. The user sign-in classes
      in `infrastructure/in/oauth2` move to `in/web` with the chain split.
- [x] Split the user sign-in security chain out of `AuthorizationServerConfiguration`
      into an `authentication` configuration (`UserSignInSecurityConfiguration`).
- [x] Create `issuance`: move the token parts of `authentication` and all of
      `signingkey`, with its own outbound port to the directory. The architecture
      test passes from here on.
- [x] Let the registration controller sign the new administrator in through an
      `authentication` inbound port instead of using `AdminSessions` directly
      (`SignInAdministratorUseCase`).
- [x] Move rules into the domain where they belong to one aggregate. At least:
  - [x] the session reuse rule (same tenant, both applications allow SSO) into the
        `authentication` domain (`UserSession.mayBeReusedFor`);
  - [x] whether a user may sign in (enabled, has access) into the `directory`
        domain (`User.accessTo`, published as `AccessQuery.accessStatus`).
- [x] Make the JPA entities use the domain enums and delete the persistence copies
      of `ClientType`, `Protocol` and `SigningKeyStatus`.
      The constants were identical, so the database values do not change; the JPQL
      query of `SigningKeyJpaRepository` names the domain enum.
- [x] Rename and move the tests to mirror the new packages; all 83 tests pass
      unchanged apart from packages and imports. The tests moved with their code;
      three unit tests also stub changed ports (see Deviations).
- [x] Check in the running app: user sign-in with Proof Key for Code Exchange
      (PKCE), SSO, admin sign-in, registration. Checked on 2026-12-09 with `curl`
      against a second instance on port 8083 and the local database: the login page
      names the application, the tokens carry `tenant_id`, `preferred_username` and
      `permissions`, user info answers, a second authorization request reuses the
      session, a wrong admin password is refused, a user session does not open
      `/admin`, and registration signs in and reports a taken tenant name.
- [x] Update the root `package-info.java` and one `package-info.java` per context.
- [x] Update `docs/persistence.md` (feature table), `docs/authentication.md` (code
      map) and `docs/identity.md` if it names packages; note in phase 03's
      "Feature packages" decision that it is superseded by this phase.

## Decisions

Record each decision as it is made, newest last.

### 2026-12-08: Bounded contexts instead of table packages

- **Context:** phase 03 created one package per group of tables before any
  behaviour existed. Phases 04 and 05 then showed the cost: `tenant`, `user`,
  `application` and `access` hold only outbound ports and adapters, with no use
  cases; `AuthenticationService` uses the ports of four other packages; tenant
  registration lives in `administrator` but creates tenants; domain records mirror
  rows and hold no rules.
- **Decision:** organize the top level by bounded context: `directory`,
  `authentication` and `issuance`, with `common` for shared technical code. Inside a
  context, keep the hexagonal layers, and group the domain by aggregate.
- **Alternatives considered:**
  - Keep the table packages and only add services: rejected, because each new
    admin console feature would again spread over several packages.
  - Two contexts, with `issuance` folded into `authentication`: rejected for now,
    because tokens and signing keys change for different reasons than sign-in
    (token formats, key rotation). Confirmed on 2026-12-09.
  - One package per aggregate at the top level: rejected, this is close to what
    exists today.
- **Consequences:** this supersedes phase 03's
  [Feature packages](phase-03-jpa-persistence.md#2026-12-08-feature-packages)
  decision. The context names are decided in
  [Context names](#2026-12-09-context-names).

### 2026-12-08: Communication between contexts

- **Context:** `authentication` and `issuance` need data that `directory` owns:
  applications, users, access and permissions.
- **Decision:** the context that needs the data defines an outbound port shaped
  for its own use, such as "find the user who is signing in to this application".
  An adapter in its `infrastructure/out/directory` implements that port by calling
  the directory's inbound query ports, and translates the result into its own
  domain types. No context imports another context's domain types, outbound ports
  or infrastructure.
- **Alternatives considered:**
  - Calling the directory's outbound (persistence) ports directly, as today:
    rejected, because it ties sign-in to the directory's storage.
  - Shared domain types in `common`: rejected, because it turns `common` into a
    second domain.
- **Consequences:** a few small translation classes. The contexts can later move
  into separate modules without rewriting their application code.

### 2026-12-08: Enforce boundaries with a test

- **Context:** phase 00 suggested an architecture test, and nothing currently stops
  a class from reaching into another context.
- **Decision:** add ArchUnit with rules for: layers point inwards; contexts depend
  on each other only through `application/port/in`; `common` depends on no
  context.
- **Alternatives considered:** separate Maven modules, rejected as too heavy for
  now; review only, rejected because the current layout shows that it drifts.
- **Consequences:** a new test dependency, which must be downloaded once (builds run
  offline with `./mvnw -o`).

### 2026-12-09: Context names

- **Context:** the names `directory` and `issuance` were proposals in the plan.
  The other two names, `authentication` and `common`, already existed.
- **Decision:** keep `directory` for tenant administration (tenants,
  administrators, users, applications, access) and `issuance` for tokens and
  signing keys. "Directory" is the usual name for this in identity systems (Active
  Directory, Lightweight Directory Access Protocol (LDAP) directories, Okta's
  Universal Directory). "Issuance" names the capability, issuing tokens, which
  covers the keys that sign them and their rotation.
- **Alternatives considered:**
  - For `directory`:
    - `administration`: names the admin console's users, not the capability, and
      administrator sign-in lives in `authentication`.
    - `tenancy` and `accounts`: too narrow, covering only tenants or only users.
    - `registry`: vague, and suggests a service or container registry.
  - For `issuance`:
    - `token`: concrete, but names a thing rather than a capability, and signing
      keys and the JSON Web Key (JWK) source fit awkwardly under it.
    - `authorization`: matches the OAuth 2.0 (Open Authorization) "authorization
      server" role, but clashes with roles and permissions in `directory`, which
      are also authorization.
    - `federation`: usually means trusting external identity providers, which this
      context does not do.
- **Consequences:** the names and their reasons are documented in
  [`identity.md`](../identity.md#directory-structure), in the new "Directory
  structure" section.

### 2026-12-09: Architecture test rules

- **Context:** the plan lists three rules: layers point inwards, contexts meet only
  at `application/port/in`, and `common` depends on no context.
- **Decision:** `ArchitectureTest` also checks two more rules that follow from the
  decisions above:
  - every class is in a context, in `common`, or in the root package, so a new
    table package cannot appear;
  - only a context's infrastructure may call another context, because the
    adapters in `infrastructure/out/directory` translate the other context's types
    (see [Communication between contexts](#2026-12-08-communication-between-contexts)).
  - Layer packages are matched as `com.jarsolutions.identity.*.<layer>..`, with
    `*` matching exactly one package segment, so the `directory/domain/application`
    aggregate is never mistaken for an application layer.
- **Alternatives considered:** the three planned rules only; rejected, because
  without the first rule old table packages would pass unchecked, and without the
  second a service could still import another context's port types and leak them
  into its own domain.
- **Consequences:** the test fails until the move is complete: three of its six
  rules fail on the current layout.

### 2026-12-09: Directory query ports return views

- **Context:** the other contexts may depend only on the directory's
  `application/port/in`, so its queries cannot return the directory's domain
  records (`User`, `Application`, `TenantAdministrator`).
- **Decision:** each query port returns a view record that lives beside it in
  `port/in`: `ApplicationView`, `UserView` and `AdministratorView`. A view carries
  what the other contexts need, flattened for them:
  - `ApplicationView` has `publicClient` and `oidc` flags instead of the
    directory's `ClientType` and `Protocol` enums;
  - `AdministratorView` carries the tenant's name, so administrator sign-in no
    longer needs a tenant lookup of its own.
  Views include the password hash, because checking it is the `authentication`
  context's job.
- **Alternatives considered:**
  - Moving the domain records into `port/in`: rejected, because they would stop
    being the directory's own model.
  - One query port per consumer (sign-in, tokens): rejected for now, because both
    need nearly the same data. Each consumer still shapes it through its own
    outbound port and adapter (see
    [Communication between contexts](#2026-12-08-communication-between-contexts)).
- **Consequences:** the views look like the domain records today; they can diverge
  when the domain gains rules (see the task that moves sign-in rules into the
  `directory` domain).

### 2026-12-09: Admin console pages and sign-in

- **Context:** the admin console's registration page and home page belong to
  `directory`, but they depend on the admin console sign-in, which belongs to
  `authentication`: the home page shows the signed-in administrator, and
  registration signs the new administrator in.
- **Decision:**
  - `AdminPrincipal`, the administrator held by the session, moves to
    `authentication/application/port/in`. It is a plain record with no Spring
    types, and it is what other contexts see as the signed-in administrator.
  - A new inbound port, `SignInAdministratorUseCase`, signs in an administrator the
    caller has just identified. `AdminSessions` implements it. It takes the servlet
    request and response, because the sign-in lives in the browser session.
  - `RegisterTenantUseCase` returns the directory's own `RegisteredAdministrator`
    instead of `authentication`'s `SignedInAdministrator`. The registration
    controller turns it into an `AdminPrincipal`.
  - `AdminController` is split: `AdminLoginController` (`/admin/login`) stays in
    `authentication`, and `AdminHomeController` (`/admin`) moves to `directory`.
- **Alternatives considered:**
  - Keep the registration and home pages in `authentication`: rejected, because
    they will grow into the tenant management pages of the admin console.
  - Redirect to `/admin/login` after registration instead of signing in: rejected,
    because it changes behaviour.
  - A servlet-free port with the session handled by an outbound port: rejected as
    indirection with no gain, since every caller is a web adapter.
- **Consequences:** `authentication`'s inbound ports depend on the servlet API in
  this one place. Sessions created before this change hold the old
  `AdminPrincipal` class name, so administrators sign in again after a restart.

### 2026-12-09: Sign-in reads the directory through its own ports

- **Context:** user and administrator sign-in read applications, users, access
  and administrators, which the directory owns.
- **Decision:** `authentication` defines `LoadSignInApplicationPort`,
  `LoadUserAccountPort` and `LoadAdministratorAccountPort`, returning its own domain
  types `SignInApplication`, `UserAccount` and `AdministratorAccount`.
  `DirectoryAccountsAdapter`, in `infrastructure/out/directory`, implements all
  three with the directory's query ports. Administrator sign-in no longer looks up
  the tenant itself, because `AdministratorAccount` carries the tenant name.
- **Alternatives considered:** one adapter per port: rejected for now, because the
  three are small and read from the same place.
- **Consequences:** `AuthenticationServiceTest` stubs the new ports instead of the
  directory's; its assertions are unchanged.

### 2026-12-09: Architecture rules allow an empty context

- **Context:** ArchUnit fails a rule that matches no classes. Before `issuance`
  existed, its part of the per-context rules failed that way, and the failure
  stopped the parts for `directory` and `authentication` from being reported.
- **Decision:** the per-context rules accept a context without classes
  (`allowEmptyShould`).
- **Consequences:** a misspelt context name would no longer fail those rules, but
  `topLevelPackagesAreContexts` still fails for any class outside the known
  contexts.

### 2026-12-09: User session guard

- **Context:** before the authorization endpoint (`issuance`), a filter decides
  whether the browser's user session may be reused for the requested application.
  Reading that session is `authentication`'s knowledge: the user id is the
  principal's name and the details are the client id it signed in for. The filter
  was built inside the authorization server chain.
- **Decision:** split it in two.
  - `authentication` exposes `UserSessionGuard` in `application/port/in`, with
    `check(request, response)`: discard the session's sign-in when it may not be
    reused. `SessionReuseGuard`, in `infrastructure/in/web`, implements it.
  - `issuance` keeps `UserSessionGuardFilter`, which only decides when to run the
    check (the authorization endpoint) and calls the port.
- **Alternatives considered:**
  - Expose the filter itself as a bean: rejected, because Spring Boot registers
    every `Filter` bean for every request.
  - An extension point in `common`: rejected, because it hides a dependency
    between two contexts in shared code.
  - Let `issuance` read the session itself: rejected, because it would depend on
    how `authentication` stores the sign-in.
- **Consequences:** the second inbound port that takes servlet types, as in
  [Admin console pages and sign-in](#2026-12-09-admin-console-pages-and-sign-in).

### 2026-12-09: Issuance reads the directory through its own ports

- **Context:** the registered clients and the token claims read applications,
  users, access and permissions from the directory.
- **Decision:** `issuance` defines `LoadClientApplicationPort` and
  `LoadTokenUserPort`, returning its own `domain/client/ClientApplication` and
  `domain/token/TokenUser`. `DirectoryClientsAdapter` and
  `DirectoryTokenUsersAdapter`, in `infrastructure/out/directory`, implement them
  with the directory's query ports. `ApplicationRegisteredClientRepository`, an
  inbound adapter of Spring Authorization Server, uses `LoadClientApplicationPort`
  directly, as it used the directory's port before.
- **Alternatives considered:** an inbound query port in front of
  `LoadClientApplicationPort`: rejected for now, as a pass-through with no rule in
  it.
- **Consequences:** `issuance/domain` has a third aggregate, `client`, not listed in
  the target layout. `TokenSubjectServiceTest` stubs the new port; its assertion is
  unchanged.

### 2026-12-09: Access and session reuse rules in the domain

- **Context:** whether a user may use an application (enabled, and granted access)
  was checked in three services: user sign-in, session reuse and token claims. The
  session reuse rule lived in `AuthenticationService`.
- **Decision:**
  - `directory`: `User.accessTo(granted)` returns an `AccessDecision` (`ALLOWED`,
    `USER_DISABLED`, `NOT_GRANTED`); being disabled wins over a grant, as sign-in
    reported it before. `AccessQuery.accessStatus` publishes it as `AccessStatus`,
    which adds `UNKNOWN_USER`, and replaces `AccessQuery.hasAccess`.
  - `authentication`: `UserSession(user, signedInFor).mayBeReusedFor(target)` holds
    the same-tenant and Single Sign-On (SSO) rule. `LoadUserAccountPort.refusal`
    turns the directory's status into a `SignInRejection`, and `UserAccount` no
    longer carries `enabled`.
  - `issuance`: `LoadTokenUserPort.mayUse` asks the same question, and `TokenUser`
    no longer carries `enabled`.
- **Alternatives considered:** keep the `enabled` flag in the views and decide in
  each context: rejected, because the rule would stay in three places.
- **Consequences:** an unknown user found a moment earlier (deleted during sign-in)
  is reported as bad credentials. `AuthenticationServiceTest` and
  `TokenSubjectServiceTest` stub the new port methods; their assertions are
  unchanged.

## Closed

- **Summary:** the code is organized by bounded context. `directory` owns tenants,
  administrators, users, applications and access, and the admin console pages;
  `authentication` owns user and administrator sign-in and sessions; `issuance` owns
  the authorization server endpoints, tokens and signing keys; `common` keeps the
  shared technical code. Contexts meet only at inbound ports, through adapters in
  `infrastructure/out/directory`, and `ArchitectureTest` enforces it. Behaviour is
  unchanged: the 83 tests from before pass, and the running app was checked by hand.
- **Changes:**
  - Packages `tenant`, `administrator`, `user`, `application`, `access` and
    `signingkey` are gone; the code is in `directory`, `authentication` and
    `issuance`, with the domain grouped by aggregate.
  - New directory query ports (`ApplicationQuery`, `UserQuery`, `AccessQuery`,
    `TenantAdministratorQuery`) returning views; new outbound ports and adapters in
    `authentication` and `issuance` with their own domain types.
  - New inbound ports between contexts: `SignInAdministratorUseCase` (registration
    signs in) and `UserSessionGuard` (session reuse before the authorization
    endpoint). `AdminPrincipal` moved to `authentication`'s inbound ports.
  - Rules moved into the domain: `User.accessTo` in `directory`,
    `UserSession.mayBeReusedFor` in `authentication`.
  - Security chains: the user sign-in chain is `UserSignInSecurityConfiguration` in
    `authentication`; `AdminController` is split into `AdminLoginController`
    (`authentication`) and `AdminHomeController` (`directory`).
  - JPA entities use the domain enums; the persistence copies of `ClientType`,
    `Protocol` and `SigningKeyStatus` are deleted.
  - ArchUnit test dependency (`archunit-junit5` 1.4.2) and `ArchitectureTest`.
  - No change to endpoints, templates, configuration or the database schema.
  - Tests: 103, up from 83, with new unit tests for the query services and the
    domain rules.
  - Documentation: `identity.md` (new "Directory structure" section),
    `persistence.md`, `authentication.md`, the phase 03 decision, the README
    (login and registration pages), and the `package-info.java` files.
- **Deviations:**
  - The registration sign-in task was done together with the sign-in move, because
    the admin console pages could not move without it.
  - `ArchitectureTest` has two rules beyond the planned three, and its per-context
    rules accept an empty context (see the decisions).
  - `AuthenticationServiceTest`, `TokenSubjectServiceTest` and
    `TenantRegistrationServiceTest` changed beyond packages and imports: they stub
    the new ports, or expect `RegisteredAdministrator`. Their assertions did not
    change.
  - `issuance/domain` has a `client` aggregate the target layout did not list.
  - `common/domain`, an empty placeholder, was deleted: the contexts share no domain
    types.
  - `authentication`'s inbound ports take servlet types in two places
    (`SignInAdministratorUseCase`, `UserSessionGuard`).
  - Administrators signed in before this phase sign in again after a restart,
    because `AdminPrincipal` changed package.
- **Follow-ups:**
  - The admin console's user and application management grows in `directory`.
  - `RegisteredClientRepository` uses `LoadClientApplicationPort` directly; add an
    inbound query in `issuance` if rules appear there.
  - The empty placeholders `common/application/port/in`, `common/application/service`
    and `common/infrastructure/in/web` could go if they stay empty.
  - A registration check left a tenant named `phase06-check-9327` in the local
    development database.
