import { ImageResponse } from 'next/og';
import { NextRequest } from 'next/server';
import { getTrending } from '@/lib/tmdb';
import { site_brand } from '../../../../../config.js';

export const runtime = 'edge';
export const revalidate = 21600; // refresh every 6 hours

interface MovieItem {
  id?: number | string;
  title?: string;
  name?: string;
  poster_path?: string | null;
}

const FALLBACK_POSTERS: MovieItem[] = [
  { title: 'Dune: Part Two', poster_path: '/3fZc7kZ09aZB0rtYBVK2hPojZec.jpg' },
  { title: 'Deadpool & Wolverine', poster_path: '/8cdWjvZQUExUUTzyp4t6EDMubfO.jpg' },
  { title: 'Spider-Man: Across the Spider-Verse', poster_path: '/8Vt6mWEReuy4Of61Lnj5Xj704m8.jpg' },
  { title: 'Oppenheimer', poster_path: '/8Gxv8gSFCU0XGDykEGv7zR1n2ua.jpg' },
  { title: 'The Dark Knight', poster_path: '/qJ2tW6WMUDux911r6m7haRef0WH.jpg' },
  { title: 'Forrest Gump', poster_path: '/arw2vcBveWOVZr6pxd9XTd1TdQa.jpg' },
  { title: 'Inception', poster_path: '/oYuLEt3zVCKq57qu2F8dT7NIa6f.jpg' },
  { title: 'Avatar', poster_path: '/kyeqWdyUXW608qlYkRqosgbbJyK.jpg' },
  { title: 'Interstellar', poster_path: '/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg' },
  { title: 'Gladiator II', poster_path: '/2cxhvwyEwRlysAmRH4iodkvo0z5.jpg' },
];

const DEFAULT_CARD_BG =
  'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIxNjAiIGhlaWdodD0iMjMyIiB2aWV3Qm94PSIwIDAgMTYwIDIzMiI+PHJlY3Qgd2lkdGg9IjE2MCIgaGVpZ2h0PSIyMzIiIGZpbGw9IiMxYTFhMWUiLz48cmVjdCB4PSIxNSIgeT0iMTUiIHdpZHRoPSIxMzAiIGhlaWdodD0iMjAyIiByeD0iOCIgZmlsbD0iIzI3MjcyYSIvPjwvc3ZnPg==';



function toBase64(buffer: ArrayBuffer): string {
  if (typeof Buffer !== 'undefined') {
    return Buffer.from(buffer).toString('base64');
  }
  const bytes = new Uint8Array(buffer);
  let binary = '';
  const len = bytes.byteLength;
  const chunkSize = 8192;
  for (let i = 0; i < len; i += chunkSize) {
    const chunk = bytes.subarray(i, Math.min(i + chunkSize, len));
    binary += String.fromCharCode.apply(null, chunk as unknown as number[]);
  }
  return btoa(binary);
}

