# Express backend

The backend provides authentication, user, marketplace and other application routes. Run it from this directory:

```bash
npm install
npm run dev
```

The server listens on port 8080 by default. Set `PORT` to change it. Configuration is read from `backend/.env` or the process environment; restart the server after changing it.

## Configuration

- `DATABASE_URL`: PostgreSQL connection string for database-backed routes.
- `JWT_SECRET`: signing secret for authentication. Set a strong, unique value outside local development; the development fallback is not suitable for production.
- `FRONTEND_URL`: frontend origin, defaulting to `http://localhost:5173`.
- `FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL`, and `FIREBASE_PRIVATE_KEY`: Firebase Admin service account settings for features that use Firebase.
- `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`: Google OAuth credentials when using that integration.
- `EMAIL_USER` and `EMAIL_PASS`: email credentials when using email features.

Keep credentials out of Git. Database and integration features require their corresponding services and credentials. The server can start when PostgreSQL is unavailable, but database-backed routes will fail.

Run backend tests with `npm test`. See the [project README](../README.md) for the frontend and Python API setup.
