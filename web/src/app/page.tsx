import { Suspense } from 'react';
import type { Metadata } from 'next';
import { site_brand, site_url } from '../../config.js';
import {
  HeroCarousel,
  HeroSkeleton,
  MediaRow,
  MediaRowSkeleton,
  StudioRow,
  MovieTop10Carousel,
  TVTop10Carousel,
  Top10Skeleton,
  ContinueWatching,
  PersonalizedRecommendations,
  ChristmasFestiveSection,
} from '@/components/ui';
import { SplashProvider } from '@/components/layout/SplashProvider';
import {
  getTrending,
  getPopularMovies,
  getTopRatedMovies,
  getNowPlayingMovies,
  getUpcomingMovies,
  getPopularTVShows,
  getTopRatedTVShows,
  getAiringTodayTVShows,
  getOnTheAirTVShows,
  discoverMovies,
  discoverTVShows,
  getHolidayMovies,
  MOVIE_STUDIOS,
  TV_NETWORKS,
} from '@/lib/tmdb';

export const revalidate = 3600;

export const metadata: Metadata = {
  title: `${site_brand} - Watch Movies, TV Shows & Web Series Online`,
  description: `Discover and watch trending movies, popular TV shows, and top-rated web series on ${site_brand}. Your ultimate streaming platform for online movies and series.`,
  alternates: {
    canonical: site_url,
  },
  openGraph: {
    title: `${site_brand} - Watch Movies, TV Shows & Web Series Online`,
    description: `Discover and watch trending movies, popular TV shows, and top-rated web series on ${site_brand}. Your ultimate streaming platform for online movies and series.`,
    url: site_url,
    siteName: site_brand,
    locale: 'en_US',
    type: 'website',
    images: [
      {
        url: `${site_url}/api/og/list?kind=home`,
        width: 1200,
        height: 630,
        type: 'image/png',
        alt: `${site_brand} - Trending Movies and TV Shows`,
      },
    ],
  },
  twitter: {
    card: 'summary_large_image',
    title: `${site_brand} - Watch Movies, TV Shows & Web Series Online`,
    description: `Discover and watch trending movies, popular TV shows, and top-rated web series on ${site_brand}.`,
    images: [`${site_url}/api/og/list?kind=home`],
  },
};

async function HeroSection() {
  const trending = await getTrending('all', 'day');
  return (
    <HeroCarousel
      adaptiveGradient
      items={trending.results.slice(0, 5).map((item) => ({
        ...item,
        title: 'title' in item ? item.title : undefined,
        name: 'name' in item ? item.name : undefined,
        media_type: ('media_type' in item ? item.media_type : ('title' in item ? 'movie' : 'tv')) as 'movie' | 'tv',
      }))}
    />
  );
}

async function FestiveHolidaySection() {
  try {
    const res = await getHolidayMovies(1);
    const movies = (res?.results || []).filter((m) => m.poster_path);
    return (
      <ChristmasFestiveSection
        initialMovies={movies}
        totalCount={res?.total_results || 3000}
      />
    );
  } catch {
    return <ChristmasFestiveSection />;
  }
}

async function TrendingSection() {
  const trending = await getTrending('all', 'day');
  return (
    <MediaRow
      title="Trending Now"
      items={trending.results.map((item) => ({
        ...item,
        media_type: ('media_type' in item ? item.media_type : ('title' in item ? 'movie' : 'tv')) as 'movie' | 'tv',
      }))}
    />
  );
}

async function PopularMoviesSection() {
  const movies = await getPopularMovies();
  return (
    <MediaRow
      title="Popular Movies"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/movie"
    />
  );
}

async function NowPlayingMoviesSection() {
  const movies = await getNowPlayingMovies();
  return (
    <MediaRow
      title="Now Playing Movies"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/movie"
    />
  );
}

async function TopRatedMoviesSection() {
  const movies = await getTopRatedMovies();
  return (
    <MediaRow
      title="Top Rated Movies"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/movie"
    />
  );
}

async function UpcomingMoviesSection() {
  const movies = await getUpcomingMovies();
  return (
    <MediaRow
      title="Coming Soon to Theaters"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/movie"
    />
  );
}

async function PopularTVShowsSection() {
  const tv = await getPopularTVShows();
  return (
    <MediaRow
      title="Popular TV Shows"
      items={tv.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv"
    />
  );
}

async function AiringTodayTVSection() {
  const tv = await getAiringTodayTVShows();
  return (
    <MediaRow
      title="Airing Today"
      items={tv.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
        has_new_episode: true,
      }))}
      href="/tv"
    />
  );
}

async function OnTheAirTVSection() {
  const tv = await getOnTheAirTVShows();
  return (
    <MediaRow
      title="On The Air Series"
      items={tv.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
        has_new_episode: true,
      }))}
      href="/tv"
    />
  );
}

