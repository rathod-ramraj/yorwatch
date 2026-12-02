import { Suspense } from 'react';
import type { Metadata } from 'next';
import { site_brand, site_url } from '../../../config.js';
import {
  HeroCarousel,
  HeroSkeleton,
  MediaRow,
  MediaRowSkeleton,
  StudioRow,
  TVTop10Carousel,
  Top10Skeleton,
  ContinueWatching,
} from '@/components/ui';
import {
  getTrending,
  getPopularTVShows,
  getTopRatedTVShows,
  getAiringTodayTVShows,
  getOnTheAirTVShows,
  discoverTVShows,
  TV_NETWORKS,
} from '@/lib/tmdb';

export const revalidate = 3600;

export const metadata: Metadata = {
  title: `${site_brand} TV Shows - Watch Series & Web Series Online`,
  description: `Stream popular TV shows, trending web series, and top-rated episodes on ${site_brand}. Discover television series across comedy, drama, sci-fi, and crime.`,
  alternates: {
    canonical: `${site_url}/tv`,
  },
  openGraph: {
    title: `${site_brand} TV Shows - Watch Series & Web Series Online`,
    description: `Stream popular TV shows, trending web series, and top-rated episodes on ${site_brand}.`,
    url: `${site_url}/tv`,
    images: [
      {
        url: `${site_url}/api/og/list?kind=tv`,
        width: 1200,
        height: 630,
        type: 'image/png',
        alt: `${site_brand} TV Shows`,
      },
    ],
  },
  twitter: {
    card: 'summary_large_image',
    title: `${site_brand} TV Shows - Watch Series & Web Series Online`,
    description: `Stream popular TV shows, trending web series, and top-rated episodes on ${site_brand}.`,
    images: [`${site_url}/api/og/list?kind=tv`],
  },
};

async function HeroSection() {
  const trending = await getTrending('tv', 'day');
  return (
    <HeroCarousel
      items={trending.results.slice(0, 5).map((item) => ({
        ...item,
        title: 'title' in item ? item.title : undefined,
        name: 'name' in item ? item.name : undefined,
        media_type: 'tv',
      }))}
    />
  );
}

async function AiringTodaySection() {
  const shows = await getAiringTodayTVShows();
  return (
    <MediaRow
      title="Airing Today"
      items={shows.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
        has_new_episode: true,
      }))}
    />
  );
}

async function OnTheAirSection() {
  const shows = await getOnTheAirTVShows();
  return (
    <MediaRow
      title="On The Air"
      items={shows.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
        has_new_episode: true,
      }))}
    />
  );
}

async function PopularTVSection() {
  const shows = await getPopularTVShows();
  return (
    <MediaRow
      title="Popular TV Shows"
      items={shows.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
    />
  );
}

async function TopRatedSection() {
  const shows = await getTopRatedTVShows();
  return (
    <MediaRow
      title="Top Rated TV Shows"
      items={shows.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
    />
  );
}

async function DramaSection() {
  const shows = await discoverTVShows({ with_genres: '18' });
  return (
    <MediaRow
      title="Drama Series"
      items={shows.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv/genre/18"
    />
  );
}

async function ComedySection() {
  const shows = await discoverTVShows({ with_genres: '35' });
  return (
    <MediaRow
      title="Comedy Series"
      items={shows.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv/genre/35"
    />
  );
}

async function CrimeSection() {
  const shows = await discoverTVShows({ with_genres: '80' });
  return (
    <MediaRow
      title="Crime Series"
      items={shows.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv/genre/80"
    />
  );
}

async function SciFiFantasySection() {
  const shows = await discoverTVShows({ with_genres: '10765' });
  return (
    <MediaRow
      title="Sci-Fi & Fantasy"
      items={shows.results.map((show) => ({
        ...show,
        media_type: 'tv' as const,
      }))}
      href="/tv/genre/10765"
    />
  );
}

export default function TVShowsPage() {
  return (
    <div className="min-h-screen bg-black">
      <h1 className="sr-only">{site_brand} TV Shows - Watch Series and Web Series Online</h1>
      <Suspense fallback={<HeroSkeleton />}>
        <HeroSection />
      </Suspense>

      {/* Continue Watching - appears if user has watched content */}
      <ContinueWatching />

      <div className="relative z-10 space-y-8 pt-8 pb-16">
        <Suspense fallback={<Top10Skeleton />}>
          <TVTop10Carousel />
        </Suspense>

        <Suspense fallback={<MediaRowSkeleton />}>
          <AiringTodaySection />
        </Suspense>

        <StudioRow title="Networks" studios={TV_NETWORKS} type="tv" />

        <Suspense fallback={<MediaRowSkeleton />}>
          <DramaSection />
        </Suspense>

        <Suspense fallback={<MediaRowSkeleton />}>
          <PopularTVSection />
        </Suspense>

        <Suspense fallback={<MediaRowSkeleton />}>
          <OnTheAirSection />
        </Suspense>

        <Suspense fallback={<MediaRowSkeleton />}>
          <SciFiFantasySection />
        </Suspense>

        <Suspense fallback={<MediaRowSkeleton />}>
          <TopRatedSection />
        </Suspense>

        <Suspense fallback={<MediaRowSkeleton />}>
          <ComedySection />
        </Suspense>

        <Suspense fallback={<MediaRowSkeleton />}>
          <CrimeSection />
        </Suspense>
      </div>
    </div>
  );
}
