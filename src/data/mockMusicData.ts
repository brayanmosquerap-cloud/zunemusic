export type TrackSource = 'LOCAL' | 'YT_MUSIC';

export interface MusicTrack {
  id: string;
  title: string;
  artist: string;
  album: string;
  year: number;
  durationSec: number;
  coverId: 'destellos' | 'ciudad-blanca' | 'balsamo' | 'eclipse-dorado';
  source: TrackSource;
  format: string;
  bitrate: string;
  sampleRate: string;
  downloadedOffline: boolean;
  isFavorite: boolean;
}

export interface AlbumItem {
  id: string;
  title: string;
  artist: string;
  year: number;
  coverId: 'destellos' | 'ciudad-blanca' | 'balsamo' | 'eclipse-dorado';
  trackCount: number;
  leadTrackId: string;
  source: TrackSource;
}

export interface AudioOutputDevice {
  id: string;
  name: string;
  type: 'bluetooth' | 'speaker' | 'auto';
  codec: string;
}

export const INITIAL_TRACKS: MusicTrack[] = [
  {
    id: 'trk-1',
    title: 'Pulso Solar',
    artist: 'Clubz',
    album: 'Destellos',
    year: 2024,
    durationSec: 222, // 03:42
    coverId: 'destellos',
    source: 'LOCAL',
    format: 'FLAC',
    bitrate: '1,411 kbps',
    sampleRate: '24-bit · 96 kHz',
    downloadedOffline: true,
    isFavorite: true,
  },
  {
    id: 'trk-2',
    title: 'Arcos de Luz',
    artist: 'Porter',
    album: 'Ciudad Blanca',
    year: 2023,
    durationSec: 255, // 04:15
    coverId: 'ciudad-blanca',
    source: 'YT_MUSIC',
    format: 'Opus',
    bitrate: '256 kbps',
    sampleRate: '48 kHz · Sin anuncios',
    downloadedOffline: true,
    isFavorite: false,
  },
  {
    id: 'trk-3',
    title: 'Noche Sintética',
    artist: 'Caloncho',
    album: 'Bálsamo',
    year: 2022,
    durationSec: 198, // 03:18
    coverId: 'balsamo',
    source: 'LOCAL',
    format: 'MP3',
    bitrate: '320 kbps',
    sampleRate: '44.1 kHz · MediaStore',
    downloadedOffline: true,
    isFavorite: false,
  },
  {
    id: 'trk-4',
    title: 'Órbita Cálida',
    artist: 'León Larregui',
    album: 'Eclipse Dorado',
    year: 2023,
    durationSec: 234, // 03:54
    coverId: 'eclipse-dorado',
    source: 'YT_MUSIC',
    format: 'Opus',
    bitrate: '256 kbps',
    sampleRate: '48 kHz · Stream directo',
    downloadedOffline: false,
    isFavorite: true,
  },
  {
    id: 'trk-5',
    title: 'Frecuencia Norte',
    artist: 'Clubz',
    album: 'Destellos',
    year: 2024,
    durationSec: 208, // 03:28
    coverId: 'destellos',
    source: 'LOCAL',
    format: 'FLAC',
    bitrate: '1,180 kbps',
    sampleRate: '16-bit · 44.1 kHz',
    downloadedOffline: true,
    isFavorite: false,
  },
  {
    id: 'trk-6',
    title: 'Calma en Concreto',
    artist: 'Porter',
    album: 'Ciudad Blanca',
    year: 2023,
    durationSec: 241, // 04:01
    coverId: 'ciudad-blanca',
    source: 'YT_MUSIC',
    format: 'M4A',
    bitrate: '256 kbps',
    sampleRate: '48 kHz · Caché Media3',
    downloadedOffline: false,
    isFavorite: false,
  },
];

export const IN_ROTATION_ALBUMS: AlbumItem[] = [
  {
    id: 'alb-1',
    title: 'Destellos',
    artist: 'Clubz',
    year: 2024,
    coverId: 'destellos',
    trackCount: 10,
    leadTrackId: 'trk-1',
    source: 'LOCAL',
  },
  {
    id: 'alb-2',
    title: 'Ciudad Blanca',
    artist: 'Porter',
    year: 2023,
    coverId: 'ciudad-blanca',
    trackCount: 9,
    leadTrackId: 'trk-2',
    source: 'YT_MUSIC',
  },
  {
    id: 'alb-3',
    title: 'Bálsamo',
    artist: 'Caloncho',
    year: 2022,
    coverId: 'balsamo',
    trackCount: 11,
    leadTrackId: 'trk-3',
    source: 'LOCAL',
  },
  {
    id: 'alb-4',
    title: 'Eclipse Dorado',
    artist: 'León Larregui',
    year: 2023,
    coverId: 'eclipse-dorado',
    trackCount: 8,
    leadTrackId: 'trk-4',
    source: 'YT_MUSIC',
  },
];

export const AUDIO_OUTPUTS: AudioOutputDevice[] = [
  {
    id: 'pixel-buds',
    name: 'Pixel Buds Pro',
    type: 'bluetooth',
    codec: 'AAC · Bluetooth LE',
  },
  {
    id: 'phone-speaker',
    name: 'Altavoz del dispositivo',
    type: 'speaker',
    codec: 'AudioTrack PCM · Hi-Res',
  },
  {
    id: 'android-auto',
    name: 'Android Auto (Vehículo)',
    type: 'auto',
    codec: 'MediaLibraryService · USB/BT',
  },
];

export const HYBRID_PLAYLISTS = [
  {
    id: 'pl-1',
    name: 'Ruta Nocturna · Auto',
    meta: '14 pistas · Local + YT Music',
    coverId: 'destellos' as const,
  },
  {
    id: 'pl-2',
    name: 'Hi-Res Offline (FLAC)',
    meta: '28 pistas · MediaStore',
    coverId: 'ciudad-blanca' as const,
  },
  {
    id: 'pl-3',
    name: 'Sintetizadores Cálidos',
    meta: '19 pistas · Descargado',
    coverId: 'eclipse-dorado' as const,
  },
];

export function formatTime(seconds: number): string {
  const safe = Math.max(0, Math.floor(seconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}
