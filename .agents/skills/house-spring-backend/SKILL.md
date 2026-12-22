---
name: house-spring-backend
description: "House rules for Spring Boot backends. Use when changing services, endpoints or persistence: thin controllers, transactional services, DTO records, ProblemDetail errors, OpenAPI and MCP adapters, Testcontainers."
---

# Change Spring Boot backends

## Structure

- Organize by feature, then by role, following the repository's split (`application`, `domain`, `persistence`, `web`, `mcp`, or `controller`, `service`, `repository`, `dto`, `entity`).
- Keep domain rules in domain and application packages, transport in `web` and `mcp`, and storage in persistence.

## Controllers and adapters

- Keep controllers thin: validate the request shape, call one application service and return a response DTO; business rules, repository calls and transactions stay out.
- Preserve endpoint namespaces such as `/api/v1/*` and existing authentication behavior unless the task changes them.
- Keep Springdoc annotations (`@Tag`, `@Operation`, `@ApiResponse`) accurate on public endpoints.
- Route REST and MCP through the same application services; an MCP tool calls a facade that enforces authorization, redaction, audit and policy.

## Application services

- Own transactions with `@Transactional` on application service methods.
- Enforce authorization in the service; hiding a UI control is not access control.
- Validate referenced entities before mutating, then map entities to response DTOs.
- Persist audit and idempotency records in the same transaction as the change they describe.

## Data and errors

For persistence changes use `house-spring-data-jpa` and its mapped catalog example. Prefer Hibernate entities and Spring Data repository interfaces. A repository wrapping native SQL still needs an explicit justification. Use structured Liquibase XML for schema changes in Liquibase projects.

- Use records for request, response and command DTOs and for `@ConfigurationProperties`; never expose JPA entities over the wire.
  With the `application`/`web` split, keep these records in `application`, because services return them and `application` may not depend on `web`.
- Keep JPA entities as classes with optimistic locking on the schema's version column.
- Throw typed domain exceptions and map them centrally with the repository's mechanism: `@RestControllerAdvice` producing `ProblemDetail`, or `ResponseStatusException` where already used.
- Return safe, actionable messages without stack traces, SQL or internal identifiers.

## Contracts

- Change the OpenAPI contract or annotated controllers first, then regenerate the frontend client.
- Keep MCP metadata, descriptors, tests and ADRs aligned with the domain changes that MCP exposes.
- Keep stored data and API callers backward compatible unless the task changes the contract.
- Add fields, operations, MCP tools and parameters as optional; rename by adding the new name beside the old one and deprecating the old one with a pointer to its replacement.
- Where the project has adopted the OpenAPI comparison gate, compare it with the default branch's in CI with `oasdiff breaking --fail-on ERR` and fail on breaking changes the task did not ask for.

## Tests

- Unit-test services with handwritten fakes or the module's existing Mockito style.
- Add Testcontainers PostgreSQL integration tests when persistence, migrations, transactions or wiring change, and keep `@SpringBootTest` for wiring and contract checks.
- Exercise authorization parity, conflicting updates and rollback. Simulate an external write succeeding before a local commit fails and verify reconciliation prevents duplication.
