import React, { useEffect, useRef } from 'react';

interface ZuneReactiveVisualizerProps {
  isPlaying: boolean;
  enabled: boolean;
}

/**
 * Classic Zune ambient bottom-edge audio visualizer.
 * Renders multi-layered smoothed cubic Bézier waves with Zune magenta-to-orange
 * gradients and soft ambient glow melting into white. Smoothly collapses to 0
 * when paused or disabled (mirroring Jetpack Compose Canvas + animateFloatAsState).
 */
export const ZuneReactiveVisualizer: React.FC<ZuneReactiveVisualizerProps> = ({
  isPlaying,
  enabled,
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const stateRef = useRef({
    isPlaying,
    enabled,
    envelope: isPlaying && enabled ? 1 : 0,
    phase: 0,
    bassPulse: 0,
  });

  useEffect(() => {
    stateRef.current.isPlaying = isPlaying;
    stateRef.current.enabled = enabled;
  }, [isPlaying, enabled]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    let rafId = 0;
    let lastTime = performance.now();

    const drawLayer = (
      width: number,
      height: number,
      points: { x: number; y: number }[],
      blurPx: number,
      alpha: number,
      gradStart: string,
      gradMid: string,
      gradEnd: string,
    ) => {
      ctx.save();
      ctx.globalAlpha = alpha;
      if (blurPx > 0) {
        ctx.filter = `blur(${blurPx}px)`;
      }

      const grad = ctx.createLinearGradient(0, height, width, height * 0.25);
      grad.addColorStop(0, gradStart);
      grad.addColorStop(0.52, gradMid);
      grad.addColorStop(1, gradEnd);

      ctx.beginPath();
      ctx.moveTo(0, height + 6);
      ctx.lineTo(points[0].x, points[0].y);

      for (let i = 0; i < points.length - 1; i++) {
        const curr = points[i];
        const next = points[i + 1];
        const cpX = (curr.x + next.x) / 2;
        ctx.bezierCurveTo(cpX, curr.y, cpX, next.y, next.x, next.y);
      }

      ctx.lineTo(width, height + 6);
      ctx.closePath();
      ctx.fillStyle = grad;
      ctx.fill();
      ctx.restore();
    };

    const render = (now: number) => {
      const dt = Math.min(0.05, (now - lastTime) / 1000);
      lastTime = now;

      const s = stateRef.current;
      const targetEnv = s.isPlaying && s.enabled ? 1 : 0;
      // Smooth spring-like damping (mirrors Compose animateFloatAsState)
      const easeRate = targetEnv > s.envelope ? 5.2 : 3.8;
      s.envelope += (targetEnv - s.envelope) * Math.min(1, dt * easeRate);

      if (Math.abs(targetEnv - s.envelope) < 0.002) {
        s.envelope = targetEnv;
      }

      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      const rect = canvas.getBoundingClientRect();
      const width = Math.max(1, Math.round(rect.width));
      const height = Math.max(1, Math.round(rect.height));

      if (canvas.width !== width * dpr || canvas.height !== height * dpr) {
        canvas.width = width * dpr;
        canvas.height = height * dpr;
      }

      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, width, height);

      if (s.envelope > 0.004) {
        const speed = prefersReducedMotion ? 0.35 : 1;
        s.phase += dt * 2.35 * speed;

        // Simulated bass + mid FFT bands centered slightly toward center-right like Zune classic
        const beat =
          0.58 +
          0.26 * Math.sin(s.phase * 1.95) +
          0.16 * Math.sin(s.phase * 3.7 + 0.8);
        const midEnergy =
          0.5 +
          0.32 * Math.sin(s.phase * 2.6 + 1.4) +
          0.18 * Math.cos(s.phase * 4.9);

        const buildWave = (
          segments: number,
          maxAmp: number,
          freqOffset: number,
          phaseShift: number,
          centerBias: number,
        ) => {
          const pts: { x: number; y: number }[] = [];
          for (let i = 0; i <= segments; i++) {
            const t = i / segments;
            // Bell window keeps edges delicately tapered like the Zune reference image
            const distFromCenter = (t - centerBias) / 0.44;
            const windowBell = Math.exp(-distFromCenter * distFromCenter * 1.35);

            const harmonic1 = Math.sin(t * Math.PI * (3.2 + freqOffset) + s.phase + phaseShift);
            const harmonic2 = Math.sin(t * Math.PI * (6.8 + freqOffset) - s.phase * 1.45 + phaseShift);
            const harmonic3 = Math.cos(t * Math.PI * 10.5 + s.phase * 2.1);

            const raw = Math.max(
              0.08,
              0.44 + harmonic1 * 0.28 * beat + harmonic2 * 0.2 * midEnergy + harmonic3 * 0.08,
            );
            const amp = raw * maxAmp * (0.22 + 0.88 * windowBell) * s.envelope;
            pts.push({
              x: t * width,
              y: height - amp,
            });
          }
          return pts;
        };

        // Layer 1: Wide soft ambient bloom glow (outer magenta -> warm coral)
        const glowWave = buildWave(14, height * 0.82, 0.2, 0.0, 0.52);
        drawLayer(
          width,
          height,
          glowWave,
          14,
          0.52 * s.envelope,
          'rgba(233, 30, 99, 0.72)',
          'rgba(255, 112, 67, 0.78)',
          'rgba(255, 138, 0, 0.45)',
        );

        // Layer 2: Mid-frequency flowing ribbon (rich magenta -> coral-orange)
        const midWave = buildWave(16, height * 0.66, 0.9, 1.35, 0.56);
        drawLayer(
          width,
          height,
          midWave,
          7,
          0.62 * s.envelope,
          'rgba(216, 27, 96, 0.82)',
          'rgba(244, 81, 88, 0.84)',
          'rgba(255, 112, 67, 0.7)',
        );

        // Layer 3: Low-end bass core anchored along the bottom edge
        const bassWave = buildWave(12, height * 0.44, -0.3, 2.5, 0.48);
        drawLayer(
          width,
          height,
          bassWave,
          3,
          0.74 * s.envelope,
          'rgba(233, 30, 99, 0.9)',
          'rgba(255, 92, 72, 0.92)',
          'rgba(255, 138, 0, 0.85)',
        );
      }

      rafId = window.requestAnimationFrame(render);
    };

    rafId = window.requestAnimationFrame(render);
    return () => window.cancelAnimationFrame(rafId);
  }, []);

  return (
    <div
      className="pointer-events-none absolute inset-x-0 bottom-0 h-[78px] overflow-hidden"
      aria-hidden="true"
    >
      <canvas ref={canvasRef} className="w-full h-full block" />
      {/* Delicate top white feather so the ambient glow dissolves seamlessly into #FFFFFF */}
      <div
        className="absolute inset-x-0 top-0 h-7"
        style={{
          background:
            'linear-gradient(to bottom, #FFFFFF 0%, rgba(255,255,255,0) 100%)',
        }}
      />
    </div>
  );
};
