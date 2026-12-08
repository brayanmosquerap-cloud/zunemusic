import React from 'react';

interface ZuneLogoMarkProps {
  className?: string;
}

/**
 * Vector recreation of the official geometric Zune emblem (magenta-to-orange gradient).
 */
export const ZuneLogoMark: React.FC<ZuneLogoMarkProps> = ({ className = 'w-6 h-7' }) => (
  <svg
    viewBox="0 0 64 76"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    className={className}
    aria-hidden="true"
  >
    <defs>
      <linearGradient id="zuneMarkGrad" x1="56" y1="6" x2="8" y2="68" gradientUnits="userSpaceOnUse">
        <stop offset="0%" stopColor="#EC0075" />
        <stop offset="48%" stopColor="#F04E58" />
        <stop offset="100%" stopColor="#FF8E1C" />
      </linearGradient>
    </defs>
    <path
      d="M32 4 L57 18.5 L32 38 L57 57.5 L32 72 L7 57.5 L32 38 L7 18.5 Z"
      stroke="url(#zuneMarkGrad)"
      strokeWidth="5.2"
      strokeLinejoin="round"
    />
    <path
      d="M32 4 V72 M57 18.5 L7 57.5 M7 18.5 L57 57.5 M32 4 L17 38 L32 72 M32 4 L47 38 L32 72"
      stroke="url(#zuneMarkGrad)"
      strokeWidth="4.4"
      strokeLinecap="round"
      strokeLinejoin="round"
    />
    <circle cx="32" cy="38" r="4.2" fill="url(#zuneMarkGrad)" />
  </svg>
);

interface AlbumCoverProps {
  coverId: 'destellos' | 'ciudad-blanca' | 'balsamo' | 'eclipse-dorado';
  className?: string;
  hero?: boolean;
}

export const AlbumCover: React.FC<AlbumCoverProps> = ({
  coverId,
  className = 'w-full h-full',
  hero = false,
}) => {
  if (coverId === 'destellos') {
    return (
      <div className={`relative overflow-hidden bg-[#19191D] ${className}`}>
        {/* Uses the exact glowing pink-orange ribbon artwork from the user's attached Now Playing reference */}
        <img
          src="/assets/aistudio/image_75b04936.png"
          alt="Portada Destellos — Clubz"
          referrerPolicy="no-referrer"
          className={
            hero
              ? 'w-full h-[168%] object-cover object-top scale-[1.08] -translate-y-[2%]'
              : 'w-full h-[185%] object-cover object-top scale-[1.18] -translate-y-[4%]'
          }
        />
      </div>
    );
  }

  if (coverId === 'ciudad-blanca') {
    return (
      <svg
        viewBox="0 0 240 240"
        className={className}
        xmlns="http://www.w3.org/2000/svg"
        role="img"
        aria-label="Portada Ciudad Blanca — Porter"
      >
        <defs>
          <linearGradient id="cbSky" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stopColor="#CBE4EE" />
            <stop offset="100%" stopColor="#F4F6F8" />
          </linearGradient>
          <linearGradient id="cbTerracotta" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#E68A73" />
            <stop offset="100%" stopColor="#CC6E5B" />
          </linearGradient>
          <linearGradient id="cbFloor" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stopColor="#DCD5CC" />
            <stop offset="100%" stopColor="#B8AFA4" />
          </linearGradient>
        </defs>
        <rect width="240" height="240" fill="url(#cbSky)" />
        {/* Warm sunlit interior courtyard */}
        <rect x="42" y="74" width="166" height="126" fill="url(#cbTerracotta)" />
        {/* Sunlit stone floor */}
        <polygon points="0,192 240,180 240,240 0,240" fill="url(#cbFloor)" />
        {/* Back pale arches */}
        <path d="M126 196 V118 C126 95 162 95 162 118 V192 H184 V84 H104 V196 Z" fill="#EAE6DF" />
        {/* Main minimalist white concrete facade with arch cutout */}
        <path
          d="M0 44 L198 62 L240 70 V206 H212 V128 C212 86 156 80 144 122 V206 H112 V132 C112 72 44 68 44 134 V206 H0 Z"
          fill="#EFECE7"
        />
        {/* Crisp architectural shadow on inner arch */}
        <path
          d="M44 134 C44 82 94 74 108 110 C86 84 56 96 56 138 V206 H44 Z"
          fill="#D4CEC6"
        />
        <polygon points="0,44 64,20 198,62 0,44" fill="#F8F7F4" />
      </svg>
    );
  }

  if (coverId === 'balsamo') {
    return (
      <svg
        viewBox="0 0 240 240"
        className={className}
        xmlns="http://www.w3.org/2000/svg"
        role="img"
        aria-label="Portada Bálsamo — Caloncho"
      >
        <defs>
          <radialGradient id="balGlow" cx="50%" cy="46%" r="54%">
            <stop offset="0%" stopColor="#FFB067" />
            <stop offset="38%" stopColor="#E91E63" stopOpacity="0.85" />
            <stop offset="75%" stopColor="#3B1233" />
            <stop offset="100%" stopColor="#0E0A12" />
          </radialGradient>
        </defs>
        <rect width="240" height="240" fill="url(#balGlow)" />
        {/* Stage light beams */}
        <polygon points="120,108 24,0 78,0" fill="#FF9E66" opacity="0.16" />
        <polygon points="120,108 172,0 222,0" fill="#F472B6" opacity="0.18" />
        {/* Minimalist performer silhouette */}
        <circle cx="120" cy="86" r="15" fill="#0E0A12" />
        <path
          d="M98 112 C104 102 136 102 142 112 L162 84 L170 92 L145 130 L146 196 L128 196 L123 152 L117 152 L112 196 L94 196 L96 130 L70 92 L78 84 Z"
          fill="#0E0A12"
        />
        {/* Crowd horizon */}
        <path
          d="M0 194 Q34 176 68 192 T138 190 T204 194 L240 186 V240 H0 Z"
          fill="#09070C"
        />
      </svg>
    );
  }

  return (
    <svg
      viewBox="0 0 240 240"
      className={className}
      xmlns="http://www.w3.org/2000/svg"
      role="img"
      aria-label="Portada Eclipse Dorado — León Larregui"
    >
      <defs>
        <radialGradient id="ecRing" cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor="#C8285F" />
          <stop offset="34%" stopColor="#E94A5A" />
          <stop offset="65%" stopColor="#F79B44" />
          <stop offset="92%" stopColor="#F5D3A8" />
          <stop offset="100%" stopColor="#EFECE4" stopOpacity="0" />
        </radialGradient>
      </defs>
      <rect width="240" height="240" fill="#EFECE4" />
      <rect x="20" y="20" width="200" height="200" rx="8" fill="#E6E1D5" />
      <circle cx="120" cy="120" r="76" fill="url(#ecRing)" />
      <circle cx="120" cy="120" r="34" fill="#D8295E" opacity="0.88" />
      <circle cx="120" cy="120" r="18" fill="#B51754" />
    </svg>
  );
};
