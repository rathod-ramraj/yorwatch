import type { Metadata } from 'next';
import { site_brand, site_url } from '../../../../../config.js';
import { CategoryGrid } from '@/components/ui/CategoryGrid';
import { getDynamicCategories } from '@/lib/dynamic-categories';

export const dynamic = 'force-dynamic';

export const metadata: Metadata = {
  title: `All Studios & Streaming Networks | ${site_brand}`,
  description: `Browse movies and series by Disney+, Netflix, Warner Bros, HBO Max, Paramount, Peacock, Marvel and all popular studios on ${site_brand}.`,
  alternates: {
    canonical: `${site_url}/categories/all/studios`,
  },
  openGraph: {
    title: `All Studios & Streaming Networks | ${site_brand}`,
    description: `Browse movies and series by Disney+, Netflix, Warner Bros, HBO Max, Paramount, Peacock, Marvel and all popular studios on ${site_brand}.`,
    url: `${site_url}/categories/all/studios`,
    siteName: site_brand,
  },
};

export default async function AllStudiosPage() {
  const { studioCategories } = await getDynamicCategories();

  return (
    <div className="min-h-screen pt-24 md:pt-28 pb-20">
      <div className="px-4 md:px-8 lg:px-12">
        <CategoryGrid
          title="Studios & Networks"
          subtitle="Explore blockbusters and series produced by top studios and streaming providers"
          items={studioCategories}
          searchPlaceholder="Search studios (e.g., Netflix, Disney+, Marvel)..."
        />
      </div>
    </div>
  );
}
