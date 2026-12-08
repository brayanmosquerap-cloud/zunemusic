import React, { useState } from 'react';
import {
  Car,
  Check,
  ChevronDown,
  ChevronRight,
  Copy,
  Download,
  FileCode2,
  Folder,
  FolderOpen,
  Mic,
  ShieldCheck,
} from 'lucide-react';
import {
  ANDROID_AUTO_TREE,
  ANDROID_MANIFEST_XML,
  AUTOMOTIVE_APP_DESC_XML,
  BUILD_GRADLE_KTS,
  FolderNode,
  PROJECT_TREE,
} from '../data/step1Blueprint';
import { ROOT_GRADLE_FILES, STEP2_SOURCE_FILES } from '../data/step2Blueprint';
import { STEP3_SOURCE_FILES } from '../data/step3Blueprint';
import { STEP4A_SOURCE_FILES } from '../data/step4aBlueprint';
import { STEP4B_SOURCE_FILES } from '../data/step4bBlueprint';

export type BlueprintTab = 'structure' | 'gradle' | 'manifest' | 'auto' | 'step2' | 'step3' | 'step4a' | 'step4b';

interface Step1BlueprintPanelProps {
  activeTab: BlueprintTab;
  onTabChange: (tab: BlueprintTab) => void;
}

const downloadTextFile = (filename: string, content: string) => {
  const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
};

interface TreeRowProps {
  node: FolderNode;
  depth: number;
  selectedNode: FolderNode;
  onSelect: (node: FolderNode) => void;
}

const TreeRow: React.FC<TreeRowProps> = ({ node, depth, selectedNode, onSelect }) => {
  const [expanded, setExpanded] = useState<boolean>(depth < 4);
  const isFolder = node.type === 'folder';
  const isSelected = selectedNode.name === node.name && selectedNode.description === node.description;

  return (
    <div>
      <button
        type="button"
        onClick={() => {
          if (isFolder) setExpanded((e) => !e);
          onSelect(node);
        }}
        style={{ paddingLeft: `${depth * 18 + 10}px` }}
        className={`w-full flex items-center gap-2 py-1.5 pr-3 rounded-lg text-left transition-colors cursor-pointer ${
          isSelected ? 'bg-[#FFF0F5] text-[#C20E60]' : 'hover:bg-[#F8F8FA] text-[#18181B]'
        }`}
      >
        {isFolder ? (
          <span className="text-zinc-400 shrink-0">
            {expanded ? <ChevronDown className="w-3.5 h-3.5" /> : <ChevronRight className="w-3.5 h-3.5" />}
          </span>
        ) : (
          <span className="w-3.5 shrink-0" />
        )}
        {isFolder ? (
          expanded ? (
            <FolderOpen className="w-4 h-4 text-[#E91E63] shrink-0" />
          ) : (
            <Folder className="w-4 h-4 text-zinc-400 shrink-0" />
          )
        ) : (
          <FileCode2 className="w-4 h-4 text-zinc-400 shrink-0" />
        )}
        <span className="font-mono text-[12.5px] truncate">{node.name}</span>
        {node.badge && (
          <span className="ml-auto text-[11px] font-mono text-zinc-400 shrink-0">
            {node.badge}
          </span>
        )}
      </button>
      {isFolder && expanded && node.children && (
        <div>
          {node.children.map((child) => (
            <TreeRow
              key={`${node.name}-${child.name}`}
              node={child}
              depth={depth + 1}
              selectedNode={selectedNode}
              onSelect={onSelect}
            />
          ))}
        </div>
      )}
    </div>
  );
};

interface CodeViewerProps {
  filename: string;
  languageLabel: string;
  code: string;
}

