import type { Metadata } from 'next';
import { site_brand, site_url } from '../../../../../config.js';
import { CategoryGrid } from '@/components/ui/CategoryGrid';
import { getDynamicCategories } from '@/lib/dynamic-categories';

export const dynamic = 'force-dynamic';

export const metadata: Metadata = {
  title: `Popular Movie & TV Genres | ${site_brand}`,
  description: `Discover titles by genre: Action, Adventure, Comedy, Crime, Drama, Horror, Romance, Sci-Fi, Thriller and more on ${site_brand}.`,
  alternates: {
    canonical: `${site_url}/categories/all/genres`,
  },
  openGraph: {
    title: `Popular Movie & TV Genres | ${site_brand}`,
    description: `Discover titles by genre: Action, Adventure, Comedy, Crime, Drama, Horror, Romance, Sci-Fi, Thriller and more on ${site_brand}.`,
    url: `${site_url}/categories/all/genres`,
    siteName: site_brand,
  },
};

export default async function AllGenresPage() {
  const { genreCategories } = await getDynamicCategories();

  return (
    <div className="min-h-screen pt-24 md:pt-28 pb-20">
      <div className="px-4 md:px-8 lg:px-12">
        <CategoryGrid
          title="Popular Genres"
          subtitle="Explore all movie and TV genres across every theme and mood"
          items={genreCategories}
          searchPlaceholder="Search genres (e.g., Action, Sci-Fi, Horror)..."
        />
      </div>
    </div>
  );
}
