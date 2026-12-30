# FindIt · Project explanation and interview handbook

[Repository](README.md) · [Interview questions](docs/INTERVIEW.md) · [Every file](docs/FILES.md) · [Diagrams](docs/ARCHITECTURE.md) · [Demo](docs/TESTING.md)

## Two-minute explanation

> I built FindIt to help people recover lost belongings without putting their contact details in community posts. A person can report something they lost, and another person can report an item they found. The application compares the reports, notifies both people about likely matches and lets the finder check ownership before sharing contact information.
>
> I used React for the interface and Spring Boot for the API. PostgreSQL stores the reports, matches, claims and notifications. Spring Security authenticates requests using signed JWTs. Each service also checks who owns the record being changed.
>
> The matching system combines a weighted comparison of six fields with Jina embeddings. For example, a live comparison scored 80 on structured data and 94 on AI similarity. The combined score was 87. That was a high-confidence suggestion, but the finder still had to review the evidence. When the AI service is unavailable, the structured method continues working.
>
> The most interesting problem was what happens when two people claim the same object. I used database transactions and pessimistic locks on the reports. The first successful approval confirms a pair and closes competing requests. The other approval receives a conflict response. I tested that race with simultaneous requests against a separate PostgreSQL instance.
>
> After approval, the claimant can see only the finder’s contact methods that both users agreed to share. The finder confirms the physical handover separately. My next improvement would be to filter candidates before calling the embedding service so reporting stays responsive as the number of items grows.

Use first-person statements you can explain and demonstrate. Be transparent about assistance, tools and the code you reviewed. The example score belongs to one comparison. No accuracy or user-scale study has been conducted.

## How to explain the design on a whiteboard

Draw five boxes for React, Spring Security, MVC controllers, services and PostgreSQL. Draw Cloudinary beside upload and Jina beside matching. Add arrows in this order.

1. React serializes a form, attaches a bearer token and posts to `/api/items/lost`.
2. The security filter authenticates the account. MVC binds JSON to LostItemRequest and validates required fields.
3. LostItemService maps the request to an entity and attaches the authenticated user. The browser cannot choose the owner.
4. The repository saves the report. MatchingService selects eligible opposite reports and invokes AiMatchingService for each eligible comparison.
5. Match and notification rows are written for new matches. The response contains a report DTO. React reloads related collections.
6. ClaimService later uses the **match ID** to accept a submission. Claim review and contact access use the **claim ID**.

If asked about trust boundaries, circle the browser-to-server line, the external provider calls and the database transaction. Each has a separate failure mode.

## Rebuilding the application in a sensible order

This is a practical reconstruction from the current code. It does not claim a historical commit sequence.

| Step | Build | How to show it works |
| --- | --- | --- |
| 1 | Define Java 21 and starters in pom.xml. Boot the root application and test context. | Run the context test with isolated settings. |
| 2 | Define User, reports, Match, Claim and Notification plus repositories. | Point out generated IDs, foreign keys and the composite pair constraint. |
| 3 | Add validated request DTOs and response projections. | Ask what a caller could change if an entity were bound directly. |
| 4 | Implement registration, BCrypt, JWT creation, request authentication and role interception. | Compare a missing token, disabled account and non-owner. |
| 5 | Add CRUD, owner checks and lost search. | Use My reports for ownership and test both update and deletion. |
| 6 | Add the structured scorer before the provider integration. | Calculate an exact match and a partial match by hand. |
| 7 | Add Jina, cosine similarity, image combinations, provider errors and fallback. | Demonstrate a no-photo comparison and an offline comparison. |
| 8 | Store matches, notifications and ownership claims. | Trace the same pair through submission, rejection, resubmission and approval. |
| 9 | Add privacy settings, locked decisions and return confirmation. | Show one winning approval and consent-dependent fields. |
| 10 | Mount React, build the shared API client and connect pages. | Explain the CSS selectors, partial failures, tab focus and session expiry. |
| 11 | Package, test and prepare the repository. | Run the verification commands and discuss remaining launch risks. |

## Why this stack

**Java and Spring Boot.** Java types make state transitions and request contracts explicit. Spring supplies routing, dependency injection, validation, security and transaction boundaries. Constructor injection makes required collaborators visible. For example, ClaimService needs the report repositories to lock rows and NotificationService to record decisions.

**PostgreSQL and JPA.** Ownership, many candidate pairs and historical claims form a relational model. PostgreSQL enforces foreign keys and composite uniqueness and supports row locking. JPA maps entities, Hibernate implements persistence and Spring Data generates repository implementations. H2 speeds up local tests but cannot establish PostgreSQL-specific concurrency behavior on its own.

**React and Vite.** React renders state changes without rebuilding every page manually. Reusable form, modal and filter components reduce duplication. Vite supplies development tooling and creates a production bundle. The current app uses page state rather than a URL router, so deep links and browser history are future work.

