import type { Metadata } from 'next';
import { site_brand, site_url } from '../../../../config.js';
import { AllCategoriesClient } from './AllCategoriesClient';
import { getDynamicCategories } from '@/lib/dynamic-categories';

export const dynamic = 'force-dynamic';

export const metadata: Metadata = {
  title: `All Categories - Studios, Languages & Genres | ${site_brand}`,
  description: `Browse all categories including studios, streaming providers, global languages, and movie/TV genres on ${site_brand}.`,
  alternates: {
    canonical: `${site_url}/categories/all`,
  },
  openGraph: {
    title: `All Categories - Studios, Languages & Genres | ${site_brand}`,
    description: `Browse all categories including studios, streaming providers, global languages, and movie/TV genres on ${site_brand}.`,
    url: `${site_url}/categories/all`,
    siteName: site_brand,
  },
};

export default async function AllCategoriesPage() {
  const dynamicData = await getDynamicCategories();

  return (
    <div className="min-h-screen pt-24 md:pt-28 pb-20">
      <div className="px-4 md:px-8 lg:px-12">
        <AllCategoriesClient initialData={dynamicData} />
      </div>
    </div>
  );
}

