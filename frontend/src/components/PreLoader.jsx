import React from 'react';
import "../index.css";

const Preloader = () => {
  return (
    <div className="fixed inset-0 flex flex-col justify-center items-center bg-[#020804] z-[100]">
      
      {/* 1. Staircase Loader */}
      <div className="loader-wrapper">
        <div className="loader__bar bar-1"></div>
        <div className="loader__bar bar-2"></div>
        <div className="loader__bar bar-3"></div>
        <div className="loader__bar bar-4"></div>
        <div className="loader__bar bar-5"></div>
        <div className="loader__ball"></div>
      </div>

      {/* 2. SVG Aurora Text Mask */}
      <div className="svg-wrapper">
        <svg viewBox="0 0 500 120" xmlns="http://www.w3.org/2000/svg" className="w-full">
          <defs>
            <clipPath id="textClip">
              <text x="50%" y="50%" textAnchor="middle" dominantBaseline="middle" 
                    className="high-font font-black text-[80px] uppercase">
                Krishi-Ai
              </text>
            </clipPath>
          </defs>

          {/* This group is clipped to the text */}
          <g clipPath="url(#textClip)">
            {/* The background of the text */}
            <rect width="100%" height="100%" fill="#111" />
            
            {/* The animated Aurora Blobs inside the text */}
<circle cx="100" cy="60" r="80" fill="#1f3d2b" className="aurora-blob" />
<circle cx="300" cy="40" r="100" fill="#2c553e" className="aurora-blob" style={{animationDelay: '-2s'}} />
<circle cx="450" cy="80" r="80" fill="#0b2e22" className="aurora-blob" style={{animationDelay: '-5s'}} />
<circle cx="200" cy="100" r="90" fill="#2f6f54" className="aurora-blob" style={{animationDelay: '-7s'}} />
          </g>
        </svg>
      </div>

      {/* 3. Subtitle */}
      <p className="mt-8 text-green-400/40 text-xs md:text-sm tracking-[0.8em] uppercase font-bold">
        Revolutionizing Agriculture
      </p>

    </div>
  );
};

export default Preloader;