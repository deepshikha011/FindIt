# Architecture and decisions

[Overview](../README.md) · [File map](FILES.md) · [HTTP contracts](API.md)

## Runtime

```mermaid
flowchart TB
  subgraph Client["Browser"]
    Views["React views and forms"] --> Fetch["api.js · Fetch"]
    Session["sessionStorage"] --> Fetch
  end
  Fetch -->|"/api over HTTP locally or HTTPS in production"| Edge["Vite proxy or deployed reverse proxy"]
  subgraph Application["Spring Boot · Java 21"]
    Security["JWT filter and Spring Security"] --> MVC["MVC controllers and validation"]
    MVC --> Services["Report, match, claim and account services"]
    Services --> Persistence["Spring Data JPA and Hibernate"]
    Services --> Embeddings["WebClient"]
    Services --> Upload["Cloudinary SDK"]
    MVC -. exceptions .-> Advice["GlobalExceptionHandler"]
  end
  Edge --> Security
  Persistence --> DB[("PostgreSQL")]
  Embeddings --> AI["Jina embeddings"]
  Upload --> Cloud["Cloudinary"]
  Cloud -. image delivery .-> Views
```

The API is a single Spring Boot application. MVC receives the request. WebClient makes outbound embedding calls and blocks while waiting. The server does not run the React development process. Production can serve the built static files and forward traffic under the same origin.

## Data relationships

```mermaid
erDiagram
    USERS ||--o{ LOST_ITEM : reports
    USERS ||--o{ FOUND_ITEM : reports
    USERS ||--o{ NOTIFICATIONS : receives
    LOST_ITEM ||--o{ MATCHES : candidate
    FOUND_ITEM ||--o{ MATCHES : candidate
    MATCHES ||--o{ CLAIMS : supports
    USERS ||--o{ CLAIMS : submits
    USERS o|--o{ CLAIMS : reviews
    USERS {
        bigint id PK
        string email UK
        string password
        string role
        boolean is_active
        boolean share_email
        boolean share_phone
    }
    LOST_ITEM {
        bigint id PK
        bigint user_id FK
        string item_name
        date date_lost
        string image_url
        string image_public_id
    }
    FOUND_ITEM {
        bigint id PK
        bigint user_id FK
        string item_name
        date date_found
        string status
    }
    MATCHES {
        bigint id PK
        bigint lost_item_id FK
        bigint found_item_id FK
        int similarity_score
        string match_level
        string status
    }
    CLAIMS {
        bigint id PK
        bigint match_id FK
        bigint claimant_id FK
        bigint reviewed_by FK
        string claim_message
        string status
        timestamp reviewed_at
    }
    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        string type
        string message
        boolean is_read
    }
```

This diagram shows selected columns and intended ownership. The two report entities currently permit a nullable user foreign key. Creation attaches the authenticated user. The unique key on `matches(lost_item_id, found_item_id)` is composite. Each report can occur in multiple pairs. A pair can have multiple historical claims. Reviewer is optional, including for automated rejections. Notifications store messages for a user without a match or claim foreign key.

## Authentication

1. Registration validates the request, checks the email, hashes the password with BCrypt and assigns USER server-side.
2. Login checks the stored hash and active flag. The signed JWT includes the email subject, issue time and expiry. Default lifetime is 86,400,000 ms.
3. The browser keeps `finditToken` and `finditUser` in sessionStorage. Fetch attaches a bearer header to protected requests.
4. The filter verifies the signature and expiry, loads current account authorities, checks the enabled flag and populates the security context for the request.
5. The URL policy requires authentication outside registration and login. Method security enforces annotated USER operations. Services check report ownership, finder or claimant identity and notification ownership.
6. An unauthenticated protected request returns 401. A denied operation returns 403. On expiry React clears session state. Local logout does not revoke a copied token.

## Matching

[MatchingService](../src/main/java/com/findit/service/MatchingService.java) compares a new lost report with available found reports, or a new found report with lost reports. It skips pairs owned by the same account, unavailable items and resolved reports. Update methods compare fields before running a new search.

**Structured component.** Trim and lowercase each string. Exact equality earns all its points. Containment in either direction earns integer half credit, so a partial item name earns 12. Empty or absent values earn zero. The weights are name 25, category 10, colour 15, brand 20 and location 20. Absolute date gaps earn 10 for the same day, 8 for 1–3 days, 5 for 4–7 and zero otherwise. A find before a loss currently receives the same treatment as the reverse gap.

**Embedding component.** [AiMatchingService](../src/main/java/com/findit/service/AiMatchingService.java) builds text from name, description, category, colour and brand. Dates and location contribute through the structured component. Jina receives that text and, if present, image URLs. The model in the client is `jina-embeddings-v5.1-omni-small` with task `text-matching`. Cosine similarity is the dot product divided by the product of vector lengths. Empty, mismatched or zero-length vectors fail validation.

| Photos | Combined AI similarity |
| --- | --- |
| Neither | Text cosine |
| One | 0.70 × text + 0.30 × image against opposite text |
| Both | 0.60 × text + 0.40 × image cosine |

Clamp the combined similarity to [0,1], multiply by 100 and round. The final score uses integer division, so (80 + 93) / 2 gives 86. A provider or calculation exception falls back to the structured value without halving it. Below 60 no new match is saved. A new qualifying pair generates two notifications. An existing qualifying pair is rescored in place. Below threshold an unclaimed pair is removed. A pair with claim history becomes inactive and cannot be approved. If scores recover it can reopen.

**Cost.** For N opposite reports and embedding dimension D, a full pass scans O(N) candidates and uses O(ND) vector arithmetic for eligible pairs. Each eligible comparison can make two to four external calls. Remote latency and repeated database queries dominate. Candidate filtering, versioned embedding caches, bounded timeouts and background processing are future improvements.

## Approval and return

```mermaid
sequenceDiagram
    actor Owner
    participant API as ClaimService
    participant DB as PostgreSQL
    actor Finder
    Owner->>API: Submit match ID and private proof
    API->>DB: Lock lost row, then found row
    API->>DB: Verify eligibility and store pending claim
    API-->>Finder: Notification in next refresh
    Finder->>API: Review claim
    API->>DB: Lock reports and reload decision state
    alt Approved
        API->>DB: Confirm pair, claim item, reject alternatives
        API-->>Owner: Approval notification
        Owner->>API: Request finder contact
        API->>DB: Verify claimant, accepted status and mutual consent
        API-->>Owner: Permitted fields only
        Finder->>API: Confirm physical return
        API->>DB: Mark found report RETURNED
    else Rejected
        API->>DB: Record decision, keep item available
        API-->>Owner: Rejection notification
    end
```

| Event | Claim | Match | Found report |
| --- | --- | --- | --- |
| Candidate created | None | PENDING | AVAILABLE |
| Claim submitted | PENDING | PENDING | AVAILABLE |
| Finder declines | REJECTED | PENDING for an otherwise active pair | AVAILABLE |
| Finder approves | ACCEPTED | CONFIRMED | CLAIMED |
| Competing pair closes | Pending claims become REJECTED | REJECTED | Only the winning found item becomes CLAIMED |
| Physical return | ACCEPTED | CONFIRMED | RETURNED |

Approvals serialize on shared report rows. The second transaction checks current state and receives 409. Other pending claims involving either winning report are closed. Lost reports have no separate status column. An accepted claim indicates resolution. The existing deletion policy keeps reports linked to any claim, including rejected decisions. Unclaimed linked matches are removed in the same transaction as their report.