## Follow the code

### Login and identity

Read [AuthController](src/main/java/com/findit/controller/AuthController.java), [AuthService](src/main/java/com/findit/service/AuthService.java), [JwtService](src/main/java/com/findit/security/JwtService.java) and [JwtAuthenticationFilter](src/main/java/com/findit/security/JwtAuthenticationFilter.java).

A DTO describes the input or output of a request. An entity describes stored state and relationships. During registration the server constructs User, fixes its role and hashes the supplied password. Login checks the submitted password using BCrypt’s matches method. BCrypt includes a salt and cost in its encoded result. There is no password decryption step.

JWT signing lets the backend detect modified claims. Anyone holding the token can read the payload, so signing is not confidentiality. The server reloads the account on each protected request. This permits disabled-account checks but adds a lookup. The browser keeps credentials in tab session storage. Refresh restores the UI and the server validates each protected request.

### Worked matching calculation

Suppose both reports say “Backpack”, “Bags”, “Blue” and “Library”. The lost report has a brand while the found report omits it. Both dates are equal.

| Component | Earned |
| --- | ---: |
| Item name | 25 |
| Category | 10 |
| Colour | 15 |
| Brand | 0 |
| Location | 20 |
| Date | 10 |
| **Structured score** | **80** |

If the AI score is 94, the final score is 87. If Jina fails, the score is 80. The example inputs illustrate one way to obtain 80. The observed 80/94/87 result does not establish which individual fields contributed.

**Why cosine?** Embeddings represent content as vectors. For vectors [1,0] and [1,1], the dot product is 1 and the lengths are 1 and √2. Their cosine is about 0.707. It describes directional similarity, not a probability of ownership. The application caps the combined similarity to the range 0–1. A zero-length vector would make division undefined, so the service rejects it.

**Why these weights?** They are manually selected heuristics. Brand and location often distinguish similar items, while a date may be approximate. A responsible next step is a labelled set of matching and nonmatching pairs. Measure precision and recall across thresholds and inspect mistakes by category before changing weights.

### Race between two claims

Read [ClaimService](src/main/java/com/findit/service/ClaimService.java) next to [WorkflowTest](src/test/java/com/findit/WorkflowTest.java).

Two requests can both read AVAILABLE before either writes. A transaction alone at ordinary isolation does not guarantee a single winner. The service retrieves report IDs, locks the lost row and then the found row, loads the decision and checks eligibility. If two requests share a found item, the second waits for the first transaction. The first approves one claim, marks the report CLAIMED and rejects pending alternatives. The second sees the new state and receives 409. A consistent lock order reduces deadlock risk. It does not prove every possible interleaving is safe.

A rejected claim remains part of history. An otherwise active pair may receive a later submission. Approval does not mean the object has changed hands, so the finder separately confirms return. Contact preferences are read when contact is requested. Previously viewed data cannot be recalled.

### React integration and failure handling

[App.jsx](frontend/src/App.jsx) loads the lists for each screen using Promise.allSettled. Failed lists become unavailable, while successful lists remain useful. AbortController cancels obsolete reads when navigation changes. Refresh on focus is useful for two people in separate sessions but does not provide instant server push.

[api.js](frontend/src/api.js) avoids adding a JSON content type to FormData, handles empty responses, interprets the success envelope and dispatches an expiry event for a protected 401. Profile and item actions preserve the session on permission errors. The server checks the resource owner even if the UI has hidden the action.

### Problems worth discussing

| Symptom | Diagnosis | Change and evidence |
| --- | --- | --- |
| Sidebar above dashboard | The stylesheet used different selectors from the rendered JSX. | Align selectors and test desktop and mobile widths. |
| Personal totals looked empty | The overview originally loaded only community lists. | Fetch personal reports and matches on entry and show unavailable data separately. |
| Jina failed immediately | A terminal paste produced a single control character. | Verify key presence privately, restore the actual key, validate header input and test fallback. |
| Deleting matched reports could fail | A match can reference the parent report. An empty 403 alone could not identify the precise cause. | Check ownership, protect history and delete unclaimed dependencies transactionally. |
| Two finders’ decisions could conflict | Reads and writes needed a shared lock boundary. | Race two requests in the test and assert one 200 and one 409. |
| Old approval after editing | A pending claim could remain after the match became inactive. | Reject the stale approval and preserve history. |

## Preparing for an interview

For a five-minute demo, follow [the acceptance script](docs/TESTING.md). Keep the [file guide](docs/FILES.md) open for navigation. Practise answering the [question bank](docs/INTERVIEW.md) aloud. For each topic, name the requirement, point to the method, explain one alternative and identify the test or limitation.

Be precise about what you have measured. The application has real provider integrations, a local PostgreSQL workflow and automated regression coverage. The repository does not establish production traffic, uptime, model accuracy, accessibility certification or a deployed public service.
