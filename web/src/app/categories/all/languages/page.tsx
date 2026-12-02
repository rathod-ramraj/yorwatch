import type { Metadata } from 'next';
import { site_brand, site_url } from '../../../../../config.js';
import { CategoryGrid } from '@/components/ui/CategoryGrid';
import { getDynamicCategories } from '@/lib/dynamic-categories';

export const dynamic = 'force-dynamic';

export const metadata: Metadata = {
  title: `Popular Languages - Movies & TV Shows | ${site_brand}`,
  description: `Stream movies and TV series across popular languages: English, Hindi, Telugu, Tamil, Malayalam, Kannada, Japanese, Korean, Spanish and more on ${site_brand}.`,
  alternates: {
    canonical: `${site_url}/categories/all/languages`,
  },
  openGraph: {
    title: `Popular Languages - Movies & TV Shows | ${site_brand}`,
    description: `Stream movies and TV series across popular languages: English, Hindi, Telugu, Tamil, Malayalam, Kannada, Japanese, Korean, Spanish and more on ${site_brand}.`,
    url: `${site_url}/categories/all/languages`,
    siteName: site_brand,
  },
};

export default async function AllLanguagesPage() {
  const { languageCategories } = await getDynamicCategories();

  return (
    <div className="min-h-screen pt-24 md:pt-28 pb-20">
      <div className="px-4 md:px-8 lg:px-12">
        <CategoryGrid
          title="Popular Languages"
          subtitle="Explore cinema and shows in Indian regional and global languages"
          items={languageCategories}
          searchPlaceholder="Search languages (e.g., Hindi, Telugu, Korean)..."
        />
      </div>
    </div>
  );
}
