# React + Vite





# Google sign-in on Vercel

Mobile Google sign-in uses Firebase redirect authentication. For `https://krishi-ai9.vercel.app`, add `krishi-ai9.vercel.app` under Firebase Console → Authentication → Settings → Authorized domains. Enable Google under Authentication → Sign-in method. In the Google Cloud console, find the web OAuth client used by Firebase's Google sign-in provider and add `https://krishi-ai9.vercel.app/__/auth/handler` to its authorized redirect URIs; keep the existing Firebase handler URI. Every custom or preview hostname needs its own authorization. See [Firebase redirect best practices](https://firebase.google.com/docs/auth/web/redirect-best-practices).

Deploy the frontend with `frontend` as the Vercel project root so its `vercel.json` proxies `/__/auth/*` and `/__/firebase/init.json` to the Firebase hosting domain before the SPA fallback. A browser redirect alone is not a proxy. Redeploy after changing this configuration. Desktop sign-in still uses a popup; localhost development uses the Firebase auth domain. Some embedded in-app browsers block Google sign-in and users should open Chrome or Safari instead.

