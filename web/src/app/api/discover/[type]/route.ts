import { NextRequest, NextResponse } from 'next/server';

const API_KEY = process.env.TMDB_API_KEY;
const BASE_URL = process.env.TMDB_BASE_URL || 'https://api.themoviedb.org/3';

export async function GET(
  request: NextRequest,
  { params }: { params: { type: string } }
) {
  const searchParams = request.nextUrl.searchParams;
  const page = searchParams.get('page') || '1';
  const genre = searchParams.get('genre');
  const language = searchParams.get('language') || searchParams.get('with_original_language');
  const company = searchParams.get('company');
  const network = searchParams.get('network');
  const sort = searchParams.get('sort') || 'popularity.desc';

  const idParam = network || company;
  const reqType = params.type;

  try {
    if (reqType === 'all' || (idParam && reqType !== 'movie' && reqType !== 'tv')) {
      const [moviesRes, tvRes] = await Promise.all([
        fetch(
          `${BASE_URL}/discover/movie?api_key=${API_KEY}&page=${page}&sort_by=${sort}${
            idParam ? `&with_companies=${idParam}` : ''
          }${genre ? `&with_genres=${genre}` : ''}${
            language ? `&with_original_language=${language}` : ''
          }`
        ).then((r) => r.json()),
        fetch(
          `${BASE_URL}/discover/tv?api_key=${API_KEY}&page=${page}&sort_by=${sort}${
            idParam ? `&with_networks=${idParam}` : ''
          }${genre ? `&with_genres=${genre}` : ''}${
            language ? `&with_original_language=${language}` : ''
          }`
        ).then((r) => r.json()),
      ]);

      const movies = (moviesRes.results || []).map((item: Record<string, unknown>) => ({
        ...item,
        media_type: 'movie',
      }));

      const tv = (tvRes.results || []).map((item: Record<string, unknown>) => ({
        ...item,
        media_type: 'tv',
      }));

      const combined = [...movies, ...tv].sort(
        (a, b) => (Number(b.popularity) || 0) - (Number(a.popularity) || 0)
      );

      return NextResponse.json({
        results: combined,
        total_pages: Math.max(moviesRes.total_pages || 0, tvRes.total_pages || 0),
        total_results: (moviesRes.total_results || 0) + (tvRes.total_results || 0),
        page: Number(page),
      });
    }

    const mediaType = reqType === 'tv' ? 'tv' : 'movie';
    const queryParams = new URLSearchParams({
      api_key: API_KEY!,
      page,
      sort_by: sort,
    });

    if (genre) {
      queryParams.set('with_genres', genre);
    }

    if (language) {
      queryParams.set('with_original_language', language);
    }

    const keywords = searchParams.get('keywords') || searchParams.get('with_keywords');
    if (keywords) {
      queryParams.set('with_keywords', keywords);
    }

    if (idParam) {
      if (mediaType === 'movie') {
        queryParams.set('with_companies', idParam);
      } else {
        queryParams.set('with_networks', idParam);
      }
    }

    const response = await fetch(
      `${BASE_URL}/discover/${mediaType}?${queryParams.toString()}`
    );

    if (!response.ok) {
      throw new Error('TMDB API Error');
    }

    const data = await response.json();

    const results = (data.results || []).map((item: Record<string, unknown>) => ({
      ...item,
      media_type: mediaType,
    }));

    return NextResponse.json({
      results,
      total_pages: data.total_pages || 0,
      total_results: data.total_results || 0,
      page: data.page || 1,
    });
  } catch {
    return NextResponse.json({ results: [], total_pages: 0 }, { status: 500 });
  }
}
