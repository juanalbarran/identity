# identity: domain overview

`identity` is a multi-tenant identity server that provides authentication and
authorization for all of my applications.

## Glossary

### Tenant

The owner of one or more applications. For example, a tenant may own both a
`fitness-app` and a `personal-finances-app`, each delegating identity to `identity`.

### Application

A client registered by a tenant. It relies on `identity` to authenticate users,
to authenticate itself when calling other applications, or both, depending on how
the tenant configures it.

### User

A person who signs in through `identity` to use one or more of a tenant's
applications. Users are scoped to a tenant: each tenant has its own pool of users,
and the same person registered under two tenants has two separate accounts. Within
a tenant, a user can only access the applications they have been granted.

### Role and permission

A permission is a specific action a user may perform within an application. A role
groups permissions and is assigned to users. Roles and permissions are defined per
application.

## Core capabilities

### Single Sign-On (SSO)

A user signs in once through `identity` and receives a credential (e.g. a token)
that is valid for every Single Sign-On (SSO)-enabled application of the tenant the
user has access to. No additional login is required when moving between those
applications. Single Sign-On (SSO) never spans tenants.

### Service-to-service authentication

An application, acting on its own behalf with no user involved, requests a
credential from `identity` to call another application of the same tenant. For
example, `fitness-app` calling `personal-finances-app` to retrieve data.

### Authorization

`identity` handles authorization at two levels:

- **Application access:** which of a tenant's applications a user may access, and
  which applications may call each other through service-to-service authentication.
- **Roles and permissions:** what a user may do within each application.

### Configurable protocol

The tenant chooses the protocol separately for each application. The supported
protocols are:

- **OAuth 2.0 (Open Authorization):** authorization; the application receives an
  access token to call protected resources.
- **OpenID Connect (OIDC):** an identity layer on top of OAuth 2.0 (Open
  Authorization); the application also receives an ID token describing who the
  user is.

## Admin console

`identity` includes an admin console where tenants sign in and manage their users
and applications. The tenant configures:

- for each application:
  - its protocol: OAuth 2.0 (Open Authorization) or OpenID Connect (OIDC);
  - whether it participates in Single Sign-On (SSO);
  - whether it participates in service-to-service authentication, and which other
    applications it may call (an application may use both capabilities at once);
  - its roles and permissions, and which roles each user has.

### Configuration constraints

- **Single Sign-On (SSO) requires OpenID Connect (OIDC).** OAuth 2.0 (Open
  Authorization) alone grants access but does not identify the user, so Single
  Sign-On (SSO) can only be enabled for an application that uses OpenID Connect
  (OIDC).
- **Service-to-service authentication uses OAuth 2.0 (Open Authorization).** It
  relies on the client credentials flow, where no user is involved, so it is
  available regardless of the protocol chosen for user sign-in.

## Development phases

The project is delivered in incremental phases. Each phase is documented in
[`docs/phases/`](phases/).
