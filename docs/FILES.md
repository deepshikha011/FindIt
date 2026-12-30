# File-by-file guide

[Overview](../README.md) · [Build walkthrough](../PROJECT_EXPLANATION.md) · [Question bank](INTERVIEW.md)

Each row links to the actual source and explains how it works and why it exists. This is a reading guide to the present implementation. The original workspace arrived without commit history, so the development sequence is reconstructed from dependencies. Build caches, local editor preferences and credentials are excluded.

## Build, documentation and delivery

| File | How it works | Why it matters |
| --- | --- | --- |
| [README.md](../README.md) | Project landing page. Presents the problem, one measured example and setup steps. | Start here for the product story and decide which layer to inspect. |
| [PROJECT_EXPLANATION.md](../PROJECT_EXPLANATION.md) | Spoken project pitch, build sequence and code walkthroughs. | Rehearse with the source open beside it. |
| [docs/FILES.md](../docs/FILES.md) | This inventory links each published path to a responsibility and a review question. | Use it to orient a new contributor. |
| [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md) | Mermaid runtime, relationship and transaction diagrams plus the scoring rules. | Trace a request across boundaries without guessing from package names. |
| [docs/API.md](../docs/API.md) | Groups HTTP methods by resource and records required bodies and success shapes. | Check both the path and the identifier before debugging an operation. |
| [docs/INTERVIEW.md](../docs/INTERVIEW.md) | Question bank with concise explanations and code-specific trade-offs. | Practise a topic without memorising a script. |
| [docs/TESTING.md](../docs/TESTING.md) | Explains the automated suites, opt-in integrations and manual acceptance journey. | Separates repeatable tests from external costs. |
| [docs/DEPLOYMENT.md](../docs/DEPLOYMENT.md) | Builds two release artifacts and routes them through one HTTPS origin. | Use its preflight and rollback checks before promoting a release. |
| [docs/REVIEW.md](../docs/REVIEW.md) | Records findings, applied controls and remaining risks. | Prioritise security and maintenance work. |
| [.env.example](../.env.example) | Lists environment names with empty values. | Reference only. Never put live credentials here. |
| [.gitattributes](../.gitattributes) | Defines LF for the Unix wrapper and CRLF for Windows command scripts. | Avoid cross-platform launch failures. |
| [.gitignore](../.gitignore) | Excludes build output, private settings, local editor state and key material. | Review staged files too. Ignore rules do not remove tracked secrets. |
| [.github/workflows/verify.yml](../.github/workflows/verify.yml) | Two independent jobs run Java and Node builds on pushes and pull requests. | Inspect failures in Actions and download successful artifacts. |
| [pom.xml](../pom.xml) | Maven project model inherits Spring Boot dependency management, declares starters, integrations and test scopes. | Change dependencies here and verify both tests and packaging. |
| [.mvn/wrapper/maven-wrapper.properties](../.mvn/wrapper/maven-wrapper.properties) | Pins the distribution downloaded by the wrapper. | Inspect this before changing Maven versions. |
| [mvnw](../mvnw) | Unix bootstrap script distributed with the Maven wrapper. | Runs the same build on Linux and CI without a global Maven installation. |
| [mvnw.cmd](../mvnw.cmd) | Windows bootstrap counterpart. | Use from the root in PowerShell. |
| [scripts/Set-FindItEnvironment.ps1](../scripts/Set-FindItEnvironment.ps1) | Checks Windows scopes and uses a masked form for missing values only. | Saves settings outside the working tree. Use -CheckOnly to inspect presence. |
| [src/main/resources/application.properties](../src/main/resources/application.properties) | Configures the local JDBC connection, Hibernate update mode, port, TTL, logging and environment references. | Override development defaults before deployment. |

## Boot and infrastructure

