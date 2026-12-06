import CropPageHero from '../../mains/crop/CropPageHero';
import React, { useState, useContext } from 'react';
import { Upload, Bug, X, ArrowRight, Sparkles, AlertTriangle, CheckCircle2 } from 'lucide-react';
import { DiseaseContext } from '../../context/DiseaseContext';

const CROPS = { Flowers: ['Rose', 'Marigold', 'Hibiscus', 'Chrysanthemum', 'Jasmine', 'Sunflower'], Vegetables: ['Tomato', 'Potato', 'Chilli', 'Brinjal', 'Okra', 'Cucumber', 'Cabbage', 'Cauliflower', 'Carrot', 'Beans'] };

export default function DiseaseDetection({ category }) {
  const { plant, setPlant, disease, setDisease } = useContext(DiseaseContext);
  const autoIdentify = category === 'Flowers' || category === 'Vegetables';
  const [image, setImage] = useState(null);
  const [preview, setPreview] = useState(null);
  const [selectedCrop, setSelectedCrop] = useState(plant && (!category || CROPS[category].includes(plant)) ? plant : '');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);
  const [result, setResult] = useState(null);

  const handleFile = (file) => {
    if (!file || !file.type.startsWith('image/')) {
      setError('Please upload a valid image file.');
      return;
    }
    setImage(file);
    setResult(null);
    const reader = new FileReader();
    reader.onload = (e) => setPreview(e.target.result);
    reader.readAsDataURL(file);
    setError(null);
  };

  const handlePredict = async () => {
    if (!image) { setError('Please upload a plant image.'); return; }
    if (!autoIdentify && !selectedCrop) { setError('Please select a plant type.'); return; }

    setIsLoading(true);
    setError(null);
    setResult(null);

    try {
      const base = import.meta.env.VITE_CROP_API_URL || 'http://localhost:8000';
      const formData = new FormData();
      formData.append('image', image);
      if (!autoIdentify && selectedCrop) formData.append('plant', selectedCrop);

      const res = await fetch(`${base}/api/disease-detection`, {
        method: 'POST',
        body: formData,
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.detail || 'Detection failed');

      setResult(data);
      setPlant(data.plant && data.plant !== 'Unknown' ? data.plant : null);
      setDisease(data.status === 'Diseased' ? data.disease : null);
    } catch (err) {
      setError(err.message || 'Could not reach the detection service.');
    } finally {
      setIsLoading(false);
    }
  };

  const isHealthy = result?.status === 'Healthy';

  return (
    <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20 font-sans">
      <CropPageHero
        label="Disease detection"
        title={category ? `Check ${category.toLowerCase()} for disease.` : 'Check flowers and vegetables for disease.'}
        description={autoIdentify ? `Upload a clear photo of a ${category === 'Flowers' ? 'flowering' : 'vegetable'} plant to identify it and assess visible symptoms.` : 'Upload a clear photo and select your plant to assess visible symptoms.'}
        backTo="/disease"
        backLabel="Back to Disease Hub"
      />

      <main className="relative z-10 mx-auto max-w-5xl px-4 pb-16 sm:px-6 sm:pb-20 -mt-7">
        <div className="grid lg:grid-cols-[1.25fr_0.75fr] overflow-hidden rounded-3xl border border-emerald-900/10 bg-white shadow-xl shadow-emerald-950/5">
          <section className="p-5 sm:p-8 lg:p-10">
            <div className="mb-6">
              <h2 className="text-xl font-extrabold text-slate-900">Upload Plant Image</h2>
              <p className="text-sm text-slate-500 mt-1">Take a clear photo of the affected leaf, fruit, or stem.</p>
            </div>

            {plant && !autoIdentify && (
              <div className="mb-4 rounded-xl bg-emerald-50 border border-emerald-200 p-3 text-sm text-emerald-700">
                Using identified plant: <strong>{plant}</strong>
              </div>
            )}

            {/* Drop Zone */}
            <div
              onClick={() => document.getElementById('disease-img-input')?.click()}
              onDrop={(e) => { e.preventDefault(); handleFile(e.dataTransfer.files[0]); }}
              onDragOver={(e) => e.preventDefault()}
              className="relative flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-slate-300 bg-slate-50 p-6 sm:p-8 transition hover:border-emerald-400 hover:bg-emerald-50/30"
            >
              {preview ? (
                <div className="relative">
                  <img src={preview} alt="Preview" className="max-h-48 rounded-xl object-contain" />
                  <button onClick={(event) => { event.stopPropagation(); setImage(null); setPreview(null); setResult(null); const input = document.getElementById('disease-img-input'); if (input) input.value = ''; }} aria-label="Remove image" className="absolute -right-2 -top-2 grid h-6 w-6 place-items-center rounded-full bg-red-500 text-white">
                    <X size={12} />
                  </button>
                </div>
              ) : (
                <>
                  <div className="mb-3 grid h-12 w-12 place-items-center rounded-full bg-emerald-100 text-emerald-600">
                    <Upload size={22} />
                  </div>
                  <p className="font-bold text-slate-700">Drag & drop or click to upload</p>
                  <p className="text-xs text-slate-400 mt-1">JPEG, PNG, WEBP</p>
                </>
              )}
              <input id="disease-img-input" type="file" accept="image/*" className="hidden" onChange={(e) => handleFile(e.target.files[0])} />
            </div>

            {/* Crop Select */}
            {!autoIdentify && <div className="mt-4">
              <label className="text-xs font-extrabold uppercase tracking-[0.1em] text-slate-600">Plant Type</label>
              <select
                value={selectedCrop}
                onChange={(e) => { setSelectedCrop(e.target.value); setResult(null); }}
                className="mt-1 w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm font-medium outline-none focus:border-emerald-500 focus:bg-white focus:ring-4 focus:ring-emerald-100"
              >
                <option value="">Select plant type...</option>
                {Object.entries(CROPS).filter(([group]) => !category || group === category).map(([group, crops]) => <optgroup key={group} label={group}>{crops.map(c => <option key={c} value={c}>{c}</option>)}</optgroup>)}
              </select>
            </div>}

            <button
              onClick={handlePredict}
              disabled={isLoading || !image || (!autoIdentify && !selectedCrop)}
              className="mt-5 flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 px-5 py-4 text-sm font-bold text-white shadow-lg shadow-emerald-700/20 transition hover:bg-emerald-800 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {isLoading ? 'Analyzing...' : 'Detect Disease'}
              {!isLoading && <ArrowRight size={18} />}
            </button>

            {error && <div className="mt-4 rounded-xl bg-red-50 border border-red-200 p-4 text-sm text-red-600">{error}</div>}
          </section>

          {/* Results */}
          <aside className="relative border-t border-slate-100 bg-white p-6 text-slate-900 sm:p-8 lg:border-l lg:border-t-0 lg:p-10">
            <div className="relative flex h-full flex-col">
              <div className="inline-flex w-fit items-center gap-2 rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-bold uppercase tracking-[0.12em] text-emerald-700">
                <Bug size={14} /> Diagnosis
              </div>

              {result ? (
                <div className="mt-6 space-y-4">
                  <div className={`rounded-2xl border p-5 ${isHealthy ? 'bg-emerald-50 border-emerald-200' : result.status === 'Unknown' ? 'bg-amber-50 border-amber-200' : 'bg-red-50 border-red-200'}`}>
                    <div className="flex items-center gap-2 mb-2">
                      {isHealthy ? <CheckCircle2 size={20} className="text-emerald-700" /> : <AlertTriangle size={20} className={result.status === 'Unknown' ? 'text-amber-700' : 'text-red-700'} />}
                      <span className={`text-xs font-bold uppercase tracking-wider ${isHealthy ? 'text-emerald-700' : result.status === 'Unknown' ? 'text-amber-700' : 'text-red-700'}`}>{result.status}</span>
                    </div>
                    {result.plant && result.plant !== 'Unknown' && <p className="mb-2 text-sm font-semibold text-slate-600">Identified plant: {result.plant}</p>}
                    <h3 className="text-2xl font-extrabold">{result.disease}</h3>
                    <p className="mt-2 text-sm leading-relaxed text-slate-700">{result.description}</p>
                    <p className="mt-3 text-xs leading-relaxed text-slate-600">This is an image-based assessment. Confirm uncertain results with a plant health expert.</p>
                    {result.confidence != null && (
                      <p className="mt-2 text-sm text-slate-700">Confidence: {result.confidence.toFixed(1)}%</p>
                    )}
                  </div>
                  {[['Immediate care', result.remedy], ['Prevent future problems', result.prevention], ['Protect nearby plants', result.protection]].map(([title, advice]) => advice ? (
                    <section key={title} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                      <h4 className="text-sm font-bold text-emerald-800">{title}</h4>
                      <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-600">{advice}</p>
                    </section>
                  ) : null)}
                </div>
              ) : (
                <div className="my-auto py-10">
                  <p className="text-xs font-bold uppercase tracking-[0.14em] text-emerald-700">Detect & Classify</p>
                  <h3 className="mt-3 text-xl font-extrabold leading-tight">Identify diseases early.</h3>
                  <p className="mt-2 text-sm leading-relaxed text-slate-600">Results will show visible symptoms and an assessment of plant health.</p>
                </div>
              )}
            </div>
          </aside>
        </div>
      </main>
    </div>
  );
}

