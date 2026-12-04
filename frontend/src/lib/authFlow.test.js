import test from 'node:test';
import assert from 'node:assert/strict';
import { getGoogleAuthError, isMobileBrowser, safeReturnPath } from './authFlow.js';

test('detects mobile browsers including iPad desktop-mode user agents', () => {
  assert.equal(isMobileBrowser('Mozilla/5.0 (Linux; Android 14)'), true);
  assert.equal(isMobileBrowser('Mozilla/5.0 (iPhone; CPU iPhone OS 17_0)'), true);
  assert.equal(isMobileBrowser('Mozilla/5.0 (Macintosh)', 'MacIntel', 5), true);
  assert.equal(isMobileBrowser('Mozilla/5.0 (Windows NT 10.0)', 'Win32', 0), false);
});

test('only returns a safe local route after sign-in', () => {
  assert.equal(safeReturnPath('/soil/quality'), '/soil/quality');
  assert.equal(safeReturnPath('//example.com'), '/');
  assert.equal(safeReturnPath('/\\example.com'), '/');
  assert.equal(safeReturnPath('https://example.com'), '/');
  assert.equal(safeReturnPath('/login\nnext'), '/');
});

test('reports actionable Google authentication errors', () => {
  assert.match(getGoogleAuthError({ code: 'auth/unauthorized-domain' }), /domain/i);
  assert.match(getGoogleAuthError({ code: 'auth/popup-blocked' }), /popup/i);
  assert.match(getGoogleAuthError({ code: 'auth/unknown-error' }), /auth\/unknown-error/);
});
