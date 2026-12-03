# corporate-credit frontend

Angular 15.2 on Node 18 (`nvm use`).

```bash
npm ci
npm start                                                  # http://localhost:4200, proxies /api to :8080
npm test -- --watch=false --browsers=ChromeHeadless        # Jasmine and Karma
npm run build
```

Docs: [frontend](../docs/frontend.md) · [security](../docs/security.md) · [testing](../docs/testing.md) · [development](../docs/development.md).
