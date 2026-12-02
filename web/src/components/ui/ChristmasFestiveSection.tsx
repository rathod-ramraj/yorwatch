'use client';

import { useState, useRef, useEffect, useCallback, memo } from 'react';
import Link from 'next/link';
import { getImageUrl } from '@/lib/tmdb';
import type { Movie } from '@/types/tmdb';
import '@/styles/christmas-festive.css';

const FAN_CARDS = [
  { r: -8, y: 14, sx: -120 },
  { r: -4, y: 4, sx: -60 },
  { r: 0, y: 0, sx: 90 },
  { r: 4, y: 4, sx: -70 },
  { r: 8, y: 14, sx: 120 },
];

const FALLBACK_HOLIDAY_MOVIES: Movie[] = [
  {
    id: 9479,
    title: 'The Nightmare Before Christmas',
    poster_path: '/oQffRNjK8e19rF7xVYEN8ew0j7b.jpg',
    backdrop_path: '/4HWAQqE4q00Z9oVoLDflOX9Fe4Q.jpg',
    vote_average: 7.8,
    release_date: '1993-10-09',
    overview: 'Jack Skellington, king of Halloween Town, discovers Christmas Town, but his attempts to bring Christmas to his home causes confusion.',
    adult: false,
    genre_ids: [16, 14, 10751],
    original_language: 'en',
    original_title: 'The Nightmare Before Christmas',
    popularity: 85.2,
    video: false,
    vote_count: 9400,
  },
  {
    id: 772,
    title: 'Home Alone 2: Lost in New York',
    poster_path: '/uuitWHpJwxD1wruFl2nZHIb4UGN.jpg',
    backdrop_path: '/1UWgrC8vX4XN6TfW9Yn3yVlW1Gk.jpg',
    vote_average: 6.8,
    release_date: '1992-11-20',
    overview: 'Instead of flying to Florida with his folks, Kevin ends up in New York City, where he gets a hotel room and foils the Wet Bandits once again.',
    adult: false,
    genre_ids: [35, 10751, 12],
    original_language: 'en',
    original_title: 'Home Alone 2: Lost in New York',
    popularity: 78.4,
    video: false,
    vote_count: 9100,
  },
  {
    id: 771,
    title: 'Home Alone',
    poster_path: '/onSpwipJ1rLqQJbBkWzE2yqL5eP.jpg',
    backdrop_path: '/y7B799s9x70QcO2mJ9432B9P6wU.jpg',
    vote_average: 7.4,
    release_date: '1990-11-16',
    overview: 'Eight-year-old Kevin McCallister makes the most of the situation after his family unwittingly leaves him behind when they go to Paris for Christmas.',
    adult: false,
    genre_ids: [35, 10751],
    original_language: 'en',
    original_title: 'Home Alone',
    popularity: 92.1,
    video: false,
    vote_count: 11200,
  },
  {
    id: 10719,
    title: 'Elf',
    poster_path: '/q8UMg52xP8i2w1G7v61oW9P0m3c.jpg',
    backdrop_path: '/sW1GzC8c9p1vX9M011x9W0b21aL.jpg',
    vote_average: 7.0,
    release_date: '2003-11-07',
    overview: 'Buddy was accidentally transported to the North Pole as a toddler and raised to adulthood among Santa\'s elves.',
    adult: false,
    genre_ids: [35, 10751, 14],
    original_language: 'en',
    original_title: 'Elf',
    popularity: 74.3,
    video: false,
    vote_count: 4200,
  },
  {
    id: 520172,
    title: 'Klaus',
    poster_path: '/q125brqaUq4b99540Q50b0730q1.jpg',
    backdrop_path: '/bOGkgRGdhrBYZdIlurwE7sWnZ2o.jpg',
    vote_average: 8.3,
    release_date: '2019-11-08',
    overview: 'When Jesper distinguishes himself as the postal academy\'s worst student, he is stationed on a frozen island above the Arctic Circle.',
    adult: false,
    genre_ids: [16, 10751, 12, 35],
    original_language: 'en',
    original_title: 'Klaus',
    popularity: 68.9,
    video: false,
    vote_count: 3900,
  },
  {
    id: 9678,
    title: 'The Polar Express',
    poster_path: '/eOoCzHnVOg0z1k92b6a22gG3Fv5.jpg',
    backdrop_path: '/4b3qX5r801Yv9z5bW8c6L0P921k.jpg',
    vote_average: 6.7,
    release_date: '2004-11-10',
    overview: 'A young boy embarks on a magical adventure to the North Pole on the Polar Express.',
    adult: false,
    genre_ids: [16, 10751, 12, 14],
    original_language: 'en',
    original_title: 'The Polar Express',
    popularity: 62.5,
    video: false,
    vote_count: 6100,
  },
];