| File | How it works | Why it matters |
| --- | --- | --- |
| [FinditApplication.java](../src/main/java/com/findit/FinditApplication.java) | Runs SpringApplication from the root com.findit package. | Component scanning reaches the nested configuration, service and controller packages. |
| [CloudinaryConfig.java](../src/main/java/com/findit/config/CloudinaryConfig.java) | Binds three provider properties and builds a Cloudinary bean from a map. | The server owns provider credentials. The browser receives image references. |
| [JinaAiConfig.java](../src/main/java/com/findit/config/JinaAiConfig.java) | Configures the WebClient base URL and bearer header. Trims edge artifacts and rejects malformed input locally. | The fallback keeps reporting possible during a configuration issue. |
| [SecurityConfig.java](../src/main/java/com/findit/config/SecurityConfig.java) | Builds the password encoder and stateless filter chain. Enables security annotations and defines protected-route 401 responses. | Distinguish authentication policy from ownership decisions. |
| [CustomUserDetailsService.java](../src/main/java/com/findit/security/CustomUserDetailsService.java) | Finds the email in UserRepository and maps role and active state to Spring UserDetails. | Current account data can change after token issuance. |
| [JwtAuthenticationFilter.java](../src/main/java/com/findit/security/JwtAuthenticationFilter.java) | OncePerRequestFilter parses the bearer header and sets a request-scoped authentication when validation succeeds. | Invalid tokens clear the context. The chain still decides access. |
| [JwtService.java](../src/main/java/com/findit/security/JwtService.java) | Decodes a Base64 signing key, issues expiring tokens and verifies signature, email, enabled state and expiry. | No contact information or role decision is needed in the token payload. |
| [GlobalExceptionHandler.java](../src/main/java/com/findit/exception/GlobalExceptionHandler.java) | Maps validation, resource, access, conflict and argument exceptions to HTTP responses. | Keeps database error details out of normal conflict messages. |
| [ResourceNotFoundException.java](../src/main/java/com/findit/exception/ResourceNotFoundException.java) | Small RuntimeException carrying a resource-specific message. | Supports orElseThrow and a single 404 mapping. |

## HTTP entry points

| File | How it works | Why it matters |
| --- | --- | --- |
| [AuthController.java](../src/main/java/com/findit/controller/AuthController.java) | Maps validated registration and login JSON onto AuthService. | Distinguishes creation from authentication by status and response type. |
| [HelloController.java](../src/main/java/com/findit/controller/HelloController.java) | Exposes both report families, lost-search methods and diagnostics using Spring MVC mappings. | Despite its name this is the entry point for most report requests. |
| [ImageUploadController.java](../src/main/java/com/findit/controller/ImageUploadController.java) | Consumes multipart field image and delegates to ImageUploadService. | FormData must use that exact field name. |
| [ClaimController.java](../src/main/java/com/findit/controller/ClaimController.java) | Accepts a match ID on submission and claim IDs for review, contact and handover. | Separates finder and claimant operations. USER role is required. |
| [MatchController.java](../src/main/java/com/findit/controller/MatchController.java) | Returns the current account’s match list through MatchService. | The read request retrieves persisted results without invoking AI. |
| [NotificationController.java](../src/main/java/com/findit/controller/NotificationController.java) | Exposes all, unread and mark-read operations to the USER role. | The update response has an empty body. |
| [UserController.java](../src/main/java/com/findit/controller/UserController.java) | Reads and writes signed-in contact preferences. The read response disables storage by caches. | Callers cannot select another user ID. |

## Request and response contracts

| File | How it works | Why it matters |
| --- | --- | --- |
| [ApiResponse.java](../src/main/java/com/findit/dto/ApiResponse.java) | Generic success, message and data fields wrap report responses and handled errors. | Check the JSON envelope before treating a payload as an array. |
| [UserRegistrationRequest.java](../src/main/java/com/findit/dto/UserRegistrationRequest.java) | Validates full name, email, minimum password length and optional phone input. | Role is assigned by the service. |
| [UserLoginRequest.java](../src/main/java/com/findit/dto/UserLoginRequest.java) | Validates nonblank email and password and checks email syntax. | Login requires fewer fields than registration. |
| [UserLoginResponse.java](../src/main/java/com/findit/dto/UserLoginResponse.java) | Carries user ID, display name, email, role and signed token. | Persist only what is needed for the browser session. |
| [UserResponse.java](../src/main/java/com/findit/dto/UserResponse.java) | Registration result includes account details and creation time without the password hash. | Do not reuse this as a community profile. |
| [LostItemRequest.java](../src/main/java/com/findit/dto/LostItemRequest.java) | Captures required name, category, colour, location and LocalDate dateLost plus optional description, brand and image references. | Used for both creation and replacement. |
| [FoundItemRequest.java](../src/main/java/com/findit/dto/FoundItemRequest.java) | Parallel contract with dateFound and image metadata. | The requester cannot set availability directly. |
| [LostItemResponse.java](../src/main/java/com/findit/dto/LostItemResponse.java) | Maps display fields, date and optional image references without a nested account entity. | Obtain ownership from the dedicated personal list. |
| [FoundItemResponse.java](../src/main/java/com/findit/dto/FoundItemResponse.java) | Adds the found report’s status and optional image metadata to the display contract. | Availability informs the claim button. |
| [MatchCandidateResponse.java](../src/main/java/com/findit/dto/MatchCandidateResponse.java) | Three fields carry lost ID, found ID and score from a matching pass. | An internal result separate from the richer match card. |
| [MatchResponse.java](../src/main/java/com/findit/dto/MatchResponse.java) | Maps pair ID, report IDs, names, photos, score, confidence, status and creation time. | Supports comparison without serialising entity graphs. |
| [NotificationResponse.java](../src/main/java/com/findit/dto/NotificationResponse.java) | Encodes message, type, time and the boolean read property alongside ID. | One property drives both the unread list and header counter. |
| [ClaimRequest.java](../src/main/java/com/findit/dto/ClaimRequest.java) | Requires a positive match ID and nonblank ownership proof. | The caller identity comes from the authenticated context. |
| [ClaimResponse.java](../src/main/java/com/findit/dto/ClaimResponse.java) | Exposes claimant name, proof, status, item status, time and identifiers. | Both tabs share this shape and join to matching summaries by ID. |
| [ContactPreferenceRequest.java](../src/main/java/com/findit/dto/ContactPreferenceRequest.java) | Two booleans replace email and phone sharing choices. | Send both flags because omitted primitive booleans become false. |
| [ContactShareResponse.java](../src/main/java/com/findit/dto/ContactShareResponse.java) | Holds finder name and conditionally populated contact fields. | Null values represent unavailable channels. No entire user record is exposed. |

