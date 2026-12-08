import React, { useState } from 'react';
import { Check, Copy, Images, X } from 'lucide-react';
import { ZuneLogoMark } from './components/ZuneArtwork';
import { BlueprintTab, Step1BlueprintPanel } from './components/Step1BlueprintPanel';
import { ZunePhonePrototype } from './components/ZunePhonePrototype';
import {
  ANDROID_MANIFEST_XML,
  AUTOMOTIVE_APP_DESC_XML,
  BUILD_GRADLE_KTS,
} from './data/step1Blueprint';
import { ROOT_GRADLE_FILES, STEP2_SOURCE_FILES } from './data/step2Blueprint';
import { STEP3_SOURCE_FILES } from './data/step3Blueprint';
import { STEP4A_SOURCE_FILES } from './data/step4aBlueprint';
import { STEP4B_SOURCE_FILES } from './data/step4bBlueprint';

export default function App() {
  const [activeTab, setActiveTab] = useState<BlueprintTab>('step4b');
  const [copiedAll, setCopiedAll] = useState(false);
  const [showReferences, setShowReferences] = useState(false);

  const handleCopyBundle = async () => {
    const bundle = [
      ...STEP4B_SOURCE_FILES.flatMap((f) => [`=== ${f.filename} ===`, f.code, '']),
      ...STEP4A_SOURCE_FILES.flatMap((f) => [`=== ${f.filename} ===`, f.code, '']),
      ...STEP3_SOURCE_FILES.flatMap((f) => [`=== ${f.filename} ===`, f.code, '']),
      ...STEP2_SOURCE_FILES.flatMap((f) => [`=== ${f.filename} ===`, f.code, '']),
      ...ROOT_GRADLE_FILES.flatMap((f) => [`=== ${f.filename} ===`, f.code, '']),
      '=== app/build.gradle.kts ===',
      BUILD_GRADLE_KTS,
      '',
      '=== app/src/main/AndroidManifest.xml ===',
      ANDROID_MANIFEST_XML,
      '',
      '=== app/src/main/res/xml/automotive_app_desc.xml ===',
      AUTOMOTIVE_APP_DESC_XML,
    ].join('\n');
    await navigator.clipboard.writeText(bundle);
    setCopiedAll(true);
    window.setTimeout(() => setCopiedAll(false), 2000);
  };

  return (
    <div className="min-h-screen bg-white text-[#18181B] flex flex-col">
      {/* Top Bar: strict 3-zone contract */}
      <header className="sticky top-0 z-30 bg-white/92 backdrop-blur-md border-b border-zinc-100">
        <div className="max-w-[1380px] mx-auto px-6 h-16 flex items-center justify-between gap-8">
          {/* Zone 1: Brand wordmark only */}
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setActiveTab('structure');
            }}
            className="flex items-center gap-2.5 whitespace-nowrap shrink-0"
          >
            <ZuneLogoMark className="w-5 h-6 shrink-0" />
            <span
              className="text-[24px] font-light tracking-[-0.02em] text-[#18181B] leading-none"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              zune
            </span>
          </a>

          {/* Zone 2: 5 clean single-line nav links */}
          <nav className="hidden md:flex items-center gap-6 text-[13.5px] font-medium text-zinc-500">
            {(
              [
                ['step4b', 'Paso 4B · Pantallas'],
                ['step4a', 'Paso 4A · UI'],
                ['step3', 'Paso 3 · Datos'],
                ['step2', 'Paso 2 · Motor'],
                ['gradle', 'Gradle'],
              ] as [BlueprintTab, string][]
            ).map(([tabId, label]) => (
              <button
                key={tabId}
                type="button"
                onClick={() => setActiveTab(tabId)}
                className={`whitespace-nowrap shrink-0 transition-colors cursor-pointer py-1 border-b-2 ${
                  activeTab === tabId
                    ? 'text-[#18181B] border-[#E91E63]'
                    : 'border-transparent hover:text-[#18181B]'
                }`}
              >
                {label}
              </button>
            ))}
          </nav>

          {/* Zone 3: 1 primary CTA */}
          <div className="shrink-0">
            <button
              type="button"
              onClick={handleCopyBundle}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-full zune-gradient text-white text-[12.5px] font-medium shadow-[0_8px_20px_-6px_rgba(233,30,99,0.45)] hover:opacity-95 transition-opacity whitespace-nowrap shrink-0 cursor-pointer"
            >
              {copiedAll ? (
                <Check className="w-3.5 h-3.5" />
              ) : (
                <Copy className="w-3.5 h-3.5" />
              )}
              <span>{copiedAll ? 'Proyecto copiado' : 'Copiar proyecto'}</span>
            </button>
          </div>
        </div>
      </header>

      {/* Main 2-Column Workspace */}
      <main id="top" className="flex-1 max-w-[1380px] w-full mx-auto px-6 py-8 lg:py-10">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-12 items-start">
          {/* Left: Complete Android Architecture Blueprint */}
          <section className="lg:col-span-7">
            <Step1BlueprintPanel activeTab={activeTab} onTabChange={setActiveTab} />

            {/* Subtle Reference Comparison Action */}
            <div className="mt-6 pt-5 border-t border-zinc-100 flex flex-wrap items-center justify-between gap-4">
              <div className="text-[12.5px] text-zinc-500">
                Estado del proyecto:{' '}
                <span className="text-[#18181B] font-medium">
                  Completo (Pasos 1–4B) · Listo para sincronizar y compilar en Android Studio
                </span>
              </div>
              <button
                type="button"
                onClick={() => setShowReferences(true)}
                className="inline-flex items-center gap-1.5 text-[12.5px] font-medium text-[#C20E60] hover:opacity-80 transition-opacity whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Images className="w-4 h-4" />
                <span>Ver referencias originales</span>
              </button>
            </div>
          </section>

          {/* Right: Interactive Zune Android Phone Prototype */}
          <aside className="lg:col-span-5 lg:sticky lg:top-24 flex justify-center">
            <ZunePhonePrototype />
          </aside>
        </div>
      </main>

      {/* Modal: Original 3 Design References */}
      {showReferences && (
        <div
          className="fixed inset-0 z-50 bg-black/45 backdrop-blur-xs flex items-center justify-center p-4"
          onClick={() => setShowReferences(false)}
        >
          <div
            className="bg-white rounded-3xl max-w-4xl w-full p-6 shadow-2xl max-h-[90vh] overflow-y-auto"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between mb-5">
              <div>
                <h2
                  className="text-2xl font-light text-[#18181B]"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  referencias visuales zune
                </h2>
                <p className="text-xs text-zinc-500 mt-0.5">
                  Pantallas base y marca oficial integradas en el sistema de diseño Compose
                </p>
              </div>
              <button
                type="button"
                aria-label="Cerrar referencias"
                onClick={() => setShowReferences(false)}
                className="w-9 h-9 rounded-full bg-[#F8F8FA] hover:bg-zinc-200 flex items-center justify-center text-zinc-700 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-5 items-start">
              <div className="space-y-2">
                <div className="rounded-2xl overflow-hidden bg-[#F8F8FA] border border-zinc-100 p-2 flex justify-center">
                  <img
                    src="/assets/aistudio/image_9be4fb6f.png"
                    alt="Referencia Biblioteca Home Zune"
                    referrerPolicy="no-referrer"
                    className="max-h-[380px] object-contain rounded-xl"
                  />
                </div>
                <p className="text-xs text-zinc-500 text-center">1. Biblioteca / Inicio (Home)</p>
              </div>

              <div className="space-y-2">
                <div className="rounded-2xl overflow-hidden bg-[#F8F8FA] border border-zinc-100 p-2 flex justify-center">
                  <img
                    src="/assets/aistudio/image_75b04936.png"
                    alt="Referencia Now Playing Zune"
                    referrerPolicy="no-referrer"
                    className="max-h-[380px] object-contain rounded-xl"
                  />
                </div>
                <p className="text-xs text-zinc-500 text-center">2. Reproducción (Now Playing)</p>
              </div>

              <div className="space-y-4">
                <div className="space-y-2">
                  <div className="rounded-2xl overflow-hidden bg-[#F8F8FA] border border-zinc-100 p-4 flex justify-center items-center min-h-[170px]">
                    <img
                      src="/assets/aistudio/image_9c414b32.png"
                      alt="Referencia Logo Oficial Zune"
                      referrerPolicy="no-referrer"
                      className="max-h-[140px] object-contain rounded-lg"
                    />
                  </div>
                  <p className="text-xs text-zinc-500 text-center">3. Logo Oficial Zune</p>
                </div>

                <div className="space-y-2">
                  <div className="rounded-2xl overflow-hidden bg-[#F8F8FA] border border-zinc-100 p-3 flex justify-center items-center">
                    <img
                      src="/assets/aistudio/image_21a7812c.png"
                      alt="Referencia Visualizador Reactivo Estilo Zune Clásico"
                      referrerPolicy="no-referrer"
                      className="w-full object-contain rounded-lg"
                    />
                  </div>
                  <p className="text-xs text-zinc-500 text-center">
                    4. Visualizador Reactivo (Zune clásico)
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
