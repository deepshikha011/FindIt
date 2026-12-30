# Security and code quality review

[Overview](../README.md) · [Release gates](DEPLOYMENT.md)

Scope covers the checked-in Java, React, test and configuration files. This is a source review with regression tests, not a penetration test or compliance certification.

## Changes verified by tests

| Finding | Implementation | Regression case |
| --- | --- | --- |
| Controller role annotations needed method security enabled | [SecurityConfig](../src/main/java/com/findit/config/SecurityConfig.java) activates method interception. USER-only claims, notifications and settings are restricted even for an ADMIN-only account. | `adminRoleDoesNotImplicitlyGrantUserOnlyActions` |
| A disabled account could still authenticate | [AuthService](../src/main/java/com/findit/service/AuthService.java) checks the active flag and [JwtService](../src/main/java/com/findit/security/JwtService.java) checks current account state on token use. | `disabledAccountCannotLogInOrReuseAnExistingToken` |
| Approvals can race | Lock both report rows in consistent order and check current state before writing. | `competingClaimsAndHandover` |
| Edits can invalidate an existing ownership request | Inactive matches retain history and block approval. | `editedPairPreservesHistoryButBlocksStaleApproval` |

## Before opening public access

1. **Uploads and privacy.** The controller accepts authenticated multipart input. Browser type checks can be bypassed. Enforce server-side size, decoding and allowed format checks, strip unnecessary metadata, validate submitted image references against the uploader and define retention for abandoned images. Publicly deliverable image links may outlive the associated report. See [OWASP file upload guidance](https://cheatsheetseries.owasp.org/cheatsheets/File_Upload_Cheat_Sheet.html).
2. **Secrets and abuse controls.** Use a secret manager for deployed services, restrict provider permissions, rotate exposed values and rate-limit registration, login, report creation and upload. User-scoped Windows variables are a development convenience. Avoid credentials in command history and logs.
3. **Browser session.** sessionStorage is accessible to scripts on the same origin. Maintain output escaping, restrict scripts through a tested content security policy and review third-party assets. Local logout clears browser state. A previously issued token can remain valid until expiry unless the account is disabled or the signing key changes. Reassess CSRF if switching to cookies.
4. **Data integrity.** Production needs reviewed migrations. Make ownership columns non-null after checking historic data. Consider database constraints for final ownership decisions and add concurrency tests for simultaneous edits, submissions and deletions. Some invariants currently depend on all callers using the same service.
5. **Consent.** Authentication gates the community feed, but users can still put private data in reports. Explain what content reaches Jina and Cloudinary. Define deletion, retention, grievance handling and user consent before launch.

## Maintainability and performance

- `HelloController` handles both diagnostics and report operations. Split by resource while preserving routes. Extract App.jsx page state into focused components and hooks. Four empty component files and unused starter assets are indexed in the file guide.
- Java calls WebClient synchronously. Avoid long provider waits inside edit transactions. Use explicit timeouts, candidate limits, cached embeddings keyed by model and content, and an outbox or worker before scaling.
- Current reads load collections and the browser filters locally. Add paginated queries, measure query counts and inspect execution plans before adding indexes.
- Claims identify unavailable reports through both match status and accepted records. Existing pre-upgrade approvals may lack updated item status. Audit them separately before any migration.
- API success shapes vary and some exceptions have generic messages. Establish one error contract with safe field details. Prevent a stale network response from reintroducing data after account changes.
- The Jina fallback handles a broad exception category. Use distinct provider, timeout and programming-error metrics. Consider limiting repeated attempts during outages.
- Source references for authorization decisions include [Spring method security](https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html) and the [workflow tests](../src/test/java/com/findit/WorkflowTest.java).

## Reporting issues

Do not post personal records, bearer tokens, passwords or API keys in a public issue. Use GitHub private vulnerability reporting if enabled. Include the affected commit, expected and actual outcomes, and a minimal example with synthetic records.
