# Phase 01: Database schema

**Status:** Closed
**Started:** 2026-12-08
**Closed:** 2026-12-08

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

- [x] Add `updated_at` to `tenants`.
- [x] Create `tenant_administrators`.
- [x] Create `applications`, with its check constraints (Single Sign-On (SSO)
  requires OpenID Connect (OIDC); service-to-service requires a confidential client;
  public clients have no secret).
- [x] Create `application_redirect_uris`.
- [x] Create `application_calls`.
- [x] Create `users`.
- [x] Create `user_application_access`.
- [x] Create `permissions`.
- [x] Create `roles`.
- [x] Create `role_permissions`.
- [x] Create `user_roles`.
- [x] Include every new change set in `db.changelog-master.yaml`, in dependency
  order.
- [x] Start the application and check that Liquibase applies all change sets.
- [x] Check the constraints by hand in `psql`: cross-tenant links, an application
  calling itself, Single Sign-On (SSO) on an OAuth 2.0 (Open Authorization)
  application, and a role assigned without application access must all fail.
- [x] Update [`docs/database.md`](../database.md) if the implementation differs from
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

### 2026-12-08: Check constraints through `sql` changes

- **Context:** the open-source edition of Liquibase has no `addCheckConstraint`
  change type.
- **Decision:** check constraints are added with a `sql` change containing an
  `ALTER TABLE ... ADD CONSTRAINT ... CHECK (...)` statement, in the same change set
  as the table.
- **Alternatives considered:** Liquibase Pro, rejected for cost; enforcing the rules
  only in application code, rejected for the same reason as tenant isolation.
- **Consequences:** those statements are PostgreSQL-specific, which is acceptable
  because PostgreSQL is the only supported database.

### 2026-12-08: Explicit constraint names and foreign key indexes

- **Context:** PostgreSQL generates constraint names when none is given, and does
  not index referencing columns.
- **Decision:** every constraint and index is named with a `pk_`, `fk_`, `uq_`,
  `ck_`, or `ix_` prefix. Foreign keys not already covered by a primary key or
  unique constraint get an `ix_` index (`tenant_administrators.tenant_id`,
  `application_calls.target_application_id`, `user_application_access.application_id`,
  `role_permissions.permission_id`, `user_roles.role_id`).
- **Alternatives considered:** generated names, rejected because they make error
  messages and later change sets harder to write.
- **Consequences:** constraint violation errors name the rule that was broken, which
  the application can map to user-facing messages.

## Closed

- **Summary:** the core schema is in place: 10 new tables and an `updated_at` column
  on `tenants`, with tenant and application isolation enforced by composite foreign
  keys and the configuration rules enforced by check constraints.
- **Changes:**
  - 11 change sets in `src/main/resources/db/changelog/changes/`, all dated
    `20261208`, included in `db.changelog-master.yaml` under a "Phase 01" heading.
  - [`docs/database.md`](../database.md): constraint naming, foreign key indexes,
    and the list of change set files.
- **Verification:**
  - Applied on the phase 00 database (11 change sets) and on a new empty database
    (all 12); the application started both times.
  - In a rolled-back transaction, valid rows were accepted and each of these was
    rejected: cross-tenant application access, cross-tenant and self service calls,
    Single Sign-On (SSO) on an OAuth 2.0 (Open Authorization) application,
    service-to-service on a public client, a public client with a secret, a
    duplicate `client_id` across tenants, a role without application access, a role
    or permission of another application, a duplicate username within a tenant, and
    an unknown redirect type. Revoking access removed the user's roles, and deleting
    a tenant removed everything it owned.
- **Deviations:**
  - Explicit `ix_` indexes on foreign keys and the constraint naming convention were
    not in the original plan; both are recorded as decisions above.
- **Follow-ups:**
  - Turn the manual constraint checks into automated tests (Testcontainers with
    PostgreSQL), together with the ArchUnit test proposed in phase 00.
  - Java Persistence API (JPA) entities for these tables, added by the feature
    phases.
  - Spring Authorization Server, Multi-Factor Authentication (MFA), and token tables
    in the authentication phase.
