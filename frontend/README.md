# FindIt web client

[Full setup](../README.md) · [API reference](../docs/API.md) · [File guide](../docs/FILES.md)

Run these commands from this folder with Node 22.18 or newer in the 22.x line and npm.

```sh
npm ci
npm run dev
npm run lint
npm run build
```

Vite serves the app at http://localhost:5173 and proxies /api to Spring Boot on port 8081. Start the backend from the repository root in another terminal. No provider credentials belong in this package.

- [main.jsx](src/main.jsx) mounts React and loads the base and app stylesheets.
- [App.jsx](src/App.jsx) owns login, navigation, data loading and report forms.
- [Features.jsx](src/Features.jsx) contains comparison, claim, photo and settings components.
- [api.js](src/api.js) handles sessions, multipart bodies, error responses and empty 204 replies.

Serve the contents of dist through the same HTTPS origin as /api in production. See the [release runbook](../docs/DEPLOYMENT.md).
