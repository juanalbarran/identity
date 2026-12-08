# identity: persistence layer

How the tables described in [`database.md`](database.md) are mapped to Java
Persistence API (JPA) entities and Spring Data repositories. The mapping was built in
[phase 03](phases/phase-03-jpa-persistence.md).

## Where the code lives

Each feature keeps its persistence code in
`com.jarsolutions.identity.<feature>.infrastructure.out.persistence`:

| Feature | Table | Entity | Repository |
|---|---|---|---|
| `tenant` | `tenants` | `TenantEntity` | `TenantJpaRepository` |
| `administrator` | `tenant_administrators` | `TenantAdministratorEntity` | `TenantAdministratorJpaRepository` |
| `application` | `applications` | `ApplicationEntity` | `ApplicationJpaRepository` |
| `application` | `application_redirect_uris` | `RedirectUri` (embeddable, owned by `ApplicationEntity`) | — |
| `application` | `application_calls` | `ApplicationCallEntity` (id `ApplicationCallId`) | `ApplicationCallJpaRepository` |
| `user` | `users` | `UserEntity` | `UserJpaRepository` |
| `access` | `user_application_access` | `UserApplicationAccessEntity` (id `UserApplicationAccessId`) | `UserApplicationAccessJpaRepository` |
| `access` | `permissions` | `PermissionEntity` | `PermissionJpaRepository` |
| `access` | `roles` | `RoleEntity` | `RoleJpaRepository` |
| `access` | `role_permissions` | `RolePermissionEntity` (id `RolePermissionId`) | `RolePermissionJpaRepository` |
| `access` | `user_roles` | `UserRoleEntity` (id `UserRoleId`) | `UserRoleJpaRepository` |
| `signingkey` | `signing_keys` | `SigningKeyEntity` | `SigningKeyJpaRepository` |

`oauth2_authorization` and `oauth2_authorization_consent` have no entities: Spring
Authorization Server reads and writes them through its own JDBC services.

Enums for enumerated columns live next to their entity: `ClientType`, `Protocol`,
`RedirectUriType`, and `SigningKeyStatus`. Their constants match the values allowed by
the database check constraints exactly.

## Conventions

- **References by id.** Entities refer to other aggregates through plain `UUID`
  fields (`tenantId`, `applicationId`, `userId`, ...), never through `@ManyToOne`.
  The composite foreign keys share columns, which JPA associations cannot map
  cleanly, and ids keep the feature packages independent. Queries that span tables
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
  plain names (`User`, `UserRepository`) for the domain models and ports of the
  feature phases.
- **Adapters.** Since [phase 04](phases/phase-04-login.md), each feature has a
  persistence adapter (`...PersistenceAdapter`) beside its repositories. It implements
  the feature's outbound ports and maps entities to domain records. The repositories
  are package-private, so only the adapters use them.

## Notable queries

- `ApplicationJpaRepository.findByClientId`: finds the application, and so the tenant,
  of an OAuth 2.0 (Open Authorization) request.
- `UserJpaRepository.findByTenantIdAndUsername`: usernames are only unique within a
  tenant, so the tenant is always part of the lookup.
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
