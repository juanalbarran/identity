# identity: persistence layer

How the tables described in [`database.md`](database.md) are mapped to Java
Persistence API (JPA) entities and Spring Data repositories. The mapping was built in
[phase 03](phases/phase-03-jpa-persistence.md).

## Where the code lives

Each bounded context (see [Directory structure](identity.md#directory-structure))
keeps its persistence code in one package,
`com.jarsolutions.identity.<context>.infrastructure.out.persistence`. The
`directory` owns every table except `signing_keys`; `authentication` has no tables of
its own.

| Context | Aggregate | Table | Entity | Repository |
|---|---|---|---|---|
| `directory` | tenant | `tenants` | `TenantEntity` | `TenantJpaRepository` |
| `directory` | tenant | `tenant_administrators` | `TenantAdministratorEntity` | `TenantAdministratorJpaRepository` |
| `directory` | application | `applications` | `ApplicationEntity` | `ApplicationJpaRepository` |
| `directory` | application | `application_redirect_uris` | `RedirectUri` (embeddable, owned by `ApplicationEntity`) | — |
| `directory` | application | `application_calls` | `ApplicationCallEntity` (id `ApplicationCallId`) | `ApplicationCallJpaRepository` |
| `directory` | user | `users` | `UserEntity` | `UserJpaRepository` |
| `directory` | access | `user_application_access` | `UserApplicationAccessEntity` (id `UserApplicationAccessId`) | `UserApplicationAccessJpaRepository` |
| `directory` | access | `permissions` | `PermissionEntity` | `PermissionJpaRepository` |
| `directory` | access | `roles` | `RoleEntity` | `RoleJpaRepository` |
| `directory` | access | `role_permissions` | `RolePermissionEntity` (id `RolePermissionId`) | `RolePermissionJpaRepository` |
| `directory` | access | `user_roles` | `UserRoleEntity` (id `UserRoleId`) | `UserRoleJpaRepository` |
| `issuance` | signing key | `signing_keys` | `SigningKeyEntity` | `SigningKeyJpaRepository` |

`oauth2_authorization` and `oauth2_authorization_consent` have no entities: Spring
Authorization Server reads and writes them through its own JDBC services.

Enumerated columns are mapped to the domain enums since
[phase 06](phases/phase-06-bounded-contexts.md): `ClientType` and `Protocol` in
`directory.domain.application`, and `SigningKeyStatus` in
`issuance.domain.signingkey`. `RedirectUriType` has no domain counterpart and stays
beside `RedirectUri`. Their constants match the values allowed by the database check
constraints exactly.

## Conventions

- **References by id.** Entities refer to other aggregates through plain `UUID`
  fields (`tenantId`, `applicationId`, `userId`, ...), never through `@ManyToOne`.
  The composite foreign keys share columns, which JPA associations cannot map
  cleanly, and ids keep the aggregates independent. Queries that span tables
  are repository queries, not navigation.
- **One association.** `ApplicationEntity.redirectUris` is a lazy
  `@ElementCollection` of `RedirectUri`. Adding or removing an element and saving the
  application inserts or deletes the row.
- **Link tables are entities.** Each link table has an entity with an `@EmbeddedId`
  record and extends `LinkEntity`, which implements Spring Data's `Persistable` so a
  new link is inserted without a select first. Granting is saving a link, revoking
  is deleting it. Checking a link is `existsById(new ...Id(...))`.
- **Redundant columns must be filled.** `tenant_id` on link tables and
  `application_id` on `role_permissions` and `user_roles` are taken by the
  constructors; the database rejects values that do not match.
- **Identifiers.** Entities with an `id` column use
  `@UuidGenerator(style = RANDOM)`: Hibernate generates the id when the entity is
  persisted.
- **Timestamps.** `Instant` fields, set by Hibernate's `@CreationTimestamp` and
  `@UpdateTimestamp`.
- **Equality.** `equals` compares ids; `hashCode` is constant per class, so an entity
  stays in the same hash bucket before and after it gets an id.
- **Explicit names.** Every entity has `@Table`, and every field has `@Column`, so
  renaming a Java field never changes the mapping.
- **No setters for what never changes.** Ids, `tenant_id`, `application_id`, and
  creation timestamps are `updatable = false` and have no setters.
- **Naming.** Entities end in `Entity` and repositories in `JpaRepository`, leaving the
  plain names (`User`, `Application`) for the domain models.
- **Adapters.** Each aggregate has a persistence adapter (`...PersistenceAdapter`)
  beside the repositories. It implements the context's outbound ports and maps
  entities to domain records. The repositories are package-private, so only the
  adapters of the same context use them.
- **Unique constraints become domain exceptions.** An adapter that creates or changes
  rows flushes at once and translates a violation of a named unique constraint into
  the domain's conflict exception (`TenantNameTakenException`,
  `ApplicationConflictException`, `UserConflictException`), so two administrators
  racing for the same name still get a clear error. The services check first, so the
  usual case reports every conflict at once.

## Notable queries

- `ApplicationJpaRepository.findByClientId`: finds the application, and so the tenant,
  of an OAuth 2.0 (Open Authorization) request.
- `UserJpaRepository.findByTenantIdAndUsername`: usernames are only unique within a
  tenant, so the tenant is always part of the lookup.
- `UserJpaRepository.findAllByTenantId(tenantId, pageable)`: one page of the admin
  console's user list, sorted by username.
- `PermissionJpaRepository.findPermissionNamesByUserIdAndApplicationId`: the names of
  the permissions a user holds in an application through their roles, for token
  claims.
- `SigningKeyJpaRepository.findActive`: the key that signs new tokens.

## Tests

Persistence tests run against PostgreSQL in a container (Testcontainers), never
against the devenv database. They need Docker.

- `PostgresTestcontainersConfiguration` provides the container (`postgres:18-alpine`,
  the same major version as the local database) through `@ServiceConnection`.
- `@PersistenceTest` is a `@DataJpaTest` against that container, with Liquibase
  applying the real change sets and Hibernate validating the mapping. Each test runs in
  a transaction that is rolled back.
- `PersistenceFixtures` creates the tenants, applications, users, access, roles, and
  permissions most tests need.
- `SchemaValidationTest` starts the whole application and checks that every schema
  change set in the master changelog was applied.
- `@IntegrationTest` (phase 04) starts the whole application with MockMvc against the
  container; `IntegrationFixtures` commits data with unique names, so tests that
  query a whole table must filter by their own ids.

Constraint tests save invalid data and expect a `DataIntegrityViolationException`:
they cover the tenant and application isolation, the application configuration
rules, the single active signing key, and the cascades.

Run them with `./mvnw test`.
