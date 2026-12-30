# Deployment runbook

[Overview](../README.md) · [Review findings](REVIEW.md) · [Acceptance tests](TESTING.md)

**Target topology** · One HTTPS origin serves the compiled React site and forwards `/api/` to a private Java process. PostgreSQL is reachable only by the application and administrators. The application needs outbound access to Cloudinary and optionally Jina. This guide prepares a release. It does not provision public infrastructure.

## 1. Configure development

Use the [Windows setup script](../scripts/Set-FindItEnvironment.ps1) for a local user account. Review the script before execution. If execution policy requires signed scripts, follow your organization’s signing process or use Windows Environment Variables manually.

```powershell
.\scripts\Set-FindItEnvironment.ps1 -CheckOnly
.\scripts\Set-FindItEnvironment.ps1
```

The first command checks presence only. The second opens a masked dialog for missing settings. Existing machine or user entries take precedence and are not overwritten. Values in the current process can prefill the dialog. Fully quit and reopen VS Code so new terminals inherit changes. To correct an existing value, edit that entry in Windows **Environment Variables → User variables**, then restart the backend. Windows user settings are persistent and readable by processes running as that user. See [Windows environment scopes](https://learn.microsoft.com/en-us/powershell/module/microsoft.powershell.core/about/about_environment_variables).

Use a secret manager to generate a random Base64 JWT signing key. Keep production values out of development. Rotating the signing key invalidates existing JWTs. The server reads the raw Jina key and adds the bearer prefix itself. The client rejects malformed values before making a request. A missing Jina key selects the fallback path.

## 2. Build from a clean checkout

Use JDK 21, the included Maven wrapper, Node 22.18 or newer in the 22.x line and the committed npm lockfile. On Linux use `bash mvnw` instead of the Windows wrapper.

```powershell
.\mvnw.cmd -B verify
npm --prefix frontend ci
npm --prefix frontend run lint
npm --prefix frontend run build
Get-FileHash .\target\findit-0.0.1-SNAPSHOT.jar -Algorithm SHA256
```

Store the JAR, `frontend/dist/` and commit ID together. The [CI workflow](../.github/workflows/verify.yml) builds both artifacts without deployment credentials. Verify the Actions run for the exact commit. Maven’s original unmodified archive is not the executable release.

## 3. Provision a staging environment

- Create a new PostgreSQL database and a dedicated application login. Take a backup and rehearse restoration before upgrades. Use encrypted connections and validate the database host certificate.
- Inject the seven names from [.env.example](../.env.example) through the platform’s secret manager. No browser build needs those values.
- Override `SPRING_DATASOURCE_URL` with the staging JDBC URL. Set `SERVER_PORT` to the assigned port. For a same-host proxy set `SERVER_ADDRESS=127.0.0.1`. For containers bind to the internal network interface and restrict ingress to the proxy.
- For a disposable blank staging schema only, the local default `update` can bootstrap tables. Capture, review and version the resulting schema before production. This repository does not yet ship migration scripts. For a provisioned production schema set `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`. Startup should fail on schema drift.
- Set explicit `SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE` and `SPRING_SERVLET_MULTIPART_MAX_REQUEST_SIZE` limits consistent with the proxy. Example staging limits are 5MB and 6MB. Add the server-side validation described in the review before public uploads.
- Run `java -jar target/findit-0.0.1-SNAPSHOT.jar` under a non-administrator service identity. Use the service manager for restart policy, logs and environment injection.

## 4. Serve the built UI

Copy the contents of `frontend/dist` to the web root. A local reverse proxy can use these location blocks inside a TLS-enabled Nginx server. Configure the certificate, DNS and HTTPS redirection separately.

```nginx
root /srv/findit/current/web;
client_max_body_size 6m;

location /api/ {
    proxy_pass http://127.0.0.1:8081;
    proxy_set_header Host $host;
    proxy_set_header X-Forwarded-Proto $scheme;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_cache off;
    add_header Cache-Control "no-store" always;
}

location / {
    try_files $uri $uri/ /index.html;
}
```

The proxy preserves the `/api` prefix. Confirm requests return JSON where expected. A 200 containing index.html indicates the UI fallback swallowed an API request. Vite’s development proxy does not ship in the production bundle.

## 5. Release gates and rollback

- [ ] Verify credential isolation, account permissions, database migrations, backup restoration, upload controls and cost limits.
- [ ] Exercise registration, matching, two concurrent approvals, contact consent and handover using dedicated staging accounts. Run the [checklist](TESTING.md).
- [ ] A request to `/api/status` without credentials should return 401. With a test identity it should return 200. Add a separate restricted readiness check for database connectivity before relying on automated rollout.
- [ ] Monitor error rate, latency, pending claims, database connection pressure, Jina fallback rates and Cloudinary failures. Keep tokens, proofs, contact details and provider responses out of telemetry.
- [ ] Retain the previous UI and JAR. Deploy them as a pair, switch traffic only after smoke tests and keep database migrations backward compatible.
- [ ] On failure, pause writes if data integrity is at risk. Restore the previous artifact pair and verify compatibility. Use a tested database restore only after assessing the effect on newer records.

Public launch still requires hosting, DNS, TLS, production credentials, operational monitoring and the unresolved controls in [REVIEW.md](REVIEW.md).
