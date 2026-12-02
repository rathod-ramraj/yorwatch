import {
  Movie,
  TVShow,
  MovieDetails,
  TVShowDetails,
  TMDBResponse,
  SearchResult,
  Genre,
  WatchProvidersResponse,
  Episode,
  SeasonDetails,
} from '@/types/tmdb';

const API_KEY = process.env.TMDB_API_KEY;
const BASE_URL = process.env.TMDB_BASE_URL || 'https://api.themoviedb.org/3';

async function fetchTMDB<T>(endpoint: string, params: Record<string, string> = {}): Promise<T> {
  const searchParams = new URLSearchParams({
    api_key: API_KEY!,
    ...params,
  });

  try {
    const response = await fetch(`${BASE_URL}${endpoint}?${searchParams}`, {
      next: { revalidate: 3600 },
    });

    if (!response.ok) {
      console.error(`TMDB API Error: ${response.status} for ${endpoint}`);
      return getFallbackForEndpoint<T>(endpoint);
    }

    return response.json();
  } catch (error) {
    console.error(`TMDB fetch failed for ${endpoint}:`, error);
    return getFallbackForEndpoint<T>(endpoint);
  }
}

function getFallbackForEndpoint<T>(endpoint: string): T {
  if (
    endpoint.includes('/trending/') ||
    endpoint.includes('/popular') ||
    endpoint.includes('/top_rated') ||
    endpoint.includes('/now_playing') ||
    endpoint.includes('/upcoming') ||
    endpoint.includes('/discover') ||
    endpoint.includes('/search') ||
    endpoint.includes('/recommendations') ||
    endpoint.includes('/similar')
  ) {
    return {
      page: 1,
      results: [],
      total_pages: 0,
      total_results: 0,
    } as unknown as T;
  }
  return {} as unknown as T;
}

export async function getTrending(
  mediaType: 'all' | 'movie' | 'tv' = 'all',
  timeWindow: 'day' | 'week' = 'day'
): Promise<TMDBResponse<Movie | TVShow>> {
  return fetchTMDB(`/trending/${mediaType}/${timeWindow}`);
}

export async function getPopularMovies(page: number = 1): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/movie/popular', { page: String(page) });
}

export async function getPopularTVShows(page: number = 1): Promise<TMDBResponse<TVShow>> {
  return fetchTMDB('/tv/popular', { page: String(page) });
}

export async function getTopRatedMovies(page: number = 1): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/movie/top_rated', { page: String(page) });
}

export async function getTopRatedTVShows(page: number = 1): Promise<TMDBResponse<TVShow>> {
  return fetchTMDB('/tv/top_rated', { page: String(page) });
}

export async function getNowPlayingMovies(page: number = 1): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/movie/now_playing', { page: String(page) });
}

export async function getUpcomingMovies(page: number = 1): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/movie/upcoming', { page: String(page) });
}

export async function getAiringTodayTVShows(page: number = 1): Promise<TMDBResponse<TVShow>> {
  return fetchTMDB('/tv/airing_today', { page: String(page) });
}

export async function getOnTheAirTVShows(page: number = 1): Promise<TMDBResponse<TVShow>> {
  return fetchTMDB('/tv/on_the_air', { page: String(page) });
}

export async function getMovieDetails(id: number): Promise<MovieDetails> {
  return fetchTMDB(`/movie/${id}`, { append_to_response: 'credits,similar,recommendations,release_dates,images' });
}

export async function getRecentOTTReleases(page: number = 1): Promise<TMDBResponse<Movie>> {
  const now = new Date();
  const lte = now.toISOString().split('T')[0];
  const gteDate = new Date(now.getTime() - 7 * 24 * 60 * 60 * 1000);
  const gte = gteDate.toISOString().split('T')[0];

  return fetchTMDB('/discover/movie', {
    with_release_type: '4',
    'release_date.gte': gte,
    'release_date.lte': lte,
    sort_by: 'popularity.desc',
    page: String(page),
  });
}

export async function getTVShowDetails(id: number): Promise<TVShowDetails> {
  return fetchTMDB(`/tv/${id}`, { append_to_response: 'credits,similar,recommendations,images' });
}

export function getPreferredLogoPath(
  images?: { logos?: Array<{ file_path: string; iso_639_1: string | null }> }
): string | null {
  const logos = images?.logos;
  if (!logos || logos.length === 0) return null;
  const englishLogo = logos.find((logo) => logo.iso_639_1 === 'en');
  return englishLogo?.file_path || logos[0]?.file_path || null;
}

export async function getTVSeasonDetails(
  id: number,
  seasonNumber: number
): Promise<SeasonDetails> {
  return fetchTMDB(`/tv/${id}/season/${seasonNumber}`);
}

