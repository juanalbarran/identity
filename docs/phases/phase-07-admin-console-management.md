# Phase 07: Admin console management screens

**Status:** Planned
**Started:** YYYY-MM-DD
**Closed:** YYYY-MM-DD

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

- [ ] Admin console layout fragment with the navigation bar; use it on the overview
      page. Registration and login keep their current layout.
- [ ] Turn `/admin` into the overview: counts of applications and users.

### Applications

- [ ] Domain: give `Application` its rules (SSO and protocol, client type and secret,
      redirect URI checks) as methods that create and change it, with unit tests.
- [ ] Outbound ports: list by tenant, find by tenant and id, save (create and
      update, with redirect URIs), and `existsByClientId` / `existsByTenantIdAndName`;
      persistence adapter, translating violations of `uq_applications_client_id` and
      the per-tenant name constraint into domain exceptions, as phase 05 does for
      registration.
- [ ] Secret generation: a random secret of at least 256 bits, URL-safe Base64,
      hashed with the existing `PasswordHasher` before it is stored, and returned
      only by the create and regenerate use cases.
- [ ] Inbound ports and services: `ApplicationManagementQuery` (list, details) and
      use cases to create, update and regenerate the secret, each taking the
      administrator's tenant id.
- [ ] Pages: list, new, details, edit, regenerate secret, and a "copy it now" page
      that shows the secret once and is never cached (`Cache-Control: no-store`).
- [ ] Check that a client created here completes the authorization code flow with
      Proof Key for Code Exchange (PKCE), and that an edited redirect URI takes effect
      at once (`ApplicationRegisteredClientRepository` reads the database on every
      request).

### Users

- [ ] Domain: create a `User` with normalized username and email, enable, disable,
      change password; unit tests.
- [ ] Outbound ports: list a page by tenant, find by tenant and id, count, save;
      persistence adapter with the per-tenant username and email constraints
      translated into domain exceptions.
- [ ] Inbound ports and services: `UserManagementQuery` (page, details) and use cases
      to create, update the email, enable or disable, and set the password.
- [ ] Pages: list with paging, new, details, edit, set password.

### Access grants

- [ ] Outbound port: grant and revoke access, and list the user's granted
      application ids; adapter over `user_application_access`.
- [ ] Use case to grant or revoke, checking that the user and the application both
      belong to the administrator's tenant.
- [ ] User page: one row per application of the tenant, with its access state and a
      grant or revoke button.

### Checks

- [ ] Tenant isolation tests: for each page and each `POST`, an id of another
      tenant answers `404 Not Found` and changes nothing.
- [ ] Find out whether a refresh token still works for a user who was disabled or
      lost access after it was issued; record the result as a decision, and if it
      does, either fix it here or list it as a follow-up.
- [ ] Check in the running app: register a tenant, create an application and a
      user, grant access, sign in through the application, then disable the user and
      see sign-in refused.
- [ ] `ArchitectureTest` still passes; everything new lives in `directory`.

### Documentation

- [ ] README: the new admin console pages, and how to try a sign-in with an
      application created in the console instead of the demo data.
- [ ] `docs/identity.md` (admin console section), `docs/persistence.md` if the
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

## Closed

Fill in when the phase is complete.

- **Summary:**
- **Changes:**
- **Deviations:**
- **Follow-ups:**
  - Phase 08: roles, permissions, role assignment, and service-to-service
    authentication.
  - Deleting applications and users, with cleanup of authorizations and consents.
