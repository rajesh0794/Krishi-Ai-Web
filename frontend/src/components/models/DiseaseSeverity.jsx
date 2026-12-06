import CropPageHero from '../../mains/crop/CropPageHero';
import React, { useState, useContext } from 'react';
import { Activity, Upload, X, ArrowRight } from 'lucide-react';
import { DiseaseContext } from '../../context/DiseaseContext';

export default function DiseaseSeverity() {
  const { disease, plant } = useContext(DiseaseContext);
  const [image, setImage] = useState(null);
  const [preview, setPreview] = useState(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);
  const [result, setResult] = useState(null);

  const handleFile = (file) => {
    if (!file || !['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) { setError('Choose a JPG, PNG or WEBP image.'); return; }
    if (file.size > 10 * 1024 * 1024) { setError('Image must be 10 MB or smaller.'); return; }
    setImage(file);
    setResult(null);
    const reader = new FileReader();
    reader.onload = (e) => setPreview(e.target.result);
    reader.readAsDataURL(file);
    setError(null);
  };

  const handleAnalyze = async () => {
    if (!image) { setError('Please upload an image of the affected area.'); return; }
    setIsLoading(true);
    setError(null);
    setResult(null);

    try {
      const base = (import.meta.env.VITE_CROP_API_URL || '').replace(/\/$/, '');
      const formData = new FormData();
      formData.append('image', image);
      if (disease) formData.append('disease', disease);
      if (plant) formData.append('plant', plant);

      const res = await fetch(`${base}/api/disease-severity`, {
        method: 'POST',
        body: formData,
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(data.detail || 'Analysis failed');

      setResult(data);
    } catch (err) {
      setError(err instanceof TypeError ? 'Could not reach the API. Check that the Python server is running.' : err.message);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#f7faf8] pt-16 sm:pt-20 font-sans">
      <CropPageHero
        label="Severity assessment"
        title="Review visible plant symptoms."
        description="Upload a clear plant image to review visible symptoms and next steps."
        backTo="/disease"
        backLabel="Back to Disease Hub"
      />

      <main className="relative z-10 mx-auto max-w-5xl px-4 pb-16 sm:px-6 sm:pb-20 -mt-7">
        <div className="grid lg:grid-cols-[1.25fr_0.75fr] overflow-hidden rounded-3xl border border-emerald-900/10 bg-white shadow-xl shadow-emerald-950/5">
          <section className="p-5 sm:p-8 lg:p-10">
            {disease && (
              <div className="mb-4 rounded-xl bg-amber-50 border border-amber-200 p-3 text-sm text-amber-700">
                Possible disease: <strong>{disease}</strong> on <strong>{plant || 'unknown plant'}</strong> (not confirmed)
              </div>
            )}
            <div
              onClick={() => document.getElementById('severity-img-input')?.click()}
              onDrop={(e) => { e.preventDefault(); handleFile(e.dataTransfer.files[0]); }}
              onDragOver={(e) => e.preventDefault()}
              className="relative flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-slate-300 bg-slate-50 p-6 sm:p-8 transition hover:border-emerald-400"
            >
              {preview ? (
                <div className="relative">
                  <img src={preview} alt="Preview" className="max-h-48 rounded-xl object-contain" />
                  <button onClick={(event) => { event.stopPropagation(); setImage(null); setPreview(null); setResult(null); const input = document.getElementById('severity-img-input'); if (input) input.value = ''; }} aria-label="Remove image" className="absolute -right-2 -top-2 grid h-6 w-6 place-items-center rounded-full bg-red-500 text-white"><X size={12} /></button>
                </div>
              ) : (
                <><div className="mb-3 grid h-12 w-12 place-items-center rounded-full bg-emerald-100 text-emerald-600"><Upload size={22} /></div>
                  <p className="font-bold text-slate-700">Upload a clear leaf image</p><p className="mt-1 text-xs text-slate-500">JPG, PNG or WEBP · up to 10 MB</p></>
              )}
              <input id="severity-img-input" type="file" accept="image/jpeg,image/png,image/webp" className="hidden" onChange={(e) => handleFile(e.target.files[0])} />
            </div>
            <button onClick={handleAnalyze} disabled={isLoading || !image}
              className="mt-5 flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 px-5 py-4 text-sm font-bold text-white shadow-lg shadow-emerald-700/20 transition hover:bg-emerald-800 disabled:opacity-60">
              {isLoading ? 'Analyzing image...' : 'Analyze Image'} {!isLoading && <ArrowRight size={18} />}
            </button>
            {error && <div className="mt-4 rounded-xl bg-red-50 border border-red-200 p-4 text-sm text-red-600">{error}</div>}
          </section>

          <aside className="border-t border-slate-100 bg-white p-6 text-slate-900 sm:p-8 lg:border-l lg:border-t-0 lg:p-10" aria-live="polite">
            <div>
              <div className="inline-flex items-center gap-2 rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-bold uppercase tracking-[0.12em] text-emerald-700">
                <Activity size={14} /> Image assessment
              </div>
              {result ? (
                <div className="mt-6 space-y-4">
                  <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5">
                    <h3 className="text-sm font-bold text-emerald-800">Visible observations</h3>
                    <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-700">{result.observation}</p>
                  </div>
                  <div className="rounded-2xl border border-emerald-100 bg-white p-5">
                    <h3 className="text-sm font-bold text-emerald-800">Next steps</h3>
                    <p className="mt-2 text-sm leading-relaxed text-slate-600">{result.recommendation}</p>
                  </div>
                  <p className="rounded-xl bg-amber-50 p-4 text-xs leading-relaxed text-amber-900">Severity and affected area cannot be reliably measured by this tool. Image observations are not a diagnosis.</p>
                </div>
              ) : (
                <div className="mt-8"><p className="text-xs font-bold uppercase tracking-[0.14em] text-emerald-700">Image assessment</p>
                  <h3 className="mt-3 text-xl font-extrabold">Review visible symptoms.</h3><p className="mt-2 text-sm leading-relaxed text-slate-600">Use a well-lit close-up. Severity and affected area need further assessment.</p></div>
              )}
            </div>
          </aside>
        </div>
      </main>
    </div>
  );
}

