import {
  getTrending,
  getPopularMovies,
  getPopularTVShows,
  getTopRatedMovies,
  getNowPlayingMovies,
} from './tmdb';
import {
  BROWSE_CATEGORIES,
  STUDIO_CATEGORIES,
  LANGUAGE_CATEGORIES,
  GENRE_CATEGORIES,
  CategoryItem,
} from './categories-data';

export interface DynamicCategoriesResult {
  browseCategories: CategoryItem[];
  studioCategories: CategoryItem[];
  languageCategories: CategoryItem[];
  genreCategories: CategoryItem[];
}

export async function getDynamicCategories(): Promise<DynamicCategoriesResult> {
  try {
    const [
      trendingAll,
      popularMovies,
      popularTV,
      topRatedMovies,
      nowPlayingMovies,
    ] = await Promise.all([
      getTrending('all', 'week').catch(() => ({ results: [] })),
      getPopularMovies(1).catch(() => ({ results: [] })),
      getPopularTVShows(1).catch(() => ({ results: [] })),
      getTopRatedMovies(1).catch(() => ({ results: [] })),
      getNowPlayingMovies(1).catch(() => ({ results: [] })),
    ]);

    // Build unified pool of items with valid backdrops
    const pool = [
      ...(trendingAll.results || []),
      ...(popularMovies.results || []),
      ...(popularTV.results || []),
      ...(nowPlayingMovies.results || []),
      ...(topRatedMovies.results || []),
    ].filter((item) => Boolean(item && item.backdrop_path));

    // Deduplication tracker so no two categories display identical backdrops
    const usedBackdrops = new Set<string>();

    // Reserve studio static backdrops first so dynamic titles do not conflict
    STUDIO_CATEGORIES.forEach((s) => {
      if (s.backdrop) usedBackdrops.add(s.backdrop);
    });

    const pickUnused = (candidates: Array<{ backdrop_path?: string | null } | undefined>): string | null => {
      for (const item of candidates) {
        if (item?.backdrop_path && !usedBackdrops.has(item.backdrop_path)) {
          usedBackdrops.add(item.backdrop_path);
          return item.backdrop_path;
        }
      }
      return null;
    };

    // Resolve dynamic backdrops for Browse categories
    const updatedBrowse = BROWSE_CATEGORIES.map((item) => {
      let dynamicBackdrop = item.backdrop;

      if (item.id === 'trending') {
        const picked = pickUnused(trendingAll.results || []);
        if (picked) dynamicBackdrop = picked;
      } else if (item.id === 'popular') {
        const picked = pickUnused(popularMovies.results || []);
        if (picked) dynamicBackdrop = picked;
      } else if (item.id === 'top-rated') {
        const picked = pickUnused(topRatedMovies.results || []);
        if (picked) dynamicBackdrop = picked;
      } else if (item.id === 'latest') {
        const picked = pickUnused(nowPlayingMovies.results || []);
        if (picked) dynamicBackdrop = picked;
      } else if (item.id === 'famous') {
        const picked = pickUnused(popularMovies.results?.slice(1) || []);
        if (picked) dynamicBackdrop = picked;
      } else if (item.id === 'anime') {
        const picked = pickUnused(pool.filter((m) => m.genre_ids?.includes(16)));
        if (picked) dynamicBackdrop = picked;
      } else if (item.id === 'tv') {
        const picked = pickUnused(popularTV.results || []);
        if (picked) dynamicBackdrop = picked;
      }

      usedBackdrops.add(dynamicBackdrop);

      return {
        ...item,
        backdrop: dynamicBackdrop,
        fallbackBackdrop: item.fallbackBackdrop || item.backdrop,
      };
    });

    // Resolve dynamic backdrops for Genres based on current trending/popular titles in each genre
    const updatedGenres = GENRE_CATEGORIES.map((genre) => {
      const genreId = typeof genre.id === 'number' ? genre.id : parseInt(String(genre.id), 10);
      const matches = pool.filter((m) => m.genre_ids?.includes(genreId));
      const picked = pickUnused(matches) || genre.backdrop;
      usedBackdrops.add(picked);

      return {
        ...genre,
        backdrop: picked,
        fallbackBackdrop: genre.fallbackBackdrop || genre.backdrop,
      };
    });

    // Resolve dynamic backdrops for Languages based on current top titles
    const updatedLanguages = LANGUAGE_CATEGORIES.map((lang) => {
      const code = String(lang.id).toLowerCase();
      const matches = pool.filter(
        (m) => m.original_language?.toLowerCase() === code
      );
      const picked = pickUnused(matches) || lang.backdrop;
      usedBackdrops.add(picked);

      return {
        ...lang,
        backdrop: picked,
        fallbackBackdrop: lang.fallbackBackdrop || lang.backdrop,
      };
    });

    // Ensure studios have fallbackBackdrop configured
    const updatedStudios = STUDIO_CATEGORIES.map((studio) => ({
      ...studio,
      fallbackBackdrop: studio.fallbackBackdrop || studio.backdrop,
    }));

    return {
      browseCategories: updatedBrowse,
      studioCategories: updatedStudios,
      languageCategories: updatedLanguages,
      genreCategories: updatedGenres,
    };
  } catch (error) {
    console.error('Error fetching dynamic categories data:', error);
    return {
      browseCategories: BROWSE_CATEGORIES,
      studioCategories: STUDIO_CATEGORIES,
      languageCategories: LANGUAGE_CATEGORIES,
      genreCategories: GENRE_CATEGORIES,
    };
  }
}

