# Phase 03: JPA persistence

**Status:** Closed
**Started:** 2026-12-08
**Closed:** 2026-12-08

## Goal

Map the tables created in phases 01 and 02 to Java Persistence API (JPA) entities and
Spring Data repositories, in the `infrastructure/out/persistence` package of each
feature, and prove with automated tests against a real PostgreSQL that the mapping
matches the Liquibase schema. Feature phases can then build domain models, ports,
and adapters on top of a working persistence layer.

## Scope

### In scope

- The feature packages that own the tables (see
  [Feature packages](#2026-12-08-feature-packages)).
- One JPA entity per table owned by `identity`, with its relationships, Java enums
  for enumerated columns, and creation / update timestamps.
- One Spring Data repository per aggregate root, with the query methods the
  upcoming features need (listed under [Tasks](#tasks)).
- Testcontainers with PostgreSQL for tests: a test that starts the persistence layer
  with Liquibase and `ddl-auto: validate`, and repository tests.
- Automated versions of the constraint checks done by hand in phases 01 and 02.

### Out of scope

- Domain models, outbound port interfaces, mappers, and the adapter classes that
  implement the ports: added by each feature phase, which knows what its use cases
  need.
- `oauth2_authorization` and `oauth2_authorization_consent`: they are read and
  written by Spring Authorization Server's JDBC services, so they get no entities.
- Any change to the schema. If the mapping reveals a schema problem, it is fixed with
  a new change set and recorded as a deviation.
- Spring Security, the authorization server, and web code.

## Tasks

### Setup

- [x] Add the test dependencies: `spring-boot-testcontainers`,
  `testcontainers-postgresql`, and `testcontainers-junit-jupiter` (versions managed
  by Spring Boot 4.2.0).
- [x] Add a shared `@TestConfiguration` with a `@ServiceConnection` PostgreSQL
  container, reused by every persistence test.
- [x] Create the feature packages, each with a `package-info.java` describing it.

### Entities

- [x] `tenant`: `TenantEntity` (`tenants`).
- [x] `administrator`: `TenantAdministratorEntity` (`tenant_administrators`).
- [x] `application`: `ApplicationEntity` (`applications`), with its redirect
  Uniform Resource Identifiers (URIs) as an `@ElementCollection` of a
  `RedirectUri` embeddable (`application_redirect_uris`); `ApplicationCallEntity`
  (`application_calls`); enums `ClientType`, `Protocol`, `RedirectUriType`.
- [x] `user`: `UserEntity` (`users`).
- [x] `access`: `UserApplicationAccessEntity` (`user_application_access`),
  `PermissionEntity` (`permissions`), `RoleEntity` (`roles`),
  `RolePermissionEntity` (`role_permissions`), `UserRoleEntity` (`user_roles`).
- [x] `signingkey`: `SigningKeyEntity` (`signing_keys`), enum `SigningKeyStatus`.

### Repositories

- [x] `TenantJpaRepository`: `findByName`.
- [x] `TenantAdministratorJpaRepository`: `findByUsername`.
- [x] `ApplicationJpaRepository`: `findByClientId`, `findByTenantIdAndName`,
  `findAllByTenantId`.
- [x] `ApplicationCallJpaRepository`: `findAllByIdCallerApplicationId`; whether a
  call is allowed is `existsById`.
- [x] `UserJpaRepository`: `findByTenantIdAndUsername`, `findByTenantIdAndEmail`,
  `findAllByTenantId`.
- [x] `UserApplicationAccessJpaRepository`: `findAllByIdUserId`,
  `findAllByIdApplicationId`; whether a user has access is `existsById`.
- [x] `PermissionJpaRepository`, `RoleJpaRepository`: `findAllByApplicationId`,
  `findByApplicationIdAndName`.
- [x] `RolePermissionJpaRepository`: `findAllByIdRoleId`.
- [x] `UserRoleJpaRepository`: `findAllByIdUserIdAndApplicationId`.
- [x] A query returning the permission names a user holds in an application, through
  their roles (used for token claims).
- [x] `SigningKeyJpaRepository`: `findActive`, `findAllByStatusIn`.

### Tests

- [x] Schema validation: the application context starts against a Liquibase-migrated
  container with `ddl-auto: validate`.
- [x] Repository tests: save and read back each entity, and each query method above.
- [x] Constraint tests, ported from the manual checks of phases 01 and 02:
  cross-tenant links, self calls, the application configuration rules, roles without
  access, duplicate usernames and `client_id`, single active signing key, and the
  cascades on revoking access and deleting a tenant.
- [x] Run the full test suite with `./mvnw test`.

### Documentation

- [x] Document the persistence conventions and the table to entity map in a new
  [`docs/persistence.md`](../persistence.md), linked from the README and
  `docs/database.md`.

## Decisions

Record each decision as it is made, newest last.

### 2026-12-08: Persistence layer only

- **Context:** in the hexagonal layout, an outbound adapter implements a port using
  domain models. No feature has domain models or ports yet.
- **Decision:** this phase delivers only `infrastructure/out/persistence`: entities,
  embeddables, enums, and Spring Data repositories. Domain models, ports, mappers,
  and adapters come with each feature phase.
- **Alternatives considered:** building the whole outbound side now, rejected because
  the ports should be shaped by the use cases that call them, which do not exist yet.
- **Consequences:** repositories are public for now, so the feature phases' adapters
  can use them; they become package-private once each feature's adapter lives in the
  same package. Entity enums may later move to, or be mapped from, domain enums.

### 2026-12-08: Feature packages

- **Context:** the hexagonal layout groups code by feature first. The tables need an
  owning feature each.
- **Decision:** six features under `com.jarsolutions.identity`:

  | Feature | Tables |
  |---|---|
  | `tenant` | `tenants` |
  | `administrator` | `tenant_administrators` |
  | `application` | `applications`, `application_redirect_uris`, `application_calls` |
  | `user` | `users` |
  | `access` | `user_application_access`, `permissions`, `roles`, `role_permissions`, `user_roles` |
  | `signingkey` | `signing_keys` |

- **Alternatives considered:** three larger features (`tenant` with administrators,
  `application` with roles and permissions, `user` with access), rejected because
  roles and permissions are managed separately from both applications and users.
  `authorization` as the name for `access`, rejected to avoid confusion with OAuth 2.0
  (Open Authorization) authorizations.
- **Consequences:** each feature phase works mostly inside one package.
- **Superseded** by [phase 06](phase-06-bounded-contexts.md#2026-12-08-bounded-contexts-instead-of-table-packages):
  the code is now organized by bounded context (`directory`, `authentication`,
  `issuance`). The tables above belong to `directory`, except `signing_keys`, which
  belongs to `issuance`.

### 2026-12-08: Reference other aggregates by id, not by association

- **Context:** the schema links tables through composite foreign keys that share a
  column (`tenant_id` or `application_id`). JPA cannot map two `@ManyToOne`
  associations that share a column without making one of them read-only, and
  associations across features would couple the feature packages.
- **Decision:** entities hold the ids of other aggregates as plain `UUID` fields
  (`tenantId`, `applicationId`, `userId`, ...) and never `@ManyToOne` across
  aggregates. Within an aggregate, the only association is
  `ApplicationEntity.redirectUris`, an `@ElementCollection` loaded lazily.
- **Alternatives considered:** a full object graph with `@ManyToOne` / `@OneToMany`
  everywhere, rejected for the shared-column problem, the risk of loading large
  graphs, and the coupling between features.
- **Consequences:** queries that cross tables are written as repository queries (Java
  Persistence Query Language (JPQL) or SQL), not navigated. The database's foreign
  keys stay the guarantee of integrity; the adapters must fill the redundant
  `tenant_id` and `application_id` columns.

### 2026-12-08: Link tables as entities with embedded ids

- **Context:** `role_permissions`, `user_roles`, `user_application_access`, and
  `application_calls` have composite primary keys and extra columns
  (`application_id`, `tenant_id`, timestamps). A `@ManyToMany` join table cannot fill
  those columns.
- **Decision:** each link table is an entity with an `@EmbeddedId` record (e.g.
  `UserRoleId(userId, roleId)`), plus its other columns as plain fields.
- **Alternatives considered:** `@ManyToMany`, rejected because it cannot write the
  extra columns; `@IdClass`, rejected in favor of a single id value that repositories
  can take as their id type.
- **Consequences:** granting a role or a permission is saving a link entity, and
  revoking is deleting one, without loading either side.

### 2026-12-08: Identifiers generated by Hibernate

- **Context:** the tables default `id` to `gen_random_uuid()`, but Hibernate needs the
  id before insert to manage the entity, and Spring Data decides whether to insert or
  update from whether the id is set.
- **Decision:** entity ids use `@Id @UuidGenerator(style = RANDOM)`, generated by
  Hibernate at persist time. The database default stays as a fallback for rows
  inserted by hand. Link entities have their ids assigned by the caller and
  implement `Persistable` so a new link is inserted without a prior select.
- **Alternatives considered:** time-ordered (version 7) Universally Unique Identifiers
  (UUIDs), rejected because `users.id` is published as the `sub` claim and would
  reveal when the account was created; letting the database generate ids, rejected
  because it needs a round trip to read the id back.
- **Consequences:** ids are random, as with `gen_random_uuid()`.

### 2026-12-08: Entity conventions

- **Context:** entities should be consistent across features.
- **Decision:**
  - Plain classes, no Lombok: a `protected` no-argument constructor for JPA, a public
    constructor for required fields, getters, and setters only for columns that
    change.
  - `equals` and `hashCode` based on the id, with a constant `hashCode`, so entities
    behave in sets before and after being persisted.
  - Enumerated columns as Java enums with `@Enumerated(EnumType.STRING)`, whose
    constants match the database check constraints exactly.
  - Timestamps as `Instant`, set with Hibernate's `@CreationTimestamp` and
    `@UpdateTimestamp`.
  - All associations `LAZY`; `open-in-view` is already disabled.
  - Explicit `@Table` and `@Column` names, so renaming a Java field never changes the
    mapping silently.
  - Entity class names end in `Entity` and repository names in `JpaRepository`, so
    they never clash with the domain models and ports of later phases.
- **Alternatives considered:** Lombok, rejected to keep the build free of
  annotation processors; Spring Data auditing for timestamps, rejected because it
  needs extra configuration for the same result.
- **Consequences:** more hand-written code per entity, but no generated code to
  debug.

### 2026-12-08: Tests against PostgreSQL with Testcontainers

- **Context:** the schema relies on PostgreSQL features (partial unique indexes, hash
  indexes, check constraints, composite foreign keys) that an in-memory database
  would not reproduce. Docker is available on the development machine.
- **Decision:** persistence tests use `@DataJpaTest` with a PostgreSQL container
  (`@ServiceConnection`, image pinned to the same major version as the local
  database), Liquibase enabled, and the embedded database replacement disabled.
- **Alternatives considered:** H2, rejected because it does not support the schema;
  testing against the local devenv database, rejected because tests must not depend
  on, or change, local data.
- **Consequences:** running the tests requires Docker. This also delivers the
  Testcontainers follow-up from phases 00 and 01.

### 2026-12-08: Link lookups through the embedded id

- **Context:** the link entities keep their key columns inside an `@EmbeddedId`, so
  Spring Data derives query names through the id (`findAllByIdUserId`), and an
  existence check on the full key is already provided by `existsById`.
- **Decision:** use `existsById(new ...Id(...))` instead of dedicated `existsBy...`
  methods, and name derived queries through the id (`findAllByIdRoleId`, ...).
- **Alternatives considered:** `@Query` methods with the planned names, rejected as
  extra code for the same queries.
- **Consequences:** the repository method names differ from the plan; the task list
  shows the final names.

### 2026-12-08: `findActive` instead of `findByStatus`

- **Context:** `findByStatus` returning a single key works for `ACTIVE` (at most one)
  but throws for `RETIRED` as soon as two keys are retired.
- **Decision:** `SigningKeyJpaRepository.findActive()`, a query fixed on `ACTIVE`.
  Retired keys are read with `findAllByStatusIn`.
- **Alternatives considered:** keeping `findByStatus` with a comment, rejected
  because the failure would only show up after the second rotation.
- **Consequences:** none beyond the name.

### 2026-12-08: Schema validation test counts change sets from the master changelog

- **Context:** checking that "all change sets were applied" with a fixed number
  would break every time a change set is added.
- **Decision:** `SchemaValidationTest` counts the `include` entries in
  `db.changelog-master.yaml` and compares them with the rows in `databasechangelog`.
- **Alternatives considered:** a hard-coded count, rejected as above.
- **Consequences:** relies on the convention of one change set per file.

## Closed

- **Summary:** every table owned by `identity` is mapped to a Java Persistence API
  (JPA) entity with a Spring Data repository, in six feature packages, and 35
  automated tests run against PostgreSQL 18 in a container: schema validation,
  repository queries, and every constraint checked by hand in phases 01 and 02.
- **Changes:**
  - `pom.xml`: test dependencies `spring-boot-starter-data-jpa-test`,
    `spring-boot-starter-liquibase-test`, `spring-boot-testcontainers`,
    `testcontainers-postgresql`, and `testcontainers-junit-jupiter`.
  - New feature packages `tenant`, `administrator`, `application`, `user`, `access`,
    and `signingkey`, each with a `package-info.java` and an
    `infrastructure/out/persistence` package holding its entities, ids, enums, and
    repositories.
  - `common/infrastructure/out/persistence/LinkEntity`: base class for link entities
    (`Persistable`, id-based equality).
  - Tests: `PostgresTestcontainersConfiguration`, the `@PersistenceTest` annotation,
    `PersistenceFixtures`, `SchemaValidationTest`, and one repository test class per
    feature.
  - New [`docs/persistence.md`](../persistence.md), linked from the README and
    [`docs/database.md`](../database.md).
- **Verification:**
  - `./mvnw test`: 35 tests, 0 failures. Each rejection test logged the specific
    constraint it targets (for example `ck_applications_sso_requires_oidc`,
    `fk_user_roles_access`, `uq_signing_keys_single_active`).
  - The application starts against the local devenv database with
    `ddl-auto: validate`.
  - No compiler or deprecation warnings.
- **Deviations:**
  - Repository method names for link tables go through the embedded id, and
    `findByStatus` became `findActive`; both recorded as decisions above.
  - `spring-boot-starter-data-jpa-test` and `spring-boot-starter-liquibase-test` were
    added: in Spring Boot 4, `@DataJpaTest` and the Liquibase test support live in
    their own modules.
- **Follow-ups:**
  - Feature phases: domain models, outbound ports, mappers, and adapters on top of
    these repositories; make the repositories package-private once the adapters sit
    beside them.
  - Schema gaps found while planning this phase (application token and consent
    settings, scopes, user profile fields, lockout; later Multi-Factor
    Authentication (MFA), one-time tokens, sessions, notifications): to be planned in
    a schema phase.
  - `./mvnw` needs Java 21: run it inside devenv, or set `JAVA_HOME` to a Java 21
    Java Development Kit (JDK).
  - An ArchUnit test for the hexagonal layering is still pending from phase 00.
