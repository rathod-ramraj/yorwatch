'use client';

import { useEffect, useId, useRef, useState, useCallback } from 'react';
import { usePathname } from 'next/navigation';
import { site_brand } from '../../../config.js';
import '@/styles/oneflix-mascot.css';

export type OneFlixMood = 'neutral' | 'curious' | 'excited' | 'happy' | 'roll' | 'sad' | 'away' | 'twirl';
export type OneFlixReaction = 'boing' | 'spin' | 'giggle' | 'surprise' | 'wink' | 'blush' | 'jelly' | 'duck' | '';

export const REACTIONS: Record<string, number> = {
  boing: 800,
  spin: 900,
  giggle: 900,
  surprise: 750,
  wink: 900,
  blush: 1100,
  jelly: 800,
  duck: 850,
};

const OPEN: Record<string, number> = {
  neutral: 1,
  curious: 1.14,
  excited: 1.18,
  happy: 1,
  roll: 0.78,
  sad: 0.66,
  away: 0.1,
  twirl: 1.1,
};

const REACTABLE = new Set(['neutral', 'curious', 'excited', 'happy']);

const canHover = () => typeof window !== 'undefined' && !!window.matchMedia?.('(hover: hover)').matches;
const reducedMotion = () => typeof window !== 'undefined' && !!window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

export const pickReaction = (last = ''): OneFlixReaction => {
  const options = Object.keys(REACTIONS).filter((r) => r !== last);
  return options[Math.floor(Math.random() * options.length)] as OneFlixReaction;
};

function useHoverReaction(ref: React.RefObject<Element>) {
  const [reaction, setReaction] = useState<OneFlixReaction>('');

  useEffect(() => {
    const target = (ref.current?.closest('.tf-container, .tf-btn, .tf-av') || ref.current) as HTMLElement | null;
    if (!target || !canHover() || reducedMotion()) return undefined;

    let last = '';
    let playing: NodeJS.Timeout | number = 0;

    const onEnter = (e: PointerEvent) => {
      if (e.pointerType === 'touch' || playing) return;
      last = pickReaction(last);
      setReaction(last as OneFlixReaction);
      playing = setTimeout(() => {
        playing = 0;
        setReaction('');
      }, REACTIONS[last]);
    };

    target.addEventListener('pointerenter', onEnter as EventListener);
    return () => {
      target.removeEventListener('pointerenter', onEnter as EventListener);
      clearTimeout(playing);
    };
  }, [ref]);

  return reaction;
}

function useBlink() {
  const [shut, setShut] = useState(false);

  useEffect(() => {
    let wait: NodeJS.Timeout;
    let close: NodeJS.Timeout;

    const next = () => {
      wait = setTimeout(() => {
        setShut(true);
        close = setTimeout(() => {
          setShut(false);
          // 25% chance of an adorable rapid double-blink
          if (Math.random() < 0.25) {
            setTimeout(() => {
              setShut(true);
              setTimeout(() => {
                setShut(false);
                next();
              }, 90);
            }, 100);
          } else {
            next();
          }
        }, 130);
      }, 2500 + Math.random() * 3000);
    };

    next();
    return () => {
      clearTimeout(wait);
      clearTimeout(close);
    };
  }, []);

  return shut;
}

const clamp = (v: number) => Math.max(-1, Math.min(1, Number(v) || 0));
const px = (n: number) => `${n.toFixed(2)}px`;

export interface OneFlixProps {
  mood?: OneFlixMood;
  gx?: number;
  gy?: number;
  play?: OneFlixReaction;
  className?: string;
  onClick?: () => void;
}

