# Phase 02: Authentication tables

**Status:** Closed
**Started:** 2026-12-08
**Closed:** 2026-12-08

## Goal

Create the database tables that Spring Authorization Server needs to run the
OAuth 2.0 (Open Authorization) and OpenID Connect (OIDC) flows: issued
authorizations and tokens, user consents, and the keys that sign tokens. With these
in place, the authentication phase can wire up the authorization server without
schema work. The structure is described in [`docs/database.md`](../database.md).

## Scope

### In scope

- `oauth2_authorization`: authorizations in progress and the tokens issued for them
  (authorization code, access token, refresh token, OpenID Connect (OIDC) ID token,
  device and user codes).
- `oauth2_authorization_consent`: the scopes a user has consented to for each
  application.
- `signing_keys`: the keys used to sign tokens, published through the JSON Web Key
  Set (JWKS) endpoint, kept across restarts and rotations.
- Indexes for the lookups the authorization server makes (by `state`, and by each
  token or code value).
- Updating [`docs/database.md`](../database.md).

### Out of scope

- The Spring Authorization Server dependency and its configuration: added by the
  authentication phase, together with the security filter chains.
- `oauth2_registered_client`: replaced by the existing `applications` table, read
  through a custom `RegisteredClientRepository` in the authentication phase.
- Spring Session tables: sessions stay in memory while `identity` runs as a single
  instance.
- Multi-Factor Authentication (MFA), email verification, and password reset tables:
  added with the features that use them.
- Cleanup of expired authorizations (a scheduled job): added in the authentication
  phase, which owns the code that writes them.

## Tasks

- [x] Find the Spring Authorization Server version managed by Spring Boot 4.2.0 and
  take `oauth2-authorization-schema.sql` and
  `oauth2-authorization-consent-schema.sql` from that version's jar.
- [x] Create `oauth2_authorization` from that schema, adapted to PostgreSQL
  (`blob` columns become `text`, and `timestamp` columns become `timestamptz`).
- [x] Create `oauth2_authorization_consent` from that schema.
- [x] Add hash indexes on `oauth2_authorization` for `state` and every token or code
  value column.
- [x] Add an index on `oauth2_authorization (registered_client_id, principal_name)`.
- [x] Create `signing_keys`.
- [x] Include the change sets in `db.changelog-master.yaml` under a "Phase 02"
  heading.
- [x] Start the application and check that Liquibase applies the change sets, on the
  current database and on an empty one.
- [x] Check `signing_keys` constraints by hand in `psql`: two active keys and an
  unknown status must fail.
- [x] Update [`docs/database.md`](../database.md): status table, entity
  relationship diagram, and the new tables.

## Decisions

Record each decision as it is made, newest last.

### 2026-12-08: Use the standard Spring Authorization Server schema

- **Context:** Spring Authorization Server stores authorizations and consents
  through `JdbcOAuth2AuthorizationService` and
  `JdbcOAuth2AuthorizationConsentService`, which expect a fixed schema.
- **Decision:** create `oauth2_authorization` and `oauth2_authorization_consent`
  exactly as the schema files shipped with the managed version define them, with
  only the PostgreSQL adaptations the schema file documents (`blob` becomes `text`,
  and `timestamp` becomes `timestamptz`). Column names
  and types are not changed to follow this project's conventions.
- **Alternatives considered:** own tables with a custom JPA (Java Persistence API)
  `OAuth2AuthorizationService`, rejected because serializing every token type and
  attribute correctly is a lot of security-sensitive code; an in-memory or Redis
  store, rejected because tokens must survive restarts and Redis adds a runtime.
- **Consequences:** these two tables do not follow [the conventions](../database.md#conventions)
  (`VARCHAR` ids, generated constraint names). Upgrading Spring Authorization Server
  may require a change set if its schema changes.

### 2026-12-08: No foreign keys from authorization tables to `applications` or `users`

- **Context:** `registered_client_id` and `principal_name` are `VARCHAR` columns in
  the standard schema, while `applications.id` and `users.id` are Universally Unique
  Identifier (UUID) columns.
- **Decision:** no foreign keys. `registered_client_id` holds `applications.id` as
  text. When an application or user is deleted, or a user is disabled, the
  application code removes their authorizations and consents.
- **Alternatives considered:** changing the column types to `UUID` and adding foreign
  keys with `ON DELETE CASCADE`, rejected because the JDBC services bind these values
  as strings.
- **Consequences:** deleting a tenant does not cascade to these tables; the service
  that deletes tenants, applications, or users must clean them up explicitly.

### 2026-12-08: `principal_name` is the user's id, not the username

- **Context:** the authorization tables identify the user by `principal_name`, but
  usernames are only unique within a tenant. Two tenants can both have an `alice`.
- **Decision:** the authenticated principal's name, and so `principal_name`, is the
  user's `id` (the same value as the token's `sub` claim).
- **Alternatives considered:** the username, rejected because it is ambiguous across
  tenants and would let consents of one tenant's `alice` apply to another's; a
  `tenant/username` composite, rejected because usernames can change.
