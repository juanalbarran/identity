/**
 * Root of the identity server, organized by bounded context and, inside each context,
 * by hexagonal (ports and adapters) layer:
 *
 * <pre>
 * directory/        tenants, administrators, users, applications, access
 * authentication/   user and administrator sign-in, sessions, Single Sign-On (SSO)
 * issuance/         tokens and the keys that sign them
 * common/           shared technical code; no business rules
 *
 * &lt;context&gt;/
 *   domain/            model and rules, grouped by aggregate; no framework dependencies
 *   application/
 *     port/in/         use cases and queries, called by inbound adapters and by
 *                      other contexts
 *     port/out/        what the application needs: persistence, other contexts
 *     service/         use case implementations
 *   infrastructure/
 *     in/              inbound adapters: web pages, protocol endpoints, startup
 *     out/             outbound adapters: persistence, cryptography, and
 *                      directory/ for the adapters to the directory's inbound ports
 * </pre>
 *
 * Dependencies point inwards: infrastructure depends on application, and application
 * depends on domain, never the other way around. A context uses another only through
 * that context's {@code application.port.in}, and only from its own infrastructure.
 * {@code common} depends on no context. {@code ArchitectureTest} enforces these rules;
 * {@code docs/identity.md} explains the contexts and their names.
 */
package com.jarsolutions.identity;