## Persistence model and states

| File | How it works | Why it matters |
| --- | --- | --- |
| [User.java](../src/main/java/com/findit/entity/User.java) | Defines generated ID, unique email, encoded password, role, active state, timestamps and consent flags. | One owner can create many reports. Contact flags start false. |
| [LostItem.java](../src/main/java/com/findit/entity/LostItem.java) | Stores descriptive fields, dateLost, optional image references and a lazy owner association. | An accepted claim determines resolution without another status field. |
| [FoundItem.java](../src/main/java/com/findit/entity/FoundItem.java) | Stores dateFound, owner, descriptive fields, photo references and string-backed availability. | The finder controls handover through the claim service. |
| [ItemStatus.java](../src/main/java/com/findit/entity/ItemStatus.java) | AVAILABLE, CLAIMED and RETURNED describe custody. | Keep physical return separate from an approval. |
| [Match.java](../src/main/java/com/findit/entity/Match.java) | Two lazy report links form a unique pair with score, level, decision and creation time. | Represents a many-to-many candidate relation with its own attributes. |
| [Claim.java](../src/main/java/com/findit/entity/Claim.java) | Links match, claimant, optional reviewer, proof, decision and timestamps. | Keeps an audit record across rejection and resubmission. |
| [Notification.java](../src/main/java/com/findit/entity/Notification.java) | Stores recipient, message, type, read flag and automatically assigned creation time. | The feed is persisted even when the recipient is offline. |
| [ClaimStatus.java](../src/main/java/com/findit/enums/ClaimStatus.java) | PENDING, ACCEPTED and REJECTED describe the ownership request. | ACCEPTED unlocks the contact policy. |
| [MatchLevel.java](../src/main/java/com/findit/enums/MatchLevel.java) | MEDIUM and HIGH classify qualifying scores. | Inspect status before displaying a historic confidence value. |
| [MatchStatus.java](../src/main/java/com/findit/enums/MatchStatus.java) | PENDING, CONFIRMED and REJECTED track the pair. | Rejecting one claim does not necessarily reject a still-valid pair. |
| [UserRole.java](../src/main/java/com/findit/enums/UserRole.java) | USER and ADMIN define the available authorities. | Spring prefixes roles when constructing authorities. No automatic hierarchy is configured. |

## Repository interfaces

