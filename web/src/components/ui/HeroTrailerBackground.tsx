'use client';

import { useState, useEffect, useRef, useCallback } from 'react';
import Image from 'next/image';
import { AnimatePresence, motion } from 'framer-motion';
import { IconVolume, IconVolumeOff } from '@tabler/icons-react';
import { getBackdropUrl } from '@/lib/tmdb';
import { site_name } from '../../../config.js';

const MUTE_KEY = `${site_name}-trailer-muted`;

const getSessionMuteState = (): boolean => {
  if (typeof window === 'undefined') return true;
  try {
    const stored = sessionStorage.getItem(MUTE_KEY);
    if (stored !== null) {
      return stored === 'true';
    }
  } catch {
    // Ignore storage errors
  }
  return true; // Default muted in a new tab/session
};

interface HeroTrailerBackgroundProps {
  mediaId: number;
  mediaType: 'movie' | 'tv';
  backdropPath: string | null;
  title: string;
  className?: string;
  adaptiveGradient?: boolean;
  delayMs?: number;
  loopTrailer?: boolean;
  onTrailerStart?: () => void;
  onTrailerEnd?: () => void;
}

export function HeroTrailerBackground({
  mediaId,
  mediaType,
  backdropPath,
  title,
  className = '',
  adaptiveGradient = false,
  delayMs = 2500,
  loopTrailer = true,
  onTrailerStart,
  onTrailerEnd,
}: HeroTrailerBackgroundProps) {
  const [videoKey, setVideoKey] = useState<string | null>(null);
  const [dominantColors, setDominantColors] = useState<string[]>([]);
  const [showTrailer, setShowTrailer] = useState(false);
  const [isMuted, setIsMuted] = useState<boolean>(getSessionMuteState);
  const [isInViewport, setIsInViewport] = useState(false);
  const isInViewportRef = useRef(false);
  const timerRef = useRef<NodeJS.Timeout | null>(null);
  const iframeRef = useRef<HTMLIFrameElement>(null);
  const containerRef = useRef<HTMLDivElement>(null);

  // Setup Viewport IntersectionObserver to track trailer visibility
  useEffect(() => {
    const container = containerRef.current;
    if (!container) return;

    const observer = new IntersectionObserver(
      ([entry]) => {
        const inView = entry.isIntersecting && entry.intersectionRatio >= 0.2;
        setIsInViewport(inView);
        isInViewportRef.current = inView;

        if (!inView) {
          // Immediately pause trailer when scrolled out of section
          try {
            iframeRef.current?.contentWindow?.postMessage(
              JSON.stringify({ event: 'command', func: 'pauseVideo', args: [] }),
              '*'
            );
          } catch {
            // ignore
          }
        } else if (showTrailer && videoKey) {
          // Resume trailer when scrolled back into section
          try {
            iframeRef.current?.contentWindow?.postMessage(
              JSON.stringify({ event: 'command', func: 'playVideo', args: [] }),
              '*'
            );
          } catch {
            // ignore
          }
        }
      },
      { threshold: [0, 0.2, 0.5, 1.0] }
    );

    observer.observe(container);

    return () => {
      observer.disconnect();
    };
  }, [showTrailer, videoKey]);

  // Tab visibility changes (pause when tab hidden, resume when in viewport)
  useEffect(() => {
    const handleVisibility = () => {
      if (document.visibilityState === 'hidden') {
        try {
          iframeRef.current?.contentWindow?.postMessage(
            JSON.stringify({ event: 'command', func: 'pauseVideo', args: [] }),
            '*'
          );
        } catch {
          // ignore
        }
      } else if (document.visibilityState === 'visible' && isInViewportRef.current && showTrailer) {
        try {
          iframeRef.current?.contentWindow?.postMessage(
            JSON.stringify({ event: 'command', func: 'playVideo', args: [] }),
            '*'
          );
        } catch {
          // ignore
        }
      }
    };

    document.addEventListener('visibilitychange', handleVisibility);
    return () => document.removeEventListener('visibilitychange', handleVisibility);
  }, [showTrailer]);

  // Fetch trailer key
  useEffect(() => {
    let isMounted = true;
    setShowTrailer(false);
    setVideoKey(null);
    setIsMuted(getSessionMuteState());

    if (timerRef.current) {
      clearTimeout(timerRef.current);
    }

    const fetchTrailer = async () => {
      try {
        const res = await fetch(`/api/trailer?mediaType=${mediaType}&id=${mediaId}`);
        if (res.ok) {
          const data = await res.json();
          if (data?.key && isMounted) {
            setVideoKey(data.key);
          }
        }
      } catch {
        // Silently keep backdrop on fetch error
      }
    };

    fetchTrailer();

    return () => {
      isMounted = false;
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }
    };
  }, [mediaId, mediaType]);

  // Only start trailer when videoKey is ready AND user is currently in the trailer viewport
  useEffect(() => {
    if (!videoKey || !isInViewport) return;

    if (timerRef.current) {
      clearTimeout(timerRef.current);
    }

    timerRef.current = setTimeout(() => {
      if (isInViewportRef.current && typeof document !== 'undefined' && document.visibilityState === 'visible') {
        setShowTrailer(true);
      }
    }, delayMs);

    return () => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }
    };
  }, [videoKey, isInViewport, delayMs]);

  // Notify parent when trailer starts
  useEffect(() => {
    if (showTrailer && videoKey) {
      onTrailerStart?.();
    }
  }, [showTrailer, videoKey, onTrailerStart]);

  // Listen for YouTube iframe ended message
  useEffect(() => {
    if (!showTrailer || !videoKey) return;

    const handleMessage = (event: MessageEvent) => {
      try {
        const data = typeof event.data === 'string' ? JSON.parse(event.data) : event.data;
        // YouTube API infoDelivery playerState: 0 = ENDED
        if (data?.event === 'infoDelivery' && data?.info?.playerState === 0) {
          onTrailerEnd?.();
        }
      } catch {
        // Ignore non-JSON messages
      }
    };

    window.addEventListener('message', handleMessage);
    return () => window.removeEventListener('message', handleMessage);
  }, [showTrailer, videoKey, onTrailerEnd]);

  // Sync mute and force HD/1080p quality via postMessage when iframe mounts
  useEffect(() => {
    if (showTrailer && videoKey) {
      const sendInitialCommands = () => {
        try {
          // Send Mute / Unmute
          iframeRef.current?.contentWindow?.postMessage(
            JSON.stringify({ event: 'command', func: isMuted ? 'mute' : 'unMute', args: [] }),
            '*'
          );
          // Request highest available playback quality (1080p / 4K)
          iframeRef.current?.contentWindow?.postMessage(
            JSON.stringify({ event: 'command', func: 'setPlaybackQuality', args: ['hd1080'] }),
            '*'
          );
          iframeRef.current?.contentWindow?.postMessage(
            JSON.stringify({ event: 'command', func: 'setPlaybackQualityRange', args: ['hd1080', 'highres'] }),
            '*'
          );
        } catch {
          // ignore
        }
      };

      sendInitialCommands();
      const t1 = setTimeout(sendInitialCommands, 400);
      const t2 = setTimeout(sendInitialCommands, 1200);
      const t3 = setTimeout(sendInitialCommands, 2500);

      return () => {
        clearTimeout(t1);
        clearTimeout(t2);
        clearTimeout(t3);
      };
    }
  }, [showTrailer, videoKey, isMuted]);

  const toggleMute = useCallback((e: React.MouseEvent) => {
    e.stopPropagation();
    e.preventDefault();
    setIsMuted((prev) => {
      const nextMuted = !prev;
      try {
        sessionStorage.setItem(MUTE_KEY, String(nextMuted));
        iframeRef.current?.contentWindow?.postMessage(
          JSON.stringify({
            event: 'command',
            func: nextMuted ? 'mute' : 'unMute',
            args: [],
          }),
          '*'
        );
      } catch {
        // ignore
      }
      return nextMuted;
    });
  }, []);

  const loopParams = loopTrailer ? `loop=1&playlist=${videoKey}` : 'loop=0';
  const iframeSrc = videoKey
    ? `https://www.youtube.com/embed/${videoKey}?autoplay=1&mute=${isMuted ? 1 : 0}&controls=0&${loopParams}&playsinline=1&enablejsapi=1&rel=0&iv_load_policy=3&modestbranding=1&disablekb=1&vq=hd1080&hd=1`
    : '';
  const gradientColors = dominantColors.length > 0 ? dominantColors : [];

  const handleBackdropLoad = useCallback((event: React.SyntheticEvent<HTMLImageElement>) => {
    if (adaptiveGradient) {
      setDominantColors(extractDominantColors(event.currentTarget));
    }
  }, [adaptiveGradient]);

  return (
    <div ref={containerRef} className={`absolute inset-0 overflow-hidden bg-black ${className}`}>
      {/* Static Backdrop Image - Always rendered first */}
      <Image
        src={getBackdropUrl(backdropPath)}
        alt={title}
        fill
        priority
        className="object-cover object-top"
        sizes="100vw"
        onLoad={handleBackdropLoad}
      />

      {/* Autoplay Muted/Unmuted Trailer Background Video */}
      {showTrailer && videoKey && (
        <div className="absolute inset-0 pointer-events-none overflow-hidden transition-opacity duration-700 opacity-100 z-0">
          <iframe
            ref={iframeRef}
            src={iframeSrc}
            className="absolute top-1/2 left-1/2 w-[115vw] h-[64.7vw] min-w-[195vh] min-h-[110%] -translate-x-1/2 -translate-y-1/2 object-cover pointer-events-none border-none brightness-[1.18] contrast-[1.03]"
            allow="autoplay; encrypted-media"
            title={`${title} Trailer`}
            referrerPolicy="no-referrer-when-downgrade"
          />
        </div>
      )}

      {/* Mute/Unmute Toggle Button */}
      {showTrailer && videoKey && (
        <button
          onClick={toggleMute}
          className="absolute top-20 right-6 sm:top-24 sm:right-8 z-30 flex items-center justify-center w-10 h-10 sm:w-12 sm:h-12 rounded-full bg-black/60 hover:bg-black/80 text-white backdrop-blur-md border border-white/20 hover:border-white/40 transition-all duration-200 shadow-xl hover:scale-105"
          aria-label={isMuted ? 'Unmute trailer' : 'Mute trailer'}
          title={isMuted ? 'Unmute trailer' : 'Mute trailer'}
        >
          {isMuted ? (
            <IconVolumeOff className="w-5 h-5 sm:w-6 sm:h-6 text-white/90" />
          ) : (
            <IconVolume className="w-5 h-5 sm:w-6 sm:h-6 text-white/90" />
          )}
        </button>
      )}

      {adaptiveGradient ? (
        <AnimatePresence initial={false}>
          {gradientColors.length > 0 && (
            <motion.div
              key={gradientColors.join('-')}
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.65, ease: 'easeInOut' }}
              className="absolute -inset-8 pointer-events-none z-10 blur-2xl"
              style={{ backgroundImage: createAdaptiveGradient(gradientColors) }}
            />
          )}
        </AnimatePresence>
      ) : (
        <>
          {/* Existing gradient treatment for non-home hero surfaces. */}
          <div className="absolute inset-0 bg-gradient-to-t from-black via-black/60 to-black/20 pointer-events-none z-10" />
          <div className="absolute inset-0 bg-gradient-to-r from-black/90 via-black/40 to-transparent pointer-events-none z-10" />
        </>
      )}
    </div>
  );
}

