import { createContext, useContext, useState, useEffect } from "react";
import {
  onAuthStateChanged,
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signOut,
  sendPasswordResetEmail,
  updateProfile,
} from "firebase/auth";
import { doc, setDoc, getDoc, serverTimestamp } from "firebase/firestore";
import { auth, db, googleProvider, useMobileRedirect } from "../lib/firebase";
import { AUTH_RETURN_KEY, getGoogleAuthError, safeReturnPath } from '../lib/authFlow';

const AuthContext = createContext();

async function saveGoogleProfile(user) {
  try {
    const ref = doc(db, 'users', user.uid);
    const snap = await getDoc(ref);
    if (!snap.exists()) {
      const nameParts = (user.displayName || '').split(' ');
      await setDoc(ref, {
        firstName: nameParts[0] || '', lastName: nameParts.slice(1).join(' '),
        email: user.email, role: 'farmer', photoURL: user.photoURL || '', createdAt: serverTimestamp(),
      });
    }
  } catch (error) {
    // Authentication has already succeeded; a profile write must not report it as a login failure.
    console.warn('Could not save Google profile:', error.code || 'unavailable');
  }
}

export const AuthProvider = ({ children }) => {
  const [currentUser, setCurrentUser] = useState(null);
  const [isAuthLoading, setIsAuthLoading] = useState(true);
  const [googleAuthError, setGoogleAuthError] = useState('');

  useEffect(() => {
    let active = true;
    let authReady = false;
    let redirectReady = !useMobileRedirect;
    const finishLoading = () => { if (active && authReady && redirectReady) setIsAuthLoading(false); };
    const unsubscribe = onAuthStateChanged(auth, (user) => {
      if (!active) return;
      setCurrentUser(user);
      authReady = true;
      finishLoading();
    });
    if (useMobileRedirect) {
      getRedirectResult(auth)
        .then((result) => { if (result?.user) void saveGoogleProfile(result.user); })
        .catch((error) => { if (active) setGoogleAuthError(getGoogleAuthError(error)); })
        .finally(() => { redirectReady = true; finishLoading(); });
    }
    return () => { active = false; unsubscribe(); };
  }, []);

  const login = (email, password) =>
    signInWithEmailAndPassword(auth, email, password);

  const signup = async (email, password, firstName, lastName) => {
    const result = await createUserWithEmailAndPassword(auth, email, password);
    await updateProfile(result.user, { displayName: `${firstName} ${lastName}`.trim() });
    // Save user to Firestore
    await setDoc(doc(db, "users", result.user.uid), {
      firstName,
      lastName,
      email,
      role: "farmer",
      photoURL: "",
      createdAt: serverTimestamp(),
    });
    return result;
  };

  const loginWithGoogle = async (returnPath = '/') => {
    setGoogleAuthError('');
    if (useMobileRedirect) {
      try { sessionStorage.setItem(AUTH_RETURN_KEY, safeReturnPath(returnPath)); } catch { /* Firebase will report if browser storage is unavailable. */ }
      await signInWithRedirect(auth, googleProvider);
      return { redirecting: true };
    }
    const result = await signInWithPopup(auth, googleProvider);
    void saveGoogleProfile(result.user);
    return result;
  };

  const logout = () => signOut(auth);

  const resetPassword = (email) => sendPasswordResetEmail(auth, email);

  const userData = currentUser
    ? {
        id: currentUser.uid,
        email: currentUser.email,
        name: currentUser.displayName,
        username: currentUser.displayName || currentUser.email,
        picture: currentUser.photoURL,
      }
    : null;

  return (
    <AuthContext.Provider
      value={{
        isLoggedIn: !!currentUser,
        isAuthLoading,
        userData,
        currentUser,
        login,
        signup,
        loginWithGoogle,
        googleAuthError,
        clearGoogleAuthError: () => setGoogleAuthError(''),
        logout,
        resetPassword,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => useContext(AuthContext);
