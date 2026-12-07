# Phase 00: Bootstrap

**Status:** In progress
**Started:** 2026-12-07
**Closed:** YYYY-MM-DD

## Goal

Set up the local development environment and an empty Maven/Spring Boot skeleton
with the hexagonal package layout, so feature work can start in the next phase.

## Scope

### In scope

- Development environment: `devenv.nix`, `devenv.yaml`, and `.tmux-init.conf`, based
  on `~/dev/project-config-files/java/springboot/`.
- Local configuration: `.env`, `.env.local`, and `.env.example`.
- Local PostgreSQL database `identity`, owned by the user `identity`.
- Maven/Spring Boot skeleton: `pom.xml`, main class, `application.yaml`, and the
  hexagonal package layout.
- A starter Liquibase changelog.

### Out of scope

- Any feature implementation (tenants, applications, users, roles, protocols).
- Security, OAuth 2.0 (Open Authorization), and OpenID Connect (OIDC) dependencies:
  added by the phases that implement them.

## Tasks

- [x] Create `devenv.nix` and `devenv.yaml` from
  `~/dev/project-config-files/java/springboot/`.
- [x] Create `.tmux-init.conf` from `~/dev/project-config-files/java/springboot/`.
- [x] Create the `identity` database and the `identity` user (password `identity`),
  through `devenv.nix` on the first `devenv up`.
- [x] Create `.env`, `.env.local`, and `.env.example`; `devenv.nix` reads its values
  from them.
- [x] Create `pom.xml` and the main class.
- [x] Add the Maven wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/`).
- [x] Create the hexagonal package layout.
- [x] Create `application.yaml` from the template, adapted to the project.
- [x] Create the Liquibase master changelog and a starter change set.
- [x] Ignore development environment files and local configuration in `.gitignore`.

## Decisions

Record each decision as it is made, newest last.

### 2026-12-07: Local ports

- **Context:** every project gets its own ports so several can run at the same time.
  `authentication-service` uses 5432/8080/5005 and `fitness-server` uses
  5433/8081/5006.
- **Decision:** PostgreSQL 5434, application 8082, debugger 5007.
- **Alternatives considered:** the template defaults (5433/8081/5006), rejected
  because they clash with `fitness-server`.
- **Consequences:** new projects should continue from 5435/8083/5008.

### 2026-12-07: Configuration in `.env` files

- **Context:** credentials and machine-specific values should not live in
  `devenv.nix` or `application.yaml`.
- **Decision:** `.env` holds shared local values (application name, host, ports,
  database name) and `.env.local` holds credentials, overriding `.env`. Both are
  ignored by git; `.env.example` documents every key and is committed.
  `devenv.nix` parses both files and fails with a clear message when a required key
  is missing. `application.yaml` imports both files too, so the app also runs
  outside devenv (from an IDE or plain `mvn`).
- **Alternatives considered:** devenv's built-in `dotenv` integration, not used
  because the values are also needed while evaluating `devenv.nix` (PostgreSQL port,
  user, and database).
- **Consequences:** variable names are uppercase (`DATABASE_NAME`, ...).
  `debug_port` is also exported in lowercase because nvim-java's DAP attach reads it.
  Changing database credentials after the first `devenv up` requires wiping
  `.devenv/state/postgres`.

### 2026-12-07: Development environment files are not committed

- **Context:** `devenv.nix`, `devenv.yaml`, and `.tmux-init.conf` are personal
  tooling, maintained as templates in `project-config-files`.
- **Decision:** ignore them in `.gitignore`, together with `devenv.lock` and devenv's
  state directories.
- **Alternatives considered:** committing them, as `fitness-server` does.
- **Consequences:** a fresh clone needs these files copied from
  `project-config-files` (and `.env.example` copied to `.env` and `.env.local`).

### 2026-12-07: Skeleton dependencies

- **Context:** the skeleton should build and start without implementing features.
- **Decision:** Spring Boot 4.2.0 on Java 21, groupId `com.jarsolutions`, base
  package `com.jarsolutions.identity`. Starters: webmvc, thymeleaf, validation,
  data-jpa, liquibase; plus the PostgreSQL driver, devtools, and spring-boot-starter-test.
- **Alternatives considered:** adding Spring Security and Spring Authorization Server
  now, deferred because their auto-configuration secures every endpoint and expects
  configuration that belongs to later phases.
- **Consequences:** htmx and Bootstrap are added with the first pages.

### 2026-12-07: Maven wrapper

- **Context:** devenv provides Maven, but the project should also build without
  devenv (Continuous Integration (CI), other machines, IDEs).
- **Decision:** add the Maven wrapper 3.3.4 in `only-script` mode, pinned to Maven
  3.9.12, the same version devenv provides. The scripts download Maven on first use;
  no `maven-wrapper.jar` is committed.
- **Alternatives considered:** relying on devenv's Maven only, rejected because it
  ties every build to devenv.
- **Consequences:** `./mvnw` and devenv's `mvn` run the same Maven version. When the
  nixpkgs pin bumps Maven, update `distributionUrl` in
  `.mvn/wrapper/maven-wrapper.properties` to match.

### 2026-12-07: Hexagonal package layout

- **Context:** `fitness-server` uses two different layouts; `identity` needs one.
- **Decision:** feature-first, then layer:
  `<feature>/domain`, `<feature>/application/{port/in, port/out, service}`,
  `<feature>/infrastructure/{in/web, out/persistence}`. Code shared by several
  features goes in `common`, with the same layers. The convention is documented in
  the root `package-info.java`.
- **Alternatives considered:** layer-first (`domain/`, `application/`,
  `infrastructure/` at the top level), rejected to keep each feature's code together,
  as in `fitness-server`.
- **Consequences:** only `common` exists for now; each feature creates its own
  packages when implemented.

### 2026-12-07: Starter Liquibase change set

- **Context:** Liquibase needs at least one change set, and the template's `users`
  table does not fit: users are scoped to a tenant.
- **Decision:** the first change set creates the `tenants` table (`id` UUID
  generated by PostgreSQL, unique `name`, `created_at`). Change files are named after
  their change set id, prefixed with the date: `20261207-create-tenants-table.yaml`.
- **Alternatives considered:** the template's `users` table, rejected because a user
  cannot exist without a tenant.
- **Consequences:** the tenant management phase builds on this table.

## Closed

Fill in when the phase is complete.

- **Summary:** what was delivered.
- **Changes:** main modules, endpoints, migrations, or configuration affected.
- **Deviations:** anything that differed from the original goal or scope, and why.
- **Follow-ups:** work deferred to later phases.
