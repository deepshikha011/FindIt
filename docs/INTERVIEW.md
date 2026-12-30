# Technical interview question bank

[Project pitch](../PROJECT_EXPLANATION.md) · [File guide](FILES.md) · [Architecture](ARCHITECTURE.md)

Try answering before reading the explanation. For a stronger answer, point to a class or test and name one trade-off. The questions cover likely discussion areas. An interviewer may choose different topics.

- [Project decisions](#project-decisions)
- [Java fundamentals through the project](#java-fundamentals-through-the-project)
- [Spring Boot and dependency injection](#spring-boot-and-dependency-injection)
- [REST, validation and browser contracts](#rest-validation-and-browser-contracts)
- [Spring Security, privacy and identity](#spring-security-privacy-and-identity)
- [PostgreSQL, JPA and concurrent decisions](#postgresql-jpa-and-concurrent-decisions)
- [AI, matching and integrations](#ai-matching-and-integrations)
- [React and user experience](#react-and-user-experience)
- [Testing, architecture and production](#testing-architecture-and-production)

## Project decisions

**1. What problem does FindIt solve?**

People describe the same object differently. FindIt surfaces possible pairs, lets a finder check evidence and controls contact disclosure.

**2. What is the most important business rule?**

Only one claim should succeed for either report involved in a recovery. Check both the lost and found sides.

**3. Which part actually uses AI?**

Jina produces dense vectors for text or images. Java computes similarities and combines the result with a hand-written score.

**4. Did you train a model?**

No. I integrated a hosted embedding model. Training, fine-tuning and labelled evaluation are outside this implementation.

**5. Why choose a single Spring Boot deployment?**

Report, claim and notification state can share one database transaction. Separate services would add network and consistency work without demonstrated need.

**6. What is your strongest demonstration?**

Race two claims, show one winning decision, then show that enabling email on only one side still hides the address.

**7. What would you do with an extra week?**

Harden uploads, bound provider calls, add versioned migrations and gather labelled examples for evaluating the scoring threshold.

## Java fundamentals through the project

**8. Where is encapsulation used?**

Entities keep fields private and expose accessors. Sensitive transitions are coordinated by services. Domain methods could further restrict direct setters.

**9. What does an interface give you here?**

UserRepository declares queries while Spring Data supplies the runtime implementation. Consumers depend on the contract.

**10. How is polymorphism used?**

AuthService asks a PasswordEncoder to encode or match. Configuration supplies BCryptPasswordEncoder through that interface.

**11. Why use enums for status?**

They restrict Java assignments to named states. Business logic must still validate transitions such as CLAIMED to RETURNED.

**12. Why use a record for AiSimilarityResult?**

A record groups related results with named accessors and generated value semantics. Its component references are final.

**13. Why use Objects.equals for optional fields?**

It handles nulls safely when comparing old and new report values. Calling equals on an absent brand would fail.

**14. Why avoid == for boxed IDs?**

Reference identity can differ for equivalent Long values. Numeric identity should use equals or Objects.equals.

**15. Where does Optional help?**

findByEmail and findById represent a missing row without an unchecked dereference. orElseThrow maps absence to a deliberate exception.

**16. Why use List for report results?**

It provides iteration and indexing and keeps encounter order. A database query needs an explicit sort for a guaranteed ordering.

**17. Why use LinkedHashMap in MatchService?**

It keys results by ID while keeping insertion order when combining the two ownership directions.

**18. What does stream().map(...).toList() do?**

It converts each entity to a DTO and returns an unmodifiable list. It does not automatically make the database query cheaper.

**19. How does a Java exception affect a transaction?**

By default Spring rolls back a transaction for an unchecked exception that escapes its boundary. Catching an error and continuing can allow a commit.

**20. Are Spring singleton services thread-safe automatically?**

No. Keep request-specific state in method variables. Use database coordination for shared persisted decisions.

**21. Why does the score use integer division?**

Both terms are integers. A positive half point is discarded. If the business wanted nearest-integer rounding, the implementation and tests would change.

**22. What is the time complexity of cosine similarity?**

One pass over D components takes O(D) time and constant additional accumulator space, excluding input storage.

## Spring Boot and dependency injection

**23. What does @SpringBootApplication combine?**

Application configuration, auto-configuration and component scanning. Its package determines where scanning begins by default.

**24. Why place FinditApplication in com.findit?**

Packages such as service, config and controller sit beneath it, so standard scanning can find the annotated classes.

**25. How does Spring differ from Spring Boot?**

Spring provides the container and frameworks. Boot supplies opinionated setup, dependency management and an embedded application entry point.

**26. What is a starter?**

A coordinated dependency set. The JPA starter brings the typical persistence components together without listing each library manually.

**27. What is auto-configuration?**

Boot supplies configuration when conditions such as classpath entries and missing user beans match. Custom beans can replace defaults.

**28. What is inversion of control?**

The container creates and connects objects. ClaimController receives ClaimService instead of building repositories itself.

**29. Why constructor injection?**

It makes required dependencies explicit, supports final fields and permits plain Java construction in tests.

**30. Why is there no @Autowired on many constructors?**

Spring can use a class’s single constructor automatically. Multiple candidates need unambiguous selection.

**31. What is a Spring bean?**

An object managed by the application context. The configured WebClient and password encoder are examples.

**32. When do you use @Bean instead of @Service?**

Use a factory method when configuring an object such as Cloudinary. Use @Service to identify a component that implements application logic.

**33. What is the application context?**

The container that owns bean definitions, dependencies and lifecycle. Tests also retrieve the security filter chain from it.

**34. What do @Controller and @RestController do?**

A regular controller can select views. A RestController uses response-body semantics by default so Java results can become JSON.

**35. What does DispatcherServlet do?**

It routes an MVC request to a handler, coordinates argument binding and invokes response conversion and exception resolution.

**36. Why use ResponseEntity?**

It lets a controller choose HTTP status and headers together with the response body, for example 201 on creation.

**37. What is @Value used for?**

It binds configuration such as the JWT lifetime or provider credentials. Typed configuration properties would help group larger settings.

**38. What would a production profile change?**

Database connection, schema policy, logging and secret sources. Environment overrides are supported. There is no complete production profile shipped here.

**39. Why use MVC and WebClient together?**

MVC handles incoming requests. WebClient is used for outbound Jina calls. Calling block means that the request thread still waits.

**40. What does @Transactional wrap?**

When invoked through the Spring proxy, the method normally joins or starts a transaction around its database operations.

**41. Why does reviewClaim work as a private method?**

Public approveClaim and rejectClaim start the transaction before calling it. A private method annotation alone would not create a proxy boundary.

**42. What is self-invocation in Spring?**

A method calling another method on the same object bypasses the usual proxy interception. Plan transaction boundaries on externally invoked methods.

**43. What does readOnly mean?**

It signals read intent and may allow optimizations. It is not a substitute for database permissions or authorization checks.

**44. What is a circular dependency?**

Two objects require each other during construction. Separate orchestration from data access instead of creating mutually dependent services.

**45. How are exceptions mapped globally?**

RestControllerAdvice registers exception handlers. Validation, missing resources, forbidden operations and state conflicts are converted centrally.

**46. Why use Maven wrapper scripts?**

They pin the intended Maven distribution. The machine still needs a compatible JDK and download access on the first run.

## REST, validation and browser contracts

**47. Explain a POST request end to end.**

The filter authenticates, MVC binds and validates the request, a service applies business rules, JPA stores the result and a response DTO becomes JSON.

**48. When would you choose POST, PUT or DELETE?**

POST creates reports and claims. PUT replaces report data or requests a state transition. DELETE removes eligible reports.

**49. Why might repeated approval return 409?**

The first successful decision changes state. The second request cannot review an already decided claim, even if it asks for the same decision.

**50. How do you distinguish 400, 401 and 403?**

400 is invalid request data. 401 indicates missing or failed authentication. 403 means the action is forbidden to that identity.

**51. How do you distinguish 404 from 409?**

404 means a requested resource was not found. 409 means the operation conflicts with existing state, such as protected history.

**52. Why return 204 after deletion?**

The operation needs no response document. The shared client returns null before trying to parse JSON.

**53. What is @Valid doing?**

It invokes validation constraints on the request DTO during binding. The service must still enforce account and resource permissions.

**54. How do @NotNull and @NotBlank differ?**

NotNull rejects null. NotBlank also rejects a character sequence consisting entirely of whitespace. Dates use NotNull.

**55. What is the difference between path and query parameters?**

The path identifies a report or claim. Query values narrow a search collection by criteria such as category.

**56. Why separate entities and DTOs?**

DTOs constrain writable and visible fields and avoid serialising lazy relationship graphs. They also allow the API to evolve separately.

**57. How does the application handle mixed response formats?**

api.js checks HTTP status, handles empty responses, parses text or JSON, checks success flags and unwraps data when appropriate.

**58. How would you make report creation safe to retry?**

Introduce a per-user idempotency key and store the corresponding result transactionally. The current create endpoint has no such guarantee.

## Spring Security, privacy and identity

**59. How does BCrypt verify credentials?**

The encoded value includes the salt and cost. matches uses that information with the supplied password. The original password is not recovered.

**60. Why can two hashes of one password differ?**

A fresh random salt changes the encoded result. Compare by using the configured password encoder.

**61. What does a signed JWT contain here?**

The email subject, issue time and expiration plus signature metadata. The browser sends it as a bearer token.

**62. Does signing hide the payload?**

No. Verification detects unauthorised changes. Transport protection and limited payloads are still needed.

**63. Where does authentication happen after login?**

JwtAuthenticationFilter extracts the bearer value, verifies it using JwtService, loads UserDetails and sets the Spring Security context.

**64. Why load the user on each request?**

It applies current roles and active state. The trade-off is database access even with a stateless session policy.

**65. What is the SecurityContextHolder?**

It gives the active request access to the authenticated principal. Services use the principal name to resolve the current user.

**66. What does OncePerRequestFilter provide?**

A filter execution contract for a request dispatch. The implementation still passes control down the chain on success or failure.

**67. How is route security different from method security?**

The URL policy requires authentication. EnableMethodSecurity activates role expressions on annotated methods and classes.

**68. Does ADMIN automatically include USER?**

No role hierarchy is configured. ADMIN can pass explicit admin checks on reports but fails USER-only endpoints in the regression test.

**69. Why check resource ownership in services?**

Being authenticated only identifies the caller. A report update also requires the report owner or an explicitly permitted administrator.

**70. How do you handle expiration?**

The backend sends 401 for a protected request lacking valid authentication. React clears the session and displays the sign-in screen.

**71. Why keep a session after 403?**

An authenticated account may be forbidden from just one action. Logging it out would lose valid state and obscure the actual permission issue.

**72. Why is CSRF disabled in this design?**

The API expects an explicitly attached bearer header and uses stateless sessions. Moving authentication into automatically attached cookies requires a new CSRF review.

**73. What is the trade-off of sessionStorage?**

It supports same-tab restoration. Scripts running on the origin can access it, so XSS prevention and short exposure periods matter.

**74. How does consent work?**

The claim must be accepted and the requester must be its claimant. The service checks the claimant’s and finder’s email flags together, then does the same for phone.

**75. What happens when consent is withdrawn?**

A subsequent request uses current settings. The application cannot make information already seen disappear.

**76. Where do secrets belong?**

Use local environment settings for development and managed secrets for deployment. Exclude them from Git, frontend bundles, screenshots and logs.

## PostgreSQL, JPA and concurrent decisions

**77. What is the difference between JPA, Hibernate and Spring Data?**

JPA defines persistence interfaces and annotations. Hibernate implements them. Spring Data creates repositories and derives queries.

**78. Why use PostgreSQL here?**

Foreign keys, unique constraints, transactions and row locks fit claims that depend on two related reports.

**79. Where is the many-to-many relationship?**

Many lost reports may relate to many found reports through Match. A dedicated entity carries score, confidence and state.

**80. Why a composite unique constraint?**

It prevents duplicate rows for the same pair while allowing each report to participate in several different pairs.

**81. What is a foreign key?**

A database rule requiring a referenced record to exist. A claim must keep its match, which must keep both reports.

**82. Why store enum strings?**

Rows are readable and reordering enum constants does not change stored positions. Renaming a constant still requires a migration plan.

**83. What is lazy loading?**

A relationship can be fetched on first access. Mapping inside a read transaction avoids relying on an already closed persistence context.

**84. What is the N+1 query problem here?**

Loading a collection and then accessing related users or reports can trigger extra queries per row. Profile SQL and consider projections or fetch joins.

**85. What is dirty checking?**

Hibernate detects changes to managed entities and flushes updates when the persistence context synchronizes. closeAlternatives relies on this.

**86. Why flush before deleting the parent?**

The match foreign key points to the report. Flushing child removal first ensures the database sees a valid deletion order.

**87. What does a derived repository method do?**

Spring Data translates a name such as findByUser_Id into a query that traverses the owner relationship.

**88. When is JPQL useful?**

Optional filters and scalar projections are clearer as explicit queries. The match ID lookup avoids loading mutable decision state before taking locks.

**89. Explain ACID through approval.**

Atomicity groups claim and report updates. Consistency depends on constraints and rules. Isolation coordinates concurrent requests. Durability preserves committed decisions.

**90. Why use pessimistic locking?**

Approvals are a short critical section where one winner matters. Competing transactions wait on shared rows before checking availability.

**91. Why lock both report rows?**

Two claims may share a lost item or a found item. Locking only one side leaves the other conflict possible.

**92. Why lock in a consistent order?**

It reduces cyclic waits. Other operations can still cause deadlocks, so production systems should handle transient failures.

**93. Could optimistic locking work?**

Yes, a version field and checked updates could detect competing writes. Both reports would need coordinated version checks and a conflict response.

**94. Which indexes would you investigate?**

Owner IDs, match foreign keys, claim status with match ID, and notification recipient with time. Use execution plans and realistic data before adding them.

**95. Why not delete every linked row automatically?**

Claims form a recovery record. Cascade deletion could erase another person’s evidence and their accepted contact path.

**96. How do you prevent duplicate claims?**

The service locks the reports and checks for a pending or accepted claim on the pair. A previously rejected request can be followed by a new one.

**97. How does a race test demonstrate correctness?**

Use a barrier to start two approvals together, assert 200 and 409 and then verify persisted statuses and access rights. It covers a particular interleaving, not every possible race.

## AI, matching and integrations

**98. What is an embedding?**

A vector encoding content in a model’s representation space. Similar directions may indicate related meaning even when wording differs.

**99. What information goes into Jina text?**

Name, description, category, colour and brand. The structured scorer considers date and location separately.

**100. What happens when neither item has a photo?**

The AI component uses text similarity alone. Missing images are an expected input condition.

**101. How does one photo help?**

The service compares that image with the other report’s text, then combines 30% cross-modal and 70% text similarity.

**102. What happens with two photos?**

Image-to-image similarity contributes 40% and text-to-text contributes 60% of the AI component.

**103. Explain cosine similarity in plain language.**

It measures how closely two vectors point in the same direction. Divide their dot product by the product of their lengths.

**104. How do you handle invalid vectors?**

SimilarityService rejects empty vectors, unequal lengths and zero magnitudes. MatchingService uses the structured fallback on calculation failure.

**105. What does an 87 score mean?**

One live example averaged 80 structured points and 94 AI points. It falls in the high band but says nothing about an 87% probability of ownership.

**106. How does partial structured matching work?**

Trim, lowercase and compare. Exact text receives full credit. Containment gives integer half credit. Empty fields earn nothing.

**107. How is date scored?**

Absolute day differences of zero, up to three and up to seven earn 10, 8 and 5 respectively. Wider gaps earn zero.

**108. What happens at 59, 60, 84 and 85?**

59 creates no pair. 60 and 84 are medium. 85 is high. Existing pairs with history can become inactive when falling below threshold.

**109. How does fallback affect the final result?**

The entire structured score is used. Treating an unavailable AI score as zero and averaging would unjustifiably halve the score.

**110. Why can a successful AI call reduce the final score?**

If AI similarity is lower than the structured score, the arithmetic mean is lower. This is a consequence of equal weighting.

**111. Why did the header error occur?**

A pasted environment value consisted of one control character. The header builder rejected it. A valid key had to be restored, then verified with a successful provider response.

**112. What is the difference between HTTP 401 and 429 from Jina?**

401 suggests provider authentication failed. 429 signals throttling or a quota limit. Inspect the provider response status separately from the user’s JWT.

**113. How would you reduce Jina cost?**

Avoid comparing resolved items, prefilter plausible candidates, cache embeddings by content and model version and batch requests where supported.

**114. How would you evaluate the matching algorithm?**

Create labelled positive and negative pairs, split evaluation data and measure precision and recall by threshold and category. Include confusing similar items.

**115. What does precision measure?**

Among suggested matches, the fraction that are correct. Low precision burdens people with irrelevant alerts.

**116. What does recall measure?**

Among real matching pairs, the fraction retrieved. Low recall means lost opportunities for a return.

**117. Why use Cloudinary?**

Storage and delivery are outside the application database. The backend retains a URL and public ID for each report.

**118. What if upload succeeds but report creation fails?**

The uploaded asset may remain unreferenced. Retrying can reuse its reference. Production needs ownership tracking and an orphan cleanup policy.

## React and user experience

**119. Where is the application mounted?**

main.jsx creates a React root on the element with ID root and renders App under StrictMode.

**120. What is the difference between props and state?**

Props are inputs from parents. State is managed by a component, such as the active page, report form or currently selected tab.

**121. Why use controlled inputs?**

React holds the current value so it can prefill the editor, validate fields and construct a consistent request.

**122. What does useEffect handle here?**

It coordinates external effects such as fetching lists, focus events, dialog opening and object URL cleanup.

**123. Why abort obsolete requests?**

A response for a previously selected page might finish later and overwrite current state. Cleanup cancels unnecessary work.

**124. Why use Promise.allSettled?**

The dashboard can show successful lists even when one endpoint fails. The failed list receives an unavailable state.

**125. How do you distinguish zero from missing data?**

A successful empty array has length zero. An absent or failed list displays a placeholder and an explanation.

**126. What does useMemo do in My reports?**

It derives a combined list from personal lost and found arrays while preserving an item type for update and delete routes.

**127. Why combine type and ID in a React key?**

Lost and found tables can both have ID 1. A composite UI key prevents a collision in a combined list.

**128. Why use FormData for images?**

The endpoint expects multipart data with an image field. The browser supplies a boundary when the client avoids overriding Content-Type.

**129. How do previews avoid retaining memory?**

Photo creates an object URL for a selected file and revokes it on replacement or unmount.

**130. What caused the original broken layout?**

Several JSX class names had no matching CSS rules. The intended flex and grid layouts never applied.

**131. How does mobile navigation work?**

Media queries hide the fixed rail below the desktop threshold. React tracks the drawer, manages focus, closes on Escape and makes the background inert.

**132. How are updates from a second user detected?**

Navigating, refreshing or refocusing triggers reads. There is no always-on real-time subscription.

**133. How would you add real-time alerts?**

Consider server-sent events for one-way updates, authenticate subscriptions, handle reconnection and still fetch a canonical list after reconnecting.

## Testing, architecture and production

**134. What does MockMvc verify?**

It exercises the MVC request chain, binding, validation, configured security filters and controller responses without opening an HTTP port.

**135. Why use a separate browser test?**

A controller test cannot verify CSS, DOM events, multipart handling by the browser or React state after navigation.

**136. Why test against H2 and PostgreSQL?**

H2 is convenient for isolated feedback. PostgreSQL verifies behavior closer to the intended production dialect and locking semantics.

**137. Which tests cover authorization?**

WorkflowTest covers expired credentials, roles, disabled users, wrong actors and contact consent. ReportDeletionTest covers non-owner deletion.

**138. How does the suite protect personal data?**

Test resources select H2 and synthetic provider settings. The optional PostgreSQL path is a separate disposable database. The real upload requires explicit opt-in.

**139. How do you test a provider outage without spending credits?**

Substitute an exchange function in the WebClient test and return a provider error. Independently exercise report matching with no AI credentials.

**140. What is the difference between a build and a deployment?**

A build produces a JAR and static assets. Deployment provisions a runtime, database, credentials, networking and monitoring and starts the verified artifacts.

**141. What does CI check?**

The workflow runs Maven verify and a separate npm clean install, lint and build. It publishes build artifacts for inspection.

**142. How would you roll back a release?**

Keep the previous JAR and web bundle together. Check schema compatibility, switch traffic back, verify key reads and preserve new records.

**143. What if the UI gets HTML instead of JSON?**

Check that the proxy forwards /api before the frontend fallback. Inspect HTTP content type and status without logging tokens.

**144. How would you investigate slow report creation?**

Measure candidate counts, query timings, remote call count and latency, then distinguish network waits from locking and CPU work.

**145. What is the main transaction boundary limitation?**

Initial report persistence and later matching are separate operations. A later failure may leave a saved report. A durable queue or outbox can support reliable retries.

**146. How do you protect the upload endpoint before launch?**

Require authorization, validate and decode images server-side, cap request sizes, rate-limit calls and track who owns each asset.

**147. What should logs include?**

Request IDs, operation names, durations, safe status codes and fallback counts. Avoid secrets, proof messages, contact fields and raw provider bodies.

**148. How would you improve the current source layout?**

Split HelloController by resource and App.jsx by page, move shared data loading into focused hooks and retain contract tests through the refactor.

**149. What would you tell a recruiter about project readiness?**

Core flows were tested with isolated accounts and selected live integrations. Public hosting, operational readiness and model evaluation remain distinct tasks.

**150. If the demo fails in an interview, what would you do first?**

Identify the failing boundary. Check browser status codes, server request logs, database availability and provider status in that order. Explain what still works, reproduce with synthetic data and show the relevant regression test.
