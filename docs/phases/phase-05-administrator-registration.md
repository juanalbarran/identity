# Phase 05: Administrator registration

**Status:** Closed
**Started:** 2026-12-08
**Closed:** 2026-12-08

## Goal

Let a new tenant sign up for `identity` on its own: a registration page creates the
tenant and its first administrator in one step, then signs the administrator in to
the admin console. Today a tenant can only be created by hand or through the
development data of phase 04.

Depends on [phase 04](phase-04-login.md): it reuses the admin console's security
filter chain, session, layout, password encoder, and the `administrator` domain model
and ports.

## Scope

### In scope

- **Registration page** at `/admin/register` (Thymeleaf + Bootstrap): tenant name,
  username, email, password, and password confirmation.
- **Registration use case:** create the tenant and its first administrator in one
  transaction, with validation and clear errors for a taken tenant name or username.
- **Automatic sign-in:** after registering, the administrator is signed in with the
  admin session of phase 04 and lands on `/admin`.
- **On/off switch:** registration is enabled through configuration; when disabled,
  the page and the form submission answer `404 Not Found`, and the admin login page
  does not link to it.
- **Constraint name fix:** rename the unique constraint on `tenants.name` from
  `tenants_name_key` to `uq_tenants_name`, as the naming convention requires and as
  the adapter relies on.
- **Tests** of the use case, the adapters, and the page.

### Out of scope

- **Email verification:** there is no email delivery yet. Administrators are created
  enabled, and their email is stored but not verified.
- **Inviting more administrators to an existing tenant:** part of the admin console.
  Registration only creates new tenants.
- **Abuse protection** (rate limiting, Completely Automated Public Turing test to tell
  Computers and Humans Apart (CAPTCHA)): the on/off switch covers it for now.
- Password reset, Multi-Factor Authentication (MFA), and checking passwords against
  known breaches.
- Live validation with htmx (for example, checking a username while typing): the form
  validates on submit.
- Terms of service, plans, or billing.
- Renaming the other unnamed primary keys (`tenants_pkey`, `users_pkey`, and others):
  they do not affect this phase; listed as a follow-up.

## Tasks

### Database

- [x] Change set `20261208-rename-tenants-name-unique-constraint`: rename
  `tenants_name_key` to `uq_tenants_name`.
- [x] Update `docs/database.md` (`tenants` table and change set list).

### Domain, ports, and persistence adapters

- [x] `tenant`: outbound port `SaveTenantPort` (`create`) and `existsByName` on the
  phase 04 `LoadTenantPort`; their persistence adapter. (`Tenant` was added in phase
  04 for the admin home page.)
- [x] `administrator`: outbound port `SaveTenantAdministratorPort` (`create`) and
  `existsByUsername` on the phase 04 `LoadTenantAdministratorPort`; adapter methods.
- [x] The adapters translate a `DataIntegrityViolationException` on
  `uq_tenants_name` or `uq_tenant_administrators_username` into a domain exception
  (`TenantNameTakenException`, `AdministratorUsernameTakenException`), so two
  registrations racing for the same name still get a clear error.

### Registration feature

- [x] Inbound port `RegisterTenantUseCase` in the `administrator` feature:
  `register(RegisterTenantCommand)` with tenant name, username, email, and password;
  returns the new administrator (`SignedInAdministrator`), and throws a
  `RegistrationConflictException` naming which values are taken.
- [x] Its service, in one transaction:
  - normalize: trim the tenant name, lowercase the username and email;
  - check that the tenant name and username are free;
  - save the tenant, then the administrator with the password hashed by the phase 04
    `PasswordEncoder`, `enabled = true`.
- [x] Validation rules on the command (Bean Validation):
  - tenant name: 3 to 100 characters;
  - username: 3 to 100 characters, lowercase letters, digits, `.`, `-`, and `_`;
  - email: a valid address, at most 255 characters;
  - password: 12 to 72 bytes (bcrypt ignores anything past 72 bytes), matching the
    confirmation.

### Web adapter

- [x] `AdminRegistrationController` in `administrator/infrastructure/in/web`:
  `GET /admin/register` shows the form; `POST /admin/register` validates, calls the
  use case, signs the administrator in, and redirects to `/admin`.
- [x] On validation errors or a taken name, show the form again with field errors
  and the values entered (never the password).