function extractDominantColors(image: HTMLImageElement): string[] {
  try {
    const canvas = document.createElement('canvas');
    canvas.width = 32;
    canvas.height = 20;
    const context = canvas.getContext('2d', { willReadFrequently: true });
    if (!context) return [];

    context.drawImage(image, 0, 0, canvas.width, canvas.height);
    const pixels = context.getImageData(0, 0, canvas.width, canvas.height).data;
    const colors = new Map<string, { red: number; green: number; blue: number; count: number; saturation: number }>();

    for (let index = 0; index < pixels.length; index += 16) {
      const red = pixels[index];
      const green = pixels[index + 1];
      const blue = pixels[index + 2];
      const alpha = pixels[index + 3];
      if (alpha < 160) continue;

      const maximum = Math.max(red, green, blue);
      const minimum = Math.min(red, green, blue);
      const saturation = maximum === 0 ? 0 : (maximum - minimum) / maximum;
      const bucketRed = Math.min(255, Math.round(red / 32) * 32);
      const bucketGreen = Math.min(255, Math.round(green / 32) * 32);
      const bucketBlue = Math.min(255, Math.round(blue / 32) * 32);
      const key = `${bucketRed},${bucketGreen},${bucketBlue}`;
      const current = colors.get(key);
      if (current) {
        current.count += 1;
        current.saturation += saturation;
      } else {
        colors.set(key, { red: bucketRed, green: bucketGreen, blue: bucketBlue, count: 1, saturation });
      }
    }

    return [...colors.values()]
      .sort((first, second) => {
        const firstScore = first.count * (0.8 + first.saturation / first.count);
        const secondScore = second.count * (0.8 + second.saturation / second.count);
        return secondScore - firstScore;
      })
      .slice(0, 3)
      .map(({ red, green, blue }) => `#${[red, green, blue].map((channel) => channel.toString(16).padStart(2, '0')).join('')}`);
  } catch {
    return [];
  }
}

function createAdaptiveGradient(colors: string[]): string {
  const shade = (index: number, alpha: number) => {
    const hex = colors[index % colors.length].replace('#', '');
    const channels = [0, 2, 4].map((offset) => Math.round(parseInt(hex.slice(offset, offset + 2), 16) * 0.34));
    return `rgba(${channels.join(',')},${alpha})`;
  };

  return [
    `linear-gradient(90deg, ${shade(0, 0.70)} 0%, ${shade(1, 0.48)} 38%, ${shade(2, 0.18)} 66%, transparent 90%)`,
    `linear-gradient(0deg, ${shade(1, 0.42)} 0%, transparent 72%)`,
    `radial-gradient(ellipse at 24% 48%, ${shade(0, 0.38)} 0%, transparent 68%)`,
  ].join(',');
}
