# Phase 01: Database schema

**Status:** Planned
**Started:** —
**Closed:** —

## Goal

Create the database tables for the core domain model (tenant administrators,
applications, users, application access, roles, and permissions) with Liquibase, so
the following phases can build features on a complete, tenant-isolated schema. The
structure is described in [`docs/database.md`](../database.md).

## Scope

### In scope

- Liquibase change sets for every table listed as "Phase 01" in
  [`docs/database.md`](../database.md).
- An `updated_at` column on the existing `tenants` table.
- Primary keys, foreign keys, unique constraints, check constraints, and the
  indexes the foreign keys need.
- Verifying the change sets apply cleanly on an empty database and on the database
  left by phase 00.

### Out of scope

- Java Persistence API (JPA) entities, repositories, and any feature code: added by
  the phases that implement each feature.
- Spring Authorization Server tables (`oauth2_authorization`,
  `oauth2_authorization_consent`): added with the authentication phase.
- Multi-Factor Authentication (MFA), email verification, and password reset tables.
- Seed data.

## Tasks

- [ ] Add `updated_at` to `tenants`.
- [ ] Create `tenant_administrators`.
- [ ] Create `applications`, with its check constraints (Single Sign-On (SSO)
  requires OpenID Connect (OIDC); service-to-service requires a confidential client;
  public clients have no secret).
- [ ] Create `application_redirect_uris`.
- [ ] Create `application_calls`.
- [ ] Create `users`.
- [ ] Create `user_application_access`.
- [ ] Create `permissions`.
- [ ] Create `roles`.
- [ ] Create `role_permissions`.
- [ ] Create `user_roles`.
- [ ] Include every new change set in `db.changelog-master.yaml`, in dependency
  order.
- [ ] Start the application and check that Liquibase applies all change sets.
- [ ] Check the constraints by hand in `psql`: cross-tenant links, an application
  calling itself, Single Sign-On (SSO) on an OAuth 2.0 (Open Authorization)
  application, and a role assigned without application access must all fail.
- [ ] Update [`docs/database.md`](../database.md) if the implementation differs from
  the design.

## Decisions

Record each decision as it is made, newest last.

### 2026-12-08: Tenant administrators are a separate table

- **Context:** tenants sign in to the admin console. Their accounts could live in
  `users` or in their own table.
- **Decision:** a `tenant_administrators` table, separate from `users`. Each
  administrator belongs to one tenant, and usernames are unique across all tenants
  because the admin console has a single sign-in page.
- **Alternatives considered:** an admin flag on `users`, rejected because it mixes
  the people who manage a tenant with the end users of its applications; a built-in
  "admin console" application per tenant with an admin role, rejected as more
  complex than needed for now.
- **Consequences:** the admin console authenticates against a different table than
  the OAuth 2.0 (Open Authorization) / OpenID Connect (OIDC) sign-in pages. One
  person managing several tenants needs one administrator account per tenant.

### 2026-12-08: Users sign in with a username

- **Context:** users need a sign-in identifier, unique within their tenant.
- **Decision:** a `username`, unique per tenant. `email` is optional, also unique
  per tenant when present. Both are stored in lowercase.
- **Alternatives considered:** email as the sign-in identifier; allowing either
  username or email.
- **Consequences:** the sign-in page must know the tenant before looking up the
  user; it resolves it from the `client_id` of the application that started the
  flow. The token's `sub` is the user's `id`, never the username.

### 2026-12-08: `client_id` is globally unique

- **Context:** OAuth 2.0 (Open Authorization) requests identify the client by
  `client_id` only, with no tenant.
- **Decision:** `applications.client_id` is unique across all tenants, and the tenant
  is derived from it.
- **Alternatives considered:** unique per tenant with the tenant in the URL (issuer
  per tenant), deferred: it can be added later without changing this column.
- **Consequences:** generated client ids must be collision-free (e.g. random).

### 2026-12-08: Tenant isolation enforced by composite foreign keys

- **Context:** rows of different tenants must never be linked (a user of tenant A
  granted access to an application of tenant B).
- **Decision:** parent tables expose `UNIQUE (tenant_id, id)`, and link tables carry
  `tenant_id` and reference that pair. Application-scoped tables use the same pattern
  with `(application_id, id)`. `user_roles` references `user_application_access`, so
  roles require access and are removed when access is revoked.
- **Alternatives considered:** checking tenants only in application code, rejected
  because one missed check leaks data across tenants; PostgreSQL row-level security,
  deferred as heavier than needed at this stage.
- **Consequences:** link tables have a redundant `tenant_id` or `application_id`
  column, which the application must fill in.

### 2026-12-08: Enumerated values as `VARCHAR` with `CHECK`

- **Context:** `client_type`, `protocol`, and redirect `type` have a fixed set of
  values.
- **Decision:** `VARCHAR` columns with `CHECK` constraints.
- **Alternatives considered:** PostgreSQL enum types, rejected because changing them
  is awkward in migrations and they map less directly to Java Persistence API (JPA)
  `@Enumerated(EnumType.STRING)`.
- **Consequences:** adding a value means replacing the check constraint in a new
  change set.

### 2026-12-08: Spring Authorization Server, Multi-Factor Authentication (MFA), and token tables deferred

- **Context:** the authorization server stores issued tokens and consents in its own
  tables, and sign-in will eventually need Multi-Factor Authentication (MFA) and
  verification / reset tokens.
- **Decision:** none of these tables are created in this phase.
- **Alternatives considered:** creating the standard Spring Authorization Server
  schema now, rejected because its exact shape depends on decisions made in the
  authentication phase.
- **Consequences:** the authentication phase adds those change sets.

## Closed

Fill in when the phase is complete.

- **Summary:** what was delivered.
- **Changes:** main modules, endpoints, migrations, or configuration affected.
- **Deviations:** anything that differed from the original goal or scope, and why.
- **Follow-ups:** work deferred to later phases.