async function TopRatedTVShowsSection() {
  const tv = await getTopRatedTVShows();
  return (
    <MediaRow
      title="Top Rated TV Shows"
      items={tv.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv"
    />
  );
}

async function ActionMoviesSection() {
  const movies = await discoverMovies({ with_genres: '28' });
  return (
    <MediaRow
      title="Action & Adventure Movies"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/genre/28"
    />
  );
}

async function ComedyMoviesSection() {
  const movies = await discoverMovies({ with_genres: '35' });
  return (
    <MediaRow
      title="Comedy Movies"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/genre/35"
    />
  );
}

async function DramaMoviesSection() {
  const movies = await discoverMovies({ with_genres: '18' });
  return (
    <MediaRow
      title="Drama Movies"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/genre/18"
    />
  );
}

async function SciFiMoviesSection() {
  const movies = await discoverMovies({ with_genres: '878' });
  return (
    <MediaRow
      title="Sci-Fi Movies"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/genre/878"
    />
  );
}

async function HorrorMoviesSection() {
  const movies = await discoverMovies({ with_genres: '27' });
  return (
    <MediaRow
      title="Horror Movies"
      items={movies.results.map((movie) => ({
        ...movie,
        media_type: 'movie' as const,
      }))}
      href="/genre/27"
    />
  );
}

async function ComedyTVSection() {
  const tv = await discoverTVShows({ with_genres: '35' });
  return (
    <MediaRow
      title="Comedy TV Shows"
      items={tv.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv/genre/35"
    />
  );
}

async function DramaTVSection() {
  const tv = await discoverTVShows({ with_genres: '18' });
  return (
    <MediaRow
      title="Drama TV Shows"
      items={tv.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv/genre/18"
    />
  );
}

async function CrimeTVSection() {
  const tv = await discoverTVShows({ with_genres: '80' });
  return (
    <MediaRow
      title="Crime TV Shows"
      items={tv.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv/genre/80"
    />
  );
}

async function SciFiTVSection() {
  const tv = await discoverTVShows({ with_genres: '10765' });
  return (
    <MediaRow
      title="Sci-Fi & Fantasy TV Shows"
      items={tv.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv/genre/10765"
    />
  );
}

export default function HomePage() {
  return (
    <SplashProvider>
      <div className="min-h-screen bg-black">
        <h1 className="sr-only">{site_brand} - Watch Movies, TV Shows and Web Series Online</h1>

        {/* Hero Banner (Trending Movies & TV Shows) */}
        <Suspense fallback={<HeroSkeleton />}>
          <HeroSection />
        </Suspense>

        {/* Christmas / Holiday Festive Section */}
        <div className="relative z-10 pt-4 sm:pt-6">
          <Suspense fallback={null}>
            <FestiveHolidaySection />
          </Suspense>
        </div>

        {/* Continue Watching Section */}
        <ContinueWatching />

        {/* Dynamic Personalized Recommendations */}
        <PersonalizedRecommendations />

        <div className="relative z-10 space-y-8 pt-6 pb-16">
          {/* 1. Trending Now */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <TrendingSection />
          </Suspense>

          {/* 2. Popular Movies */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <PopularMoviesSection />
          </Suspense>

          {/* 3. Top 10 Movies Today */}
          <Suspense fallback={<Top10Skeleton />}>
            <MovieTop10Carousel />
          </Suspense>

          {/* 4. Top Rated Movies */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <TopRatedMoviesSection />
          </Suspense>

          {/* 5. Popular TV Shows */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <PopularTVShowsSection />
          </Suspense>

          {/* 6. Top 10 TV Shows Today */}
          <Suspense fallback={<Top10Skeleton />}>
            <TVTop10Carousel />
          </Suspense>

          {/* 7. Top Rated TV Shows */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <TopRatedTVShowsSection />
          </Suspense>

          {/* Studio & Network Rows */}
          <StudioRow title="Movie Studios" studios={MOVIE_STUDIOS} type="movie" />
          <StudioRow title="TV Networks" studios={TV_NETWORKS} type="tv" />

          {/* 8. Action & Adventure Movies */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <ActionMoviesSection />
          </Suspense>

          {/* 9. Comedy Movies */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <ComedyMoviesSection />
          </Suspense>

          {/* 10. Drama Movies */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <DramaMoviesSection />
          </Suspense>

          {/* 11. Sci-Fi Movies */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <SciFiMoviesSection />
          </Suspense>

          {/* 12. Horror Movies */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <HorrorMoviesSection />
          </Suspense>

          {/* 13. Comedy TV Shows */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <ComedyTVSection />
          </Suspense>

          {/* 14. Drama TV Shows */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <DramaTVSection />
          </Suspense>

          {/* 15. Crime TV Shows */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <CrimeTVSection />
          </Suspense>

          {/* 16. Sci-Fi & Fantasy TV Shows */}
          <Suspense fallback={<MediaRowSkeleton />}>
            <SciFiTVSection />
          </Suspense>
        </div>
      </div>
    </SplashProvider>
  );
}
