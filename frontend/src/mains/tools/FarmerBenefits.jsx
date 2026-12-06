import React, { useState } from 'react';
import { ArrowUpRight, Search, Sprout, BadgeIndianRupee, ShieldCheck, Landmark, FlaskConical, Tractor, Droplets, Sun, ShoppingBasket } from 'lucide-react';
import CropPageHero from '../crop/CropPageHero';

const PROGRAMS = [
  {
    id: 'pm-kisan', name: 'PM-KISAN Samman Nidhi', category: 'Income support', icon: BadgeIndianRupee,
    description: 'Income support of ₹6,000 per year in three instalments for eligible landholding farmer families.',
    eligibility: 'Landholding farmer families may qualify, subject to scheme exclusions and verification of land and identity details.',
    steps: 'Register with your Aadhaar-linked details and state. The authorities verify your application.',
    applyLabel: 'New farmer registration', applyUrl: 'https://www.pmkisan.gov.in/RegistrationFormupdated.aspx',
    eligibilityLabel: 'Scheme and status details', eligibilityUrl: 'https://www.pmkisan.gov.in/',
  },
  {
    id: 'pmfby', name: 'Pradhan Mantri Fasal Bima Yojana', category: 'Crop insurance', icon: ShieldCheck,
    description: 'Crop insurance for losses covered under the scheme.',
    eligibility: 'Farmers, including eligible tenants and sharecroppers, must grow a notified crop in a notified area and have an insurable interest. Local notifications and enrolment dates apply.',
    steps: 'Check your state’s crop notification and enrolment deadline, then use the official portal or contact your bank or local agriculture office.',
    applyLabel: 'Farmer registration', applyUrl: 'https://www.pmfby.gov.in/farmerRegistrationForm',
    eligibilityLabel: 'Insurance information', eligibilityUrl: 'https://pmfby.gov.in/faq',
  },
  {
    id: 'kcc', name: 'Kisan Credit Card', category: 'Farm credit', icon: Landmark,
    description: 'Credit support for eligible farmers and their agricultural needs.',
    eligibility: 'Owner cultivators, tenant farmers, sharecroppers and eligible farmer groups may apply, subject to lender requirements.',
    steps: 'Check the official eligibility questionnaire, then ask a participating bank about its application and documents.',
    applyLabel: 'Check eligibility', applyUrl: 'https://rules.myscheme.gov.in/en/check-eligibility/kcc',
    eligibilityLabel: 'Find schemes on myScheme', eligibilityUrl: 'https://www.myscheme.gov.in/',
  },
  {
    id: 'soil-health', name: 'Soil Health Card', category: 'Soil health', icon: FlaskConical,
    description: 'A soil test report with nutrient information and fertilizer advice for your holding.',
    eligibility: 'The scheme is implemented through state and union territory agriculture departments; contact your local agriculture office about sample collection.',
    steps: 'Visit the official portal for details or ask your local agriculture office or soil testing laboratory how to submit a sample.',
    applyLabel: 'Visit soil health portal', applyUrl: 'https://soilhealth.dac.gov.in/',
    eligibilityLabel: 'Read official FAQs', eligibilityUrl: 'https://soilhealth.dac.gov.in/files/Homepage/FAQ_Final_English.pdf',
  },
  {
    id: 'mechanization', name: 'Agricultural Mechanization Support', category: 'Farm equipment', icon: Tractor,
    description: 'Financial assistance may be available for eligible agricultural machinery and equipment.',
    eligibility: 'Availability, equipment and subsidy conditions depend on the state, applicant category and funding.',
    steps: 'Check the official mechanization portal and your state agriculture department for current registration and application windows.',
    applyLabel: 'Mechanization portal', applyUrl: 'https://agrimachinery.nic.in/',
    eligibilityLabel: 'Application procedure', eligibilityUrl: 'https://www.agrimachinery.nic.in/Files/Product/Initial%20Preparatory.pdf',
  },
  {
    id: 'pdmc', name: 'Per Drop More Crop', category: 'Irrigation', icon: Droplets,
    description: 'Supports micro-irrigation, including drip and sprinkler systems, to improve water-use efficiency.',
    eligibility: 'Conditions and application availability vary by state and system.',
    steps: 'Ask your state agriculture or horticulture department about current assistance and how to apply.',
    applyLabel: 'Official programme details', applyUrl: 'https://www.pib.gov.in/PressReleasePage.aspx?PRID=2179856&lang=2&reg=3',
    eligibilityLabel: 'Find schemes on myScheme', eligibilityUrl: 'https://www.myscheme.gov.in/',
  },
  {
    id: 'kusum', name: 'PM-KUSUM', category: 'Solar energy', icon: Sun,
    description: 'Supports eligible solar agriculture pumps, pump solarisation and decentralised solar projects.',
    eligibility: 'The relevant state agency determines availability, eligible components and application conditions. Check the current scheme period.',
    steps: 'Review the official portal and contact your state implementing agency for current application details.',
    applyLabel: 'PM-KUSUM portal', applyUrl: 'https://pmkusum.mnre.gov.in/',
    eligibilityLabel: 'Read official FAQs', eligibilityUrl: 'https://pmkusum.mnre.gov.in/assets/pdf/PM%20KUSUM%20FAQs%20-%20Revised_%20April%20%28Brand%29.pdf',
  },
  {
    id: 'aif', name: 'Agriculture Infrastructure Fund', category: 'Infrastructure credit', icon: Landmark,
    description: 'Financing support for eligible post-harvest infrastructure and community farming projects.',
    eligibility: 'Eligible applicants may include farmers, FPOs, cooperatives and agricultural entrepreneurs; lender and project conditions apply.',
    steps: 'Review the scheme guidelines and contact a participating lender before applying.',
    applyLabel: 'AIF portal', applyUrl: 'https://agriinfra.dac.gov.in/',
    eligibilityLabel: 'Scheme guidelines', eligibilityUrl: 'https://agriinfra.dac.gov.in/Content/DocAttachment/FINALSchemeGuidelinesAIF.pdf',
  },
  {
    id: 'natural-farming', name: 'National Mission on Natural Farming', category: 'Farm practices', icon: Sprout,
    description: 'Supports natural farming through farmer training and state-led cluster implementation.',
    eligibility: 'Participation depends on local programme implementation and cluster availability.',
    steps: 'Contact your local agriculture department or Krishi Vigyan Kendra for current opportunities.',
    applyLabel: 'Official mission information', applyUrl: 'https://www.pib.gov.in/PressReleasePage.aspx?PRID=2289030&lang=1&reg=3',
    eligibilityLabel: 'Explore myScheme', eligibilityUrl: 'https://www.myscheme.gov.in/',
  },
  {
    id: 'enam', name: 'National Agriculture Market (e-NAM)', category: 'Market access', icon: ShoppingBasket,
    description: 'A digital agricultural trading platform for farmers and participating markets.',
    eligibility: 'Farmers can register with a participating mandi, subject to its verification requirements.',
    steps: 'Follow the official farmer registration guidelines or contact a participating mandi.',
    applyLabel: 'Farmer registration guide', applyUrl: 'https://enam.gov.in/resources/registration-guideline',
    eligibilityLabel: 'Visit e-NAM', eligibilityUrl: 'https://enam.gov.in/',
  },
];

