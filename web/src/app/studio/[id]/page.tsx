import { Metadata } from 'next';
import { InfiniteScrollWrapper } from './infinite-scroll-wrapper';
import { getNetworkOrCompanyMedia, MOVIE_STUDIOS } from '@/lib/tmdb';
import { site_brand, site_url } from '../../../../config.js';

interface StudioPageProps {
  params: { id: string };
}

export async function generateMetadata({ params }: StudioPageProps): Promise<Metadata> {
  const studioId = parseInt(params.id, 10);
  const studio = MOVIE_STUDIOS.find((s) => s.id === studioId);
  const studioName = studio?.name || 'Studio';
  const title = `${studioName} Movies & TV Shows - Watch on ${site_brand}`;
  const description = `Stream top movies and TV shows from ${studioName} online on ${site_brand}. Watch latest blockbusters and series in HD.`;

  return {
    title,
    description,
    keywords: [
      `${studioName} movies`,
      `${studioName} shows`,
      `${studioName} streaming`,
      `${site_brand} ${studioName}`,
      site_brand,
    ],
    alternates: {
      canonical: `${site_url}/studio/${params.id}`,
    },
    openGraph: {
      title,
      description,
      url: `${site_url}/studio/${params.id}`,
      siteName: site_brand,
    },
  };
}

export default async function StudioPage({ params }: StudioPageProps) {
  const studioId = parseInt(params.id, 10);
  const studio = MOVIE_STUDIOS.find((s) => s.id === studioId);
  const studioName = studio?.name || 'Studio';
  const initialData = await getNetworkOrCompanyMedia(studioId, 1);

  return (
    <div className="min-h-screen pt-24 md:pt-28 pb-16">
      <div className="px-4 md:px-8 lg:px-12">
        <h1 className="text-3xl md:text-4xl font-bold text-white mb-8">
          {studioName} Movies & TV Shows
        </h1>

        <InfiniteScrollWrapper
          initialItems={initialData.results.map((item) => ({
            ...item,
            media_type: ('media_type' in item ? item.media_type : ('title' in item ? 'movie' : 'tv')) as 'movie' | 'tv',
          }))}
          studioId={studioId}
        />
      </div>
    </div>
  );
}
