<p align="center"><img src="frontend/public/favicon.svg" width="84" alt="FindIt logo"></p>

<h1 align="center">FindIt</h1>
<p align="center"><strong>AI-assisted lost and found for a community</strong></p>
<p align="center">Report a missing item, compare possible matches, verify ownership and confirm the handover.</p>

<p align="center"><a href="https://github.com/deepshikha011/FindIt/actions/workflows/verify.yml"><img src="https://github.com/deepshikha011/FindIt/actions/workflows/verify.yml/badge.svg" alt="Build and test results"></a></p>

[Quick start](#quick-start) · [Architecture](docs/ARCHITECTURE.md) · [API](docs/API.md) · [File guide](docs/FILES.md) · [Interview handbook](PROJECT_EXPLANATION.md) · [Deployment](docs/DEPLOYMENT.md)

## Why FindIt exists

Someone reports a navy backpack missing near a library. Someone else reports a dark blue bag found at the same place. A keyword search can miss the connection, while publishing phone numbers in both reports exposes people before they know who is responding.

FindIt combines structured comparisons with optional text and image embeddings. The finder reviews private ownership evidence. After approval, the claimant sees only the finder’s contact methods that **both people enabled**. The finder records the actual return separately.

## A report’s journey

```mermaid
flowchart LR
  L["Lost report"] --> M{"Score ≥ 60?"}
  F["Found report"] --> M
  M -->|Yes| N["Notify both people"]
  N --> C["Claim with evidence"]
  C --> R{"Finder review"}
  R -->|Reject| X["Notify claimant"]
  R -->|Approve| A["Close competing claims"]
  A --> P["Consent-based contact"]
  P --> H["Confirm return"]
```

| What the user sees | Engineering decision |
| --- | --- |
| Personal dashboard, search and report editor | React loads authenticated lists separately and distinguishes failed requests from zero results. |
| Suggested pairs and confidence levels | The backend checks ownership, scores candidates and stores a unique lost/found pair. Edits trigger rescoring. |
| Claims and a record of the decision | A transaction locks both reports before approval. A competing approval receives HTTP 409. |
| A private contact view | The server checks the claimant, decision and current sharing preferences on each request. |
| Responsive navigation | A desktop sidebar becomes a collapsible drawer at 900 CSS pixels. |

## How a match earns 87 points

In a live text comparison, the structured score was **80** and the rounded Jina score was **94**. Integer averaging produced **87**, a high-confidence suggestion. This example illustrates the calculation. It does not measure model accuracy or prove ownership.

| Name | Category | Colour | Brand | Location | Date | Maximum |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 25 | 10 | 15 | 20 | 20 | 10 | 100 |

The system uses the structured score alone when Jina is unavailable. Scores of 60–84 are medium and 85–100 are high. [See the math, edge cases and costs](docs/ARCHITECTURE.md#matching).

## Stack and project structure

| Location | Responsibility |
| --- | --- |
| [Backend](src/main/java/com/findit) | Java 21, Spring Boot 4.2.0, Spring MVC, Security, Validation, JPA, Hibernate, JJWT and WebClient |
| [Frontend](frontend/src) | React 19, Vite 8, JavaScript, Fetch and CSS |
| [Data model](src/main/java/com/findit/entity) | PostgreSQL stores accounts, reports, matches, claims and notifications. Cloudinary stores uploaded images. |
| [Tests](src/test/java/com/findit) | JUnit, MockMvc, H2, optional isolated PostgreSQL and an opt-in external upload check |
| [Automation](.github/workflows/verify.yml) | GitHub Actions checks the backend and frontend and packages their outputs. |

## Quick start

Use JDK 21, Node.js 22.18 or a compatible newer 22.x release, npm and PostgreSQL. The Maven wrapper is included. Run from the repository root in PowerShell.

```powershell
git clone https://github.com/deepshikha011/FindIt.git
cd FindIt
```

1. **Prepare PostgreSQL.** In pgAdmin create a development database named `findit_db` owned by a local application login. The default connection is `localhost:5432`. The application uses Hibernate schema updates for local development. Use a dedicated empty database on first setup.
2. **Configure the backend.** See [.env.example](.env.example) for the names. On Windows run `.\scripts\Set-FindItEnvironment.ps1`. It prompts only for missing persistent settings. Restart VS Code after saving and open a new terminal. The app reads environment variables directly. A copied .env file alone has no effect.
3. **Start Spring Boot.**

```powershell
.\mvnw.cmd spring-boot:run
```

4. **Start React in a second terminal.**

```powershell
cd frontend
npm ci
npm run dev
```

Open [localhost:5173](http://localhost:5173). Vite forwards `/api` to port 8081. If Vite reports an existing process, use that instance.

| Variable | Value to supply locally |
| --- | --- |
| `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL application login and password |
| `JWT_SECRET` | Base64 encoding of at least 32 random bytes. Keep the same value across restarts. |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Backend Cloudinary settings. Supply valid credentials to upload photos. |
| `JINA_API_KEY` | Optional raw key, without a Bearer prefix. Omit for structured matching only. |

Keep secrets out of the repository, screenshots and Vite variables. [Environment and production instructions](docs/DEPLOYMENT.md).

## Run checks

```powershell
.\mvnw.cmd verify
npm --prefix frontend ci
npm --prefix frontend run lint
npm --prefix frontend run build
```

Default backend tests use an in-memory database and isolated settings. The live Cloudinary upload is opt-in. [Test coverage and two-account walkthrough](docs/TESTING.md).

## Explore the code

- **Start with a request** in [HelloController](src/main/java/com/findit/controller/HelloController.java), then follow [MatchingService](src/main/java/com/findit/service/MatchingService.java) and [ClaimService](src/main/java/com/findit/service/ClaimService.java).
- **Trace an API response** from [api.js](frontend/src/api.js) through [App.jsx](frontend/src/App.jsx) and [Features.jsx](frontend/src/Features.jsx).
- **Review the main decisions** in [the project explanation](PROJECT_EXPLANATION.md), [the interview question bank](docs/INTERVIEW.md) and [the security and quality review](docs/REVIEW.md).

## Current limits

Matching scans candidates synchronously. Large collections will need candidate filtering, caching and background work. The finder judges evidence manually. Reports and image links are visible to signed-in community members, so keep private identifying details for the claim. Before public deployment, review upload controls, database migrations, abuse limits and privacy requirements in the [release checklist](docs/DEPLOYMENT.md).