export default function OneFlix({
  mood = 'neutral',
  gx = 0,
  gy = 0,
  play = '',
  className = '',
  onClick,
}: OneFlixProps) {
  const id = useId().replace(/:/g, '');
  const blink = useBlink();
  const svgRef = useRef<SVGSVGElement>(null);
  const hovered = useHoverReaction(svgRef);
  const reaction = REACTABLE.has(mood) ? hovered || play : '';
  const ahead = mood === 'roll' || mood === 'twirl';

  let x = ahead ? 0 : clamp(gx);
  let y = ahead ? 0 : clamp(gy);
  if (mood === 'away') {
    x = -0.9;
    y = -0.35;
  }
  if (mood === 'sad') y = Math.max(y, 0.35);

  const open = (blink ? 0.08 : 1) * (OPEN[mood] ?? 1) * (reaction === 'surprise' ? 1.35 : 1);
  const spread = 30 * (1 - Math.abs(x) * 0.18);
  const arcs = mood === 'happy' || reaction === 'giggle' || reaction === 'blush';
  const pills = (side: number) => !arcs && !(reaction === 'wink' && side === 1);
  const tilt = mood === 'sad' ? 14 : 0;

  return (
    <div
      className={`tfx tf-container ${className}`}
      onClick={onClick}
      role={onClick ? 'button' : undefined}
      tabIndex={onClick ? 0 : undefined}
    >
      <svg
        ref={svgRef}
        className={`tf m-${mood}${reaction ? ` r-${reaction}` : ''}`}
        viewBox="0 6 200 196"
        aria-hidden="true"
        focusable="false"
      >
        <defs>
          <radialGradient id={`${id}-skin`} cx="38%" cy="30%" r="78%">
            <stop offset="0%" stopColor="#FFA4A4" />
            <stop offset="34%" stopColor="#EF4444" />
            <stop offset="72%" stopColor="#DC2626" />
            <stop offset="100%" stopColor="#7F1D1D" />
          </radialGradient>
        </defs>
        <g
          className="tf-body"
          style={{
            transform: `translate(${px(x * 8)}, ${px(y * 3)})`,
          }}
        >
          <g className="tf-bob">
            {/* Popcorn bucket subtle stripes / aura */}
            <g className="tf-swirl" fill="none" stroke="#FCA5A5" strokeWidth="5" strokeLinecap="round">
              <path d="M 9.4 126 A 92 92 0 0 1 24.6 57.2" />
              <path d="M 190.6 94 A 92 92 0 0 1 175.4 162.8" />
            </g>
            <circle cx="100" cy="110" r="80" fill={`url(#${id}-skin)`} />
            {/* Bottom rim lighting */}
            <path
              d="M 46 168 A 80 80 0 0 0 170 150"
              fill="none"
              stroke="#FCA5A5"
              strokeWidth="3.5"
              strokeLinecap="round"
              opacity=".45"
            />
            {/* Top curved cinematic shine */}
            <ellipse
              className="tf-shine"
              cx="70"
              cy="62"
              rx="20"
              ry="11"
              fill="#fff"
              opacity=".38"
              style={{
                transform: `translate(${px(-x * 10)}, ${px(-y * 6)}) rotate(-32deg)`,
              }}
            />
            <g
              className="tf-face"
              style={{
                transform: `translate(${px(100 + x * 32)}, ${px(98 + y * 22)})`,
              }}
            >
              <g className="tf-look">
                {[-1, 1].map((side) => (
                  <g
                    key={side}
                    className="tf-side"
                    style={{
                      transform: `translate(${px(side * spread)}, 0px)`,
                    }}
                  >
                    <g
                      className="tf-eye"
                      style={{
                        transform: `rotate(${-side * tilt}deg) scale(${(1 - Math.max(0, x * side) * 0.28).toFixed(3)}, ${open.toFixed(3)})`,
                      }}
                    >
                      <g className="tf-pill" style={{ opacity: pills(side) ? 1 : 0 }}>
                        <rect x="-9" y="-23" width="18" height="46" rx="9" fill="#0A0A0A" />
                        <circle
                          className="tf-glint"
                          cx="-2.5"
                          cy="-12"
                          r="3.6"
                          fill="#fff"
                          opacity=".95"
                          style={{
                            transform: `translate(${px(x * 3.5)}, ${px(y * 7)})`,
                          }}
                        />
                      </g>
                    </g>
                    <path
                      className="tf-arc"
                      d="M -12 6 Q 0 -12 12 6"
                      fill="none"
                      stroke="#0A0A0A"
                      strokeWidth="7"
                      strokeLinecap="round"
                      style={{ opacity: pills(side) ? 0 : 1 }}
                    />
                    <ellipse className="tf-cheek" cx={side * 14} cy="30" rx="10" ry="6" fill="#F87171" opacity=".7" />
                  </g>
                ))}
              </g>
            </g>
          </g>
        </g>
      </svg>
    </div>
  );
}