export async function GET(request: NextRequest) {
  const cacheKey = new URL(request.url).toString();
  // @ts-ignore
  const cfCache = typeof caches !== 'undefined' && caches.default ? caches.default : null;
  if (cfCache) {
    try {
      const cached = await cfCache.match(cacheKey);
      if (cached && cached.headers.get('content-type') === 'image/png') {
        return cached;
      }
    } catch {
      // Proceed to generation
    }
  }

  const { searchParams } = new URL(request.url);
  const kind = searchParams.get('kind') || 'home';

  let movies: MovieItem[] = [];

  try {
    const data = await getTrending(kind === 'tv' ? 'tv' : 'all', 'day');
    if (data?.results?.length) {
      movies = (data.results as MovieItem[]).filter((m) => Boolean(m && m.poster_path));
    }
  } catch (error) {
    console.error('OG list fetch error, using curated fallback:', error);
  }

  // Ensure at least 10 posters are available to build the 4-row grid
  if (movies.length < 10) {
    let fbIndex = 0;
    while (movies.length < 10) {
      movies.push(FALLBACK_POSTERS[fbIndex % FALLBACK_POSTERS.length]);
      fbIndex++;
    }
  }

  const selectedPosters = movies.slice(0, 10);

  // Pre-fetch lightweight poster images and convert to base64 Data URIs
  const posterUris = await Promise.all(
    selectedPosters.map(async (movie) => {
      try {
        const cleanPath = movie.poster_path?.startsWith('/')
          ? movie.poster_path
          : `/${movie.poster_path}`;
        const url = `https://wsrv.nl/?url=${encodeURIComponent(`https://image.tmdb.org/t/p/w500${cleanPath}`)}&w=165&h=240&fit=cover&output=jpg&q=65`;
        const res = await fetch(url, { signal: AbortSignal.timeout(2500) });
        const cType = res.headers.get('content-type') || '';
        if (!res.ok || !cType.includes('image')) return DEFAULT_CARD_BG;
        const buf = await res.arrayBuffer();
        if (buf.byteLength < 500) return DEFAULT_CARD_BG;
        return `data:image/jpeg;base64,${toBase64(buf)}`;
      } catch {
        return DEFAULT_CARD_BG;
      }
    })
  );

  // 4 staggered rows creating ONE continuous rectangular poster wall
  const rows = [
    { items: [posterUris[0], posterUris[1], posterUris[2], posterUris[3]], offset: '0px' },
    { items: [posterUris[4], posterUris[5], posterUris[6], posterUris[7]], offset: '50px' },
    { items: [posterUris[8], posterUris[9], posterUris[0], posterUris[1]], offset: '-25px' },
    { items: [posterUris[2], posterUris[3], posterUris[4], posterUris[5]], offset: '30px' },
  ];

  try {
    const response = new ImageResponse(
      (
        <div
          style={{
            width: '1200px',
            height: '630px',
            display: 'flex',
            position: 'relative',
            backgroundColor: '#000000',
            color: '#ffffff',
            fontFamily:
              'system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif',
            overflow: 'hidden',
          }}
        >
          {/* Right Side: ONE Unified Tilted Rectangular Grid of Posters */}
          <div
            style={{
              display: 'flex',
              flexDirection: 'column',
              position: 'absolute',
              top: '-150px',
              left: '490px',
              gap: '14px',
              transform: 'rotate(-9deg)',
            }}
          >
            {rows.map((row, rIdx) => (
              <div
                key={`row-${rIdx}`}
                style={{
                  display: 'flex',
                  flexDirection: 'row',
                  gap: '14px',
                  marginLeft: row.offset,
                }}
              >
                {row.items.map((src, cIdx) => (
                  <div
                    key={`card-${rIdx}-${cIdx}`}
                    style={{
                      display: 'flex',
                      width: '160px',
                      height: '232px',
                      borderRadius: '10px',
                      border: '1px solid rgba(255, 255, 255, 0.12)',
                      backgroundColor: '#111113',
                      flexShrink: 0,
                    }}
                  >
                    <img
                      src={src}
                      alt="Movie"
                      width={160}
                      height={232}
                      style={{
                        width: '100%',
                        height: '100%',
                        objectFit: 'cover',
                        borderRadius: '9px',
                      }}
                    />
                  </div>
                ))}
              </div>
            ))}
          </div>

          {/* Strong black gradient fading from left toward collage */}
          <div
            style={{
              display: 'flex',
              position: 'absolute',
              top: 0,
              left: 0,
              width: '1200px',
              height: '630px',
              background:
                'linear-gradient(90deg, #000000 0%, #000000 42%, rgba(0, 0, 0, 0.95) 49%, rgba(0, 0, 0, 0.6) 62%, rgba(0, 0, 0, 0.12) 78%, rgba(0, 0, 0, 0) 100%)',
            }}
          />

          {/* Subtle edge vignette */}
          <div
            style={{
              display: 'flex',
              position: 'absolute',
              top: 0,
              left: 0,
              width: '1200px',
              height: '630px',
              background:
                'linear-gradient(180deg, rgba(0,0,0,0.65) 0%, transparent 20%, transparent 80%, rgba(0,0,0,0.65) 100%)',
            }}
          />

          {/* Left Side Typography Content (40-45% left side) */}
          <div
            style={{
              display: 'flex',
              flexDirection: 'column',
              justifyContent: 'center',
              width: '550px',
              height: '100%',
              paddingLeft: '76px',
              paddingRight: '20px',
            }}
          >
            {/* Large heading */}
            <div
              style={{
                display: 'flex',
                flexDirection: 'column',
                fontSize: '58px',
                fontWeight: 800,
                lineHeight: 1.1,
                letterSpacing: '-0.03em',
                color: '#ffffff',
              }}
            >
              <span style={{ display: 'flex', whiteSpace: 'nowrap' }}>Stream Movies</span>
              <span style={{ display: 'flex', whiteSpace: 'nowrap' }}>& TV Shows</span>
            </div>

            {/* Subtitle */}
            <div
              style={{
                display: 'flex',
                fontSize: '23px',
                fontWeight: 400,
                color: '#9ca3af',
                marginTop: '18px',
                lineHeight: 1.3,
              }}
            >
              Trending today on {site_brand}
            </div>

            {/* Small horizontal red accent line */}
            <div
              style={{
                width: '52px',
                height: '4px',
                backgroundColor: '#E50914',
                borderRadius: '2px',
                marginTop: '24px',
              }}
            />
          </div>
        </div>
      ),
      {
        width: 1200,
        height: 630,
      }
    );

    response.headers.set('content-type', 'image/png');
    response.headers.set(
      'cache-control',
      'public, max-age=14400, s-maxage=21600, stale-while-revalidate=86400'
    );

    if (cfCache) {
      try {
        await cfCache.put(cacheKey, response.clone());
      } catch {}
    }

    return response;
  } catch (renderError) {
    console.error('ImageResponse render error, using fallback:', renderError);

    // Reliable fallback
    const fallbackResponse = new ImageResponse(
      (
        <div
          style={{
            width: '1200px',
            height: '630px',
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'center',
            backgroundColor: '#080808',
            color: '#ffffff',
            paddingLeft: '80px',
            fontFamily: 'sans-serif',
          }}
        >
          <div
            style={{
              display: 'flex',
              fontSize: '60px',
              fontWeight: 800,
              letterSpacing: '-0.03em',
            }}
          >
            Stream Movies & TV Shows
          </div>
          <div
            style={{
              display: 'flex',
              fontSize: '24px',
              color: '#9ca3af',
              marginTop: '16px',
            }}
          >
            Trending today on {site_brand}
          </div>
          <div
            style={{
              width: '52px',
              height: '4px',
              backgroundColor: '#E50914',
              borderRadius: '2px',
              marginTop: '24px',
            }}
          />
        </div>
      ),
      {
        width: 1200,
        height: 630,
      }
    );

    fallbackResponse.headers.set('content-type', 'image/png');
    fallbackResponse.headers.set(
      'cache-control',
      'public, max-age=14400, s-maxage=21600, stale-while-revalidate=86400'
    );

    if (cfCache) {
      try {
        await cfCache.put(cacheKey, fallbackResponse.clone());
      } catch {}
    }

    return fallbackResponse;
  }
}