export async function getWatchProviders(
  mediaType: 'movie' | 'tv',
  id: number
): Promise<WatchProvidersResponse> {
  return fetchTMDB(`/${mediaType}/${id}/watch/providers`);
}

export async function searchMulti(
  query: string,
  page: number = 1
): Promise<TMDBResponse<SearchResult>> {
  return fetchTMDB('/search/multi', { query, page: String(page) });
}

export async function searchMovies(
  query: string,
  page: number = 1
): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/search/movie', { query, page: String(page) });
}

export async function searchTVShows(
  query: string,
  page: number = 1
): Promise<TMDBResponse<TVShow>> {
  return fetchTMDB('/search/tv', { query, page: String(page) });
}

export async function getMovieGenres(): Promise<{ genres: Genre[] }> {
  return fetchTMDB('/genre/movie/list');
}

export async function getTVGenres(): Promise<{ genres: Genre[] }> {
  return fetchTMDB('/genre/tv/list');
}

export async function discoverMovies(
  params: Record<string, string> = {},
  page: number = 1
): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/discover/movie', { ...params, page: String(page) });
}

export async function discoverTVShows(
  params: Record<string, string> = {},
  page: number = 1
): Promise<TMDBResponse<TVShow>> {
  return fetchTMDB('/discover/tv', { ...params, page: String(page) });
}

export async function getHolidayMovies(page: number = 1): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/discover/movie', {
    with_keywords: '207317',
    sort_by: 'popularity.desc',
    page: String(page),
  });
}

export async function getMediaByLanguage(
  languageCode: string,
  page: number = 1
): Promise<TMDBResponse<Movie | TVShow>> {
  const [movies, tv] = await Promise.all([
    discoverMovies({ with_original_language: languageCode, sort_by: 'popularity.desc' }, page),
    discoverTVShows({ with_original_language: languageCode, sort_by: 'popularity.desc' }, page),
  ]);

  const combined = [
    ...(movies.results || []).map((m) => ({ ...m, media_type: 'movie' as const })),
    ...(tv.results || []).map((t) => ({ ...t, media_type: 'tv' as const })),
  ].sort((a, b) => (Number(b.popularity) || 0) - (Number(a.popularity) || 0));

  return {
    page,
    results: combined,
    total_pages: Math.max(movies.total_pages || 0, tv.total_pages || 0),
    total_results: (movies.total_results || 0) + (tv.total_results || 0),
  };
}

export async function getPersonDetails(id: number): Promise<PersonDetails> {
  return fetchTMDB(`/person/${id}`, { append_to_response: 'combined_credits,images' });
}

export async function getMoviesByCompany(
  companyId: number,
  page: number = 1
): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/discover/movie', { with_companies: String(companyId), page: String(page) });
}

export async function getTVByNetwork(
  networkId: number,
  page: number = 1
): Promise<TMDBResponse<TVShow>> {
  return fetchTMDB('/discover/tv', { with_networks: String(networkId), page: String(page) });
}

export async function getNetworkOrCompanyMedia(
  id: number,
  page: number = 1
): Promise<TMDBResponse<Movie | TVShow>> {
  const [moviesRes, tvRes] = await Promise.all([
    fetchTMDB<TMDBResponse<Movie>>('/discover/movie', {
      with_companies: String(id),
      page: String(page),
      sort_by: 'popularity.desc',
    }),
    fetchTMDB<TMDBResponse<TVShow>>('/discover/tv', {
      with_networks: String(id),
      page: String(page),
      sort_by: 'popularity.desc',
    }),
  ]);

  const movies = (moviesRes.results || []).map((m) => ({ ...m, media_type: 'movie' as const }));
  const tv = (tvRes.results || []).map((t) => ({ ...t, media_type: 'tv' as const }));

  const combined = [...movies, ...tv].sort(
    (a, b) => ((b as { popularity?: number }).popularity || 0) - ((a as { popularity?: number }).popularity || 0)
  );

  return {
    page,
    results: combined as Array<Movie | TVShow>,
    total_pages: Math.max(moviesRes.total_pages || 0, tvRes.total_pages || 0),
    total_results: (moviesRes.total_results || 0) + (tvRes.total_results || 0),
  };
}

export async function getMoviesByGenre(
  genreId: number,
  page: number = 1
): Promise<TMDBResponse<Movie>> {
  return fetchTMDB('/discover/movie', { with_genres: String(genreId), page: String(page) });
}

export async function getTVByGenre(
  genreId: number,
  page: number = 1
): Promise<TMDBResponse<TVShow>> {
  return fetchTMDB('/discover/tv', { with_genres: String(genreId), page: String(page) });
}

export type WsrvFormat = 1 | 2;

export interface ImageOptimizationOptions {
  size?: 'w500' | 'w780' | string;
  quality?: number;
  format?: WsrvFormat;
  highQuality?: boolean;
}