export default function FarmerBenefits() {
  const [search, setSearch] = useState('');
  const query = search.trim().toLowerCase();
  const programs = PROGRAMS.filter(program => `${program.name} ${program.category} ${program.description} ${program.eligibility}`.toLowerCase().includes(query));

  return <div className="min-h-screen bg-[#f7faf8] pt-16 font-sans sm:pt-20">
    <CropPageHero label="Farmer benefits" title="Explore programs for farmers." description="Find official scheme information, understand the basic eligibility and see where to apply." />
    <main className="relative z-10 mx-auto -mt-7 max-w-7xl px-4 pb-16 sm:px-6 sm:pb-20">
      <div className="rounded-3xl border border-emerald-900/10 bg-white p-5 shadow-xl shadow-emerald-950/5 sm:p-8">
        <div className="flex flex-wrap items-end justify-between gap-5">
          <div><p className="text-xs font-bold uppercase tracking-widest text-emerald-700">Government programs</p><h2 className="mt-2 text-2xl font-bold text-slate-900">Find support for your farm</h2><p className="mt-2 max-w-2xl text-sm leading-relaxed text-slate-600">Explore income support, insurance, credit, equipment, irrigation and soil services. This curated list is not a live feed; check current eligibility, funding and application dates with the official authority.</p></div>
          <div className="relative w-full sm:max-w-xs"><label htmlFor="benefit-search" className="sr-only">Search farmer benefits</label><Search size={18} className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400" /><input id="benefit-search" value={search} onChange={event => setSearch(event.target.value)} placeholder="Search benefits..." className="w-full rounded-xl border border-slate-200 bg-slate-50 py-3 pl-11 pr-4 text-sm outline-none focus:border-emerald-400 focus:ring-2 focus:ring-emerald-400/30" /></div>
        </div>
        <div className="mt-8 grid gap-5 md:grid-cols-2">
          {programs.map(program => <article key={program.id} className="flex flex-col rounded-2xl border border-slate-200 p-5 sm:p-6">
            <div className="flex items-start gap-3"><span className="grid h-11 w-11 shrink-0 place-items-center rounded-xl bg-emerald-50 text-emerald-700"><program.icon size={21} /></span><div><p className="text-xs font-bold uppercase tracking-wider text-emerald-700">{program.category}</p><h3 className="mt-1 text-lg font-bold text-slate-900">{program.name}</h3></div></div>
            <p className="mt-4 text-sm leading-relaxed text-slate-600">{program.description}</p>
            <div className="mt-4 rounded-xl bg-emerald-50/70 p-4"><h4 className="text-xs font-bold uppercase tracking-wider text-emerald-800">Who may be eligible</h4><p className="mt-2 text-sm leading-relaxed text-slate-700">{program.eligibility}</p></div>
            <p className="mt-4 text-sm leading-relaxed text-slate-600"><strong className="text-slate-800">How to proceed: </strong>{program.steps}</p>
            <div className="mt-auto flex flex-wrap gap-3 pt-5"><a href={program.applyUrl} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-2 rounded-xl bg-emerald-800 px-4 py-2.5 text-sm font-bold text-white hover:bg-emerald-900">{program.applyLabel}<ArrowUpRight size={16} /></a><a href={program.eligibilityUrl} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1 rounded-xl border border-emerald-200 px-4 py-2.5 text-sm font-semibold text-emerald-800 hover:bg-emerald-50">{program.eligibilityLabel}<ArrowUpRight size={15} /></a></div>
          </article>)}
          {!programs.length && <p className="col-span-full py-10 text-center text-sm text-slate-500">No programs match your search. Try a different term.</p>}
        </div>
        <div className="mt-8 flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-emerald-950 p-5 text-white sm:p-6"><div className="flex items-start gap-3"><Sprout className="mt-1 shrink-0 text-lime-300" size={22} /><div><h3 className="font-bold">Looking for more benefits?</h3><p className="mt-1 max-w-2xl text-sm text-emerald-100">Use the government's myScheme portal to discover central and state schemes and check their requirements.</p></div></div><a href="https://www.myscheme.gov.in/" target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-2 rounded-xl bg-white px-4 py-2.5 text-sm font-bold text-emerald-900">Explore myScheme <ArrowUpRight size={16} /></a></div>
      </div>
    </main>
  </div>;
}
