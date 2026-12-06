import React, { useEffect, useRef } from 'react';
import { createPortal } from 'react-dom';

const LoginPromptModal = ({ open, message, onContinue, onBack }) => {
  const dialogRef = useRef(null);
  useEffect(() => {
    if (!open) return undefined;
    const previousFocus = document.activeElement;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const frame = requestAnimationFrame(() => dialogRef.current?.querySelector('button')?.focus());
    const handleKeyDown = event => {
      if (event.key === 'Escape') { event.preventDefault(); onBack(); return; }
      if (event.key !== 'Tab') return;
      const buttons = dialogRef.current?.querySelectorAll('button:not([disabled])');
      if (!buttons?.length) return;
      const first = buttons[0], last = buttons[buttons.length - 1];
      if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
      else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
    };
    document.addEventListener('keydown', handleKeyDown);
    return () => { cancelAnimationFrame(frame); document.removeEventListener('keydown', handleKeyDown); document.body.style.overflow = previousOverflow; previousFocus?.focus?.(); };
  }, [open, onBack]);
  if (!open) return null;

  return createPortal(
    <div className="fixed inset-0 z-[10000] flex items-center justify-center bg-black/40 px-4 py-6">
      <div ref={dialogRef} role="dialog" aria-modal="true" aria-labelledby="login-prompt-title" className="w-full max-w-md rounded-[28px] bg-white p-6 shadow-2xl ring-1 ring-slate-200">
        <h2 id="login-prompt-title" className="text-xl font-bold text-slate-900 mb-2">Login to Continue</h2>
        <p className="text-sm text-slate-600 mb-6">
          {message || 'You need to login before using this feature. Choose Continue to sign in, or Back to stay on this page.'}
        </p>
        <div className="grid gap-3 sm:grid-cols-2">
          <button
            type="button"
            onClick={onContinue}
            className="rounded-2xl bg-green-700 px-4 py-3 text-sm font-semibold text-white hover:bg-green-800 transition"
          >
            Continue
          </button>
          <button
            type="button"
            onClick={onBack}
            className="rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm font-semibold text-slate-700 hover:bg-slate-50 transition"
          >
            Back
          </button>
        </div>
      </div>
    </div>,
    document.body
  );
};

export default LoginPromptModal;
