import { useState, useEffect, useRef } from "react";
import { NavLink, Link, useLocation, useNavigate } from "react-router-dom";
import GoogleTranslate from "./GoogleTranslate";
import { FaChevronDown } from "react-icons/fa";
import { useAuth } from "../context/AuthContext";
import LoginPromptModal from "./LoginPromptModal";
import icon from "../assets/Krishi-logo.svg";

const Navbar = () => {
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [openDropdown, setOpenDropdown] = useState(null);
  const [isDesktop, setIsDesktop] = useState(() => window.matchMedia('(min-width: 1024px)').matches);
  const { isLoggedIn, logout } = useAuth();
  const navbarRef = useRef(null);
  const location = useLocation();

  useEffect(() => {
    const query = window.matchMedia('(min-width: 1024px)');
    const update = (event) => setIsDesktop(event.matches);
    query.addEventListener('change', update);
    return () => query.removeEventListener('change', update);
  }, []);

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (navbarRef.current && !navbarRef.current.contains(event.target)) {
        setOpenDropdown(null);
        setIsMenuOpen(false);
      }
    };
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);
  useEffect(() => {
    setIsMenuOpen(false);
    setOpenDropdown(null);
  }, [location.pathname]);

  const [showLoginPrompt, setShowLoginPrompt] = useState(false);
  const [loginRedirectPath, setLoginRedirectPath] = useState('/login');
  const [loginPromptMessage] = useState('You need to login before using this feature.');
  const navigate = useNavigate();

  const protectedPaths = new Set([
    '/chatbot', '/crop_recommendation', '/crop-rotation-recommendation', '/crop_Rotation_AI',
    '/crop-identification', '/water-management', '/soil',
    '/disease', '/disease/detect', '/disease/flowers', '/disease/vegetables', '/TaskReminder', '/Krishiai_chat',
    '/PlantTaskReminder', '/Climate', '/nursery', '/nursery/search', '/nursery/orders',
    '/nursery/inventory', '/nursery/dashboard', '/nursery/profile',
  ]);

  const closeAll = () => {
    setIsMenuOpen(false);
    setOpenDropdown(null);
  };

  const handleDropdownToggle = (name) => {
    setOpenDropdown((prev) => (prev === name ? null : name));
  };

  const openLoginModal = (path, label) => {
    setLoginRedirectPath(path);
    setShowLoginPrompt(true);
  };

  const handleProtectedNavigation = (event, path, label) => {
    if (isLoggedIn) return;
    if (protectedPaths.has(path)) {
      event.preventDefault();
      openLoginModal(path, label);
    }
  };

  const handleContinue = () => {
    setShowLoginPrompt(false);
    navigate('/login', { state: { from: loginRedirectPath } });
  };

  const handleBack = () => {
    setShowLoginPrompt(false);
  };

  const isParentActive = (paths) =>
    paths.some((path) => location.pathname.startsWith(path));

  const baseLink =
    "relative flex h-16 cursor-pointer items-center gap-1.5 whitespace-nowrap px-3 text-sm font-semibold transition-colors duration-200";

  const activeLinkStyle =
    "text-emerald-900 after:absolute after:inset-x-3 after:bottom-0 after:h-[3px] after:rounded-t-full after:bg-emerald-700";

  const inactiveLinkStyle = "text-slate-700 hover:text-emerald-800";

  const navLinkClass = ({ isActive }) =>
    `${baseLink} ${isActive ? activeLinkStyle : inactiveLinkStyle}`;

  const dropdownItemClass = ({ isActive }) =>
    `block rounded-xl px-4 py-2.5 text-sm font-medium transition-colors duration-150 hover:bg-emerald-50 ${
      isActive
        ? "text-emerald-800 bg-emerald-50 font-semibold"
        : "text-slate-600 hover:text-emerald-800"
    }`;

  const allDropdowns = [
    {
      key: "farm",
      label: "Farm",
      paths: ["/farm-twin", "/irrigation-planner"],
      items: [
        { to: "/farm-twin", label: "Digital Farm Twin & Plantation" },
        { to: "/irrigation-planner", label: "Irrigation Planner" },
      ],
    },
    {
      key: "crop",
      label: "Crops",
      paths: ["/crop/dashboard", "/crop_recommendation", "/crop_Rotation_AI", "/crop-rotation-recommendation", "/crop-identification", "/crop_prices"],
      items: [
        { to: "/crop/dashboard", label: "Crop Dashboard" },
        { to: "/crop_recommendation", label: "Crop Recommendation" },
        { to: "/crop_Rotation_AI", label: "Crop Rotation" },
        { to: "/crop-rotation-recommendation", label: "Rotation Recommendation" },
        { to: "/crop-identification", label: "Crop Identification" },
        { to: "/crop_prices", label: "Crop Prices" },
      ],
    },
    {
key: "soil",
      label: "Soil",
      paths: ["/soil", "/soil/image-analysis", "/soil/test-input", "/soil/fertilizer", "/soil/quality", "/soil/detection"],
      items: [
        { to: "/soil", label: "Soil Hub Dashboard" },
        { to: "/soil/image-analysis", label: "Soil Image Analysis" },
        { to: "/soil/test-input", label: "Soil Test Input" },
        // { to: "/soil/health-analyzer", label: "Soil Health Analyzer" },
        { to: "/soil/fertilizer", label: "Fertilizer Recommendation" },
        { to: "/soil/quality", label: "Soil Quality Prediction" },
        { to: "/soil/detection", label: "Soil Detection (Vision)" },
      ],
    },
    {
      key: "disease",
      label: "Disease",
      paths: ["/disease"],
      items: [
        { to: "/disease", label: "Disease Hub" },
        { to: "/disease/identify", label: "Plant Identification" },
        { to: "/disease/flowers", label: "Flower Diseases" },
        { to: "/disease/vegetables", label: "Vegetable Diseases" },
        { to: "/disease/severity", label: "Severity Assessment" },
        // { to: "/disease/treatment", label: "Treatment" },
        // { to: "/disease/prevention", label: "Prevention Guide" },
        { to: "/disease/chatbot", label: "AI Plant Doctor" },
      ],
    },
    /*
    {
      key: "nursery",
      label: "Nursery",
      paths: ["/nursery"],
      items: [
        { to: "/nursery", label: "Nursery Hub" },
        { to: "/nursery/search", label: "Browse Nurseries" },
        { to: "/nursery/orders", label: "My Orders" },
        { to: "/nursery/inventory", label: "Inventory" },
        { to: "/nursery/dashboard", label: "Dashboard" },
        { to: "/nursery/profile", label: "Profile" },
      ],
    },
    */
    {
      key: "tools",
      label: "Tools",
      paths: ["/PlantTask", "/TaskReminder", "/Krishiai_chat", "/water-management", "/npk-calculator", "/govt-schemes", "/farmer-benefits"],
      items: [
        // { to: "/PlantTaskReminder", label: "Plant Task Reminder" },
        // { to: "/TaskReminder", label: "Task Reminder" },
        { to: "/Krishiai_chat", label: "Krishi AI Chat" },
        // { to: "/water-management", label: "Water Management" },
        { to: "/npk-calculator", label: "NPK Calculator" },
        { to: "/govt-schemes", label: "Govt Schemes" },
        { to: "/farmer-benefits", label: "Farmer Benefits" },
      ],
    },
    {
      key: "help",
      label: "Help",
      paths: ["/Climate", "/news", "/soiltesting", "/BestPractices", "/DiscussionPage", "/discussion"],
      items: [
        { to: "/Climate", label: "Climate" },
        { to: "/news", label: "News" },
        // { to: "/soiltestingcentres", label: "Soil Testing Centers" },
        // { to: "/BestPractices", label: "Best Practices" },
        // { to: "/DiscussionPage", label: "Discussions" },
        // { to: "/discussion", label: "Discussion Forum" },
      ],
    },
  ];

  return (
    <nav
      ref={navbarRef}
      className="fixed top-0 left-0 z-[9999] w-full border-b border-emerald-950/10 bg-white/75 shadow-[0_4px_24px_rgba(15,45,30,0.05)] backdrop-blur-xl"
    >
      <div className="mx-auto flex h-16 max-w-[1440px] items-center gap-4 px-4 sm:px-6 lg:px-8">
        <Link
          to="/"
          onClick={(e) => {
            if (window.location.pathname === "/") {
              e.preventDefault();
              window.location.reload();
            }
            closeAll();
          }}
          className="flex flex-shrink-0 items-center rounded-lg px-2.5 py-1.5 outline-none focus-visible:ring-2 focus-visible:ring-emerald-600"
        >
          <img src={icon} alt="Krishi Logo" className="h-7 w-auto object-contain" />
        </Link>

        {/* Desktop Nav */}
        <div className="ml-4 hidden h-full items-center gap-0.5 lg:flex xl:ml-8 xl:gap-2">
          <NavLink to="/" end className={navLinkClass} onClick={closeAll}>
            Home
          </NavLink>
          {allDropdowns.map(({ key, label, items }) => (
            <div key={key} className="relative">
              <button
                onClick={() => handleDropdownToggle(key)}
                aria-expanded={openDropdown === key}
                aria-haspopup="menu"
                className={`${baseLink} ${
                  openDropdown === key || isParentActive(items.map(i => i.to).filter(t => t !== "__separator__"))
                    ? activeLinkStyle
                    : inactiveLinkStyle
                }`}
              >
                {label}
                <FaChevronDown
                  className={`text-[10px] transition-transform duration-200 ${
                    openDropdown === key ? "rotate-180" : ""
                  }`}
                />
              </button>
              {openDropdown === key && (
                <div className="absolute left-0 top-full z-50 mt-1 max-h-[70vh] w-64 overflow-y-auto rounded-xl border border-emerald-950/10 bg-white p-2 shadow-[0_18px_50px_rgba(15,45,30,0.18)]">
                  <p className="px-4 pb-2 pt-2 text-[10px] font-bold uppercase tracking-[0.16em] text-emerald-700/70">Explore {label}</p>
                  {items.map(({ to, label: itemLabel, separator }) => {
                    if (to === "__separator__" || separator) {
                      return <div key={"sep-" + Math.random()} className="border-t border-gray-100 my-1" />;
                    }
                    return (
                      <NavLink
                        key={to}
                        to={to}
                        className={dropdownItemClass}
                        onClick={(e) => {
                          handleProtectedNavigation(e, to, itemLabel);
                          closeAll();
                        }}
                      >
                        {itemLabel}
                      </NavLink>
                    );
                  })}
                </div>
              )}
            </div>
          ))}
                                {/* <NavLink to="/market" className={navLinkClass} onClick={closeAll}>
                                  Market
                                </NavLink> */}
        </div>

        <div className="ml-auto hidden items-center gap-3 lg:flex">
          <div className="rounded-lg bg-white/70 px-1 py-0.5">
            {isDesktop && <GoogleTranslate />}
          </div>
          {isLoggedIn ? (
            <div className="flex items-center gap-3">
              <Link to="/profile" className="px-2 py-2 text-sm font-semibold text-slate-700 transition-colors hover:text-emerald-800" onClick={closeAll}>Profile</Link>
              <button onClick={() => { logout(); closeAll(); }}
                className="rounded-lg border border-emerald-900/20 px-4 py-2 text-sm font-semibold text-emerald-900 transition-colors hover:bg-emerald-50">
                Logout
              </button>
            </div>
          ) : (
            <Link to="/login" onClick={closeAll}
              className="rounded-lg bg-emerald-800 px-5 py-2.5 text-sm font-bold text-white transition-colors hover:bg-emerald-900">
              Sign in <span aria-hidden="true" className="ml-1">↗</span>
            </Link>
          )}
        </div>

        <button onClick={() => setIsMenuOpen(!isMenuOpen)} type="button"
          className="ml-auto rounded-lg border border-emerald-900/20 p-2 text-emerald-900 transition-colors hover:bg-emerald-50 lg:hidden" aria-label="Toggle menu" aria-expanded={isMenuOpen}>
          <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2}
              d={isMenuOpen ? "M6 18L18 6M6 6l12 12" : "M4 6h16M4 12h16M4 18h16"} />
          </svg>
        </button>
      </div>

      {/* Mobile Menu */}
      {isMenuOpen && (
        <div className="max-h-[80vh] overflow-y-auto border-t border-emerald-950/10 bg-[#f7faf6] shadow-lg lg:hidden">
          <div className="space-y-1 px-4 py-4">
            <div className="px-3 pb-2 lg:hidden">{!isDesktop && <GoogleTranslate />}</div>
            <p className="px-3 pb-2 text-[10px] font-bold uppercase tracking-[0.16em] text-emerald-700/70">Explore Krishi AI</p>
            <NavLink to="/" end onClick={closeAll}
              className={({ isActive }) => `block px-3 py-2.5 rounded-lg text-[15px] font-semibold ${isActive ? "bg-green-50 text-green-700" : "text-gray-700 hover:bg-gray-50"}`}>
              Home
            </NavLink>

            {allDropdowns.map(({ key, label, items }) => (
              <div key={key}>
                <button onClick={() => handleDropdownToggle(key)} aria-expanded={openDropdown === key}
                  className={`flex items-center justify-between w-full px-3 py-2.5 rounded-lg text-[15px] font-semibold transition-colors ${
                    isParentActive(items.map(i => i.to).filter(t => t !== "__separator__"))
                      ? "bg-green-50 text-green-700"
                      : "text-gray-700 hover:bg-gray-50"
                  }`}>
                  {label}
                  <FaChevronDown className={`text-[10px] transition-transform duration-200 ${openDropdown === key ? "rotate-180 text-green-700" : "text-gray-400"}`} />
                </button>
                {openDropdown === key && (
                  <div className="mt-1 ml-4 border-l-2 border-green-100 pl-3 space-y-1">
                    {items.map(({ to, label: itemLabel, separator }) => {
                      if (to === "__separator__" || separator) {
                        return <div key={"sep-" + Math.random()} className="border-t border-green-100 my-1" />;
                      }
                      return (
                        <NavLink key={to} to={to} onClick={(e) => { handleProtectedNavigation(e, to, itemLabel); closeAll(); }}
                          className={({ isActive }) => `block px-3 py-2 rounded-lg text-sm font-medium ${isActive ? "text-green-700 bg-green-50" : "text-gray-600 hover:bg-gray-50 hover:text-green-700"}`}>
                          {itemLabel}
                        </NavLink>
                      );
                    })}
                  </div>
                )}
              </div>
            ))}

            {/* <NavLink to="/market" onClick={closeAll}
              className={({ isActive }) => `block px-3 py-2.5 rounded-lg text-[15px] font-semibold ${isActive ? "bg-green-50 text-green-700" : "text-gray-700 hover:bg-gray-50"}`}>
              Market
            </NavLink> */}

            <div className="pt-3 mt-3 border-t border-gray-100 space-y-2">
              {isLoggedIn ? (
                <div className="flex gap-2 px-3">
                  <Link to="/profile" onClick={closeAll}
                    className="flex-1 text-center py-2.5 text-sm font-semibold rounded-lg border border-green-600 text-green-700 hover:bg-green-50">Profile</Link>
                  <button onClick={() => { logout(); closeAll(); }}
                    className="flex-1 text-center py-2.5 text-sm font-semibold rounded-lg bg-red-600 text-white hover:bg-red-700">Logout</button>
                </div>
              ) : (
                <div className="px-3 pb-2">
                  <Link to="/login" onClick={closeAll}
                    className="block text-center py-2.5 text-[15px] font-bold rounded-lg bg-green-700 text-white hover:bg-green-800">Login</Link>
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      <LoginPromptModal
        open={showLoginPrompt}
        message={loginPromptMessage}
        onContinue={handleContinue}
        onBack={handleBack}
      />
    </nav>
  );
};

export default Navbar;

