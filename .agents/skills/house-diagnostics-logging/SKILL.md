---
name: house-diagnostics-logging
description: "House rules for logging and failure handling. Use when adding logs, error handling or user-facing diagnostics: SLF4J levels and messages, correlation ids, one safe reason for log and UI, no secrets or raw payloads."
---

# Report failures and log consistently

Every workflow, including dialogs, background tasks, startup, CLI and MCP, records significant failures, degraded behavior and decisions with the operation and a searchable reason.

Use the project logging stack. The SLF4J and MDC instructions below apply to JVM services using those facilities.

## Logging

- Log through SLF4J: Lombok `@Slf4j` where the module uses Lombok, otherwise `LoggerFactory.getLogger(Owner.class)`.
  Check the effective `lombok.config` before using the logger. With `lombok.log.fieldName = LOG`, write `LOG.debug("Loaded customer {}", id)`. Follow the local configuration in other projects.
- Use parameterized messages and pass the exception as the last argument.
- Start with the operation and outcome, then the reason: `Cannot broadcast message to terminals: MQTT client is not connected`.
- Include stable identifiers (project, job, record, terminal) that make the entry searchable.

## Correlation and format

- Put a correlation id in the MDC at each entry point (HTTP request, message listener, scheduled or background job, MCP call), and remove it in a `finally` block.
  Reuse the trace id where Micrometer Tracing is configured, otherwise an incoming `X-Request-Id`, otherwise a new random id; never add a second id beside an existing one.
- Carry the MDC into executor tasks and async callbacks through the repository's context propagation, or by copying it in the task wrapper.
- Return the id to callers in error responses, such as a `ProblemDetail` property, so that a user report leads to the log entries.
- Log as structured JSON in deployed profiles (Spring Boot `logging.structured.format.console`, in the format the log platform reads) and keep the readable pattern for local development.

## Levels

- INFO: the outcome of significant operations, such as public application-service methods, with identifiers.
- DEBUG: details needed to diagnose a failure, logged before throwing when the exception message lacks them.
- TRACE: each call into an external system (query, process, remote request) before control leaves the application.
- WARN: degraded or recoverable behavior and decisions the user may need to know about.
- ERROR: failures that need attention, logged once at the boundary that handles them.

## Failures

- Wrap lower-level exceptions with operation context at module boundaries and keep the cause.
- Log a deliberately tolerated failure at WARN or DEBUG with the reason instead of swallowing it, and do not log and rethrow at every layer.
- Reuse one safe reason and recovery text for the log entry and the user-facing message (follow local UI copy rules where applicable).
- Use typed, allowlisted diagnostics for remote, protocol and sensitive paths instead of raw exception text.
- When changing failure handling, verify both the user-facing path and the log sink.

## Sensitive data

- Never log or persist passwords, passphrases, private keys, tokens, PINs, authorization headers or other credentials.
- Never log personal data, full payloads, raw terminal transcripts or raw probe output.
- Keep sensitive validation messages code-owned and generic, and clear temporary decoded secret buffers.
- Keep transport security (TLS) and message security (signatures) separate in names, configuration, logs and errors.
- Exercise a failing operation on a reused worker. Verify the same safe reason in the UI and sink and restore the previous context so the next request cannot inherit stale identifiers.