- [x] Sign-in after registering (`AdminSessions`): build the same authentication the
  phase 04 admin `AuthenticationProvider` produces, store it with the admin
  `SecurityContextRepository`, and change the session id.
- [x] Permit `/admin/register` in the `/admin/**` security filter chain, with
  Cross-Site Request Forgery (CSRF) protection kept on. An administrator who is
  already signed in is redirected to `/admin`.

### Configuration

- [x] `identity.admin.registration-enabled` (environment variable
  `ADMIN_REGISTRATION_ENABLED`), default `false`; `true` in `.env.example`.
- [x] Bind it in the phase 04 `@ConfigurationProperties` record (`IdentityProperties.Admin`).

### Pages

- [x] Registration page with Bootstrap form validation styles.
- [x] Link "Create an account" on the admin login page, only when registration is
  enabled, and "Already have an account? Sign in" on the registration page.

### Tests

- [x] Service tests with the ports stubbed: success, normalization, tenant name
  taken, username taken, the password is stored hashed.
- [x] Persistence adapter tests: the unique constraint violations become the domain
  exceptions.
- [x] Web tests (MockMvc):
  - registration creates the tenant and administrator, signs in, and redirects to
    `/admin`;
  - each validation rule shows its field error, and the password is not echoed;
  - a taken tenant name or username shows its error;
  - a request without a Cross-Site Request Forgery (CSRF) token is rejected;
  - registration disabled: `GET` and `POST` answer `404 Not Found` and the login page
    has no link;
  - the new administrator can sign out and sign in again at `/admin/login`.
- [x] `SchemaValidationTest` still passes with the new change set.

### Documentation

- [x] `docs/authentication.md` (created in phase 04): a section on administrator
  registration and its switch.
- [x] README: how to register locally.

## Decisions

Record each decision as it is made, newest last.

### 2026-12-08: Registration creates a tenant and its first administrator

- **Context:** an administrator always belongs to a tenant (`tenant_id` is not null),
  and there is no other way to create a tenant yet.
- **Decision:** the registration page creates a new tenant together with its first
  administrator, in one transaction. Joining an existing tenant is done by invitation
  from the admin console, in a later phase.
- **Alternatives considered:** registering an administrator into an existing tenant
  by its name, rejected because anyone could join any tenant; creating tenants only
  from a super-administrator console, rejected for now as it needs a role
  `identity` does not have.
- **Consequences:** every registration produces a new tenant. A person managing two
  tenants registers twice, with two usernames, as decided in phase 01.

### 2026-12-08: Registration is off unless enabled in configuration

- **Context:** a public page that creates tenants can be abused, and `identity` serves
  my own applications rather than the public. There is no email verification or rate
  limiting yet.
- **Decision:** `identity.admin.registration-enabled`, default `false`. When disabled,
  the endpoints answer `404 Not Found`. Development turns it on in `.env.example`.
- **Alternatives considered:** always on, rejected for the abuse risk; a registration
  code shared out of band, deferred until it is needed.
- **Consequences:** production stays closed unless the switch is turned on
  deliberately, for example to create the first tenant and then turned off.

### 2026-12-08: Use case in the `administrator` feature

- **Context:** registration touches two features, `tenant` and `administrator`.
- **Decision:** `RegisterTenantUseCase` lives in `administrator`, since its result is
  a signed-in administrator, and uses the `tenant` feature's outbound ports.
- **Alternatives considered:** a separate `registration` feature, rejected as a
  package for a single use case; putting it in `tenant`, rejected because the web
  adapter and the sign-in belong to the admin console.
- **Consequences:** `administrator` depends on `tenant`'s ports, never the other way.

### 2026-12-08: Sign in automatically after registering

- **Context:** asking a person to type the credentials they just chose is friction
  with no security gain while there is no email verification.
- **Decision:** after registering, store the administrator's authentication in the
  admin session (the phase 04 session attribute), change the session id to prevent
  session fixation, and redirect to `/admin`.
- **Alternatives considered:** redirecting to `/admin/login`, rejected as friction.
- **Consequences:** once email verification exists, this step will change to "verify
  your email first".

### 2026-12-08: Unique constraints decide, with a check first

- **Context:** two people could register the same tenant name or username at the same
  time; checking first and then inserting does not prevent that alone.
- **Decision:** the service checks first, for a friendly error in the usual case, and
  the adapters turn violations of `uq_tenants_name` and
  `uq_tenant_administrators_username` into the same domain exceptions for the race.
  `tenants_name_key` is renamed so the convention holds and the adapter can match it
  by name.
