import { Map, Sprout, ScanLine, Droplets } from 'lucide-react';

const featureData = [
  {
    icon: <Map size={26} />,
    title: "Digital Farm Twin",
    description: "Draw a field boundary, explore a 3D planting layout and estimate planting positions.",
    gradient: "bg-white", 
    textColor: "text-slate-600",
    titleColor: "text-slate-900",
    iconColor: "text-emerald-600",
    borderColor: "border-emerald-100"
  },
  {
    icon: <Sprout size={26} />,
    title: "Crop & Soil Planning",
    description: "Enter soil and climate readings to explore crop suggestions and record soil test results.",
    gradient: "bg-white",
    textColor: "text-slate-600",
    titleColor: "text-slate-900",
    iconColor: "text-sky-600",
    borderColor: "border-sky-100"
  },
  {
    icon: <ScanLine size={26} />,
    title: "Plant & Fertilizer Scans",
    description: "Upload plant photos to review visible symptoms or scan a fertilizer label for product details.",
    gradient: "bg-white",
    textColor: "text-slate-600",
    titleColor: "text-slate-900",
    iconColor: "text-violet-600",
    borderColor: "border-violet-100"
  },
  {
    icon: <Droplets size={26} />,
    title: "Irrigation & Farm Resources",
    description: "Sketch an irrigation layout and browse reported mandi prices and government programmes.",
    gradient: "bg-white",
    textColor: "text-slate-600",
    titleColor: "text-slate-900",
    iconColor: "text-amber-600",
    borderColor: "border-amber-100"
  },
];

const Features = () => {
  return (
    /* Reduced padding to py-12 and updated to font-poppins */
    <section className="bg-green-50/30 py-12 font-poppins">
      <div className="container px-5 mx-auto">
        
        {/* Section Header - Consistent with Home/AboutUs */}
        <div className="flex flex-col w-full mb-10 items-center text-center">
          <p className="text-xs font-semibold tracking-widest uppercase text-green-600 mb-2">Our Features</p>
          <h2 className="text-2xl sm:text-3xl font-bold text-green-800 mb-3 tracking-tight">
            What We Offer to Farmers
          </h2>
          <div className="h-1 w-16 bg-green-600 mb-4 rounded-full" />
          <p className="text-sm text-slate-500 max-w-xl leading-relaxed">
            Practical tools to explore your field, review farm information and plan your next steps.
          </p>
        </div>

        <div className="flex flex-wrap -m-4">
          {featureData.map((feature, index) => (
            <div key={index} className="xl:w-1/4 md:w-1/2 p-4">
              <div className={`group shadow-sm rounded-2xl p-6 transition-all duration-300 hover:shadow-xl hover:-translate-y-2 ${feature.gradient} h-full flex flex-col border-b-4 ${feature.borderColor}`}>
                <div className="mb-4">
                  {/* Icon Container */}
                  <div className={`w-12 h-12 inline-flex items-center justify-center rounded-xl bg-slate-50 ${feature.iconColor} group-hover:scale-110 transition-transform`}>
                    {feature.icon}
                  </div>
                  <h3 className={`text-lg font-bold mt-4 ${feature.titleColor}`}>
                    {feature.title}
                  </h3>
                </div>
                <p className={`leading-relaxed text-sm ${feature.textColor}`}>
                  {feature.description}
                </p>
              </div>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};

export default Features;
