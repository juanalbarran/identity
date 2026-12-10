# Phase 07: Admin console management screens

**Status:** Closed
**Started:** 2026-12-10
**Closed:** 2026-12-10

## Goal

Let a tenant's administrators manage their own applications, users and access grants
in the admin console, so that a tenant who signs up at `/admin/register` can register
an application and let its users sign in without anyone touching the database. Today
`/admin` only shows the tenant's name, and this data exists only as development data.

Builds on [phase 06](phase-06-bounded-contexts.md): all the work is in the
`directory` context, which already owns the admin console pages and these tables.

## Scope

### In scope

- **Admin console layout:** a shared navigation bar (Applications, Users, the
  signed-in administrator, Sign out) used by every admin console page. `/admin`
  becomes an overview with counts and links.
- **Applications:**
  - list the tenant's applications;
  - create one: name, client id, client type (`PUBLIC` or `CONFIDENTIAL`), protocol
    (`OAUTH2` or `OIDC`), Single Sign-On (SSO), redirect URIs and post-logout
    redirect URIs;
  - view and edit it;
  - for a confidential client, generate the client secret on the server, show it
    once, and let the administrator regenerate it.
- **Users:**
  - list the tenant's users, a page at a time;
  - create one: username, optional email, initial password typed by the
    administrator (see [Decisions](#decisions));
  - edit the email, enable or disable the user, and set a new password.
- **Access grants:** on a user's page, grant or revoke access to each of the
  tenant's applications. Revoking also removes the user's roles in that application
  (the schema cascades it).
- **Tenant isolation:** every query and command is scoped to the signed-in
  administrator's tenant (`AdminPrincipal.tenantId`). An id from another tenant
  answers `404 Not Found`, the same as an unknown id.
- **Tests** of the domain rules, the use cases, the adapters and the pages, including
  cross-tenant access.

### Out of scope

- **Roles, permissions and role assignment:** planned for phase 08, together with
  service-to-service authentication.
- **Service-to-service authentication:** the `service_to_service_enabled` flag and
  `application_calls`. New applications keep the flag `false`, and the form does not
  show it.
- **Deleting applications or users:** users are disabled instead. Deleting needs
  cleanup of the Spring Authorization Server authorizations and consents, which have
  no foreign keys (see [`database.md`](../database.md#oauth2_authorization-and-oauth2_authorization_consent)).
  Applications have no `enabled` column, so they cannot be switched off either in
  this phase.
- **Inviting more administrators** and managing administrators.
- **Email:** verification, invitations and password reset by email. `email_verified`
  stays `false` for users created here.
- **Per-application token and consent settings** and scopes: the schema gaps from
  phase 03.
- **Revoking tokens that were already issued** when a user is disabled or loses
  access: they stay valid until they expire (see the task that checks refresh tokens).
- **Database changes:** none are expected. If one turns out to be needed, it is a
  new change set and a decision here.

## Pages

| Page | URL | Notes |
|---|---|---|
| Overview | `GET /admin` | counts of applications and users, links |
| Applications | `GET /admin/applications` | |
| New application | `GET`, `POST /admin/applications/new` | |
| Application | `GET /admin/applications/{id}` | settings and redirect URIs |
| Edit application | `GET`, `POST /admin/applications/{id}/edit` | |
| Regenerate secret | `POST /admin/applications/{id}/secret` | confidential clients only |
| Users | `GET /admin/users?page=N` | |
| New user | `GET`, `POST /admin/users/new` | |
| User | `GET /admin/users/{id}` | details and access grants |
| Edit user | `GET`, `POST /admin/users/{id}/edit` | email |
| Enable / disable | `POST /admin/users/{id}/enabled` | |
| Set password | `GET`, `POST /admin/users/{id}/password` | |
| Grant / revoke access | `POST /admin/users/{id}/access/{applicationId}` | grant or revoke, by a form field |

Every form posts and then redirects (Post/Redirect/Get), with a flash message on
success. The admin console's Cross-Site Request Forgery (CSRF) protection from phase
04 covers every `POST`.

## Rules

Domain rules, in the `directory` domain where they belong to one aggregate:

- **Application:**
  - Single Sign-On (SSO) requires OpenID Connect (OIDC); switching the protocol to
    OAuth 2.0 (Open Authorization) is refused while SSO is on.
  - A confidential client has a secret and a public client has none: switching to
    public drops the secret; switching to confidential generates one, shown once.
  - At least one redirect URI.
  - Redirect URIs are absolute, without a fragment or wildcards, and use `https`,
    except `http` on a loopback address (`127.0.0.1`, `[::1]`, `localhost`) for
    development.
  - Name unique within the tenant; client id unique across all tenants, made of
    lowercase letters, digits, dots, hyphens and underscores.
- **User:**
  - Username unique within the tenant, with the registration rules for usernames;
    email optional, unique within the tenant when given.
  - Passwords follow the registration rules (12 to 72 bytes).
  - Disabling a user keeps their access grants; `User.accessTo` already refuses a
    disabled user at sign-in, at session reuse and when issuing tokens.
- **Access:** an application can only be granted to a user of the same tenant (the
  schema enforces it too).

The database check constraints stay as a safety net; the forms report the rules
before they are reached.

## Tasks

### Layout

- [x] Admin console layout fragment with the navigation bar; use it on the overview
      page. Registration and login keep their current layout.
- [x] Turn `/admin` into the overview: counts of applications and users.

### Applications

- [x] Domain: give `Application` its rules (SSO and protocol, client type and secret,
      redirect URI checks) as methods that create and change it, with unit tests.
- [x] Outbound ports: list by tenant, find by tenant and id, save (create and
      update, with redirect URIs), and `existsByClientId` / `existsByTenantIdAndName`;
      persistence adapter, translating violations of `uq_applications_client_id` and
      the per-tenant name constraint into domain exceptions, as phase 05 does for
      registration. The services find by id and compare the tenant, and use the
      existing `findByClientId` and a new `findByTenantIdAndName` instead of `exists`
      methods, because an update must ignore the application's own name.
- [x] Secret generation: a random secret of at least 256 bits, URL-safe Base64,
      hashed with the existing `PasswordHasher` before it is stored, and returned
      only by the create and regenerate use cases.
- [x] Inbound ports and services: `ApplicationManagementQuery` (list, details) and
      use cases to create, update and regenerate the secret, each taking the
      administrator's tenant id.
- [x] Pages: list, new, details, edit, regenerate secret, and a "copy it now" page
      that shows the secret once and is never cached (`Cache-Control: no-store`).
      The secret is shown once on the application's page instead of a page of its
      own (see [Showing the secret once](#2026-12-10-showing-the-secret-once)).
- [x] Check that a client created here completes the authorization code flow with
      Proof Key for Code Exchange (PKCE), and that an edited redirect URI takes effect
      at once (`ApplicationRegisteredClientRepository` reads the database on every
      request). Both covered by `AdminConsoleOnboardingIntegrationTest`.

### Users

- [x] Domain: create a `User` with normalized username and email, enable, disable,
      change password; unit tests.
- [x] Outbound ports: list a page by tenant, find by tenant and id, count, save;
      persistence adapter with the per-tenant username and email constraints
      translated into domain exceptions.
- [x] Inbound ports and services: `UserManagementQuery` (page, details) and use cases
      to create, update the email, enable or disable, and set the password.
- [x] Pages: list with paging, new, details, edit, set password.

### Access grants

- [x] Outbound port: grant and revoke access, and list the user's granted
      application ids; adapter over `user_application_access`.
- [x] Use case to grant or revoke, checking that the user and the application both
      belong to the administrator's tenant.
- [x] User page: one row per application of the tenant, with its access state and a
      grant or revoke button.

### Checks

- [x] Tenant isolation tests: for each page and each `POST`, an id of another
      tenant answers `404 Not Found` and changes nothing.
- [x] Find out whether a refresh token still works for a user who was disabled or
      lost access after it was issued; record the result as a decision, and if it
      does, either fix it here or list it as a follow-up. It does not (see
      [Refresh tokens](#2026-12-10-refresh-tokens-of-disabled-users)).
- [x] Check in the running app: register a tenant, create an application and a
      user, grant access, sign in through the application, then disable the user and
      see sign-in refused. Checked on 2026-12-10 with `curl` against a second instance
      on port 8083 and the local database: the secret is shown once, the login page
      names the application, the access token carries `sub`, `tenant_id`,
      `preferred_username` and an empty `permissions`, the refresh token answers
      `invalid_grant` after disabling, sign-in is refused, and an unknown id answers
      404. The check tenant and its authorizations were deleted afterwards.
- [x] `ArchitectureTest` still passes; everything new lives in `directory`.

### Documentation

- [x] README: the new admin console pages, and how to try a sign-in with an
      application created in the console instead of the demo data.
- [x] `docs/identity.md` (admin console section), `docs/persistence.md` if the
      adapters change, and this document's decisions.

## Decisions

Record each decision as it is made, newest last.

### 2026-12-10: Applications, users and access first

- **Context:** the admin console has to cover applications, users, access grants,
  roles, permissions, service-to-service calls and more administrators.
- **Decision:** this phase covers applications, users and access grants: enough for
  a tenant to register an application and let its users sign in. Roles and
  permissions, together with service-to-service authentication, are planned as
  phase 08.
- **Alternatives considered:**
  - Everything in one phase: rejected as too large to review and check by hand.
  - Applications only: rejected, because an application without users cannot be
    tried out.
- **Consequences:** tokens of users created here carry an empty `permissions` claim
  until phase 08.

### 2026-12-10: The administrator sets a user's password

- **Context:** there is no email delivery, so a user created in the console cannot
  receive an invitation or choose their own password.
- **Decision:** the administrator types the initial password, and can set a new one
  later. The registration password rules apply.
- **Alternatives considered:** a generated password shown once to the administrator:
  rejected for now; it adds a one-time page for something email invitations will
  replace.
- **Consequences:** the administrator knows the user's password until the user can
  change it themselves, which needs a later phase (self-service or email).

### 2026-12-10: Disable, do not delete

- **Context:** deleting an application or a user must also delete their Spring
  Authorization Server authorizations and consents, which have no foreign keys and
  belong to `issuance`.
- **Decision:** no deletes in this phase. Users are enabled or disabled; applications
  cannot be removed or switched off yet.
- **Alternatives considered:** deleting with cleanup through a new `issuance`
  inbound port: rejected for now, as it is its own piece of work with its own tests.
- **Consequences:** a mistaken application stays until deletion exists; listed as a
  follow-up.

### 2026-12-10: Plain forms first, htmx when a page needs it

- **Context:** the stack names htmx for interactivity, but it is not added yet, and
  these pages are mostly lists and forms.
- **Decision:** build the pages as plain forms with Post/Redirect/Get. Redirect URIs
  are entered one per line in a text area. Add the htmx WebJar only if a page in this
  phase clearly needs it, and record that here.
- **Alternatives considered:** htmx from the start for inline toggles and adding
  redirect URI rows: rejected until a page needs it, to keep the first screens
  simple.
- **Consequences:** grant and revoke reload the user page.

### 2026-12-10: Redirect URI rules

- **Context:** the authorization server compares redirect URIs exactly, and a loose
  redirect URI lets an attacker receive authorization codes.
- **Decision:** a redirect URI, or post-logout redirect URI, is absolute, has a host,
  no fragment and no wildcard, and uses `https`; `http` is allowed only on
  `127.0.0.1`, `[::1]` and `localhost`, for development. The rule is
  `RedirectUriRule` in the `directory` domain; the commands report every URI that
  breaks it, and `ApplicationSettings` refuses them again. URIs are entered one per
  line.
- **Alternatives considered:** custom schemes for mobile apps (such as
  `com.example.app:/callback`): refused for now, as no mobile application is planned;
  they can be allowed later with their own rule.
- **Consequences:** a URI already in the database that breaks the rule (none do
  today) shows on the edit page and must be fixed before saving.

### 2026-12-10: The client id is chosen once

- **Context:** applications send the client id in every request, and the plan left
  open whether `identity` generates it.
- **Decision:** the administrator types the client id when registering the
  application, with the username rules (lowercase letters, digits, dots, hyphens and
  underscores, 3 to 100 characters), unique across all tenants. It is trimmed but
  not lowercased, since clients send it as it is. It cannot be changed afterwards.
- **Alternatives considered:** a generated client id: rejected, as a readable id
  (`notes-web`) is easier to configure and to find in logs. Editable client ids:
  rejected, as every deployed client would break.
- **Consequences:** a typo in a client id means registering the application again,
  until applications can be deleted.

### 2026-12-10: Showing the secret once

- **Context:** a confidential client's secret is generated by the server and stored
  only as a bcrypt hash, so the administrator must see it once and never again.
- **Decision:** the use cases return the plain secret next to the application
  (`ApplicationWithSecret`), and the controller passes it to the application's page
  as a flash attribute, after the redirect. The page shows it in a warning box once;
  a reload does not. Spring Security already sends `Cache-Control: no-cache,
  no-store` on every admin console page, so no header was added.
- **Alternatives considered:** rendering the secret in the response to the `POST`:
  rejected, as reloading would resubmit the form. A separate "copy it now" page:
  rejected as a page with nothing else on it; the application's page shows the
  secret in context.
- **Consequences:** the secret sits in the administrator's server-side session
  between the redirect and the next request.

### 2026-12-10: The admin console reads the directory's domain records

- **Context:** the other contexts read the directory through views, so its domain
  stays private to it. The admin console pages are part of the directory itself.
- **Decision:** the management ports return the domain records (`Application`,
  `User`) to the directory's own web adapter, instead of new views. The templates
  never show a hash.
- **Alternatives considered:** views for the admin console too: rejected as copies
  of the records with nothing removed but the hashes.
- **Consequences:** the admin console's pages change with the domain records.

### 2026-12-10: One answer for missing and foreign ids

- **Context:** an administrator must learn nothing about other tenants.
- **Decision:** the services look an application or user up by id and compare its
  tenant with the administrator's; a mismatch is treated as not found. The commands
  throw `NotFoundInTenantException`. `AdminConsoleAdvice`, which covers only the
  management controllers, turns it, and a malformed id, into the 404 error page.
- **Alternatives considered:** lookups by tenant and id in the adapters: rejected for
  now, as the comparison is one line in the services and the ports stay smaller.
- **Consequences:** an unknown id, a malformed id and an id of another tenant all
  answer 404 Not Found.

### 2026-12-10: Refresh tokens of disabled users

- **Context:** the plan asked whether a refresh token still gives new tokens to a user
  who was disabled or lost access after it was issued.
- **Decision:** nothing to fix. `TokenClaimsCustomizer` asks `TokenSubjectQuery`
  for the user on every token it issues, including through a refresh token, and
  answers `invalid_grant` when the user may no longer use the application.
  `AdminConsoleOnboardingIntegrationTest` now covers both cases.
- **Consequences:** an access token issued before the change stays valid until it
  expires (15 minutes by default).

### 2026-12-10: Shared password rule and an in-memory directory for tests

- **Context:** users need the registration's password rule, and the new port methods
  broke three service tests that stubbed the ports with anonymous classes.
- **Decision:**
  - The 12 to 72 byte rule moves to `PasswordRule` in the directory's
    `application/port/in`, used by registration and by the user commands.
  - `InMemoryDirectory`, a test fake with the database's unique constraints and
    tenant checks, implements the application, user and access ports for every
    directory service test. `AccessQueryServiceTest`, `ApplicationQueryServiceTest`
    and `UserQueryServiceTest` use it; their assertions are unchanged.
- **Consequences:** a new port method needs one change in the fake instead of one
  in every stub. Templates call an application `app`, because `application` is a
  name Thymeleaf reserves for the servlet context.

## Closed

- **Summary:** a tenant can set itself up entirely through the admin console:
  register applications, create users and grant them access. Every page is limited
  to the administrator's own tenant. The application and user rules live in the
  `directory` domain, and an end-to-end test signs a user in through an application
  created in the console. No database change was needed.
- **Changes:**
  - Pages: overview at `/admin`, `/admin/applications` (list, new, show, edit,
    regenerate secret) and `/admin/users` (list with paging, new, show with access
    grants, edit, enable or disable, set password), with a shared navigation bar
    (`fragments/admin.html`).
  - Domain: `ApplicationSettings`, `RedirectUriRule`, `ClientSecret`, and
    `Application.register`, `reconfigure` and `withNewSecret`; `User.create`,
    `withEmail`, `withPasswordHash` and `withEnabled`; conflict exceptions for
    applications and users.
  - Ports and services: `ApplicationManagementQuery`, `ManageApplicationsUseCase`,
    `UserManagementQuery`, `ManageUsersUseCase` and `ManageAccessUseCase`, with
    `ApplicationManagementService` and `UserManagementService`; new outbound ports
    `SaveApplicationPort`, `SaveUserPort` and `SaveAccessPort`, and new methods on
    the load ports.
  - Adapters: create and update for applications and users, translating the unique
    constraints into domain exceptions; grant and revoke for access.
  - `PasswordRule`, shared by registration and the user commands.
  - Tests: 192, up from 103, including tenant isolation and
    `AdminConsoleOnboardingIntegrationTest`.
  - Documentation: README, `identity.md` ("Pages available today"),
    `persistence.md` and `authentication.md`.
- **Deviations:**
  - The client secret is shown on the application's page through a flash
    attribute, not on a page of its own (see
    [Showing the secret once](#2026-12-10-showing-the-secret-once)).
  - The services find by id and compare the tenant instead of using new
    `existsBy...` and find-by-tenant-and-id port methods.
  - Three existing service tests now use `InMemoryDirectory` instead of their own
    stubs; their assertions did not change.
  - No htmx was needed.
- **Follow-ups:**
  - Phase 08: roles, permissions, role assignment, and service-to-service
    authentication.
  - Deleting applications and users, with cleanup of authorizations and consents.
  - More administrators per tenant, and email (verification, invitations, password
    reset), so users can choose their own password.
  - Custom redirect URI schemes for mobile apps, if one is planned.
  - The application list loads each application's redirect URIs separately; fine at
    today's sizes, worth a fetch join if tenants get many applications.