- **Alternatives considered:** only checking, rejected as unsafe under concurrency;
  only catching the violation, rejected because a failed insert marks the
  transaction for rollback and gives less control over the message.
- **Consequences:** registration never answers `500 Internal Server Error` for a taken
  name.

### 2026-12-08: Administrator emails are not unique

- **Context:** `tenant_administrators.email` has no unique constraint, and a person
  may administer several tenants with one email.
- **Decision:** keep it non-unique; the email is stored for contact and a future
  password reset, which will be done by username.
- **Alternatives considered:** a unique email, rejected because it would force one
  email per tenant for the same person.
- **Consequences:** a password reset by email alone would need to ask which account.

### 2026-12-08: One conflict exception for the page, with both conflicts

- **Context:** the plan had the adapters throw `TenantNameTakenException` and
  `AdministratorUsernameTakenException`. The page should show both errors at once when
  both values are taken.
- **Decision:** the adapters keep those exceptions for the race. The service checks
  both values first and throws a `RegistrationConflictException` with a flag per
  value; it also turns the adapters' exceptions into it. The controller handles only
  that exception.
- **Alternatives considered:** letting the controller catch the adapters' exceptions,
  rejected because it would depend on another feature's domain exceptions and could
  only report one conflict.
- **Consequences:** the web adapter depends only on the `administrator` feature.

### 2026-12-08: Validation rules on the command, checked by the controller

- **Context:** the rules must hold for any caller of the use case, and the page must
  show them as field errors.
- **Decision:** the rules are Bean Validation annotations on `RegisterTenantCommand`,
  applied to its normalized values; the service validates its argument
  (`@Validated`), and the controller validates the command first and maps each
  violation to the form field of the same name. The password length is an
  `@AssertTrue` method counting UTF-8 bytes. The password confirmation is a page
  concern, checked only by the controller.
- **Alternatives considered:** annotations on the form, rejected because the rules
  would then live in the web adapter only.
- **Consequences:** the form object (`RegistrationForm`) has no rules of its own.

## Closed

- **Summary:** with `ADMIN_REGISTRATION_ENABLED=true`, a new tenant registers at
  `/admin/register`: one transaction creates the tenant and its first administrator,
  who is then signed in to the admin console. Validation errors and taken names are
  shown on their fields, also under concurrency. Disabled by default. 83 automated
  tests pass (17 new).
- **Changes:**
  - Liquibase: `20261208-rename-tenants-name-unique-constraint.yaml`
    (`tenants_name_key` to `uq_tenants_name`).
  - `tenant`: `SaveTenantPort`, `LoadTenantPort.existsByName`,
    `TenantNameTakenException`; the adapter translates the unique violation.
  - `administrator`: `RegisterTenantUseCase`, `RegisterTenantCommand`,
    `TenantRegistrationService`, `RegistrationConflictException`,
    `AdministratorUsernameTakenException`, `SaveTenantAdministratorPort`,
    `LoadTenantAdministratorPort.existsByUsername`; web: `AdminRegistrationController`,
    `RegistrationForm`, `AdminSessions` (the admin session attribute, now shared by the
    security filter chain and the registration sign-in).
  - `common`: `ConstraintViolations` (which named constraint a write violated);
    `IdentityProperties.Admin`.
  - Templates: `admin/register.html`; the admin login page links to it when enabled.
  - Configuration: `ADMIN_REGISTRATION_ENABLED` (`identity.admin.registration-enabled`).
  - Tests: service, both adapters, and the page with registration enabled and
    disabled.
  - Documentation: `authentication.md` (registration section), `database.md`, README.
- **Verification:**
  - `./mvnw test`: 83 tests, 0 failures.
  - Against the local database: the change set renamed the constraint to
    `uq_tenants_name`; registering through the running application created the
    tenant, signed in, and showed it on `/admin`; registering the same values again
    showed both "already taken" errors. The test tenant was deleted afterwards.
- **Deviations:** the conflict exception and the place of the validation rules, both
  recorded as decisions above.
- **Follow-ups:**
  - Email verification before the administrator can sign in.
  - Inviting more administrators to an existing tenant (admin console).
  - Abuse protection (rate limiting, CAPTCHA) if registration is opened in production.
  - Renaming the other unnamed primary keys (`tenants_pkey`, `users_pkey`, and
    others) to the `pk_` convention.
