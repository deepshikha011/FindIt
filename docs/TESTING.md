# Verification and demo script

[Overview](../README.md) · [HTTP contracts](API.md) · [Release](DEPLOYMENT.md)

## Repeatable checks

```powershell
.\mvnw.cmd -B verify
npm --prefix frontend ci
npm --prefix frontend run lint
npm --prefix frontend run build
```

| Suite | What it proves |
| --- | --- |
| [FinditApplicationTests](../src/test/java/com/findit/FinditApplicationTests.java) | Spring can construct the test application. |
| [JinaAiConfigTest](../src/test/java/com/findit/JinaAiConfigTest.java) | Simulated responses exercise header normalization, invalid input, embedding parsing and upstream error redaction. |
| [ReportDeletionTest](../src/test/java/com/findit/ReportDeletionTest.java) | Authenticated deletion removes unclaimed pairs, protects other people’s reports and retains all claim states. |
| [WorkflowTest](../src/test/java/com/findit/WorkflowTest.java) | MockMvc exercises registration, login, rematching, notifications, disabled accounts, role checks, expiry, approval races, consent and handover. |
| [CloudinaryUploadIT](../src/test/java/com/findit/CloudinaryUploadIT.java) | Separately authorized live integration check. Creates and keeps a synthetic image. Excluded from the normal unit test pattern. |

The default run uses H2 and does not require production credentials. A separate PostgreSQL workflow run needs a **disposable** loopback cluster with a new database `findit_ephemeral_test`, login `findit_test`, a random high port in 49152–65535 and a test-only password. Supply `FINDIT_TEST_PG_PORT` and `FINDIT_TEST_PG_PASSWORD` to that process and run `.\mvnw.cmd "-Dtest=WorkflowTest" test`. The test creates records. Never point this at an existing application database.

For an explicitly authorized Cloudinary check only, supply the three Cloudinary settings, set `FINDIT_UPLOAD_TEST` to `enabled` and run `.\mvnw.cmd "-Dtest=CloudinaryUploadIT" test`. Remove the opt-in setting afterwards. This uses provider storage. Actual Jina connectivity must be checked separately from the stubbed tests.

## Six-minute demonstration

Use a fresh test database and isolated browser sessions. Never show real contact info, private proofs or authentication headers on screen.

1. Sign in as the owner and report a blue canvas backpack lost at the library. Use a date and brand. Confirm the dashboard count before visiting My reports.
2. In a separate browser profile, sign in as the finder. Report the same attributes and date. With structured matching only, identical populated fields score 100. With Jina enabled, inspect the combined score. Both accounts should receive notifications. A self-report should not generate a pair.
3. Change colour on one side, refresh and explain why the score changes. A surviving pair should keep its ID. Restore the colour before continuing.
4. From the owner’s matches, submit a private detail such as the fictional initials inside a pocket. The finder sees the proof in Received. A third account must not see the contact.
5. Reject once. Confirm the owner receives a rejection and can submit again while the item is available. Approve the second request. The winning match should read CONFIRMED and the found report CLAIMED.
6. Check contact before and after both parties enable email. Keep phone disabled for one person and verify it stays hidden. The finder selects **Mark as returned** after physical handover. Check RETURNED and the notification.
7. Delete a separate unclaimed test report. A report with claim history should remain and show a conflict. Review a 390 × 844 viewport and a desktop viewport.
8. Log out. Verify the sign-in screen and cleared session. An expired protected session should show a sign-in message. A forbidden operation should preserve authentication.

## Troubleshooting

| Observation | Inspect |
| --- | --- |
| No candidate | Same owner, resolved report, availability, existing pair or score below 60 |
| Traditional matching only | Backend startup warning, provider status, raw key format and process inheritance. Avoid printing the key. |
| 403 on a claim | Role, finder or owner identity, and which account signed in |
| 409 on deletion | A claim references a match linked to that report |
| Counts appear missing | Inspect failed list names and status codes. Missing data is not a zero count. |
| Vite command lock | Reuse the server already listening on 5173 |
| Blank or default layout | Check the stylesheet imports and the JSX class names against App.css |