| File | How it works | Why it matters |
| --- | --- | --- |
| [UserRepository.java](../src/main/java/com/findit/repository/UserRepository.java) | Derived email lookup and existence check plus inherited JPA operations. | Supports both registration and request authentication. |
| [LostItemRepository.java](../src/main/java/com/findit/repository/LostItemRepository.java) | Derived searches, ownership lists, pessimistic lookup and a JPQL query for optional filters. | An empty trimmed filter disables that criterion. |
| [FoundItemRepository.java](../src/main/java/com/findit/repository/FoundItemRepository.java) | Retrieves items by user or availability and exposes a write-locked lookup. | Matching and claim decisions need different reads. |
| [MatchRepository.java](../src/main/java/com/findit/repository/MatchRepository.java) | Looks up pairs, returns involved report IDs, enumerates competing pairs and guards cleanup with a claim count. | Flush linked match removals before deleting a parent. |
| [ClaimRepository.java](../src/main/java/com/findit/repository/ClaimRepository.java) | Traverses match ownership for review lists, checks active or accepted decisions and locates competitors. | The scalar match ID query allows locking before loading mutable claim state. |
| [NotificationRepository.java](../src/main/java/com/findit/repository/NotificationRepository.java) | Derived recipient and unread queries sort by descending creation time. | No client-supplied account ID is needed. |

## Business logic

| File | How it works | Why it matters |
| --- | --- | --- |
| [AuthService.java](../src/main/java/com/findit/service/AuthService.java) | Checks duplicates, encodes credentials, verifies active login and delegates token creation. | BCrypt matching accounts for the salt in the stored hash. |
| [LostItemService.java](../src/main/java/com/findit/service/LostItemService.java) | Attaches the current user, maps DTOs, handles searches and reruns matching on meaningful edits. | Only authorised changes proceed. Claim-linked deletions return conflicts. |
| [FoundItemService.java](../src/main/java/com/findit/service/FoundItemService.java) | Creates an available report, runs matching, protects resolved edits and handles safe deletion. | The found report participates in approval locking. |
| [MatchingService.java](../src/main/java/com/findit/service/MatchingService.java) | Selects candidates, applies structured weights, blends AI, rescans edits, removes obsolete pairs and notifies both users. | Study comparePair and calculateAiEnhancedScore together. |
| [AiMatchingService.java](../src/main/java/com/findit/service/AiMatchingService.java) | Builds comparable texts, selects one of four photo paths and combines cosine values in a result record. | Supports both text-only and multimodal reports. |
| [JinaEmbeddingService.java](../src/main/java/com/findit/service/JinaEmbeddingService.java) | Posts normalized embedding requests, validates the returned list and converts numeric values to doubles. | HTTP failures are logged by status without returning the provider body. |
| [SimilarityService.java](../src/main/java/com/findit/service/SimilarityService.java) | Accumulates a dot product and squared norms with checks for dimension and zero length. | Cosine similarity takes linear time in vector dimension. |
| [MatchService.java](../src/main/java/com/findit/service/MatchService.java) | Reads matches from each ownership direction and deduplicates in a LinkedHashMap. | The view preserves encounter order without promising newest-first sorting. |
| [ClaimService.java](../src/main/java/com/findit/service/ClaimService.java) | Locks report rows, validates claims, records decisions, rejects competitors, confirms handover and creates notifications. | Read lockPair, requireAvailable, reviewClaim and closeAlternatives in that order. |
| [ClaimContactService.java](../src/main/java/com/findit/service/ClaimContactService.java) | Loads the signed-in claimant and accepted claim in a read transaction. Applies mutual consent to each contact channel. | Prevents other users from viewing a finder’s private details. |
| [UserService.java](../src/main/java/com/findit/service/UserService.java) | Loads the authenticated account, maps contact settings to a record and saves both preferences. | Changes affect future contact retrieval. |
| [NotificationService.java](../src/main/java/com/findit/service/NotificationService.java) | Creates typed messages, maps user-specific lists and checks ownership before marking an entry read. | Prevents one user from changing someone else’s feed. |
| [ImageUploadService.java](../src/main/java/com/findit/service/ImageUploadService.java) | Uploads multipart bytes to the findit/items folder and maps secure_url and public_id to frontend field names. | The report stores references. Removing a preview does not delete a remote asset. |

## Browser application