/**
 * Optimizes an image URL via wsrv.nl supporting both formats:
 * Format 1: https://wsrv.nl/?url=${encodeURIComponent(imageUrl)}&output=webp&q=65 (Default)
 * Format 2: https://wsrv.nl/?url=image.tmdb.org/t/p/w500/IMAGE_PATH.jpg&output=webp&q=74
 */
export function optimizeImageUrl(
  pathOrUrl: string | null | undefined,
  options: ImageOptimizationOptions = {}
): string {
  if (!pathOrUrl || typeof pathOrUrl !== 'string') {
    return '/placeholder.svg';
  }

  const rawPath = pathOrUrl.trim();
  if (!rawPath) {
    return '/placeholder.svg';
  }

  // Prevent double optimization if already routed through wsrv.nl
  if (rawPath.includes('wsrv.nl')) {
    return rawPath;
  }

  // Preserve local static assets and data/blob URLs
  if (
    rawPath.startsWith('/placeholder') ||
    rawPath.startsWith('/logo') ||
    rawPath.startsWith('/navbar') ||
    rawPath.startsWith('/intro') ||
    rawPath.startsWith('/_next') ||
    rawPath.startsWith('data:') ||
    rawPath.startsWith('blob:')
  ) {
    return rawPath;
  }

  // Determine size: support both w500 and w780 as well as custom sizes
  let size = options.size || 'w500';
  let cleanPath = rawPath;

  // Extract size and path if a full direct TMDB URL was provided
  const tmdbUrlMatch = rawPath.match(/(?:https?:)?\/\/image\.tmdb\.org\/t\/p\/([^/]+)(\/.+)/i);
  if (tmdbUrlMatch) {
    if (!options.size) {
      size = tmdbUrlMatch[1];
    }
    cleanPath = tmdbUrlMatch[2];
  }

  // Determine quality: default 65, allow 74 where higher image quality is preferred
  let quality = options.quality;
  if (quality === undefined) {
    if (options.highQuality || options.format === 2 || size === 'w780' || size === 'w1280' || size === 'original') {
      quality = 74;
    } else {
      quality = 65;
    }
  }

  const format: WsrvFormat = options.format || 1;

  // Format 2: https://wsrv.nl/?url=image.tmdb.org/t/p/w500/IMAGE_PATH.jpg&output=webp&q=74
  const isExternalHttp = rawPath.startsWith('http://') || rawPath.startsWith('https://');
  if (format === 2 && (!isExternalHttp || tmdbUrlMatch)) {
    const formattedPath = cleanPath.startsWith('/') ? cleanPath : `/${cleanPath}`;
    return `https://wsrv.nl/?url=image.tmdb.org/t/p/${size}${formattedPath}&output=webp&q=${quality}`;
  }

  // Format 1 (Default): https://wsrv.nl/?url=${encodeURIComponent(imageUrl)}&output=webp&q=65
  const fullImageUrl = isExternalHttp && !tmdbUrlMatch
    ? rawPath
    : `https://image.tmdb.org/t/p/${size}${cleanPath.startsWith('/') ? cleanPath : `/${cleanPath}`}`;

  return `https://wsrv.nl/?url=${encodeURIComponent(fullImageUrl)}&output=webp&q=${quality}`;
}

export function getImageUrl(
  path: string | null | undefined,
  sizeOrOptions: string | ImageOptimizationOptions = 'w500',
  extraOptions?: ImageOptimizationOptions
): string {
  if (typeof sizeOrOptions === 'string') {
    return optimizeImageUrl(path, { size: sizeOrOptions, ...extraOptions });
  }
  return optimizeImageUrl(path, sizeOrOptions);
}

export function getBackdropUrl(
  path: string | null | undefined,
  size: string = 'w780',
  options?: ImageOptimizationOptions
): string {
  return getImageUrl(path, size, { highQuality: true, quality: 74, ...options });
}

export interface PersonDetails {
  id: number;
  name: string;
  biography: string;
  birthday: string | null;
  deathday: string | null;
  place_of_birth: string | null;
  profile_path: string | null;
  known_for_department: string;
  popularity: number;
  images?: {
    profiles: { file_path: string; aspect_ratio: number }[];
  };
  combined_credits?: {
    cast: Array<{
      id: number;
      title?: string;
      name?: string;
      poster_path: string | null;
      character: string;
      media_type: 'movie' | 'tv';
      vote_average: number;
      release_date?: string;
      first_air_date?: string;
    }>;
  };
}

