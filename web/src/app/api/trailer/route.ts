import { NextResponse } from 'next/server';

const API_KEY = process.env.TMDB_API_KEY;
const BASE_URL = process.env.TMDB_BASE_URL || 'https://api.themoviedb.org/3';

export async function GET(request: Request) {
  const { searchParams } = new URL(request.url);
  const mediaType = searchParams.get('mediaType');
  const id = searchParams.get('id');

  if (!mediaType || !id) {
    return NextResponse.json({ error: 'Missing parameters' }, { status: 400 });
  }

  try {
    const response = await fetch(
      `${BASE_URL}/${mediaType}/${id}/videos?api_key=${API_KEY}`
    );

    if (!response.ok) {
      throw new Error('Failed to fetch videos');
    }

    const data = await response.json();
    const videos = data.results || [];

    // Filter for valid YouTube videos
    const youtubeVideos = videos.filter(
      (v: { site: string; key: string }) => v.site === 'YouTube' && v.key
    );

    if (youtubeVideos.length === 0) {
      return NextResponse.json({ error: 'No trailer found' }, { status: 404 });
    }

    // Rank videos to select highest resolution and most official trailer
    const scoredVideos = youtubeVideos.map((v: {
      key: string;
      name?: string;
      type?: string;
      size?: number;
      official?: boolean;
      iso_639_1?: string;
      published_at?: string;
    }) => {
      let score = 0;

      // 1. Resolution / Size (e.g. 2160, 1440, 1080, 720)
      const size = Number(v.size) || 0;
      score += size; // Higher resolution gets direct score boost

      // 2. Official release preference
      if (v.official) {
        score += 2000;
      }

      // 3. Video type priority: Trailer > Teaser > Clip > others
      if (v.type === 'Trailer') {
        score += 1500;
      } else if (v.type === 'Teaser') {
        score += 600;
      } else if (v.type === 'Clip') {
        score += 200;
      }

      // 4. Name keyword bonus for main / official / 4K / IMAX trailers
      const name = (v.name || '').toLowerCase();
      if (name.includes('official trailer') || name.includes('main trailer')) {
        score += 800;
      } else if (name.includes('final trailer')) {
        score += 600;
      } else if (name.includes('trailer')) {
        score += 400;
      }

      if (name.includes('4k') || name.includes('uhd') || name.includes('imax')) {
        score += 500;
      }

      // 5. English audio preference for universal preview
      if (v.iso_639_1 === 'en') {
        score += 150;
      }

      // 6. Recency bonus for newer official trailers
      if (v.published_at) {
        const pubDate = new Date(v.published_at).getTime();
        if (!isNaN(pubDate)) {
          // Normalize to a small bonus up to 100 points
          score += Math.min(100, Math.floor(pubDate / (1000 * 60 * 60 * 24 * 365)));
        }
      }

      return { video: v, score };
    });

    scoredVideos.sort((a: { score: number }, b: { score: number }) => b.score - a.score);
    const bestTrailer = scoredVideos[0].video;

    return NextResponse.json({
      key: bestTrailer.key,
      name: bestTrailer.name,
      type: bestTrailer.type,
      size: bestTrailer.size,
    });
  } catch (error) {
    console.error('Trailer fetch error:', error);
    return NextResponse.json({ error: 'Failed to fetch trailer' }, { status: 500 });
  }
}