| File | How it works | Why it matters |
| --- | --- | --- |
| [frontend/index.html](../frontend/index.html) | Supplies the viewport, page title, icon and root element. | The module entry mounts into this element. |
| [frontend/src/main.jsx](../frontend/src/main.jsx) | Mounts App in StrictMode and loads base CSS before component styles. | Loading both styles in order fixed an important integration boundary. |
| [frontend/src/App.jsx](../frontend/src/App.jsx) | Controls session restoration, navigation, abortable list requests, report CRUD, matching views and notification counts. | Follow pageLists, submitReport, deleteReport and markRead. The source remains a refactoring candidate. |
| [frontend/src/Features.jsx](../frontend/src/Features.jsx) | Exports Dialog, Tabs, Filters, Photo, MatchActions, Claims and Profile. | Native dialogs, temporary object URLs and consent settings live here. |
| [frontend/src/api.js](../frontend/src/api.js) | Combines the API prefix, bearer header, multipart handling, wrappers, HTTP errors and expiry event. | Callers need no duplicate token logic. |
| [frontend/src/index.css](../frontend/src/index.css) | Defines palette, type, forms, focus visibility and reduced motion. | Base rules apply throughout the app. |
| [frontend/src/App.css](../frontend/src/App.css) | Provides the sidebar, grids, cards, dialogs, status styling and responsive breakpoints. | Check JSX class names when a component appears unstyled. |
| [frontend/src/components/Matches.jsx](../frontend/src/components/Matches.jsx) | Empty placeholder from an earlier layout. | Match rendering is currently in App.jsx and Features.jsx. |
| [frontend/src/components/Matches.css](../frontend/src/components/Matches.css) | Empty placeholder. | Match styles currently live in App.css. |
| [frontend/src/components/Notifications.jsx](../frontend/src/components/Notifications.jsx) | Empty placeholder. | Notification rendering currently lives in App.jsx. |
| [frontend/src/components/Notifications.css](../frontend/src/components/Notifications.css) | Empty placeholder. | Notification styles currently live in App.css. |
| [frontend/src/assets/hero.png](../frontend/src/assets/hero.png) | Bundled starter image, currently unused. | The dashboard illustration uses markup and CSS. |
| [frontend/src/assets/react.svg](../frontend/src/assets/react.svg) | Starter React artwork, currently unused. | Framework artwork is separate from the active brand. |
| [frontend/src/assets/vite.svg](../frontend/src/assets/vite.svg) | Starter Vite artwork, currently unused. | The browser tab points to the public FindIt icon. |
| [frontend/public/favicon.svg](../frontend/public/favicon.svg) | Vector location marker and checkmark used on the tab and in the README. | Scales without a raster dependency. |
| [frontend/public/icons.svg](../frontend/public/icons.svg) | Static icon resource retained in the public folder. | Current navigation uses inline SVG paths in App.jsx. |
| [frontend/package.json](../frontend/package.json) | Declares React, Vite, plugins, ESLint and npm scripts. | Source of requested dependency ranges. |
| [frontend/package-lock.json](../frontend/package-lock.json) | npm-generated resolution and integrity data. | Commit alongside dependency changes so npm ci reproduces the tree. |
| [frontend/vite.config.js](../frontend/vite.config.js) | Activates the React plugin, development port and API proxy. | Relative paths work in development. Production needs its own proxy. |
| [frontend/eslint.config.js](../frontend/eslint.config.js) | Flat configuration combines JavaScript, React Hooks and refresh rules. | Lint catches unused variables and hook mistakes before build. |
| [frontend/.gitignore](../frontend/.gitignore) | Excludes dependencies, build results, logs and local tools. | Keeps the browser package reproducible. |
| [frontend/README.md](../frontend/README.md) | Frontend setup and navigation notes. | Quick reference for someone opening only this folder. |

## Test code

| File | How it works | Why it matters |
| --- | --- | --- |
| [src/test/resources/application.properties](../src/test/resources/application.properties) | Overrides runtime settings with in-memory H2 and isolated provider defaults. | Avoids using the normal PostgreSQL database in the standard suite. |
| [FinditApplicationTests.java](../src/test/java/com/findit/FinditApplicationTests.java) | Loads the Spring context using the test resource settings. | Detects missing beans and startup errors. |
| [JinaAiConfigTest.java](../src/test/java/com/findit/JinaAiConfigTest.java) | Injects a synthetic exchange function to inspect outgoing headers and simulate provider responses. | Reproduces control-character failures without a live token. |
| [ReportDeletionTest.java](../src/test/java/com/findit/ReportDeletionTest.java) | Creates entity fixtures and submits authenticated MockMvc deletion requests. | Checks ownership, foreign-key ordering and history for every claim status. |
| [WorkflowTest.java](../src/test/java/com/findit/WorkflowTest.java) | Creates test identities, exercises real filters and services, and uses a barrier to race two approvals. | Runs on H2 by default and optionally an isolated PostgreSQL instance. |
| [CloudinaryUploadIT.java](../src/test/java/com/findit/CloudinaryUploadIT.java) | Constructs a small synthetic PNG and submits it through a standalone multipart controller test. | Requires an explicit opt-in and leaves one asset in the provider account. |
