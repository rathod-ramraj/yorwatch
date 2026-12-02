import { MetadataRoute } from 'next';
import {
  getTrending,
  getPopularMovies,
  getPopularTVShows,
  getTopRatedMovies,
  getTopRatedTVShows,
  getNowPlayingMovies,
  getOnTheAirTVShows,
  MOVIE_STUDIOS,
  TV_NETWORKS,
} from '@/lib/tmdb';
import { site_url } from '../../config.js';

export const revalidate = 3600; // Revalidate sitemap every hour

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const baseUrl = site_url;
  const now = new Date();

  // Static core routes
  const staticRoutes: MetadataRoute.Sitemap = [
    {
      url: baseUrl,
      lastModified: now,
      changeFrequency: 'daily',
      priority: 1.0,
    },
    {
      url: `${baseUrl}/movie`,
      lastModified: now,
      changeFrequency: 'daily',
      priority: 0.9,
    },
    {
      url: `${baseUrl}/tv`,
      lastModified: now,
      changeFrequency: 'daily',
      priority: 0.9,
    },
    {
      url: `${baseUrl}/categories`,
      lastModified: now,
      changeFrequency: 'daily',
      priority: 0.9,
    },
    {
      url: `${baseUrl}/categories/all`,
      lastModified: now,
      changeFrequency: 'weekly',
      priority: 0.8,
    },
    {
      url: `${baseUrl}/categories/all/studios`,
      lastModified: now,
      changeFrequency: 'weekly',
      priority: 0.8,
    },
    {
      url: `${baseUrl}/categories/all/languages`,
      lastModified: now,
      changeFrequency: 'weekly',
      priority: 0.8,
    },
    {
      url: `${baseUrl}/categories/all/genres`,
      lastModified: now,
      changeFrequency: 'weekly',
      priority: 0.8,
    },
  ];

  // Language routes
  const languageCodes = [
    'hi', 'te', 'ta', 'ml', 'kn', 'en', 'ja', 'ko', 'es', 'fr', 'de', 'it', 'zh', 'tr', 'th', 'pt',
  ];
  const languageRoutes: MetadataRoute.Sitemap = languageCodes.map((code) => ({
    url: `${baseUrl}/language/${code}`,
    lastModified: now,
    changeFrequency: 'weekly',
    priority: 0.7,
  }));

  // Movie genres
  const movieGenreIds = [
    28, 12, 16, 35, 80, 99, 18, 10751, 14, 36, 27, 10402, 9648, 10749, 878, 10770, 53, 10752, 37,
  ];
  const movieGenreRoutes: MetadataRoute.Sitemap = movieGenreIds.map((id) => ({
    url: `${baseUrl}/genre/${id}`,
    lastModified: now,
    changeFrequency: 'weekly',
    priority: 0.7,
  }));

  // TV genres
  const tvGenreIds = [
    10759, 16, 35, 80, 99, 18, 10751, 10762, 9648, 10763, 10764, 10765, 10766, 10767, 10768, 37,
  ];
  const tvGenreRoutes: MetadataRoute.Sitemap = tvGenreIds.map((id) => ({
    url: `${baseUrl}/tv/genre/${id}`,
    lastModified: now,
    changeFrequency: 'weekly',
    priority: 0.7,
  }));

  // Studio routes
  const studioRoutes: MetadataRoute.Sitemap = MOVIE_STUDIOS.map((s) => ({
    url: `${baseUrl}/studio/${s.id}`,
    lastModified: now,
    changeFrequency: 'weekly',
    priority: 0.6,
  }));

  // Network routes
  const networkRoutes: MetadataRoute.Sitemap = TV_NETWORKS.map((n) => ({
    url: `${baseUrl}/network/${n.id}`,
    lastModified: now,
    changeFrequency: 'weekly',
    priority: 0.6,
  }));

  // Trending, Popular, Top Rated Movies and TV Shows for deep Google discovery
  let mediaRoutes: MetadataRoute.Sitemap = [];
  try {
    const [
      trendingMovies,
      trendingTV,
      popularMovies1,
      popularMovies2,
      popularMovies3,
      popularTV1,
      popularTV2,
      popularTV3,
      topMovies,
      topTV,
      nowPlaying,
      onTheAir,
    ] = await Promise.all([
      getTrending('movie', 'day').catch(() => ({ results: [] })),
      getTrending('tv', 'day').catch(() => ({ results: [] })),
      getPopularMovies(1).catch(() => ({ results: [] })),
      getPopularMovies(2).catch(() => ({ results: [] })),
      getPopularMovies(3).catch(() => ({ results: [] })),
      getPopularTVShows(1).catch(() => ({ results: [] })),
      getPopularTVShows(2).catch(() => ({ results: [] })),
      getPopularTVShows(3).catch(() => ({ results: [] })),
      getTopRatedMovies(1).catch(() => ({ results: [] })),
      getTopRatedTVShows(1).catch(() => ({ results: [] })),
      getNowPlayingMovies(1).catch(() => ({ results: [] })),
      getOnTheAirTVShows(1).catch(() => ({ results: [] })),
    ]);

    const movieItems = [
      ...(trendingMovies.results || []),
      ...(popularMovies1.results || []),
      ...(popularMovies2.results || []),
      ...(popularMovies3.results || []),
      ...(topMovies.results || []),
      ...(nowPlaying.results || []),
    ];
    const uniqueMovies = Array.from(
      new Map(movieItems.filter((m: { id?: number }) => m && m.id).map((m: { id: number }) => [m.id, m])).values()
    );

    const movieUrls: MetadataRoute.Sitemap = uniqueMovies.slice(0, 250).map((m: any) => ({
      url: `${baseUrl}/movie/${m.id}`,
      lastModified: now,
      changeFrequency: 'daily',
      priority: 0.8,
    }));

    const tvItems = [
      ...(trendingTV.results || []),
      ...(popularTV1.results || []),
      ...(popularTV2.results || []),
      ...(popularTV3.results || []),
      ...(topTV.results || []),
      ...(onTheAir.results || []),
    ];
    const uniqueTV = Array.from(
      new Map(tvItems.filter((t: { id?: number }) => t && t.id).map((t: { id: number }) => [t.id, t])).values()
    );

    const tvUrls: MetadataRoute.Sitemap = uniqueTV.slice(0, 250).map((t: any) => ({
      url: `${baseUrl}/tv/${t.id}`,
      lastModified: now,
      changeFrequency: 'daily',
      priority: 0.8,
    }));

    mediaRoutes = [...movieUrls, ...tvUrls];
  } catch (error) {
    console.error('Error generating dynamic sitemap media routes:', error);
  }

  return [
    ...staticRoutes,
    ...languageRoutes,
    ...movieGenreRoutes,
    ...tvGenreRoutes,
    ...studioRoutes,
    ...networkRoutes,
    ...mediaRoutes,
  ];
}
