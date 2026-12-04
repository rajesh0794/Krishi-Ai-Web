export const AUTH_RETURN_KEY = 'krishi_google_return_path';

export function isMobileBrowser(userAgent = '', platform = '', touchPoints = 0) {
  return /Android|iPhone|iPad|iPod/i.test(userAgent) || (platform === 'MacIntel' && touchPoints > 1);
}

export function safeReturnPath(value) {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//') && !/[\\\r\n]/.test(value) ? value : '/';
}

export function getGoogleAuthError(error) {
  const messages = {
    'auth/unauthorized-domain': 'This website domain is not authorized for Firebase sign-in. Add the deployed domain in Firebase Authentication settings.',
    'auth/operation-not-allowed': 'Google sign-in is not enabled for this Firebase project.',
    'auth/popup-blocked': 'Your browser blocked the Google sign-in popup. Allow popups or use a regular browser.',
    'auth/popup-closed-by-user': 'The Google sign-in window was closed before sign-in finished.',
    'auth/network-request-failed': 'Could not reach Firebase. Check your internet connection and try again.',
    'auth/web-storage-unsupported': 'This browser blocks storage required for sign-in. Try a regular browser with cookies enabled.',
    'auth/operation-not-supported-in-this-environment': 'Google sign-in is not supported in this browser. Open the site in Chrome or Safari.',
    'auth/account-exists-with-different-credential': 'This email is already linked to another sign-in method. Use that method to sign in.',
    'auth/cancelled-popup-request': 'Another sign-in attempt was started. Please try again.',
  };
  return messages[error?.code] || `Google sign-in failed${error?.code ? ` (${error.code})` : ''}. Please try again.`;
}
