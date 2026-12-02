import { Metadata } from 'next';
import { InfiniteScrollWrapper } from './infinite-scroll-wrapper';
import { getNetworkOrCompanyMedia, TV_NETWORKS } from '@/lib/tmdb';
import { site_brand, site_url } from '../../../../config.js';

interface NetworkPageProps {
  params: { id: string };
}

export async function generateMetadata({ params }: NetworkPageProps): Promise<Metadata> {
  const networkId = parseInt(params.id, 10);
  const network = TV_NETWORKS.find((n) => n.id === networkId);
  const networkName = network?.name || 'Network';
  const title = `${networkName} TV Shows & Movies - Watch on ${site_brand}`;
  const description = `Stream TV shows, movies, and series from ${networkName} online on ${site_brand}. Discover trending original content and popular releases.`;

  return {
    title,
    description,
    keywords: [
      `${networkName} shows`,
      `${networkName} movies`,
      `${networkName} series`,
      `${networkName} streaming`,
      `${site_brand} ${networkName}`,
      site_brand,
    ],
    alternates: {
      canonical: `${site_url}/network/${params.id}`,
    },
    openGraph: {
      title,
      description,
      url: `${site_url}/network/${params.id}`,
      siteName: site_brand,
    },
  };
}

export default async function NetworkPage({ params }: NetworkPageProps) {
  const networkId = parseInt(params.id, 10);
  const network = TV_NETWORKS.find((n) => n.id === networkId);
  const networkName = network?.name || 'Network';
  const initialData = await getNetworkOrCompanyMedia(networkId, 1);

  return (
    <div className="min-h-screen pt-24 md:pt-28 pb-16">
      <div className="px-4 md:px-8 lg:px-12">
        <h1 className="text-3xl md:text-4xl font-bold text-white mb-8">
          {networkName} Movies & TV Shows
        </h1>

        <InfiniteScrollWrapper
          initialItems={initialData.results.map((item) => ({
            ...item,
            media_type: ('media_type' in item ? item.media_type : ('title' in item ? 'movie' : 'tv')) as 'movie' | 'tv',
          }))}
          networkId={networkId}
        />
      </div>
    </div>
  );
}