const LIGHT_COLORS = ['#ef4444', '#facc15', '#22c55e', '#3b82f6', '#f97316'];

export const ChristmasGarland = memo(function ChristmasGarland() {
  return (
    <svg
      viewBox="0 0 1200 60"
      preserveAspectRatio="none"
      className="pointer-events-none absolute top-0 left-0 z-40 h-10 w-full opacity-90"
      aria-hidden="true"
    >
      <path
        d="M0 10 Q 150 55 300 10 T 600 10 T 900 10 T 1200 10"
        stroke="#166534"
        strokeWidth="3"
        fill="none"
      />
      {Array.from({ length: 24 }).map((_, index) => {
        const cx = (index + 0.5) * 50;
        const rad = (cx / 300) * Math.PI;
        const cy = 10 + 22 * Math.sin(rad) + 8;
        return (
          <circle
            key={index}
            cx={cx}
            cy={cy}
            r="4"
            fill={LIGHT_COLORS[index % LIGHT_COLORS.length]}
            className="xmas-twinkle"
            style={{ animationDelay: `${(index % 5) * 0.3}s` }}
          />
        );
      })}
    </svg>
  );
});

interface SnowflakeProps {
  className?: string;
  delay?: string;
  size?: number;
}

const Snowflake = memo(function Snowflake({ className = '', delay = '0s', size = 14 }: SnowflakeProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      className={`absolute xmas-drift ${className}`}
      style={{ animationDelay: delay, width: `${size}px`, height: `${size}px` }}
      fill="none"
      stroke="#e0f2fe"
      strokeWidth="1.2"
      aria-hidden="true"
    >
      <path d="M12 2v20M2 12h20M4.5 4.5l15 15M19.5 4.5l-15 15" />
      <path d="M12 5l-2 2M12 5l2 2M12 19l-2-2M12 19l2-2M5 12l2-2M5 12l2 2M19 12l-2-2M19 12l-2 2" />
    </svg>
  );
});

const CountdownBadge = memo(function CountdownBadge() {
  const [countdownText, setCountdownText] = useState('');

  useEffect(() => {
    const calculateCountdown = () => {
      const now = new Date();
      const currentYear = now.getFullYear();
      let christmasDate = new Date(currentYear, 11, 25);
      if (now.getTime() > christmasDate.getTime() + 86400000) {
        christmasDate = new Date(currentYear + 1, 11, 25);
      }
      const diffTime = christmasDate.getTime() - now.getTime();
      const days = Math.ceil(diffTime / 86400000);

      if (days === 0) return 'Merry Christmas!';
      if (days === 1) return '1 day to Christmas';
      if (days < 0) return 'Happy Holidays!';
      return `${days} days to Christmas`;
    };

    setCountdownText(calculateCountdown());
  }, []);

  return (
    <span className="inline-flex items-center gap-1.5 rounded-full border border-red-400/40 bg-red-900/50 px-3.5 py-1 text-xs font-semibold text-red-100 backdrop-blur-md shadow-md shadow-red-950/40">
      <svg viewBox="0 0 24 24" className="h-3.5 w-3.5 shrink-0" aria-hidden="true">
        <path d="M12 2 L6 10 L10 10 L4 20 L20 20 L14 10 L18 10 Z" fill="#14532d" />
        <circle cx="9" cy="14" r="1.2" fill="#ef4444" />
        <circle cx="15" cy="16" r="1.2" fill="#facc15" />
        <polygon points="12,1 12.8,2.8 14.8,2.8 13.2,4 13.8,5.8 12,4.6 10.2,5.8 10.8,4 9.2,2.8 11.2,2.8" fill="#fbbf24" />
      </svg>
      <span>{countdownText || 'Christmas Season'}</span>
    </span>
  );
});

