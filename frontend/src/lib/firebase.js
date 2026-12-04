import { initializeApp } from "firebase/app";
import { getAuth, GoogleAuthProvider } from "firebase/auth";
import { getFirestore } from "firebase/firestore";
import { isMobileBrowser } from './authFlow';

// Vercel proxies the Firebase helper paths on the app domain for mobile redirects.
// Keep the original Firebase domain for desktop popup sign-in and local development.
export const useMobileRedirect = typeof window !== 'undefined' && import.meta.env.PROD &&
  window.location.protocol === 'https:' && isMobileBrowser(navigator.userAgent, navigator.platform, navigator.maxTouchPoints);

const firebaseConfig = {
  apiKey: "AIzaSyC9uw99yvJcQqdQWnKA_sQP8nQ6-Hc0nug",
  authDomain: useMobileRedirect ? window.location.hostname : "krishi-ai-2c085.firebaseapp.com",
  projectId: "krishi-ai-2c085",
  storageBucket: "krishi-ai-2c085.firebasestorage.app",
  messagingSenderId: "442530563056",
  appId: "1:442530563056:web:e583845ad15daf0922d335",
};

const app = initializeApp(firebaseConfig);

export const auth = getAuth(app);
export const db = getFirestore(app);
export const googleProvider = new GoogleAuthProvider();