export const MOVIE_STUDIOS = [
  { id: 420, name: 'Marvel Studios', logo: '/hUzeosd33nzE5MCNsZxCGEKTXaQ.png', preserveColor: true },
  { id: 174, name: 'Warner Bros.', logo: '/zhD3hhtKB5qyv7ZeL4uLpNxgMVU.png', preserveColor: true },
  { id: 33, name: 'Universal Pictures', logo: '/8lvHyhjr8oUKOOy2dKXoALWKdp0.png', preserveColor: false },
  { id: 2, name: 'Walt Disney Pictures', logo: '/wdrCwmRnLFJhEoH8GSfymY85KHT.png', preserveColor: false },
  { id: 4, name: 'Paramount', logo: '/gz66EfNoYPqHTYI4q9UEN4CbHRc.png', preserveColor: false },
  { id: 7, name: 'DreamWorks', logo: '/vru2SssLX3FPhnKZGtYw00pVIS9.png', preserveColor: false },
  { id: 25, name: '20th Century Studios', logo: '/qZCc1lty5FzX30aOCVRBLzaVmcp.png', preserveColor: false },
  { id: 34, name: 'Sony Pictures', logo: '/GagSvqWlyPdkFHMfQ3pNq6ix9P.png', preserveColor: true },
  { id: 21, name: 'Metro-Goldwyn-Mayer', logo: '/usUnaYV6hQnlVAXP6r4HwrlLFPG.png', preserveColor: true },
  { id: 3, name: 'Pixar', logo: '/1TjvGVDMYsj6JBxOAkUHpPEwLf7.png', preserveColor: false },
  { id: 521, name: 'Lionsgate', logo: '/cisLn1YAUuptXVBa0xjq7ST9cH0.png', preserveColor: true },
  { id: 5, name: 'Columbia Pictures', logo: '/71BqEFAF4V3qjjMPCpLuyJFB9A.png', preserveColor: false },
  { id: 12, name: 'New Line Cinema', logo: '/iaYpEp3LQmb8AfAtmTvpqd4149c.png', preserveColor: false },
  { id: 9993, name: 'DC Studios', logo: '/2Tc1P3Ac8M479naPp1kYT3izLS5.png', preserveColor: true },
  { id: 923, name: 'Legendary Pictures', logo: '/5UQsZrfbfG2dYJbx8DxfoTr2Bvu.png', preserveColor: false },
  { id: 923, name: 'Lucasfilm', logo: '/o86DbpburjxrqAzEDhXZcyE8pDb.png', preserveColor: false },
];

export const TV_NETWORKS = [
  { id: 213, name: 'Netflix', logo: '/wwemzKWzjKYJFfCeiB57q3r4Bcm.png', preserveColor: true },
  { id: 2739, name: 'Disney+', logo: '/gJ8VX6JSu3ciXHuC2dDGAo2lvwM.png', preserveColor: false },
  { id: 49, name: 'HBO', logo: '/tuomPhY2UtuPTqqFnKMVHvSb724.png', preserveColor: false },
  { id: 1024, name: 'Amazon', logo: '/ifhbNuuVnlwYy5oXA5VIb2YR8AZ.png', preserveColor: true },
  { id: 2552, name: 'Apple TV+', logo: '/4KAy34EHvRM25Ih8wb82AuGU7zJ.png', preserveColor: false },
  { id: 67, name: 'Showtime', logo: '/Allse9kbjiP6ExaQrnSpIhkurEi.png', preserveColor: true },
  { id: 16, name: 'CBS', logo: '/nm8d7P7MJNiBLdgIzUK0gkuEA4r.png', preserveColor: false },
  { id: 6, name: 'NBC', logo: '/o3OedEP0f9mfZr33jz2BfXOUK5.png', preserveColor: true },
  { id: 19, name: 'FOX', logo: '/1DSpHrWyOORkL9N2QHX7Adt31mQ.png', preserveColor: false },
  { id: 2, name: 'ABC', logo: '/ndAvF4JLsliGreX87jAc9GdjmJY.png', preserveColor: false },
  { id: 3186, name: 'Hulu', logo: '/pqUTCleNUiTLAVlelGxUgWn1ELh.png', preserveColor: true },
  { id: 4, name: 'BBC One', logo: '/mVn7xESaTNmjBUyUtGNvDQd3CT1.png', preserveColor: false },
  { id: 1, name: 'Fuji TV', logo: '/yS5UJjsSdZXML0YikWTYYHLPKhQ.png', preserveColor: true },
  { id: 174, name: 'AMC', logo: '/pmvRmATOCaDykE6JrVoeYxlFHw3.png', preserveColor: true },
  { id: 318, name: 'Starz', logo: '/8GJjw3HHsAJYwIWKIPBPfqMxlEa.png', preserveColor: false },
  { id: 453, name: 'Hbo Max', logo: '/6mSHSquNpfLgDdv6VnOOvC5Uz2h.png', preserveColor: false },
];