function getContextAwareMessages(pathname: string): string[] {
  if (typeof window === 'undefined') {
    return [
      `Welcome to ${site_brand}! 🍿`,
      'Ready for a movie night? 🎬',
      'Discover top trending titles! ✨',
    ];
  }

  // Detect media title from main heading if present
  let mediaTitle = '';
  const h1 = document.querySelector('h1')?.textContent?.trim();
  if (h1 && h1.length > 0 && h1.length < 45) {
    mediaTitle = h1;
  }

  // 1. Movie details page
  if (/^\/movie\/\d+/.test(pathname)) {
    return [
      mediaTitle ? `Ready to watch "${mediaTitle}"? Click Play to stream! 🎬` : 'Ready to watch? Click Play to stream! 🎬',
      'Tip: If a video buffers, use the Server dropdown above to switch streams! 🚀',
      'Want a preview first? Click the Trailer button above! 🎥',
      mediaTitle ? `Loving "${mediaTitle}"? Check out "More Like This" below! 🍿` : 'Scroll down to find similar blockbuster movies! 🍿',
      'Cinema Tip: Tap Fullscreen or double-click for edge-to-edge playback 🖥️',
      'Add this to My List to pick up where you left off anytime! ⭐',
      'Scroll down to explore the full cast & crew filmography! 🌟',
    ];
  }

  // 2. TV Series details page
  if (/^\/tv\/\d+/.test(pathname)) {
    return [
      mediaTitle ? `Binge mode on: "${mediaTitle}"! Click any episode to play 📺` : 'Binge mode on! Click any episode below to play 📺',
      'Tip: We automatically save your watched episodes & progress! 🍿',
      'Can’t load an episode? Switch between streaming servers above! 🔄',
      'Use the Season dropdown to explore all seasons & specials! 🎬',
      'Each episode card has ratings, air dates, and runtimes! ⭐',
      'Preview before bingeing: check out the official trailer! 🎥',
      'Scroll down for more series recommendations like this! ✨',
    ];
  }

  // 3. Player / Trailer page
  if (pathname.startsWith('/play')) {
    return [
      'Cinema mode on! Press F or tap the player for Fullscreen 🖥️',
      'Shortcuts: Space to Pause/Play, Arrow keys to seek ±10s! ⏩',
      'Enjoying the trailer? Head back to the title to stream in HD 🎬',
      'Tip: Tap Picture-in-Picture to watch while browsing titles! 🪟',
    ];
  }

  // 4. Search page
  if (pathname.startsWith('/search')) {
    const searchParams = new URLSearchParams(window.location.search);
    const query = searchParams.get('q') || searchParams.get('query') || '';
    if (query) {
      return [
        `Browsing results for "${query}"! Tap any poster to watch 🔍`,
        'Tip: You can search by actor or director to find all their work! 🌟',
        'Can’t find the exact match? Try including the release year! 🎬',
        'Looking for more? Browse popular genres from the top menu! ✨',
      ];
    }
    return [
      'Looking for something great? Type any movie, show, or actor above! 🔍',
      'Tip: Search by actor or director to discover their filmography! 🌟',
      'Search tip: Include the release year for precise results! 🎬',
      'Not sure what to watch? Explore Trending on the Home page! 🍿',
    ];
  }

  // 5. My List / Watchlist
  if (pathname.startsWith('/my-list')) {
    return [
      'Your personal cinema library! What are we watching next? ⭐',
      'Tip: Click any title to jump right back into streaming! 🎬',
      'Keep adding favorites to curate your ultimate watchlist! 🍿',
      'Your watchlist and progress sync automatically! 🌟',
    ];
  }

  // 6. Movies Catalog (/movie)
  if (pathname === '/movie') {
    return [
      'Browsing movies! Filter by genre pills to uncover hidden gems 🎬',
      'From Hollywood blockbusters to indie cinema, it’s all here! 🍿',
      'Tip: Check out top-rated movies for critically acclaimed stories! ⭐',
      'Infinite movies loaded dynamically as you scroll down! ✨',
    ];
  }

  // 7. TV Series Catalog (/tv)
  if (pathname === '/tv') {
    return [
      'Ready to binge? Discover top TV series & trending seasons! 📺',
      'Endless drama, comedy, and anime series at your fingertips 🍿',
      'Tip: Tap any show to browse all available seasons & episodes! 🌟',
      'Find the most talked-about shows on television right now! 🔥',
    ];
  }

  // 8. Genre / Network / Studio collections
  if (
    pathname.startsWith('/genre') ||
    pathname.startsWith('/tv/genre') ||
    pathname.startsWith('/network') ||
    pathname.startsWith('/studio')
  ) {
    return [
      mediaTitle ? `Exploring ${mediaTitle}! Endless entertainment awaits 🌟` : 'Exploring this collection! Endless entertainment awaits 🌟',
      'Tip: Scroll down to reveal more titles in this curated catalog! 🍿',
      'Found something interesting? Tap to view ratings, trailers, & streams 🎬',
    ];
  }

  // 9. Home page (/) & default
  return [
    `Welcome to ${site_brand}! What are we streaming today? 🍿`,
    'Tip: Trending movies & shows update daily on your homefeed! 🎬',
    'In the mood for chills or thrills? Browse genre rows below! ✨',
    'Hover over any poster to see ratings and instant play! ⚡',
    'Pro-tip: Click the + icon on any card to add it to My List! ⭐',
    'Grab some popcorn and relax, cinema time starts now! 🍿',
  ];
}

