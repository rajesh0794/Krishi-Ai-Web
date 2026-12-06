import React from 'react';
import cropMonitoringImg from '../assets/crop_monitor.jpg';
import soilAnalysisImg from '../assets/soil_analysis.jpg';
import supplyChainImg from '../assets/supply.jpg';
import roboticsImg from '../assets/robo.jpg';
import weather from '../assets/weather.jpg';
import irrigation from '../assets/irrigation.jpg';

const applications = [
  { title: 'Plant Health', description: 'Review visible plant symptoms from an uploaded photo.', img: cropMonitoringImg },
  { title: 'Soil Information', description: 'Record soil test values and explore visual observations.', img: soilAnalysisImg },
  { title: 'Market Information', description: 'Browse reported mandi prices when the data service is configured.', img: supplyChainImg },
  { title: 'Weather', description: 'Explore available weather information for planning.', img: weather },
  { title: 'Irrigation Planning', description: 'Sketch a preliminary layout on a field boundary.', img: irrigation },
  { title: 'Digital Farm Twin', description: 'Map a field and explore planting positions in 3D.', img: roboticsImg },
];

const WhyAI = () => {
  return (
    <div className="min-h-screen bg-white pt-20 pb-16 px-4 font-poppins text-slate-900">
      <div className="max-w-6xl mx-auto">

        {/* Header */}
        <div className="text-center mb-12">
          <p className="text-xs font-semibold tracking-widest uppercase text-green-600 mb-2 font-roboto">Intelligence</p>
          <h1 className="text-2xl sm:text-3xl font-bold text-green-800 mb-3">Why AI in Agriculture?</h1>
          <div className="h-1 w-16 bg-green-600 mx-auto rounded-full" />
          <p className="mt-4 text-sm text-slate-500 max-w-2xl mx-auto leading-relaxed">
            AI can help organize farm information, explore possibilities and support conversations with local experts.
          </p>
        </div>

        {/* Benefits + Future */}
        <div className="grid sm:grid-cols-2 gap-6 mb-14">
          <div className="bg-green-50 p-6 rounded-2xl border border-green-100">
            <h3 className="text-base font-bold text-green-800 mb-4 flex items-center gap-2">
              <span className="w-7 h-7 bg-green-600 text-white rounded-full flex items-center justify-center text-xs font-black">✔</span>
              Key Benefits
            </h3>
            {['Explore crop suggestions using your readings', 'Review visible symptoms from photos', 'Compare field and irrigation layouts', 'Bring farm information together'].map((t, i) => (
              <div key={i} className="flex gap-2.5 text-sm text-slate-600 mb-2.5 items-start">
                <span className="text-green-600 mt-0.5 flex-shrink-0">→</span>
                <span>{t}</span>
              </div>
            ))}
          </div>

          <div className="bg-green-50 p-6 rounded-2xl border border-green-100">
            <h3 className="text-base font-bold text-green-800 mb-4 flex items-center gap-2">
              <span className="w-7 h-7 bg-green-600 text-white rounded-full flex items-center justify-center text-xs font-black">◈</span>
              Future Outlook
            </h3>
            {['Improve tools with representative field data', 'Make local information easier to access', 'Support decisions with clear limitations', 'Keep expert and farmer knowledge central'].map((t, i) => (
              <div key={i} className="flex gap-2.5 text-sm text-slate-600 mb-2.5 items-start">
                <span className="text-green-600 mt-0.5 flex-shrink-0">→</span>
                <span>{t}</span>
              </div>
            ))}
          </div>
        </div>

        {/* Applications */}
        <div className="mb-14">
          <div className="text-center mb-8">
            <p className="text-xs font-semibold tracking-widest uppercase text-green-600 mb-2 font-roboto">Applications</p>
            <h2 className="text-xl sm:text-2xl font-bold text-slate-800 mb-2">Core AI Applications</h2>
            <div className="h-1 w-12 bg-green-600 mx-auto rounded-full" />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {applications.map((app, i) => (
              <div key={i} className="bg-white rounded-2xl overflow-hidden shadow-sm border border-gray-100 hover:shadow-md hover:-translate-y-1 transition-all duration-300">
                <img src={app.img} alt={app.title} className="h-40 w-full object-cover" />
                <div className="p-4">
                  <h4 className="text-sm font-bold text-slate-800 mb-1">{app.title}</h4>
                  <p className="text-xs text-slate-500 leading-relaxed">{app.description}</p>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Conclusion Banner */}
        <div className="bg-gradient-to-r from-green-700 to-emerald-600 text-white rounded-2xl p-8 text-center shadow-md">
          <h3 className="text-lg font-bold mb-2">The Path Forward</h3>
          <p className="text-sm text-green-100 max-w-xl mx-auto leading-relaxed">
            Use these tools as a starting point and confirm important decisions with soil tests and local agricultural expertise.
          </p>
        </div>
      </div>
    </div>
  );
};

export default WhyAI;
