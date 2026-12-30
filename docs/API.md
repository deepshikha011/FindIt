# HTTP reference

[Overview](../README.md) · [Request flow](ARCHITECTURE.md) · [Tests](TESTING.md)

The base URL in local development is `http://localhost:8081/api`. Paths below are relative to `/api`. Only login and registration are anonymous. Send `Authorization: Bearer <token>` for protected calls. Use JSON except for image uploads. A **wrapped** response has `success`, `message` and `data`. [api.js](../frontend/src/api.js) checks failure flags, unwraps successful responses and handles direct JSON, text and empty 204 responses.

## Accounts

| Method | Path | Body | Success |
| --- | --- | --- | --- |
| POST | `/auth/register` | fullName, email, password, optional phone | 201 user without password |
| POST | `/auth/login` | email, password | 200 id, fullName, email, role, token |
| GET | `/users/contact-preferences` | — | 200 shareEmail, sharePhone, phone |
| PUT | `/users/contact-preferences` | shareEmail and sharePhone as booleans | 200 text confirmation |

Use a valid email and a password of at least eight characters on registration. Submit both preference booleans together. The read endpoint sets no-store. Registration does not issue a session.

## Reports

Substitute `lost` or `found` for `{kind}`. These routes are implemented individually in [HelloController](../src/main/java/com/findit/controller/HelloController.java).

| Method | Path | Success |
| --- | --- | --- |
| POST | `/items/{kind}` | 201 wrapped item |
| GET | `/items/{kind}` | 200 wrapped community list |
| GET | `/items/{kind}/my-items` | 200 wrapped list for the current account |
| PUT | `/items/{kind}/{id}` | 200 wrapped replacement |
| DELETE | `/items/{kind}/{id}` | 204 empty |
| POST | `/images/upload` | 200 imageUrl and imagePublicId |

Example lost report. For a found report replace `dateLost` with `dateFound`. Supply a full replacement on update, including existing image references to retain them.

```json
{
  "itemName": "Canvas backpack",
  "category": "Bags",
  "colour": "Blue",
  "location": "Library",
  "dateLost": "2026-12-30",
  "description": "Two outer pockets",
  "brand": "Example",
  "imageUrl": null,
  "imagePublicId": null
}
```

The first five fields are required. Found responses include status. Use multipart form field `image` for uploads and let the browser set the boundary. Send the returned image references with the report. An upload and a report save are separate operations.

## Search

All five routes use GET and return wrapped lost-report lists. The current browser filters loaded lists for both kinds.

| Path | Query parameters |
| --- | --- |
| `/items/lost/search` | itemName |
| `/items/lost/search/category` | category |
| `/items/lost/search/colour` | colour |
| `/items/lost/search/location` | location |
| `/items/lost/search/filters` | Optional itemName, category, colour and location |

## Matches and claims

| Method | Path | Result |
| --- | --- | --- |
| GET | `/matches/my-matches` | 200 array of pairs involving the current user |
| POST | `/claims` | 201 claim. Positive matchId and nonblank claimMessage |
| GET | `/claims/submitted` | 200 claimant’s history |
| GET | `/claims/received` | 200 finder’s review list |
| PUT | `/claims/{claimId}/approve` | 200 accepted claim |
| PUT | `/claims/{claimId}/reject` | 200 rejected claim |
| PUT | `/claims/{claimId}/return` | 200 claim with itemStatus RETURNED |
| GET | `/claims/{claimId}/contact` | 200 finderName and permitted email or phone fields |

A match includes id, both item IDs, names and image URLs, similarityScore, matchLevel, status and createdAt. A claim includes id, matchId, claimMessage, claimantName, status, itemStatus and createdAt. Use matchId to submit and the resulting **claim ID** to review or retrieve contact. A match is a suggestion. Only the lost report owner can submit proof. Only the finder can decide or confirm return.

## Notifications and diagnostics

| Method | Path | Result |
| --- | --- | --- |
| GET | `/notifications` | 200 newest-first array |
| GET | `/notifications/unread` | 200 unread array |
| PUT | `/notifications/{notificationId}/read` | 204 empty |
| GET | `/hello` | 200 text |
| GET | `/status` | 200 application status map |

Each notification has id, message, type, read and createdAt. The last two routes require authentication. Neither tests third-party uptime.

## Failure handling

| Status | Interpretation and client action |
| --- | --- |
| 400 | Check request format and validation. Field errors can appear in data. |
| 401 | Login failed or a protected request lacks valid authentication. Only protected failures end the browser session. |
| 403 | Authenticated but lacks role, ownership or permission. Keep the session. |
| 404 | Record no longer exists. Refresh the list. |
| 409 | Duplicate email, active claim, conflicting decision, inactive match, resolved edit or protected history. Read the message before retrying. |
| 5xx | Inspect server logs privately. Check whether a create already succeeded before retrying. |
