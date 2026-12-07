/**
 * Root of the identity server, organized by feature and, inside each feature,
 * by hexagonal (ports and adapters) layer:
 *
 * <pre>
 * &lt;feature&gt;/
 *   domain/            model, exceptions; no framework dependencies
 *   application/
 *     port/in/         use case interfaces called by inbound adapters
 *     port/out/        interfaces the application needs (repositories, ...)
 *     service/         use case implementations
 *   infrastructure/
 *     in/web/          controllers, Thymeleaf views, request and response models
 *     out/persistence/ JPA entities, Spring Data repositories, adapters
 * </pre>
 *
 * Dependencies point inwards: infrastructure depends on application, and
 * application depends on domain, never the other way around. Code shared by
 * several features lives in {@code common}, using the same layers.
 */
package com.jarsolutions.identity;
