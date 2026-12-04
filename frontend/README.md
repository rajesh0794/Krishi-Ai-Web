# React + Vite





# Google sign-in on Vercel

Mobile Google sign-in uses Firebase redirect authentication. For `https://krishi-ai9.vercel.app`, add `krishi-ai9.vercel.app` under Firebase Console → Authentication → Settings → Authorized domains. Enable Google under Authentication → Sign-in method. In the Google Cloud console, find the web OAuth client used by Firebase's Google sign-in provider and add `https://krishi-ai9.vercel.app/__/auth/handler` to its authorized redirect URIs; keep the existing Firebase handler URI. Every custom or preview hostname needs its own authorization. See [Firebase redirect best practices](https://firebase.google.com/docs/auth/web/redirect-best-practices).

Deploy the frontend with `frontend` as the Vercel project root so its `vercel.json` proxies `/__/auth/*` and `/__/firebase/init.json` to the Firebase hosting domain before the SPA fallback. A browser redirect alone is not a proxy. Redeploy after changing this configuration. Desktop sign-in still uses a popup; localhost development uses the Firebase auth domain. Some embedded in-app browsers block Google sign-in and users should open Chrome or Safari instead.

# Farmer news

The News page displays headlines from ET Agriculture's public RSS feeds through the fixed-source `/api/farmer-news` endpoint. `frontend/api/farmer-news.js` is a Vercel Function when `frontend` is the Vercel project root; the Vite configuration registers the same handler locally. Restart the Vite server after changing `vite.config.js`. Feed availability depends on the publisher; if it is unavailable the page shows an error and links to the source. Search filters the currently loaded topic, rather than the entire archive.

