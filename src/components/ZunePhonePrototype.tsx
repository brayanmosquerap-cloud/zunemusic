import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  Check,
  Download,
  HardDrive,
  Headphones,
  Heart,
  ListMusic,
  MoreVertical,
  Pause,
  Play,
  Radio,
  Repeat,
  Search,
  Shuffle,
  SkipBack,
  SkipForward,
  SlidersHorizontal,
  Smartphone,
  Speaker,
  X,
} from 'lucide-react';
import {
  AUDIO_OUTPUTS,
  AudioOutputDevice,
  formatTime,
  HYBRID_PLAYLISTS,
  IN_ROTATION_ALBUMS,
  INITIAL_TRACKS,
  MusicTrack,
  TrackSource,
} from '../data/mockMusicData';
import { AlbumCover, ZuneLogoMark } from './ZuneArtwork';
import { ZuneReactiveVisualizer } from './ZuneReactiveVisualizer';

type HomeFilter = 'Music' | 'Album' | 'Artistas' | 'Playlists';
type ScreenMode = 'home' | 'now_playing';

const FILTER_TABS: HomeFilter[] = ['Music', 'Album', 'Artistas', 'Playlists'];

export const ZunePhonePrototype: React.FC = () => {
  const [screen, setScreen] = useState<ScreenMode>('now_playing');
  const [activeFilter, setActiveFilter] = useState<HomeFilter>('Music');
  const [tracks, setTracks] = useState<MusicTrack[]>(INITIAL_TRACKS);
  const [currentTrackId, setCurrentTrackId] = useState<string>('trk-1');
  const [isPlaying, setIsPlaying] = useState<boolean>(true);
  const [currentTimeSec, setCurrentTimeSec] = useState<number>(88); // 01:28 matches screenshot
  const [isShuffle, setIsShuffle] = useState<boolean>(false);
  const [isRepeat, setIsRepeat] = useState<boolean>(true);
  const [carouselPage, setCarouselPage] = useState<number>(0);

  // Interactive sheets inside phone
  const [searchOpen, setSearchOpen] = useState<boolean>(false);
  const [searchSource, setSearchSource] = useState<'ALL' | TrackSource>('ALL');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [settingsOpen, setSettingsOpen] = useState<boolean>(false);
  const [gaplessEnabled, setGaplessEnabled] = useState<boolean>(true);
  const [adFilterEnabled, setAdFilterEnabled] = useState<boolean>(true);
  const [visualizerEnabled, setVisualizerEnabled] = useState<boolean>(true);
  const [outputSheetOpen, setOutputSheetOpen] = useState<boolean>(false);
  const [selectedOutput, setSelectedOutput] = useState<AudioOutputDevice>(AUDIO_OUTPUTS[0]);
  const [queueOpen, setQueueOpen] = useState<boolean>(false);
  const [queueIds, setQueueIds] = useState<string[]>(['trk-1', 'trk-2', 'trk-3', 'trk-4']);
  const [menuTrackId, setMenuTrackId] = useState<string | null>(null);
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  const currentTrack = useMemo(
    () => tracks.find((t) => t.id === currentTrackId) ?? tracks[0],
    [tracks, currentTrackId],
  );

  const menuTrack = useMemo(
    () => (menuTrackId ? tracks.find((t) => t.id === menuTrackId) ?? null : null),
    [tracks, menuTrackId],
  );

  // Live playback tick
  useEffect(() => {
    if (!isPlaying) return;
    const timer = window.setInterval(() => {
      setCurrentTimeSec((prev) => {
        if (prev + 1 >= currentTrack.durationSec) {
          if (isRepeat) return 0;
          const idx = tracks.findIndex((t) => t.id === currentTrack.id);
          const next = tracks[(idx + 1) % tracks.length];
          setCurrentTrackId(next.id);
          return 0;
        }
        return prev + 1;
      });
    }, 1000);
    return () => window.clearInterval(timer);
  }, [isPlaying, currentTrack, isRepeat, tracks]);

  // Ephemeral feedback toast inside phone
  const showToast = (msg: string) => {
    setToastMsg(msg);
    window.setTimeout(() => {
      setToastMsg((curr) => (curr === msg ? null : curr));
    }, 2200);
  };

  const selectTrack = (trackId: string, openPlayer = false) => {
    setCurrentTrackId(trackId);
    setCurrentTimeSec(0);
    setIsPlaying(true);
    if (openPlayer) setScreen('now_playing');
  };

  const handleNext = () => {
    if (isShuffle) {
      const others = tracks.filter((t) => t.id !== currentTrack.id);
      const picked = others[Math.floor(Math.random() * others.length)] ?? tracks[0];
      selectTrack(picked.id);
      return;
    }
    const idx = tracks.findIndex((t) => t.id === currentTrack.id);
    const next = tracks[(idx + 1) % tracks.length];
    selectTrack(next.id);
  };

  const handlePrev = () => {
    if (currentTimeSec > 4) {
      setCurrentTimeSec(0);
      return;
    }
    const idx = tracks.findIndex((t) => t.id === currentTrack.id);
    const prev = tracks[(idx - 1 + tracks.length) % tracks.length];
    selectTrack(prev.id);
  };

  const toggleFavorite = (trackId: string) => {
    setTracks((prev) =>
      prev.map((t) => (t.id === trackId ? { ...t, isFavorite: !t.isFavorite } : t)),
    );
  };

  const toggleOfflineDownload = (trackId: string) => {
    const target = tracks.find((t) => t.id === trackId);
    setTracks((prev) =>
      prev.map((t) =>
        t.id === trackId ? { ...t, downloadedOffline: !t.downloadedOffline } : t,
      ),
    );
    if (target) {
      showToast(
        target.downloadedOffline
          ? `Eliminado de caché offline: ${target.title}`
          : `Descargado en Media3 Cache: ${target.title}`,
      );
    }
  };

  const addToQueue = (trackId: string) => {
    const target = tracks.find((t) => t.id === trackId);
    setQueueIds((prev) => (prev.includes(trackId) ? prev : [...prev, trackId]));
    if (target) showToast(`Agregado a la cola: ${target.title}`);
  };

  const filteredSearchTracks = useMemo(() => {
    return tracks.filter((t) => {
      const matchesSource = searchSource === 'ALL' || t.source === searchSource;
      const q = searchQuery.trim().toLowerCase();
      const matchesQuery =
        !q ||
        t.title.toLowerCase().includes(q) ||
        t.artist.toLowerCase().includes(q) ||
        t.album.toLowerCase().includes(q);
      return matchesSource && matchesQuery;
    });
  }, [tracks, searchSource, searchQuery]);

  const progressPct = Math.min(100, (currentTimeSec / currentTrack.durationSec) * 100);

  return (
    <div className="flex flex-col items-center">
      {/* Screen Switcher Bar above Phone */}
      <div className="w-full max-w-[366px] flex items-center justify-between mb-3 px-1">
        <div className="inline-flex items-center p-1 bg-[#F4F4F7] rounded-xl">
          <button
            type="button"
            onClick={() => setScreen('home')}
            className={`px-3 py-1.5 text-xs font-medium rounded-lg transition-all whitespace-nowrap shrink-0 cursor-pointer ${
              screen === 'home'
                ? 'bg-white text-[#18181B] shadow-xs'
                : 'text-zinc-500 hover:text-zinc-900'
            }`}
          >
            Biblioteca (Home)
          </button>
          <button
            type="button"
            onClick={() => setScreen('now_playing')}
            className={`px-3 py-1.5 text-xs font-medium rounded-lg transition-all whitespace-nowrap shrink-0 cursor-pointer ${
              screen === 'now_playing'
                ? 'bg-white text-[#18181B] shadow-xs'
                : 'text-zinc-500 hover:text-zinc-900'
            }`}
          >
            Now Playing
          </button>
        </div>
        <span className="text-[11px] font-mono text-zinc-400 tabular-nums">
          Compose UI · Preview
        </span>
      </div>

      {/* Android Phone Surface */}
      <div className="relative w-full max-w-[366px] h-[756px] bg-white rounded-[34px] shadow-[0_24px_64px_-20px_rgba(24,24,27,0.18),0_2px_10px_rgba(24,24,27,0.06)] border border-zinc-200/80 overflow-hidden flex flex-col select-none">
        {screen === 'home' ? (
          <div className="flex flex-col h-full bg-white">
            {/* Home Header */}
            <div className="flex items-center justify-between px-5 pt-5 pb-3 shrink-0">
              <div className="flex items-center gap-2.5">
                <ZuneLogoMark className="w-6 h-7 shrink-0" />
                <span
                  className="text-[28px] font-light tracking-[-0.02em] text-[#18181B] leading-none"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  zune
                </span>
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setSearchOpen(true)}
                  aria-label="Buscar en Local o YouTube Music"
                  className="w-10 h-10 rounded-full bg-[#F8F8FA] hover:bg-zinc-100 flex items-center justify-center text-[#18181B] transition-colors cursor-pointer"
                >
                  <Search className="w-[18px] h-[18px]" strokeWidth={1.9} />
                </button>
                <button
                  type="button"
                  onClick={() => setSettingsOpen(true)}
                  aria-label="Ajustes de audio y filtros"
                  className="w-10 h-10 rounded-full bg-[#F8F8FA] hover:bg-zinc-100 flex items-center justify-center text-[#18181B] transition-colors cursor-pointer"
                >
                  <SlidersHorizontal className="w-[17px] h-[17px]" strokeWidth={1.9} />
                </button>
              </div>
            </div>

            {/* Filter Chips Row */}
            <div className="flex items-center gap-2 px-5 pb-4 overflow-x-auto no-scrollbar shrink-0">
              {FILTER_TABS.map((tab) => {
                const isActive = activeFilter === tab;
                return (
                  <button
                    key={tab}
                    type="button"
                    onClick={() => setActiveFilter(tab)}
                    className={`px-4 py-1.5 rounded-full text-[12.5px] font-medium transition-all whitespace-nowrap shrink-0 cursor-pointer ${
                      isActive
                        ? 'bg-[#C20E60] text-white shadow-[0_6px_14px_-4px_rgba(194,14,96,0.45)]'
                        : 'bg-[#F8F8FA] text-zinc-700 hover:bg-zinc-100'
                    }`}
                  >
                    {tab}
                  </button>
                );
              })}
            </div>

            {/* Scrollable Body */}
            <div className="flex-1 overflow-y-auto no-scrollbar px-5 pb-24">
              {activeFilter === 'Playlists' ? (
                <div className="space-y-3 pt-1">
                  <div className="flex items-baseline justify-between mb-2">
                    <h2
                      className="text-[28px] font-extralight tracking-[-0.02em] text-[#18181B]"
                      style={{ fontFamily: 'var(--font-display)' }}
                    >
                      playlists híbridas
                    </h2>
                    <span className="text-[11px] font-mono text-zinc-400">3 listas</span>
                  </div>
                  {HYBRID_PLAYLISTS.map((pl) => (
                    <button
                      key={pl.id}
                      type="button"
                      onClick={() => {
                        setActiveFilter('Music');
                        showToast(`Reproduciendo ${pl.name}`);
                      }}
                      className="w-full flex items-center gap-3.5 p-2.5 rounded-2xl bg-[#F8F8FA] hover:bg-[#FFF0F5] transition-colors text-left cursor-pointer"
                    >
                      <div className="w-13 h-13 rounded-xl overflow-hidden shrink-0">
                        <AlbumCover coverId={pl.coverId} />
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="text-[14px] font-semibold text-[#18181B] truncate">
                          {pl.name}
                        </div>
                        <div className="text-[12px] text-zinc-500 truncate mt-0.5">{pl.meta}</div>
                      </div>
                      <div className="w-8 h-8 rounded-full bg-white flex items-center justify-center text-[#C20E60] shadow-xs">
                        <Play className="w-3.5 h-3.5 fill-current ml-0.5" />
                      </div>
                    </button>
                  ))}
                </div>
              ) : activeFilter === 'Artistas' ? (
                <div className="space-y-3 pt-1">
                  <div className="flex items-baseline justify-between mb-2">
                    <h2
                      className="text-[28px] font-extralight tracking-[-0.02em] text-[#18181B]"
                      style={{ fontFamily: 'var(--font-display)' }}
                    >
                      artistas
                    </h2>
                    <span className="text-[11px] font-mono text-zinc-400">4 artistas</span>
                  </div>
                  {IN_ROTATION_ALBUMS.map((alb) => (
                    <button
                      key={alb.id}
                      type="button"
                      onClick={() => {
                        selectTrack(alb.leadTrackId);
                        setActiveFilter('Music');
                      }}
                      className="w-full flex items-center gap-3.5 p-2 rounded-2xl hover:bg-[#F8F8FA] transition-colors text-left cursor-pointer"
                    >
                      <div className="w-12 h-12 rounded-full overflow-hidden shrink-0">
                        <AlbumCover coverId={alb.coverId} />
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="text-[14px] font-semibold text-[#18181B] truncate">
                          {alb.artist}
                        </div>
                        <div className="text-[12px] text-zinc-500 truncate">
                          {alb.title} · {alb.source === 'LOCAL' ? 'Local FLAC' : 'YouTube Music'}
                        </div>
                      </div>
                      <span className="text-[11px] font-mono text-zinc-400">{alb.year}</span>
                    </button>
                  ))}
                </div>
              ) : (
                <>
                  {/* Section: en rotación */}
                  <div className="flex items-baseline justify-between mb-3">
                    <h2
                      className="text-[31px] font-extralight tracking-[-0.025em] text-[#18181B] leading-tight"
                      style={{ fontFamily: 'var(--font-display)' }}
                    >
                      en rotación
                    </h2>
                    <button
                      type="button"
                      onClick={() => setActiveFilter(activeFilter === 'Album' ? 'Music' : 'Album')}
                      className="text-[12px] font-semibold text-[#C20E60] hover:opacity-80 transition-opacity cursor-pointer"
                    >
                      {activeFilter === 'Album' ? 'Ver pistas' : 'Ver todo'}
                    </button>
                  </div>

                  {/* Horizontal Album Carousel */}
                  <div className="flex gap-3.5 overflow-x-auto no-scrollbar pb-2 -mx-5 px-5 snap-x">
                    {IN_ROTATION_ALBUMS.map((album, index) => {
                      const isAlbumActive = currentTrack.album === album.title;
                      return (
                        <div
                          key={album.id}
                          onClick={() => {
                            setCarouselPage(index);
                            selectTrack(album.leadTrackId);
                          }}
                          className="w-[152px] shrink-0 snap-start cursor-pointer group"
                        >
                          <div className="relative w-[152px] h-[152px] rounded-[22px] overflow-hidden shadow-[0_8px_20px_-10px_rgba(24,24,27,0.28)]">
                            <AlbumCover coverId={album.coverId} />
                            <button
                              type="button"
                              aria-label={`Reproducir ${album.title}`}
                              onClick={(e) => {
                                e.stopPropagation();
                                setCarouselPage(index);
                                if (isAlbumActive) {
                                  setIsPlaying((p) => !p);
                                } else {
                                  selectTrack(album.leadTrackId);
                                }
                              }}
                              className={`absolute bottom-2.5 right-2.5 w-9 h-9 rounded-full bg-white flex items-center justify-center text-[#C20E60] shadow-md transition-transform group-hover:scale-105 cursor-pointer ${
                                isAlbumActive || index === 0 ? 'opacity-100' : 'opacity-90'
                              }`}
                            >
                              {isAlbumActive && isPlaying ? (
                                <Pause className="w-3.5 h-3.5 fill-current" />
                              ) : (
                                <Play className="w-3.5 h-3.5 fill-current ml-0.5" />
                              )}
                            </button>
                          </div>
                          <div className="mt-2.5 px-0.5">
                            <div className="text-[14px] font-semibold text-[#18181B] truncate leading-snug">
                              {album.title}
                            </div>
                            <div className="text-[12px] text-zinc-500 truncate mt-0.5">
                              {album.artist} · {album.year}
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>

                  {/* Carousel Indicator + Aleatorio Pill */}
                  <div className="flex items-center justify-between mt-3 mb-6">
                    <div className="flex items-center gap-1.5">
                      {IN_ROTATION_ALBUMS.map((alb, i) => (
                        <button
                          key={alb.id}
                          type="button"
                          aria-label={`Álbum ${i + 1}`}
                          onClick={() => setCarouselPage(i)}
                          className={`h-[5px] rounded-full transition-all cursor-pointer ${
                            carouselPage === i ? 'w-6 zune-gradient-bar' : 'w-[5px] bg-zinc-200'
                          }`}
                        />
                      ))}
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        setIsShuffle(true);
                        const randomTrack = tracks[Math.floor(Math.random() * tracks.length)];
                        selectTrack(randomTrack.id);
                        showToast('Reproducción aleatoria activada');
                      }}
                      className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-full bg-[#F8F8FA] hover:bg-[#FFF0F5] text-[12px] font-medium text-[#18181B] transition-colors cursor-pointer"
                    >
                      <Shuffle className="w-3.5 h-3.5 text-[#C20E60]" strokeWidth={2.2} />
                      <span>Aleatorio</span>
                    </button>
                  </div>

                  {/* Section: Escuchado recientemente */}
                  <div className="flex items-baseline justify-between mb-3">
                    <h3 className="text-[17px] font-medium tracking-[-0.01em] text-[#18181B]">
                      Escuchado recientemente
                    </h3>
                    <span className="text-[11.5px] font-mono text-zinc-400 tabular-nums">
                      12 pistas
                    </span>
                  </div>

                  {/* Track List */}
                  <div className="space-y-1.5">
                    {tracks.slice(0, 4).map((track) => {
                      const isCurrent = track.id === currentTrack.id;
                      return (
                        <div
                          key={track.id}
                          onClick={() => selectTrack(track.id)}
                          className={`flex items-center gap-3 px-2.5 py-2.5 rounded-2xl transition-colors cursor-pointer ${
                            isCurrent ? 'bg-[#FFF0F5]' : 'hover:bg-[#F8F8FA]'
                          }`}
                        >
                          <div className="w-11 h-11 rounded-[11px] overflow-hidden shrink-0 shadow-xs">
                            <AlbumCover coverId={track.coverId} />
                          </div>
                          <div className="min-w-0 flex-1">
                            <div
                              className={`text-[13.5px] font-semibold truncate leading-tight ${
                                isCurrent ? 'text-[#C20E60]' : 'text-[#18181B]'
                              }`}
                            >
                              {track.title}
                            </div>
                            <div className="text-[11.5px] text-zinc-500 truncate mt-0.5">
                              {track.artist} · {track.album}
                            </div>
                          </div>
                          <div className="flex items-center gap-2 shrink-0">
                            {isCurrent ? (
                              <div className="flex items-center gap-[2px] h-3.5 px-1" aria-label="Reproduciendo">
                                <span
                                  className={`w-[2.5px] h-full rounded-full bg-[#E91E63] ${
                                    isPlaying ? 'eq-bar-1' : 'scale-y-35'
                                  }`}
                                />
                                <span
                                  className={`w-[2.5px] h-full rounded-full bg-[#E91E63] ${
                                    isPlaying ? 'eq-bar-2' : 'scale-y-55'
                                  }`}
                                />
                                <span
                                  className={`w-[2.5px] h-full rounded-full bg-[#FF7043] ${
                                    isPlaying ? 'eq-bar-3' : 'scale-y-40'
                                  }`}
                                />
                                <span
                                  className={`w-[2.5px] h-full rounded-full bg-[#FF8A00] ${
                                    isPlaying ? 'eq-bar-4' : 'scale-y-30'
                                  }`}
                                />
                              </div>
                            ) : null}
                            <span className="text-[11.5px] font-mono text-zinc-500 tabular-nums">
                              {formatTime(track.durationSec)}
                            </span>
                            {!isCurrent && (
                              <button
                                type="button"
                                aria-label={`Opciones de ${track.title}`}
                                onClick={(e) => {
                                  e.stopPropagation();
                                  setMenuTrackId(track.id);
                                }}
                                className="w-7 h-7 -mr-1 rounded-full hover:bg-zinc-200/70 flex items-center justify-center text-zinc-400 hover:text-zinc-700 cursor-pointer"
                              >
                                <MoreVertical className="w-4 h-4" />
                              </button>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </>
              )}
            </div>

            {/* Floating Bottom Mini-Player */}
            <div className="absolute bottom-3 left-3 right-3 z-20">
              <div
                onClick={() => setScreen('now_playing')}
                className="relative bg-white/95 backdrop-blur-md rounded-[20px] shadow-[0_12px_32px_-8px_rgba(24,24,27,0.18),0_1px_4px_rgba(24,24,27,0.06)] border border-zinc-100 overflow-hidden cursor-pointer"
              >
                <div className="flex items-center gap-3 px-3 py-2.5">
                  <div className="w-10 h-10 rounded-[10px] overflow-hidden shrink-0">
                    <AlbumCover coverId={currentTrack.coverId} />
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="text-[13.5px] font-semibold text-[#18181B] truncate leading-tight">
                      {currentTrack.title}
                    </div>
                    <div className="text-[11.5px] text-zinc-500 truncate mt-0.5">
                      {currentTrack.artist}
                    </div>
                  </div>
                  <button
                    type="button"
                    aria-label="Marcar favorito"
                    onClick={(e) => {
                      e.stopPropagation();
                      toggleFavorite(currentTrack.id);
                    }}
                    className="w-9 h-9 rounded-full hover:bg-[#FFF0F5] flex items-center justify-center text-[#C20E60] cursor-pointer"
                  >
                    <Heart
                      className={`w-[18px] h-[18px] ${
                        currentTrack.isFavorite ? 'fill-[#C20E60]' : ''
                      }`}
                    />
                  </button>
                  <button
                    type="button"
                    aria-label={isPlaying ? 'Pausar' : 'Reproducir'}
                    onClick={(e) => {
                      e.stopPropagation();
                      setIsPlaying((p) => !p);
                    }}
                    className="w-10 h-10 rounded-full bg-[#C20E60] hover:bg-[#AD0B55] text-white flex items-center justify-center shadow-[0_6px_16px_-4px_rgba(194,14,96,0.5)] transition-transform active:scale-95 cursor-pointer"
                  >
                    {isPlaying ? (
                      <Pause className="w-4 h-4 fill-current" />
                    ) : (
                      <Play className="w-4 h-4 fill-current ml-0.5" />
                    )}
                  </button>
                </div>
                {/* Ultra-thin Zune gradient progress bar at bottom edge */}
                <div className="h-[2.5px] w-full bg-zinc-100">
                  <div
                    className="h-full zune-gradient-bar transition-all duration-300"
                    style={{ width: `${progressPct}%` }}
                  />
                </div>
              </div>
            </div>
          </div>
        ) : (
          /* NOW PLAYING SCREEN — Faithful to image_75b04936.png + classic Zune reactive visualizer */
          <div className="flex flex-col h-full bg-white relative">
            {/* Full-bleed upper cover art with smooth vertical fade to pure white */}
            <div className="relative h-[55%] w-full overflow-hidden shrink-0">
              <AlbumCover coverId={currentTrack.coverId} hero />
              {/* Soft fade into pure white #FFFFFF */}
              <div
                className="absolute inset-x-0 bottom-0 h-36 pointer-events-none"
                style={{
                  background:
                    'linear-gradient(to bottom, rgba(255,255,255,0) 0%, rgba(255,255,255,0.68) 54%, #FFFFFF 100%)',
                }}
              />
              {/* Top-left subtle settings access for Visualizer toggle + Top-right Back button */}
              <button
                type="button"
                aria-label="Ajustes del visualizador y audio"
                onClick={() => setSettingsOpen(true)}
                className="absolute top-4 left-4 w-10 h-10 rounded-full bg-white/90 hover:bg-white shadow-md flex items-center justify-center text-[#18181B] transition-transform active:scale-95 cursor-pointer"
              >
                <SlidersHorizontal className="w-[16px] h-[16px]" strokeWidth={2} />
              </button>
              {/* Circular white back button in top-right */}
              <button
                type="button"
                aria-label="Volver a biblioteca"
                onClick={() => setScreen('home')}
                className="absolute top-4 right-4 w-10 h-10 rounded-full bg-white/95 hover:bg-white shadow-md flex items-center justify-center text-[#18181B] transition-transform active:scale-95 cursor-pointer"
              >
                <ArrowLeft className="w-[18px] h-[18px]" strokeWidth={2} />
              </button>
            </div>

            {/* Lower controls area */}
            <div className="flex-1 flex flex-col justify-between px-6 pb-[54px] -mt-6 relative z-10 bg-gradient-to-b from-transparent via-white/95 to-transparent">
              {/* Track Title, Artist · Album + Heart */}
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <h2
                    className="text-[31px] font-extralight tracking-[-0.025em] text-[#18181B] leading-[1.12] truncate"
                    style={{ fontFamily: 'var(--font-display)' }}
                  >
                    {currentTrack.title}
                  </h2>
                  <p className="text-[13.5px] text-zinc-500 mt-1 truncate">
                    {currentTrack.artist} · {currentTrack.album}
                  </p>
                </div>
                <button
                  type="button"
                  aria-label="Favorito"
                  onClick={() => toggleFavorite(currentTrack.id)}
                  className="w-10 h-10 rounded-full bg-white shadow-[0_6px_18px_-4px_rgba(24,24,27,0.14)] border border-zinc-100 flex items-center justify-center text-[#E91E63] shrink-0 mt-1 transition-transform active:scale-95 cursor-pointer"
                >
                  <Heart
                    className={`w-[18px] h-[18px] ${
                      currentTrack.isFavorite ? 'fill-[#E91E63]' : ''
                    }`}
                  />
                </button>
              </div>

              {/* Interactive Zune Gradient Progress Scrubber */}
              <div className="mt-2">
                <div className="relative h-6 flex items-center">
                  <div className="w-full h-[4.5px] rounded-full bg-zinc-200/80 overflow-hidden">
                    <div
                      className="h-full zune-gradient-bar rounded-full"
                      style={{ width: `${progressPct}%` }}
                    />
                  </div>
                  <div
                    className="absolute w-3.5 h-3.5 rounded-full bg-white border-[2.5px] border-[#E91E63] shadow-sm pointer-events-none -translate-x-1/2"
                    style={{ left: `${progressPct}%` }}
                  />
                  <input
                    type="range"
                    min={0}
                    max={currentTrack.durationSec}
                    value={currentTimeSec}
                    aria-label="Posición de reproducción"
                    onChange={(e) => setCurrentTimeSec(Number(e.target.value))}
                    className="absolute inset-0 w-full h-full opacity-0 cursor-pointer"
                  />
                </div>
                <div className="flex items-center justify-between text-[11px] font-mono text-zinc-500 tabular-nums mt-0.5">
                  <span>{formatTime(currentTimeSec)}</span>
                  <span>{formatTime(currentTrack.durationSec)}</span>
                </div>
              </div>

              {/* Transport Controls */}
              <div className="flex items-center justify-between my-1">
                <button
                  type="button"
                  aria-label="Aleatorio"
                  onClick={() => setIsShuffle((s) => !s)}
                  className={`w-10 h-10 rounded-full flex items-center justify-center transition-colors cursor-pointer ${
                    isShuffle
                      ? 'bg-[#FFF0F5] text-[#D81B60]'
                      : 'text-[#18181B] hover:bg-zinc-100'
                  }`}
                >
                  <Shuffle className="w-[18px] h-[18px]" strokeWidth={2} />
                </button>

                <button
                  type="button"
                  aria-label="Pista anterior"
                  onClick={handlePrev}
                  className="w-11 h-11 rounded-full flex items-center justify-center text-[#18181B] hover:bg-zinc-100 transition-colors cursor-pointer"
                >
                  <SkipBack className="w-5 h-5 fill-current" />
                </button>

                <button
                  type="button"
                  aria-label={isPlaying ? 'Pausar' : 'Reproducir'}
                  onClick={() => setIsPlaying((p) => !p)}
                  className="w-[62px] h-[62px] rounded-full zune-gradient zune-play-glow text-white flex items-center justify-center transition-transform active:scale-95 cursor-pointer"
                >
                  {isPlaying ? (
                    <Pause className="w-6 h-6 fill-current" />
                  ) : (
                    <Play className="w-6 h-6 fill-current ml-0.5" />
                  )}
                </button>

                <button
                  type="button"
                  aria-label="Pista siguiente"
                  onClick={handleNext}
                  className="w-11 h-11 rounded-full flex items-center justify-center text-[#18181B] hover:bg-zinc-100 transition-colors cursor-pointer"
                >
                  <SkipForward className="w-5 h-5 fill-current" />
                </button>

                <button
                  type="button"
                  aria-label="Repetir"
                  onClick={() => setIsRepeat((r) => !r)}
                  className={`w-10 h-10 rounded-full flex items-center justify-center transition-colors cursor-pointer ${
                    isRepeat
                      ? 'bg-[#FFF0F5] text-[#D81B60]'
                      : 'text-[#18181B] hover:bg-zinc-100'
                  }`}
                >
                  <Repeat className="w-[18px] h-[18px]" strokeWidth={2} />
                </button>
              </div>

              {/* Bottom Bar: Output Audio Pill + Queue Button */}
              <div className="flex items-center justify-between pt-2">
                <button
                  type="button"
                  onClick={() => setOutputSheetOpen(true)}
                  className="inline-flex items-center gap-2 px-3.5 py-2 rounded-full bg-[#F8F8FA] hover:bg-zinc-100 text-[12px] font-medium text-[#18181B] transition-colors cursor-pointer"
                >
                  <span className="w-4 h-4 rounded-sm bg-gradient-to-br from-[#FF8A00] to-[#E91E63] text-white flex items-center justify-center">
                    {selectedOutput.type === 'bluetooth' ? (
                      <Headphones className="w-2.5 h-2.5" />
                    ) : selectedOutput.type === 'speaker' ? (
                      <Speaker className="w-2.5 h-2.5" />
                    ) : (
                      <Radio className="w-2.5 h-2.5" />
                    )}
                  </span>
                  <span className="truncate max-w-[150px]">{selectedOutput.name}</span>
                </button>

                <button
                  type="button"
                  aria-label="Cola de reproducción"
                  onClick={() => setQueueOpen(true)}
                  className="w-10 h-10 rounded-full bg-[#F8F8FA]/95 hover:bg-zinc-100 flex items-center justify-center text-[#18181B] transition-colors cursor-pointer"
                >
                  <ListMusic className="w-[18px] h-[18px]" strokeWidth={2} />
                </button>
              </div>
            </div>

            {/* Classic Zune Reactive Ambient Visualizer at the very bottom edge */}
            <ZuneReactiveVisualizer isPlaying={isPlaying} enabled={visualizerEnabled} />
          </div>
        )}

        {/* IN-PHONE OVERLAY: Hybrid Search (Local + YouTube Music) */}
        {searchOpen && (
          <div className="absolute inset-0 z-30 bg-white flex flex-col">
            <div className="flex items-center gap-2 px-4 pt-5 pb-3 border-b border-zinc-100">
              <Search className="w-4 h-4 text-zinc-400 shrink-0" />
              <input
                type="text"
                autoFocus
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Buscar canción, álbum o artista..."
                className="flex-1 text-[13.5px] bg-transparent outline-none text-[#18181B] placeholder:text-zinc-400"
              />
              <button
                type="button"
                aria-label="Cerrar búsqueda"
                onClick={() => setSearchOpen(false)}
                className="w-8 h-8 rounded-full bg-[#F8F8FA] flex items-center justify-center text-zinc-600 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="flex items-center gap-1.5 px-4 py-3">
              {(
                [
                  ['ALL', 'Híbrido'],
                  ['LOCAL', 'Local (MediaStore)'],
                  ['YT_MUSIC', 'YouTube Music'],
                ] as const
              ).map(([val, label]) => (
                <button
                  key={val}
                  type="button"
                  onClick={() => setSearchSource(val)}
                  className={`px-3 py-1 rounded-full text-[11.5px] font-medium transition-colors cursor-pointer ${
                    searchSource === val
                      ? 'bg-[#C20E60] text-white'
                      : 'bg-[#F8F8FA] text-zinc-600 hover:bg-zinc-100'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>
            <div className="flex-1 overflow-y-auto px-4 pb-6 space-y-1.5">
              {filteredSearchTracks.length === 0 ? (
                <p className="text-center text-xs text-zinc-400 py-10">
                  Sin resultados para &ldquo;{searchQuery}&rdquo;
                </p>
              ) : (
                filteredSearchTracks.map((track) => (
                  <button
                    key={track.id}
                    type="button"
                    onClick={() => {
                      selectTrack(track.id, true);
                      setSearchOpen(false);
                    }}
                    className="w-full flex items-center gap-3 p-2 rounded-xl hover:bg-[#FFF0F5] text-left cursor-pointer"
                  >
                    <div className="w-10 h-10 rounded-lg overflow-hidden shrink-0">
                      <AlbumCover coverId={track.coverId} />
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="text-[13px] font-semibold text-[#18181B] truncate">
                        {track.title}
                      </div>
                      <div className="text-[11px] text-zinc-500 truncate">
                        {track.artist} · {track.source === 'LOCAL' ? track.format : 'YT Music'}
                      </div>
                    </div>
                    <span className="text-[11px] font-mono text-zinc-400">
                      {formatTime(track.durationSec)}
                    </span>
                  </button>
                ))
              )}
            </div>
          </div>
        )}

        {/* IN-PHONE BOTTOM SHEET: Track 3-dot Menu */}
        {menuTrack && (
          <div
            className="absolute inset-0 z-30 bg-black/25 backdrop-blur-[2px] flex items-end"
            onClick={() => setMenuTrackId(null)}
          >
            <div
              className="w-full bg-white rounded-t-[26px] p-5 shadow-2xl"
              onClick={(e) => e.stopPropagation()}
            >
              <div className="w-9 h-1 bg-zinc-200 rounded-full mx-auto mb-4" />
              <div className="flex items-center gap-3 pb-4 border-b border-zinc-100">
                <div className="w-11 h-11 rounded-xl overflow-hidden shrink-0">
                  <AlbumCover coverId={menuTrack.coverId} />
                </div>
                <div className="min-w-0">
                  <div className="text-[14px] font-semibold text-[#18181B] truncate">
                    {menuTrack.title}
                  </div>
                  <div className="text-[12px] text-zinc-500 truncate">
                    {menuTrack.artist} · {menuTrack.album}
                  </div>
                </div>
              </div>
              <div className="py-2 space-y-1">
                <button
                  type="button"
                  onClick={() => {
                    addToQueue(menuTrack.id);
                    setMenuTrackId(null);
                  }}
                  className="w-full flex items-center gap-3 px-2 py-2.5 rounded-xl hover:bg-[#F8F8FA] text-[13px] text-[#18181B] cursor-pointer"
                >
                  <ListMusic className="w-4 h-4 text-[#C20E60]" />
                  <span>Agregar a la cola de reproducción</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    toggleOfflineDownload(menuTrack.id);
                    setMenuTrackId(null);
                  }}
                  className="w-full flex items-center gap-3 px-2 py-2.5 rounded-xl hover:bg-[#F8F8FA] text-[13px] text-[#18181B] cursor-pointer"
                >
                  <Download className="w-4 h-4 text-[#C20E60]" />
                  <span>
                    {menuTrack.downloadedOffline
                      ? 'Disponible sin conexión (quitar de caché)'
                      : 'Descargar para offline (Media3 Cache)'}
                  </span>
                </button>
              </div>
              <div className="mt-2 p-3 rounded-2xl bg-[#F8F8FA] text-[11.5px] font-mono text-zinc-600 space-y-1">
                <div className="flex justify-between">
                  <span className="text-zinc-400">Fuente</span>
                  <span>{menuTrack.source === 'LOCAL' ? 'Local (MediaStore)' : 'YouTube Music'}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-zinc-400">Formato</span>
                  <span>{menuTrack.format} · {menuTrack.bitrate}</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-zinc-400">Muestreo</span>
                  <span>{menuTrack.sampleRate}</span>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* IN-PHONE BOTTOM SHEET: Output Device Selector (MediaRouter) */}
        {outputSheetOpen && (
          <div
            className="absolute inset-0 z-30 bg-black/25 backdrop-blur-[2px] flex items-end"
            onClick={() => setOutputSheetOpen(false)}
          >
            <div
              className="w-full bg-white rounded-t-[26px] p-5 shadow-2xl"
              onClick={(e) => e.stopPropagation()}
            >
              <div className="w-9 h-1 bg-zinc-200 rounded-full mx-auto mb-4" />
              <h4 className="text-[15px] font-semibold text-[#18181B] mb-3">
                Salida de audio (MediaRouter)
              </h4>
              <div className="space-y-1.5">
                {AUDIO_OUTPUTS.map((dev) => {
                  const active = selectedOutput.id === dev.id;
                  return (
                    <button
                      key={dev.id}
                      type="button"
                      onClick={() => {
                        setSelectedOutput(dev);
                        setOutputSheetOpen(false);
                        showToast(`Audio enrutado a ${dev.name}`);
                      }}
                      className={`w-full flex items-center justify-between p-3 rounded-2xl transition-colors cursor-pointer ${
                        active ? 'bg-[#FFF0F5]' : 'hover:bg-[#F8F8FA]'
                      }`}
                    >
                      <div className="flex items-center gap-3 text-left">
                        <div
                          className={`w-9 h-9 rounded-full flex items-center justify-center ${
                            active ? 'zune-gradient text-white' : 'bg-[#F8F8FA] text-zinc-600'
                          }`}
                        >
                          {dev.type === 'bluetooth' ? (
                            <Headphones className="w-4 h-4" />
                          ) : dev.type === 'speaker' ? (
                            <Smartphone className="w-4 h-4" />
                          ) : (
                            <Radio className="w-4 h-4" />
                          )}
                        </div>
                        <div>
                          <div
                            className={`text-[13px] font-semibold ${
                              active ? 'text-[#C20E60]' : 'text-[#18181B]'
                            }`}
                          >
                            {dev.name}
                          </div>
                          <div className="text-[11px] font-mono text-zinc-400">{dev.codec}</div>
                        </div>
                      </div>
                      {active && <Check className="w-4 h-4 text-[#C20E60]" />}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        )}

        {/* IN-PHONE BOTTOM SHEET: Queue */}
        {queueOpen && (
          <div
            className="absolute inset-0 z-30 bg-black/25 backdrop-blur-[2px] flex items-end"
            onClick={() => setQueueOpen(false)}
          >
            <div
              className="w-full max-h-[68%] bg-white rounded-t-[26px] p-5 shadow-2xl flex flex-col"
              onClick={(e) => e.stopPropagation()}
            >
              <div className="w-9 h-1 bg-zinc-200 rounded-full mx-auto mb-3 shrink-0" />
              <div className="flex items-baseline justify-between mb-3 shrink-0">
                <h4 className="text-[15px] font-semibold text-[#18181B]">Cola de reproducción</h4>
                <span className="text-[11px] font-mono text-zinc-400">
                  {queueIds.length} pistas · Gapless
                </span>
              </div>
              <div className="overflow-y-auto space-y-1.5">
                {queueIds.map((id) => {
                  const t = tracks.find((item) => item.id === id);
                  if (!t) return null;
                  const active = t.id === currentTrack.id;
                  return (
                    <button
                      key={t.id}
                      type="button"
                      onClick={() => {
                        selectTrack(t.id);
                        setQueueOpen(false);
                      }}
                      className={`w-full flex items-center gap-3 p-2 rounded-xl text-left cursor-pointer ${
                        active ? 'bg-[#FFF0F5]' : 'hover:bg-[#F8F8FA]'
                      }`}
                    >
                      <div className="w-9 h-9 rounded-lg overflow-hidden shrink-0">
                        <AlbumCover coverId={t.coverId} />
                      </div>
                      <div className="min-w-0 flex-1">
                        <div
                          className={`text-[13px] font-semibold truncate ${
                            active ? 'text-[#C20E60]' : 'text-[#18181B]'
                          }`}
                        >
                          {t.title}
                        </div>
                        <div className="text-[11px] text-zinc-500 truncate">
                          {t.artist} · {t.format}
                        </div>
                      </div>
                      <span className="text-[11px] font-mono text-zinc-400">
                        {formatTime(t.durationSec)}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        )}

        {/* IN-PHONE BOTTOM SHEET: Audio Engine Settings */}
        {settingsOpen && (
          <div
            className="absolute inset-0 z-30 bg-black/25 backdrop-blur-[2px] flex items-end"
            onClick={() => setSettingsOpen(false)}
          >
            <div
              className="w-full bg-white rounded-t-[26px] p-5 shadow-2xl"
              onClick={(e) => e.stopPropagation()}
            >
              <div className="w-9 h-1 bg-zinc-200 rounded-full mx-auto mb-4" />
              <h4 className="text-[15px] font-semibold text-[#18181B] mb-3">
                Motor Media3 y Fuentes
              </h4>
              <div className="space-y-3">
                <button
                  type="button"
                  onClick={() => setGaplessEnabled((v) => !v)}
                  className="w-full flex items-center justify-between p-3 rounded-2xl bg-[#F8F8FA] cursor-pointer"
                >
                  <div className="text-left">
                    <div className="text-[13px] font-medium text-[#18181B]">
                      Reproducción Gapless (ExoPlayer)
                    </div>
                    <div className="text-[11px] text-zinc-500">
                      Transición sin pausas para FLAC, WAV y Opus
                    </div>
                  </div>
                  <span
                    className={`w-10 h-5.5 rounded-full p-0.5 transition-colors flex items-center ${
                      gaplessEnabled ? 'bg-[#C20E60] justify-end' : 'bg-zinc-300 justify-start'
                    }`}
                  >
                    <span className="w-4.5 h-4.5 rounded-full bg-white shadow-xs" />
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => setAdFilterEnabled((v) => !v)}
                  className="w-full flex items-center justify-between p-3 rounded-2xl bg-[#F8F8FA] cursor-pointer"
                >
                  <div className="text-left">
                    <div className="text-[13px] font-medium text-[#18181B]">
                      Filtro de anuncios (InnerTube)
                    </div>
                    <div className="text-[11px] text-zinc-500">
                      Omite segmentos publicitarios en flujo remoto
                    </div>
                  </div>
                  <span
                    className={`w-10 h-5.5 rounded-full p-0.5 transition-colors flex items-center ${
                      adFilterEnabled ? 'bg-[#C20E60] justify-end' : 'bg-zinc-300 justify-start'
                    }`}
                  >
                    <span className="w-4.5 h-4.5 rounded-full bg-white shadow-xs" />
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setVisualizerEnabled((v) => !v);
                    showToast(
                      visualizerEnabled
                        ? 'Visualizador desactivado (ahorro de batería)'
                        : 'Visualizador reactivo Zune activado',
                    );
                  }}
                  className="w-full flex items-center justify-between p-3 rounded-2xl bg-[#F8F8FA] cursor-pointer"
                >
                  <div className="text-left pr-3">
                    <div className="text-[13px] font-medium text-[#18181B]">
                      Visualizador reactivo Zune
                    </div>
                    <div className="text-[11px] text-zinc-500">
                      FFT en AudioProcessor (desactiva para ahorrar batería)
                    </div>
                  </div>
                  <span
                    className={`w-10 h-5.5 rounded-full p-0.5 transition-colors flex items-center shrink-0 ${
                      visualizerEnabled ? 'bg-[#C20E60] justify-end' : 'bg-zinc-300 justify-start'
                    }`}
                  >
                    <span className="w-4.5 h-4.5 rounded-full bg-white shadow-xs" />
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setSettingsOpen(false);
                    showToast('MediaStore sincronizado: 12 pistas locales');
                  }}
                  className="w-full flex items-center justify-center gap-2 py-2.5 rounded-xl bg-[#18181B] text-white text-[12.5px] font-medium cursor-pointer"
                >
                  <HardDrive className="w-4 h-4" />
                  <span>Reescanear Biblioteca Local (MediaStore)</span>
                </button>
              </div>
            </div>
          </div>
        )}

        {/* Ephemeral Toast */}
        {toastMsg && (
          <div className="absolute top-14 left-4 right-4 z-40 flex justify-center pointer-events-none">
            <div className="px-3.5 py-2 rounded-full bg-[#18181B]/90 text-white text-[11.5px] font-medium shadow-lg">
              {toastMsg}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