- **Consequences:** the authentication phase must make the `UserDetails` (or
  principal) name return the user's id. Consents and authorizations survive a
  username change.

### 2026-12-08: Hash indexes on token values

- **Context:** the JDBC authorization service looks rows up by `state` and by each
  token or code value. Without indexes every lookup scans the table. Token values
  such as JSON Web Tokens (JWTs) can exceed the size limit of a B-tree index entry.
- **Decision:** `HASH` indexes on `state` and each `*_value` column; the lookups are
  always equality comparisons.
- **Alternatives considered:** B-tree indexes, rejected because large values fail to
  insert; no indexes, rejected because lookups slow down as authorizations grow.
- **Consequences:** these indexes are PostgreSQL-specific, which is acceptable
  because PostgreSQL is the only supported database.

### 2026-12-08: Signing keys stored in the database, private keys encrypted

- **Context:** tokens are signed with a private key whose public half is published in
  the JSON Web Key Set (JWKS). A key generated at startup invalidates every token on
  restart, and keys need to be rotated.
- **Decision:** a `signing_keys` table with one row per key: `id` (Universally
  Unique Identifier (UUID)), `kid` (key id, unique), `algorithm` (e.g. `RS256`),
  `public_key`, `private_key_encrypted`, `status` (`ACTIVE`, `RETIRED`), `created_at`,
  and `retired_at`. A partial unique index allows only one `ACTIVE` key. The private
  key is encrypted by the application with a key from the environment, never stored
  in plain text. One set of keys serves all tenants, since there is a single issuer.
- **Alternatives considered:** a Java keystore file, rejected because it is another
  secret file to deploy and rotate by hand; keys per tenant, deferred until issuers
  per tenant are needed.
- **Consequences:** the authentication phase adds the encryption key to `.env.example`
  and implements the `JWKSource` and rotation on top of this table. Retired keys
  stay published until the tokens they signed have expired.

### 2026-12-08: Authorization server version and `timestamptz`

- **Context:** since Spring Security 7, Spring Authorization Server ships as
  `spring-security-oauth2-authorization-server`, versioned with Spring Security.
  Spring Boot 4.2.0 manages Spring Security 7.2.0. The schema file of that version
  asks PostgreSQL users to change `blob` to `text` and `timestamp` to `timestamptz`.
- **Decision:** take the schema from `spring-security-oauth2-authorization-server`
  7.2.0 and apply both changes.
- **Alternatives considered:** keeping `timestamp`, rejected because the schema file
  warns that instants are then not stored accurately, and because it breaks this
  project's timestamp convention.
- **Consequences:** when Spring Boot upgrades Spring Security, compare the schema
  files of the new version with these change sets.

### 2026-12-08: `retired_at` set exactly when a key is retired

- **Context:** `retired_at` is only meaningful for retired keys.
- **Decision:** the check constraint `ck_signing_keys_retired_at` requires
  `retired_at` to be set when `status` is `RETIRED` and empty when it is `ACTIVE`.
- **Alternatives considered:** leaving it to the application.
- **Consequences:** retiring a key must set both columns in the same update.

## Closed

- **Summary:** the tables Spring Authorization Server needs are in place:
  `oauth2_authorization` and `oauth2_authorization_consent` from the 7.2.0 schema,
  adapted to PostgreSQL, and `signing_keys` for persistent, rotatable signing keys.
- **Changes:**
  - 3 change sets in `src/main/resources/db/changelog/changes/`
    (`20261208-create-oauth2-authorization-table.yaml`,
    `20261208-create-oauth2-authorization-consent-table.yaml`,
    `20261208-create-signing-keys-table.yaml`), included in
    `db.changelog-master.yaml` under a "Phase 02" heading.
  - Hash indexes on `state` and the 6 token and code value columns, and a B-tree
    index on `(registered_client_id, principal_name)`.
  - [`docs/database.md`](../database.md): new "Authentication tables" section,
    status table, and change set list.
- **Verification:**
  - Applied on the phase 01 database (3 change sets) and on a new empty database
    (all 15); the application started both times.
  - In a rolled-back transaction: a second `ACTIVE` key, an unknown status, a
    `RETIRED` key without `retired_at`, an `ACTIVE` key with `retired_at`, and a
    duplicate `kid` were all rejected. Rotating keys (retire, then insert) in one
    transaction worked. A 20,000-character access token was stored and indexed, and
    a lookup by `state`, access token, or refresh token used the hash indexes.
- **Deviations:**
  - `timestamp` columns became `timestamptz`, as the 7.2.0 schema file documents;
    the plan only mentioned `blob`.
  - The `ck_signing_keys_retired_at` check constraint was added.
  - Both are recorded as decisions above.
- **Follow-ups:**
  - Authentication phase: add the authorization server dependency, a
    `RegisteredClientRepository` over `applications`, the `JWKSource` and key
    rotation over `signing_keys`, the encryption key for private keys in
    `.env.example`, and the principal name set to the user's id.
  - Remove authorizations and consents when an application, user, or tenant is
    deleted, and add a scheduled job that deletes expired authorizations.
  - Check that `JdbcOAuth2AuthorizationService` works against these tables once the
    dependency is added.