export function OneFlixCompanion() {
  const pathname = usePathname() || '/';
  const mascotRef = useRef<HTMLDivElement>(null);
  const recentMessagesRef = useRef<string[]>([]);
  const [look, setLook] = useState({ gx: 0, gy: 0 });
  const [play, setPlay] = useState<OneFlixReaction>('');
  const [mood, setMood] = useState<OneFlixMood>('neutral');
  const [message, setMessage] = useState<string | null>(null);
  const [isScrolled, setIsScrolled] = useState(false);
  const [isMinimized, setIsMinimized] = useState(false);
  const [isFullscreen, setIsFullscreen] = useState(false);
  const messageTimeoutRef = useRef<NodeJS.Timeout | null>(null);
  const reactionTimeoutRef = useRef<NodeJS.Timeout | null>(null);

  // Restore minimized state
  useEffect(() => {
    try {
      if (sessionStorage.getItem('oneflix_mascot_min') === 'true') {
        setIsMinimized(true);
      }
    } catch {}
  }, []);

  const handleMinimize = (val: boolean) => {
    setIsMinimized(val);
    try {
      if (val) sessionStorage.setItem('oneflix_mascot_min', 'true');
      else sessionStorage.removeItem('oneflix_mascot_min');
    } catch {}
  };

  // Idle animation state & offsets
  const idlePhaseRef = useRef<'idle' | 'looking' | 'spinning' | 'rolling' | 'away' | 'returning'>('idle');
  const isAwayRef = useRef(false);
  const currentDistRef = useRef(0);
  const idleTimersRef = useRef<NodeJS.Timeout[]>([]);
  const [isAnimating, setIsAnimating] = useState(false);
  const [rollOffset, setRollOffset] = useState({
    x: 0,
    y: 0,
    transition: 'transform 0.3s ease-out',
  });

  const clearIdleTimers = useCallback(() => {
    idleTimersRef.current.forEach((t) => clearTimeout(t));
    idleTimersRef.current = [];
  }, []);

  // Track fullscreen mode to hide the mascot during video playback
  useEffect(() => {
    const handleFsChange = () => {
      setIsFullscreen(Boolean(
        document.fullscreenElement ||
        (document as any).webkitFullscreenElement ||
        (document as any).mozFullScreenElement ||
        (document as any).msFullscreenElement
      ));
    };

    document.addEventListener('fullscreenchange', handleFsChange);
    document.addEventListener('webkitfullscreenchange', handleFsChange);
    document.addEventListener('mozfullscreenchange', handleFsChange);

    return () => {
      document.removeEventListener('fullscreenchange', handleFsChange);
      document.removeEventListener('webkitfullscreenchange', handleFsChange);
      document.removeEventListener('mozfullscreenchange', handleFsChange);
    };
  }, []);

  // Return smoothly back to original position
  const returnHome = useCallback(() => {
    clearIdleTimers();
    idlePhaseRef.current = 'idle';
    isAwayRef.current = false;
    currentDistRef.current = 0;
    setIsAnimating(false);
    setRollOffset({
      x: 0,
      y: 0,
      transition: 'transform 0.35s ease-out',
    });
    setLook({ gx: 0, gy: 0 });
    setMood('neutral');
  }, [clearIdleTimers]);

  // Idle sequence: look around -> playful hop -> settle back to neutral
  const startIdleSequence = useCallback(() => {
    if (typeof window !== 'undefined' && window.innerWidth < 768) return;
    if (reducedMotion() || isMinimized || isFullscreen || message) return;
    if (idlePhaseRef.current !== 'idle') return;

    clearIdleTimers();
    idlePhaseRef.current = 'looking';
    setIsAnimating(true);

    // Phase 1: Look around curiously with original appearance
    setMood('curious');
    setLook({ gx: -0.85, gy: -0.15 });

    const t1 = setTimeout(() => {
      if (idlePhaseRef.current === 'looking') {
        setLook({ gx: 0.85, gy: 0.15 });
      }
    }, 650);

    const t2 = setTimeout(() => {
      if (idlePhaseRef.current === 'looking') {
        setLook({ gx: 0, gy: -0.75 });
      }
    }, 1300);

    // Phase 2: Playful hop straight up (smiling)
    const t3 = setTimeout(() => {
      if (idlePhaseRef.current === 'looking') {
        idlePhaseRef.current = 'spinning';
        setMood('excited');
        setLook({ gx: 0, gy: 0 });
        setPlay('boing');
        setRollOffset({
          x: 0,
          y: -16,
          transition: 'transform 0.4s cubic-bezier(0.34, 1.4, 0.64, 1)',
        });
      }
    }, 1950);

    const t4 = setTimeout(() => {
      if (idlePhaseRef.current === 'spinning') {
        setRollOffset({
          x: 0,
          y: 0,
          transition: 'transform 0.3s ease-out',
        });
      }
    }, 2450);

    // Phase 3: Settle back to neutral idle
    const t5 = setTimeout(() => {
      if (idlePhaseRef.current === 'spinning') {
        idlePhaseRef.current = 'idle';
        setIsAnimating(false);
        setMood('neutral');
        setLook({ gx: 0, gy: 0 });
      }
    }, 3100);

    idleTimersRef.current.push(t1, t2, t3, t4, t5);
  }, [clearIdleTimers, isMinimized, isFullscreen, message]);

  // Inactivity tracking & cursor movement
  useEffect(() => {
    let inactivityTimer: NodeJS.Timeout;
    let rafId: number | null = null;
    let pendingLook: { gx: number; gy: number } | null = null;

    const applyLook = () => {
      if (pendingLook && idlePhaseRef.current === 'idle') {
        setLook(pendingLook);
      }
      rafId = null;
    };

    const resetInactivity = () => {
      if (isAwayRef.current || idlePhaseRef.current !== 'idle') {
        returnHome();
      }

      clearTimeout(inactivityTimer);
      inactivityTimer = setTimeout(() => {
        startIdleSequence();
      }, 60000);
    };

    const handleMouseMove = (e: MouseEvent) => {
      if (idlePhaseRef.current === 'idle') {
        const mascotEl = mascotRef.current;
        let centerX = window.innerWidth - 60;
        let centerY = window.innerHeight - 60;
        if (mascotEl) {
          const rect = mascotEl.getBoundingClientRect();
          centerX = rect.left + rect.width / 2;
          centerY = rect.top + rect.height / 2;
        }

        const dx = (e.clientX - centerX) / (window.innerWidth * 0.5);
        const dy = (e.clientY - centerY) / (window.innerHeight * 0.5);

        // Near-cursor interest: perk up when mouse gets close
        const dist = Math.hypot(e.clientX - centerX, e.clientY - centerY);
        if (dist < 180) {
          setMood((prev) => (prev === 'neutral' ? 'curious' : prev));
        } else {
          setMood((prev) => (prev === 'curious' ? 'neutral' : prev));
        }

        pendingLook = {
          gx: Math.max(-1, Math.min(1, dx)),
          gy: Math.max(-1, Math.min(1, dy)),
        };

        if (!rafId) {
          rafId = requestAnimationFrame(applyLook);
        }
      }
      resetInactivity();
    };

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setMessage(null);
      }
      resetInactivity();
    };

    const handleActivity = () => {
      resetInactivity();
    };

    inactivityTimer = setTimeout(() => {
      startIdleSequence();
    }, 60000);

    window.addEventListener('mousemove', handleMouseMove, { passive: true });
    window.addEventListener('mousedown', handleActivity, { passive: true });
    window.addEventListener('touchstart', handleActivity, { passive: true });
    window.addEventListener('keydown', handleKeyDown, { passive: true });
    window.addEventListener('scroll', handleActivity, { passive: true });

    return () => {
      if (rafId) cancelAnimationFrame(rafId);
      clearTimeout(inactivityTimer);
      clearIdleTimers();
      window.removeEventListener('mousemove', handleMouseMove);
      window.removeEventListener('mousedown', handleActivity);
      window.removeEventListener('touchstart', handleActivity);
      window.removeEventListener('keydown', handleKeyDown);
      window.removeEventListener('scroll', handleActivity);
    };
  }, [startIdleSequence, returnHome, clearIdleTimers]);

  // Track scroll position for "Back to top" feature
  useEffect(() => {
    const handleScroll = () => {
      setIsScrolled(window.scrollY > 350);
    };

    window.addEventListener('scroll', handleScroll, { passive: true });
    return () => window.removeEventListener('scroll', handleScroll);
  }, []);

  const handleClick = useCallback(() => {
    // If mascot is away or animating, roll smoothly back home
    if (isAwayRef.current || idlePhaseRef.current !== 'idle') {
      returnHome();
    }

    // Pick a lively reaction
    const nextReaction = pickReaction(play);
    setPlay(nextReaction);
    setMood('excited');

    if (reactionTimeoutRef.current) clearTimeout(reactionTimeoutRef.current);
    reactionTimeoutRef.current = setTimeout(() => {
      setPlay('');
      setMood('happy');
      setTimeout(() => setMood('neutral'), 1200);
    }, REACTIONS[nextReaction] || 900);

    // Pick dynamic context-aware message avoiding immediate repetition
    const pool = getContextAwareMessages(pathname);
    const available = pool.filter((msg) => !recentMessagesRef.current.includes(msg));
    const candidateList = available.length > 0 ? available : pool;
    const randomMsg = candidateList[Math.floor(Math.random() * candidateList.length)];

    recentMessagesRef.current = [...recentMessagesRef.current.slice(-4), randomMsg];
    setMessage(randomMsg);

    if (messageTimeoutRef.current) clearTimeout(messageTimeoutRef.current);
    messageTimeoutRef.current = setTimeout(() => {
      setMessage(null);
    }, 4500);
  }, [play, pathname, returnHome]);

  const scrollToTop = useCallback((e: React.MouseEvent) => {
    e.stopPropagation();
    window.scrollTo({ top: 0, behavior: 'smooth' });
    setPlay('boing');
    setMood('happy');
    setTimeout(() => {
      setPlay('');
      setMood('neutral');
    }, 900);
  }, []);

  if (isFullscreen) return null;

  return (
    <aside
      aria-label={`${site_brand} Mascot`}
      className="hidden md:flex fixed bottom-5 right-5 z-40 select-none flex-col items-end pointer-events-none"
    >
      {/* Main Mascot Container */}
      <div className="pointer-events-auto relative group flex items-end gap-2">
        {/* Scroll to Top floating pill when scrolled */}
        {isScrolled && !isMinimized && (
          <button
            type="button"
            onClick={scrollToTop}
            title="Scroll to Top"
            aria-label="Scroll to top of page"
            className="mb-2 p-2 rounded-full bg-zinc-900/90 hover:bg-primary text-white/80 hover:text-white border border-white/10 hover:border-primary/50 shadow-lg shadow-black/50 transition-all duration-300 hover:scale-110 active:scale-95"
          >
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2.5" d="M5 10l7-7m0 0l7 7m-7-7v18" />
            </svg>
          </button>
        )}

        {/* Mascot or Minimized Pill */}
        {isMinimized ? (
          <button
            type="button"
            onClick={() => handleMinimize(false)}
            title={`Show ${site_brand} mascot`}
            aria-label={`Expand ${site_brand} mascot`}
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-zinc-900/90 hover:bg-zinc-800 border border-primary/40 text-xs font-semibold text-white shadow-xl shadow-black/40 hover:scale-105 transition-all"
          >
            <span className="w-2 h-2 rounded-full bg-primary animate-pulse" />
            <span>{site_brand}</span>
          </button>
        ) : (
          <div
            ref={mascotRef}
            style={{
              transform: `translate3d(${rollOffset.x}px, ${rollOffset.y}px, 0)`,
              transition: rollOffset.transition,
              willChange: 'transform',
            }}
            className="relative flex flex-col items-end"
          >
            {/* Speech Bubble (anchored within viewport boundaries) */}
            {message && (
              <div
                role="status"
                aria-live="polite"
                onClick={(e) => {
                  e.stopPropagation();
                  setMessage(null);
                }}
                className="pointer-events-auto absolute bottom-full right-0 mb-3 w-max max-w-[calc(100vw-2.5rem)] sm:max-w-[280px] px-3.5 py-2.5 rounded-2xl bg-zinc-900/95 backdrop-blur-md border border-primary/40 text-white text-xs font-semibold shadow-2xl shadow-black/50 animate-fade-in text-center leading-relaxed z-30 cursor-pointer hover:border-primary/80 transition-colors"
                title="Click to dismiss"
              >
                {message}
                <div className="absolute -bottom-1.5 right-6 sm:right-8 w-3 h-3 bg-zinc-900 border-r border-b border-primary/40 rotate-45" />
              </div>
            )}

            <div className="relative">
              {/* Close/Minimize Button (hover only, hidden during idle animation) */}
              {!isAnimating && (
                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    handleMinimize(true);
                  }}
                  title={`Minimize ${site_brand} mascot`}
                  aria-label={`Minimize ${site_brand} mascot`}
                  className="absolute -top-1 -right-1 z-50 w-5 h-5 rounded-full bg-zinc-900/90 hover:bg-red-600 text-white/60 hover:text-white border border-white/20 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity shadow-md text-[10px]"
                >
                  ✕
                </button>
              )}

              {/* OneFlix Mascot Avatar (straight throughout, no tilt or rotation) */}
              <div
                className="w-16 h-16 sm:w-20 sm:h-20 cursor-pointer transition-transform duration-300 active:scale-95"
                onClick={handleClick}
                title="Click me!"
              >
                <OneFlix mood={mood} gx={look.gx} gy={look.gy} play={play} className="w-full h-full" />
              </div>
            </div>
          </div>
        )}
      </div>
    </aside>
  );
}
