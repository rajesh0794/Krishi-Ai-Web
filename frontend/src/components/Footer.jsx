import React, { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { FaGithub, FaLinkedinIn, FaInstagram, FaEnvelope, FaLeaf } from 'react-icons/fa';
import { FaRegCopyright } from 'react-icons/fa';
import { useAuth } from '../context/AuthContext';
import icon from '../assets/Krishi-logo.svg';
const Footer = () => {
  const currentYear = new Date().getFullYear();
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [rating, setRating] = useState(0);
  const [comment, setComment] = useState('');
  const [hoveredStar, setHoveredStar] = useState(0);
  const [feedbackType, setFeedbackType] = useState('rating');
  const [status, setStatus] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const dialogRef = useRef(null);
  const { currentUser, isAuthLoading } = useAuth();
  useEffect(() => {
    if (!isModalOpen) return undefined;
    const previousFocus = document.activeElement;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    dialogRef.current?.querySelector('button')?.focus();
    const handleKey = (event) => {
      if (event.key === 'Escape' && !submitting) setIsModalOpen(false);
      if (event.key !== 'Tab') return;
      const controls = dialogRef.current?.querySelectorAll('button:not([disabled]), textarea:not([disabled]), a[href]');
      if (!controls?.length) return;
      const first = controls[0], last = controls[controls.length - 1];
      if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
      else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
    };
    document.addEventListener('keydown', handleKey);
    return () => { document.removeEventListener('keydown', handleKey); document.body.style.overflow = previousOverflow; previousFocus?.focus?.(); };
  }, [isModalOpen, submitting]);
  const companyLinks = [
    { name: 'About Us', path: '/aboutus' },
    { name: 'Contact Us', path: '/contact' },
    { name: 'Contributors', path: '/contributor' },
    { name: 'Why AI?', path: '/whyai' },
  ];
  const quickLinks = [
    { name: 'Crop Recommendation', path: '/crop_recommendation' },
    { name: 'Digital Farm Twin', path: '/farm-twin' },
    { name: 'Fertilizer Scanner', path: '/soil/fertilizer' },
    { name: 'Soil Quality', path: '/soil/quality' },
    { name: 'Crop Prices', path: '/crop_prices' },
    { name: 'Plant Health', path: '/disease' },
    { name: 'Explore All Tools', path: '/explore' },
  ];

  const legalLinks = [
    { name: 'Privacy Policy', path: '/privacy-policy' },
    { name: 'Terms & Conditions', path: '/terms' },
    { name: 'Cookie Policy', path: '/cookie-policy' },
    { name: 'Code of Conduct', path: '/code-of-conduct' },
    { name: 'License', path: '/licensing' },
  ];
  const socialMedia = [
    { Icon: FaGithub, link: 'https://github.com/IRajesh1209', label: 'GitHub', bg: 'hover:bg-gray-800' },
    { Icon: FaLinkedinIn, link: 'https://www.linkedin.com/in/rajesh1209', label: 'LinkedIn', bg: 'hover:bg-blue-600' },
    { Icon: FaInstagram, link: 'https://instagram.com/rajesh.inw', label: 'Instagram', bg: 'hover:bg-pink-600' },
    {
      Icon: FaEnvelope,
      link: 'mailto:rajesh.in1209@gmail.com?subject=Contact from Krishi-AI&body=Hello Rajesh,%0A%0AI would like to connect with you regarding...',
      label: 'Gmail',
      bg: 'hover:bg-red-500',
    },
  ];
  const submitFeedback = async (event) => {
    event.preventDefault();
    if (!currentUser) { setStatus({ error: true, text: 'Please sign in to send feedback.' }); return; }
    if (feedbackType === 'rating' && rating === 0) { setStatus({ error: true, text: 'Please select a star rating.' }); return; }
    if (feedbackType !== 'rating' && !comment.trim()) { setStatus({ error: true, text: 'Please describe your suggestion or issue.' }); return; }
    setSubmitting(true);
    setStatus(null);
    try {
      const token = await currentUser.getIdToken();
      const base = (import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080').replace(/\/$/, '');
      const response = await fetch(`${base}/api/feedback`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
        body: JSON.stringify({ type: feedbackType, rating, message: comment, page: window.location.pathname }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || 'Feedback could not be saved. Please try again.');
      setRating(0); setComment('');
      setStatus({ error: false, text: 'Thank you! Your feedback has been sent.' });
    } catch (error) { setStatus({ error: true, text: error.message === 'Failed to fetch' ? 'Feedback service is unavailable. Please try again later.' : error.message }); }
    finally { setSubmitting(false); }
  };
  return (
    <>
      <footer className="bg-[#0d1f12] text-white font-poppins">
        {/* Top Green Accent Bar */}
        <div className="h-1 w-full bg-gradient-to-r from-green-600 via-emerald-400 to-green-600" />
        {/* Main Footer Content */}
        <div className="max-w-7xl mx-auto px-6 pt-14 pb-10">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-10">

            {/* Col 1 — Brand */}
            <div className="space-y-5">
              <Link
                to="/"
                className="inline-flex items-center gap-3 group"
              >
                <img src={icon} alt="Krishi Logo" className="h-10 w-auto object-contain" />
              </Link>

              <p className="text-sm text-gray-400 leading-relaxed">
                Empowering agriculture through cutting-edge AI, machine learning models, and real-time data insights for every farmer.
              </p>

              {/* Social Icons */}
              <div className="flex gap-3 pt-1">
                {socialMedia.map(({ Icon, link, label, bg }) => (
                  <a
                    key={label}
                    href={link}
                    target="_blank"
                    rel="noopener noreferrer"
                    aria-label={label}
                    className={`w-9 h-9 flex items-center justify-center rounded-full bg-white/10 text-white transition-all duration-200 ${bg} hover:scale-110`}
                  >
                    <Icon size={15} />
                  </a>
                ))}
              </div>
            </div>
            {/* Col 2 — Company */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-widest text-green-400 mb-5">Company</h4>
              <ul className="space-y-3">
                {companyLinks.map((l) => (
                  <li key={l.name}>
                    <Link
                      to={l.path}
                      className="text-sm text-gray-400 hover:text-green-400 transition-colors duration-150 flex items-center gap-2 group"
                    >
                      <span className="w-1 h-1 rounded-full bg-green-700 group-hover:bg-green-400 transition-colors" />
                      {l.name}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            {/* Col 3 — Quick Links */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-widest text-green-400 mb-5">Quick Links</h4>
              <ul className="space-y-3">
                {quickLinks.map((l) => (
                  <li key={l.name}>
                    <Link
                      to={l.path}
                      className="text-sm text-gray-400 hover:text-green-400 transition-colors duration-150 flex items-center gap-2 group"
                    >
                      <span className="w-1 h-1 rounded-full bg-green-700 group-hover:bg-green-400 transition-colors" />
                      {l.name}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            {/* Col 4 — Legal */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-widest text-green-400 mb-5">Legal</h4>
              <ul className="space-y-3 mb-8">
                {legalLinks.map((l) => (
                  <li key={l.name}>
                    <Link
                      to={l.path}
                      className="text-sm text-gray-400 hover:text-green-400 transition-colors duration-150 flex items-center gap-2 group"
                    >
                      <span className="w-1 h-1 rounded-full bg-green-700 group-hover:bg-green-400 transition-colors" />
                      {l.name}
                    </Link>
                  </li>
                ))}
              </ul>
              <button
                type="button"
                onClick={() => { setStatus(null); setIsModalOpen(true); }}
                className="w-full py-2.5 px-4 rounded-lg bg-green-600 hover:bg-green-500 text-white text-sm font-semibold transition-all duration-200 flex items-center justify-center gap-2"
              >
                <FaLeaf size={13} />
                Rate or Report an Issue
              </button>
            </div>
          </div>
        </div>
        {/* Bottom Bar */}
        <div className="border-t border-white/5 py-5 px-6">
          <div className="max-w-7xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-gray-500">
            <div className="flex items-center gap-1.5">
              <FaRegCopyright size={11} />
              <span>{currentYear} Krishi-Ai. All rights reserved.</span>
            </div>
            <div className="flex items-center gap-1.5">
              <FaLeaf size={11} className="text-green-600" />
              <span>Built with for farmers everywhere</span>
            </div>
          </div>
        </div>
      </footer>
      {/* Rating Modal */}
      {isModalOpen && (
        <div
          className="fixed inset-0 bg-black/70 backdrop-blur-sm flex items-center justify-center z-[10000] p-4"
          onClick={(e) => { if (e.target === e.currentTarget && !submitting) setIsModalOpen(false); }}
        >
          <div ref={dialogRef} role="dialog" aria-modal="true" aria-labelledby="feedback-title" className="bg-white rounded-2xl w-full max-w-md max-h-[90vh] overflow-y-auto shadow-2xl">
            {/* Modal Header */}
            <div className="bg-gradient-to-r from-green-700 to-emerald-600 p-6 text-white text-center">
              <FaLeaf size={28} className="mx-auto mb-2 opacity-80" />
              <h2 id="feedback-title" className="text-xl font-bold font-poppins">Help us improve Krishi-AI</h2>
              <p className="text-green-100 text-sm mt-1">Rate your experience or tell us about a problem.</p>
            </div>

            <form className="p-6" onSubmit={submitFeedback}>
              <fieldset disabled={submitting}>
              <legend className="text-sm font-semibold text-gray-800 mb-3">What would you like to share?</legend>
              <div className="grid grid-cols-3 gap-2 mb-5">
                {[['rating', 'Rating'], ['suggestion', 'Suggestion'], ['bug', 'Bug / error']].map(([value, label]) => (
                  <button key={value} type="button" aria-pressed={feedbackType === value} onClick={() => { setFeedbackType(value); setStatus(null); }} className={`rounded-lg border px-2 py-2 text-xs font-semibold ${feedbackType === value ? 'border-green-700 bg-green-50 text-green-800' : 'border-gray-200 text-gray-600 hover:bg-gray-50'}`}>{label}</button>
                ))}
              </div>
              {/* Stars */}
              {feedbackType === 'rating' && <>
              <div className="flex justify-center gap-2 mb-6">
                {[1, 2, 3, 4, 5].map((v) => (
                  <button
                    key={v}
                    type="button"
                    aria-label={`${v} ${v === 1 ? 'star' : 'stars'}`}
                    aria-pressed={rating === v}
                    onClick={() => setRating(v)}
                    onMouseEnter={() => setHoveredStar(v)}
                    onMouseLeave={() => setHoveredStar(0)}
                    className={`text-4xl transition-all duration-100 hover:scale-125 ${
                      (hoveredStar || rating) >= v ? 'text-yellow-400' : 'text-gray-200'
                    }`}
                  >
                    ★
                  </button>
                ))}
              </div>

              {rating > 0 && (
                <p className="text-center text-sm text-gray-500 mb-4 -mt-2">
                  {['', 'Poor', 'Fair', 'Good', 'Very Good', 'Excellent'][rating]}
                </p>
              )}
              </>}

              <label htmlFor="feedback-message" className="mb-2 block text-sm font-semibold text-gray-800">{feedbackType === 'bug' ? 'What went wrong?' : feedbackType === 'suggestion' ? 'Your suggestion' : 'Your comments (optional)'}</label>
              <textarea
                id="feedback-message"
                rows={4}
                className="w-full border border-gray-200 rounded-xl p-3.5 text-sm text-gray-800 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-green-500 focus:border-transparent resize-none mb-4"
                placeholder={feedbackType === 'bug' ? 'Describe the problem and the steps to reproduce it.' : 'Share your feedback with us...'}
                value={comment}
                onChange={(e) => setComment(e.target.value)}
                maxLength={2000}
              />
              <p className="-mt-2 mb-4 text-xs text-gray-500">{comment.length}/2,000 characters. The current page path is included to help us investigate.</p>
              {!currentUser && !isAuthLoading && <p className="mb-4 text-sm text-gray-600">Please <Link to="/login" onClick={() => setIsModalOpen(false)} className="font-semibold text-green-700 underline">sign in</Link> to send feedback.</p>}
              {status && <p role={status.error ? 'alert' : 'status'} className={`mb-4 text-sm ${status.error ? 'text-red-700' : 'text-green-700'}`}>{status.text}</p>}

              <div className="flex gap-3">
                <button
                  type="submit"
                  disabled={isAuthLoading || !currentUser || submitting}
                  className="flex-1 py-2.5 bg-green-700 hover:bg-green-600 disabled:opacity-50 text-white text-sm font-semibold rounded-xl transition-all"
                >
                  {submitting ? 'Sending…' : 'Send Feedback'}
                </button>
                <button
                  type="button"
                  onClick={() => { setIsModalOpen(false); setRating(0); setHoveredStar(0); setComment(''); }}
                  className="flex-1 py-2.5 border border-gray-200 text-gray-600 text-sm font-medium rounded-xl hover:bg-gray-50 transition-all"
                >
                  Cancel
                </button>
              </div>
              </fieldset>
            </form>
          </div>
        </div>
      )}
    </>
  );
};

export default Footer;
