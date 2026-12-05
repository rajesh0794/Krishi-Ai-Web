import React from 'react';
import farmerIllustration from '../assets/farmer-preloader.png';

export default function Preloader() {
  return (
    <div role="status" aria-live="polite" aria-label="Loading Krishi-AI" className="fixed inset-0 z-[100] flex items-center justify-center overflow-hidden bg-[#004b2d] px-6 text-white">
      <div aria-hidden="true" className="absolute inset-x-0 bottom-0 h-1/3 bg-[repeating-linear-gradient(165deg,transparent_0px,transparent_38px,rgba(255,255,255,0.035)_39px,rgba(255,255,255,0.035)_40px)]" />
      <div className="relative flex flex-col items-center text-center">
        <img src={farmerIllustration} alt="" className="h-40 w-40 rounded-full object-cover motion-safe:animate-pulse sm:h-48 sm:w-48" />
        <p className="mt-5 text-2xl font-extrabold tracking-tight sm:text-3xl">Krishi-AI</p>
        <p className="mt-2 text-xs font-semibold uppercase tracking-[0.2em] text-emerald-100/75">Growing smarter, together</p>
        <div aria-hidden="true" className="mt-7 h-1 w-24 overflow-hidden rounded-full bg-white/20"><div className="h-full w-1/2 rounded-full bg-white motion-safe:animate-pulse" /></div>
        <span className="sr-only">Loading application</span>
      </div>
    </div>
  );
}