interface ChristmasFestiveSectionProps {
  initialMovies?: Movie[];
  totalCount?: number;
}

export function ChristmasFestiveSection({
  initialMovies = [],
  totalCount = 3000,
}: ChristmasFestiveSectionProps) {
  const seedList = initialMovies.length > 0 ? initialMovies : FALLBACK_HOLIDAY_MOVIES;
  const [displayedMovies, setDisplayedMovies] = useState<Movie[]>(() => seedList.slice(0, 5));
  const [moviePool, setMoviePool] = useState<Movie[]>(() => seedList);
  const [isShuffling, setIsShuffling] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const cardRefs = useRef<(HTMLAnchorElement | null)[]>([]);

  // Preload additional movies for instant client shuffling
  useEffect(() => {
    let isCancelled = false;
    const loadPool = async () => {
      try {
        const [p1, p2] = await Promise.all([
          fetch('/api/discover/movie?keywords=207317&page=1').then((r) => r.json()),
          fetch('/api/discover/movie?keywords=207317&page=2').then((r) => r.json()),
        ]);

        if (isCancelled) return;
        const combined = [...(p1?.results || []), ...(p2?.results || [])].filter(
          (m: Movie) => m.poster_path
        );

        if (combined.length > 5) {
          setMoviePool((prev) => {
            const map = new Map<number, Movie>();
            [...prev, ...combined].forEach((item) => map.set(item.id, item));
            return Array.from(map.values());
          });
        }
      } catch {
        // Fallback pool remains active
      }
    };

    loadPool();
    return () => {
      isCancelled = true;
    };
  }, []);

  const handleShuffle = useCallback(async () => {
    if (isShuffling || isLoading) return;
    setIsShuffling(true);
    setIsLoading(true);

    try {
      // Pick random picks from existing pool
      const pickCandidates = moviePool.length >= 10 ? moviePool : FALLBACK_HOLIDAY_MOVIES;
      const shuffled = [...pickCandidates].sort(() => Math.random() - 0.5).slice(0, 5);

      // Keep shuffling animation active for smooth tactile feel
      await new Promise((resolve) => setTimeout(resolve, 850));
      setDisplayedMovies(shuffled);
    } finally {
      setIsShuffling(false);
      setIsLoading(false);
    }
  }, [isShuffling, isLoading, moviePool]);

  const collectionPreview = moviePool.slice(0, 3);

  return (
    <section className="relative mx-4 md:mx-8 lg:mx-12 mb-10 overflow-hidden rounded-2xl border border-red-900/40 bg-gradient-to-br from-[#0a1a12] via-[#102a1c] to-[#1e3a2a] shadow-2xl shadow-red-950/20">
      {/* Decorative Top Garland */}
      <ChristmasGarland />

      {/* Atmospheric Winter Background */}
      <div className="pointer-events-none absolute inset-0 overflow-hidden" aria-hidden="true">
        {/* Glowing Moon */}
        <div className="absolute top-6 right-[8%] h-20 w-20 md:h-24 md:w-24 rounded-full bg-gradient-to-br from-slate-100 via-slate-200 to-slate-400 opacity-90 shadow-[0_0_80px_30px_rgba(226,232,240,0.25)]" />

        {/* Rolling Snowy Hills SVG */}
        <svg
          viewBox="0 0 600 200"
          preserveAspectRatio="none"
          className="absolute bottom-0 right-0 h-2/3 w-full md:w-3/5"
          fill="#0a1a12"
        >
          <path d="M0 200V160 Q 80 110 160 150 Q 240 100 320 140 Q 400 95 500 135 Q 560 110 600 150 V200 Z" />
        </svg>

        {/* Decorated Pine Trees */}
        {[
          { x: 40, s: 0.8 },
          { x: 120, s: 0.65 },
          { x: 360, s: 0.75 },
          { x: 440, s: 0.9 },
        ].map((tree, index) => (
          <svg
            key={index}
            viewBox="0 0 40 60"
            className="absolute bottom-6 hidden sm:block"
            style={{
              right: `${tree.x}px`,
              width: `${48 * tree.s}px`,
            }}
          >
            <path d="M20 2 L6 28 L14 28 L2 50 L38 50 L26 28 L34 28 Z" fill="#14532d" />
            <rect x="17" y="50" width="6" height="8" fill="#422006" />
            <circle cx="12" cy="36" r="1.5" fill="#ef4444" />
            <circle cx="28" cy="40" r="1.5" fill="#facc15" />
            <circle cx="20" cy="24" r="1.5" fill="#60a5fa" />
          </svg>
        ))}

        {/* Bottom Mist Gradient */}
        <div className="absolute inset-x-0 bottom-0 h-16 bg-gradient-to-t from-slate-100/10 to-transparent" />

        {/* Animated Snowflakes (snowfall effect) */}
        <Snowflake className="left-[8%] top-0" delay="0s" size={14} />
        <Snowflake className="left-[22%] top-0" delay="1.2s" size={10} />
        <Snowflake className="left-[42%] top-0" delay="2.4s" size={16} />
        <Snowflake className="left-[62%] top-0" delay="0.6s" size={12} />
        <Snowflake className="left-[78%] top-0" delay="3s" size={14} />
        <Snowflake className="left-[92%] top-0" delay="1.8s" size={11} />
        <Snowflake className="left-[52%] top-0" delay="4.2s" size={10} />
      </div>

      {/* Main Content Layout */}
      <div className="relative grid gap-6 p-5 pt-12 sm:p-6 sm:pt-14 md:grid-cols-[1fr_auto] md:items-center md:gap-10 md:p-12 md:pt-14">
        {/* Left Column: Festive Details & Controls */}
        <div className="max-w-md">
          {/* Dynamic Countdown */}
          <CountdownBadge />

          {/* Heading */}
          <h2 className="mt-3 text-3xl sm:text-4xl md:text-5xl font-extrabold leading-tight text-red-100 drop-shadow-[0_2px_0_rgba(127,29,29,0.7)] tracking-tight">
            Cozy up for the holidays.
          </h2>

          {/* Subtitle */}
          <p className="mt-3 text-sm sm:text-base text-emerald-100/80 leading-relaxed">
            Warm family films, holiday classics, and festive favorites to share with loved ones.
          </p>

          {/* Action Buttons */}
          <div className="mt-6 flex flex-wrap items-center gap-2.5 sm:gap-3">
            <Link
              href="/search?q=christmas"
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-red-600 hover:bg-red-500 px-5 py-2.5 text-sm font-semibold text-white shadow-lg shadow-red-600/30 transition-all hover:scale-[1.02] active:scale-95"
            >
              <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 12h14M12 5l7 7-7 7" />
              </svg>
              <span>Explore holiday titles</span>
            </Link>

            <button
              type="button"
              onClick={handleShuffle}
              disabled={isShuffling || isLoading}
              aria-label="Shuffle holiday picks"
              title="Shuffle holiday picks"
              className="inline-flex items-center justify-center gap-2 rounded-xl border border-white/15 bg-white/10 hover:bg-white/15 px-4 py-2.5 text-sm font-semibold text-white backdrop-blur-sm transition-all hover:scale-[1.02] active:scale-95 disabled:opacity-50"
            >
              <svg
                className={`h-4 w-4 ${isShuffling ? 'animate-spin' : ''}`}
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2}
                  d="M4 4h4l4 6 4-6h4M4 20h4l4-6 4 6h4"
                />
              </svg>
              <span className="hidden sm:inline">Shuffle picks</span>
            </button>
          </div>

          {/* Holiday Picks Collection Pill Banner */}
          {collectionPreview.length > 0 && (
            <Link
              href="/search?q=christmas"
              className="group mt-5 flex w-full items-center gap-3 rounded-xl border border-white/10 bg-white/[0.04] p-2 pr-4 text-left transition hover:border-red-400/40 hover:bg-white/[0.08] sm:w-auto"
              aria-label={`Open all ${totalCount} holiday picks`}
            >
              <div className="relative flex h-14 w-20 shrink-0 items-center">
                {collectionPreview.map((item, index) => (
                  <img
                    key={item.id}
                    src={getImageUrl(item.poster_path, 'w154')}
                    alt=""
                    className="absolute h-14 w-10 rounded-md object-cover ring-1 ring-black/40 shadow-lg transition-transform duration-300 group-hover:[transform:rotate(var(--rh))_translateX(var(--xh))]"
                    style={
                      {
                        left: `${14 * index}px`,
                        zIndex: 3 - index,
                        transform: `rotate(${(index - 1) * 6}deg)`,
                        '--rh': `${(index - 1) * 10}deg`,
                        '--xh': `${(index - 1) * 4}px`,
                      } as React.CSSProperties
                    }
                    draggable={false}
                  />
                ))}
              </div>

              <div className="min-w-0">
                <div className="text-sm font-semibold text-white">Holiday Picks collection</div>
                <div className="text-xs text-emerald-100/70">
                  {totalCount}+ festive titles · tap to browse
                </div>
              </div>

              <svg
                className="h-4 w-4 shrink-0 text-emerald-200/60 transition group-hover:translate-x-0.5 group-hover:text-red-200 ml-auto"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
              </svg>
            </Link>
          )}
        </div>

        {/* Right Column: Hand-of-Cards Festive Fan Posters */}
        <div className="flex items-end justify-center pt-2 pb-2 md:justify-end md:pr-10 lg:pr-16">
          {displayedMovies.map((movie, index) => {
            const fan = FAN_CARDS[index] || { r: 0, y: 0, sx: 0 };
            const isHiddenOnMobile = index === 0;

            return (
              <Link
                key={movie.id}
                ref={(el) => {
                  cardRefs.current[index] = el;
                }}
                href={`/movie/${movie.id}`}
                className={`xmas-card group relative -mx-2.5 sm:-mx-3 w-24 sm:w-28 md:w-28 lg:w-32 shrink-0 overflow-hidden rounded-xl shadow-2xl shadow-black/80 ring-1 ring-white/15 transition duration-300 hover:z-20 block ${
                  isHiddenOnMobile ? 'hidden sm:block' : ''
                } ${isShuffling ? 'xmas-shuffling' : ''}`}
                style={
                  {
                    '--r': `${fan.r}deg`,
                    '--y': `${fan.y}px`,
                    '--sx': `${fan.sx}px`,
                    animationDelay: isShuffling ? `${index * 60}ms` : undefined,
                  } as React.CSSProperties
                }
                aria-label={movie.title}
                title={movie.title}
              >
                <img
                  src={getImageUrl(movie.poster_path, 'w342')}
                  alt={movie.title}
                  className="aspect-[2/3] w-full object-cover transition-transform duration-300 group-hover:scale-105"
                  draggable={false}
                  loading={index < 3 ? 'eager' : 'lazy'}
                />

                {/* Subtle festive rating / title tooltip badge on hover */}
                <div className="absolute inset-x-0 bottom-0 p-2 bg-gradient-to-t from-black/90 via-black/50 to-transparent opacity-0 group-hover:opacity-100 transition-opacity">
                  <p className="text-[11px] font-semibold text-white truncate text-center">
                    {movie.title}
                  </p>
                  {movie.vote_average > 0 && (
                    <p className="text-[10px] text-amber-300 text-center font-medium">
                      ★ {movie.vote_average.toFixed(1)}
                    </p>
                  )}
                </div>
              </Link>
            );
          })}
        </div>
      </div>
    </section>
  );
}

