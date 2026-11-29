# web-app

Angular user interface of the Event Ticketing Platform.

## Requirements

Node.js `^22.22.3`, `^24.15.0` or `>=26.0.0`, with npm.

## Commands

| Command | Purpose |
|---|---|
| `npm ci` | Install the exact dependencies of the lock file |
| `npm start` | Development server on `http://localhost:4200` |
| `npm run lint` | Check TypeScript and templates with ESLint |
| `npm test -- --watch=false` | Run the unit tests once (Vitest) |
| `npm run build` | Production build in `dist/` |

## API Calls

The application calls relative URLs starting with `/api`. During development, the server forwards them to `api-gateway` on `http://localhost:8080` (see `proxy.conf.json`).

## Structure

```text
src/app/
├── features/   One folder per business feature, loaded on demand
├── app.*       Application shell: header, content area and footer
└── app.routes.ts
```