const CodeViewer: React.FC<CodeViewerProps> = ({ filename, languageLabel, code }) => {
  const [copied, setCopied] = useState(false);

  const handleCopy = async () => {
    await navigator.clipboard.writeText(code);
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1800);
  };

  const lines = code.split('\n');

  return (
    <div className="border border-zinc-200/90 rounded-2xl overflow-hidden bg-white">
      <div className="flex items-center justify-between px-4 py-3 bg-[#F8F8FA] border-b border-zinc-200/70">
        <div className="flex items-center gap-2.5 min-w-0">
          <span className="font-mono text-[12.5px] font-medium text-[#18181B] truncate">
            {filename}
          </span>
          <span className="text-zinc-300" aria-hidden="true">·</span>
          <span className="text-[11.5px] font-mono text-zinc-500 whitespace-nowrap shrink-0">
            {languageLabel} · {lines.length} líneas
          </span>
        </div>
        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white border border-zinc-200 text-xs font-medium text-[#18181B] hover:border-zinc-300 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            {copied ? <Check className="w-3.5 h-3.5 text-[#C20E60]" /> : <Copy className="w-3.5 h-3.5" />}
            <span>{copied ? 'Copiado' : 'Copiar'}</span>
          </button>
          <button
            type="button"
            onClick={() => downloadTextFile(filename.split('/').pop() ?? filename, code)}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[#18181B] text-white text-xs font-medium hover:bg-zinc-800 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Descargar</span>
          </button>
        </div>
      </div>

      <div className="max-h-[540px] overflow-auto bg-[#FCFCFD] p-4">
        <pre className="font-mono text-[12px] leading-[1.65] text-zinc-800 tabular-nums">
          {lines.map((line, i) => (
            <div key={i} className="flex">
              <span className="w-9 pr-3 text-right select-none text-zinc-300 shrink-0">
                {i + 1}
              </span>
              <code className="whitespace-pre">{line || ' '}</code>
            </div>
          ))}
        </pre>
      </div>
    </div>
  );
};

export const Step1BlueprintPanel: React.FC<Step1BlueprintPanelProps> = ({
  activeTab,
  onTabChange,
}) => {
  const [selectedNode, setSelectedNode] = useState<FolderNode>(PROJECT_TREE[0]);
  const [gradleFileId, setGradleFileId] = useState<'app' | 'root-gradle' | 'settings-gradle'>('root-gradle');
  const [step2FileId, setStep2FileId] = useState<string>(STEP2_SOURCE_FILES[0].id);
  const [step3FileId, setStep3FileId] = useState<string>(STEP3_SOURCE_FILES[0].id);
  const [step4aFileId, setStep4aFileId] = useState<string>(STEP4A_SOURCE_FILES[4].id);
  const [step4bFileId, setStep4bFileId] = useState<string>(STEP4B_SOURCE_FILES[2].id);

  const activeStep2File =
    STEP2_SOURCE_FILES.find((f) => f.id === step2FileId) ?? STEP2_SOURCE_FILES[0];
  const activeStep3File =
    STEP3_SOURCE_FILES.find((f) => f.id === step3FileId) ?? STEP3_SOURCE_FILES[0];
  const activeStep4aFile =
    STEP4A_SOURCE_FILES.find((f) => f.id === step4aFileId) ?? STEP4A_SOURCE_FILES[0];
  const activeStep4bFile =
    STEP4B_SOURCE_FILES.find((f) => f.id === step4bFileId) ?? STEP4B_SOURCE_FILES[0];

  const activeGradleFile =
    gradleFileId === 'app'
      ? {
          filename: 'android/app/build.gradle.kts',
          languageLabel: 'Kotlin DSL · App',
          code: BUILD_GRADLE_KTS,
        }
      : ROOT_GRADLE_FILES.find((f) => f.id === gradleFileId) ?? ROOT_GRADLE_FILES[0];

  return (
    <div className="flex flex-col">
      {/* Editorial Intro */}
      <div className="mb-6">
        <div className="flex items-center gap-2 text-xs font-mono text-zinc-500 mb-2">
          <span>Proyecto completo · Pasos 1 a 4B</span>
          <span aria-hidden="true">·</span>
          <span>API 26–35</span>
          <span aria-hidden="true">·</span>
          <span>Listo para Android Studio</span>
        </div>
        <h1
          className="text-[36px] sm:text-[42px] font-extralight tracking-[-0.03em] text-[#18181B] leading-[1.08]"
          style={{ fontFamily: 'var(--font-display)', textWrap: 'balance' }}
        >
          zune android · pantallas compose
        </h1>
        <p className="text-[14.5px] text-zinc-600 mt-3 max-w-2xl leading-relaxed">
          Implementación final lista para compilar:{' '}
          <span className="font-mono text-[13px] text-[#C20E60]">HomeScreen</span>,{' '}
          <span className="font-mono text-[13px] text-[#C20E60]">NowPlayingScreen</span> con
          visualizador reactivo,{' '}
          <span className="font-mono text-[13px] text-[#C20E60]">SearchScreen</span>,{' '}
          <span className="font-mono text-[13px] text-[#C20E60]">ZuneViewModel</span> y{' '}
          <span className="font-mono text-[13px] text-[#C20E60]">MainActivity</span>.
        </p>
      </div>

      {/* Segmented Tab Switcher */}
      <div className="flex items-center gap-1 p-1 bg-[#F4F4F7] rounded-xl mb-5 overflow-x-auto no-scrollbar w-fit max-w-full">
        {(
          [
            ['step4b', 'Paso 4B · Pantallas'],
            ['step4a', 'Paso 4A · UI Core'],
            ['step3', 'Paso 3 · Datos'],
            ['step2', 'Paso 2 · Motor'],
            ['gradle', 'Gradle'],
            ['manifest', 'Manifest'],
            ['auto', 'Android Auto'],
          ] as [BlueprintTab, string][]
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => onTabChange(id)}
            className={`px-3.5 py-2 rounded-lg text-[12.5px] font-medium transition-all whitespace-nowrap shrink-0 cursor-pointer ${
              activeTab === id
                ? 'bg-white text-[#18181B] shadow-xs'
                : 'text-zinc-500 hover:text-[#18181B]'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {/* Tab Content */}
      {activeTab === 'structure' && (
        <div className="space-y-4">
          {/* Selected Node Inspector */}
          <div className="p-4 rounded-2xl bg-[#FFF0F5]/75 border border-[#F8D0E0]/70">
            <div className="flex items-center justify-between gap-2">
              <span className="font-mono text-[13px] font-semibold text-[#C20E60]">
                {selectedNode.name}
              </span>
              {selectedNode.badge && (
                <span className="text-[11px] font-mono text-[#C20E60]">{selectedNode.badge}</span>
              )}
            </div>
            <p className="text-[13px] text-zinc-700 mt-1 leading-relaxed">
              {selectedNode.description}
            </p>
          </div>

          {/* Interactive Tree */}
          <div className="border border-zinc-200/90 rounded-2xl p-3 bg-white max-h-[470px] overflow-y-auto">
            {PROJECT_TREE.map((root) => (
              <TreeRow
                key={root.name}
                node={root}
                depth={0}
                selectedNode={selectedNode}
                onSelect={setSelectedNode}
              />
            ))}
          </div>
        </div>
      )}

      {activeTab === 'step4b' && (
        <div className="space-y-4">
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
            {STEP4B_SOURCE_FILES.map((file) => {
              const active = file.id === activeStep4bFile.id;
              return (
                <button
                  key={file.id}
                  type="button"
                  onClick={() => setStep4bFileId(file.id)}
                  className={`px-3 py-1.5 rounded-lg font-mono text-[12px] transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'bg-[#FFF0F5] text-[#C20E60] font-medium'
                      : 'bg-[#F8F8FA] text-zinc-600 hover:bg-zinc-100'
                  }`}
                >
                  {file.shortLabel}
                </button>
              );
            })}
          </div>
          <p className="text-[13px] text-zinc-600 leading-relaxed">{activeStep4bFile.summary}</p>
          <CodeViewer
            filename={`android/app/src/main/${activeStep4bFile.filename}`}
            languageLabel={activeStep4bFile.languageLabel}
            code={activeStep4bFile.code}
          />
        </div>
      )}

      {activeTab === 'step4a' && (
        <div className="space-y-4">
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
            {STEP4A_SOURCE_FILES.map((file) => {
              const active = file.id === activeStep4aFile.id;
              return (
                <button
                  key={file.id}
                  type="button"
                  onClick={() => setStep4aFileId(file.id)}
                  className={`px-3 py-1.5 rounded-lg font-mono text-[12px] transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'bg-[#FFF0F5] text-[#C20E60] font-medium'
                      : 'bg-[#F8F8FA] text-zinc-600 hover:bg-zinc-100'
                  }`}
                >
                  {file.shortLabel}
                </button>
              );
            })}
          </div>
          <p className="text-[13px] text-zinc-600 leading-relaxed">{activeStep4aFile.summary}</p>
          <CodeViewer
            filename={`android/app/src/main/${activeStep4aFile.filename}`}
            languageLabel={activeStep4aFile.languageLabel}
            code={activeStep4aFile.code}
          />
        </div>
      )}

      {activeTab === 'step3' && (
        <div className="space-y-4">
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
            {STEP3_SOURCE_FILES.map((file) => {
              const active = file.id === activeStep3File.id;
              return (
                <button
                  key={file.id}
                  type="button"
                  onClick={() => setStep3FileId(file.id)}
                  className={`px-3 py-1.5 rounded-lg font-mono text-[12px] transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'bg-[#FFF0F5] text-[#C20E60] font-medium'
                      : 'bg-[#F8F8FA] text-zinc-600 hover:bg-zinc-100'
                  }`}
                >
                  {file.shortLabel}
                </button>
              );
            })}
          </div>
          <p className="text-[13px] text-zinc-600 leading-relaxed">{activeStep3File.summary}</p>
          <CodeViewer
            filename={`android/app/src/main/java/com/zune/player/${activeStep3File.filename}`}
            languageLabel={activeStep3File.languageLabel}
            code={activeStep3File.code}
          />
        </div>
      )}

      {activeTab === 'step2' && (
        <div className="space-y-4">
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
            {STEP2_SOURCE_FILES.map((file) => {
              const active = file.id === activeStep2File.id;
              return (
                <button
                  key={file.id}
                  type="button"
                  onClick={() => setStep2FileId(file.id)}
                  className={`px-3 py-1.5 rounded-lg font-mono text-[12px] transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'bg-[#FFF0F5] text-[#C20E60] font-medium'
                      : 'bg-[#F8F8FA] text-zinc-600 hover:bg-zinc-100'
                  }`}
                >
                  {file.shortLabel}
                </button>
              );
            })}
          </div>
          <p className="text-[13px] text-zinc-600 leading-relaxed">{activeStep2File.summary}</p>
          <CodeViewer
            filename={`android/app/src/main/java/com/zune/player/${activeStep2File.filename}`}
            languageLabel={activeStep2File.languageLabel}
            code={activeStep2File.code}
          />
        </div>
      )}

      {activeTab === 'gradle' && (
        <div className="space-y-4">
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
            {(
              [
                ['root-gradle', 'build.gradle.kts (raíz)'],
                ['settings-gradle', 'settings.gradle.kts'],
                ['app', 'app/build.gradle.kts'],
              ] as const
            ).map(([id, label]) => (
              <button
                key={id}
                type="button"
                onClick={() => setGradleFileId(id)}
                className={`px-3 py-1.5 rounded-lg font-mono text-[12px] transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                  gradleFileId === id
                    ? 'bg-[#FFF0F5] text-[#C20E60] font-medium'
                    : 'bg-[#F8F8FA] text-zinc-600 hover:bg-zinc-100'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
          <CodeViewer
            filename={activeGradleFile.filename}
            languageLabel={activeGradleFile.languageLabel}
            code={activeGradleFile.code}
          />
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-1">
            <div className="p-3.5 rounded-2xl bg-[#F8F8FA]">
              <div className="text-[12px] font-mono text-zinc-400">Desugaring NIO</div>
              <div className="text-[13.5px] font-medium text-[#18181B] mt-1">
                API 26 + NewPipeExtractor
              </div>
              <p className="text-[12px] text-zinc-500 mt-1">
                Habilita <code className="font-mono">java.time</code> y NIO en Android 8.0+.
              </p>
            </div>
            <div className="p-3.5 rounded-2xl bg-[#F8F8FA]">
              <div className="text-[12px] font-mono text-zinc-400">Media3 1.5.1</div>
              <div className="text-[13.5px] font-medium text-[#18181B] mt-1">
                Gapless + FFT + Auto
              </div>
              <p className="text-[12px] text-zinc-500 mt-1">
                Incluye ExoPlayer, AudioProcessor FFT, MediaSession y puente Guava.
              </p>
            </div>
            <div className="p-3.5 rounded-2xl bg-[#F8F8FA]">
              <div className="text-[12px] font-mono text-zinc-400">settings.gradle.kts</div>
              <div className="text-[13.5px] font-medium text-[#18181B] mt-1">
                JitPack Listo
              </div>
              <p className="text-[12px] text-zinc-500 mt-1">
                <code className="font-mono">maven(&quot;https://jitpack.io&quot;)</code> configurado
                para sincronización limpia.
              </p>
            </div>
          </div>
        </div>
      )}

      {activeTab === 'manifest' && (
        <div className="space-y-4">
          <CodeViewer
            filename="android/app/src/main/AndroidManifest.xml"
            languageLabel="XML"
            code={ANDROID_MANIFEST_XML}
          />
          <div className="p-4 rounded-2xl bg-[#F8F8FA] space-y-2.5">
            <div className="flex items-center gap-2 text-[13px] font-semibold text-[#18181B]">
              <ShieldCheck className="w-4 h-4 text-[#C20E60]" />
              <span>Matriz de permisos por nivel de API</span>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-[12px] text-zinc-600">
              <div>
                <span className="font-mono text-[#18181B]">API 26–32 (Android 8–12L):</span> usa{' '}
                <code className="font-mono">READ_EXTERNAL_STORAGE</code> acotado con{' '}
                <code className="font-mono">maxSdkVersion=&quot;32&quot;</code>.
              </div>
              <div>
                <span className="font-mono text-[#18181B]">API 33–35 (Android 13–15):</span> usa{' '}
                <code className="font-mono">READ_MEDIA_AUDIO</code>,{' '}
                <code className="font-mono">POST_NOTIFICATIONS</code> y{' '}
                <code className="font-mono">FOREGROUND_SERVICE_MEDIA_PLAYBACK</code>.
              </div>
            </div>
          </div>
        </div>
      )}

      {activeTab === 'auto' && (
        <div className="space-y-5">
          <CodeViewer
            filename="android/app/src/main/res/xml/automotive_app_desc.xml"
            languageLabel="XML"
            code={AUTOMOTIVE_APP_DESC_XML}
          />

          <div className="border border-zinc-200/90 rounded-2xl p-5 bg-white">
            <div className="flex items-center justify-between mb-4">
              <div className="flex items-center gap-2.5">
                <Car className="w-4.5 h-4.5 text-[#C20E60]" />
                <h3 className="text-[15px] font-semibold text-[#18181B]">
                  Árbol de navegación Android Auto (Browse Tree)
                </h3>
              </div>
              <span className="text-[11.5px] font-mono text-zinc-400">MediaLibraryService</span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {ANDROID_AUTO_TREE.map((node) => (
                <div
                  key={node.id}
                  className="p-3.5 rounded-xl bg-[#F8F8FA] border border-zinc-100"
                >
                  <div className="text-[13.5px] font-semibold text-[#18181B]">{node.title}</div>
                  <p className="text-[12px] text-zinc-500 mt-1">{node.subtitle}</p>
                  <div className="text-[11px] font-mono text-[#C20E60] mt-2">{node.items}</div>
                </div>
              ))}
            </div>

            <div className="mt-4 pt-4 border-t border-zinc-100 flex items-start gap-2.5 text-[12.5px] text-zinc-600">
              <Mic className="w-4 h-4 text-[#E91E63] shrink-0 mt-0.5" />
              <p>
                <span className="font-medium text-[#18181B]">Búsqueda por voz y volante:</span>{' '}
                <code className="font-mono text-[12px]">MEDIA_PLAY_FROM_SEARCH</code> +{' '}
                <code className="font-mono text-[12px]">MediaButtonReceiver</code> buscan primero en
                Room/MediaStore (offline) y resuelven automáticamente en YouTube Music si no hay
                coincidencia local.
              </p>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
