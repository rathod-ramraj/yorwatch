import type { Metadata } from 'next';
import { site_brand, site_url } from '../../../config.js';
import { CategoryRow } from '@/components/ui/CategoryRow';
import { getDynamicCategories } from '@/lib/dynamic-categories';

export const dynamic = 'force-dynamic';

export const metadata: Metadata = {
  title: `Categories - Studios, Languages, Genres & More | ${site_brand}`,
  description: `Browse movies and TV shows by studios, streaming networks, languages, and genres on ${site_brand}. Pick your lane and discover entertainment.`,
  alternates: {
    canonical: `${site_url}/categories`,
  },
  openGraph: {
    title: `Categories - Studios, Languages, Genres & More | ${site_brand}`,
    description: `Browse movies and TV shows by studios, streaming networks, languages, and genres on ${site_brand}.`,
    url: `${site_url}/categories`,
    siteName: site_brand,
  },
  twitter: {
    card: 'summary_large_image',
    title: `Categories - Studios, Languages, Genres & More | ${site_brand}`,
    description: `Browse movies and TV shows by studios, streaming networks, languages, and genres on ${site_brand}.`,
  },
};

export default async function CategoriesPage() {
  const {
    browseCategories,
    studioCategories,
    languageCategories,
    genreCategories,
  } = await getDynamicCategories();

  return (
    <div className="min-h-screen pt-24 md:pt-28 pb-20 space-y-10 md:space-y-12">
      {/* Page Header */}
      <div className="px-4 md:px-8 lg:px-12">
        <div className="relative max-w-4xl">
          {/* Subtle Ambient Glow */}
          <div className="pointer-events-none absolute -left-20 -top-20 h-64 w-64 rounded-full bg-primary/15 blur-3xl" />

          <div className="relative z-10 space-y-2">
            <h1 className="text-3xl md:text-5xl font-black text-white tracking-tight">
              Categories
            </h1>
            <p className="text-base md:text-lg text-white/60 font-medium">
              Studios, languages, genres and more — pick a lane.
            </p>
          </div>
        </div>
      </div>

      {/* Sections */}
      <div className="space-y-10 md:space-y-14">
        {/* 1. Browse */}
        <CategoryRow
          title="Browse"
          items={browseCategories}
          viewAllHref="/categories/all"
        />

        {/* 2. Studios */}
        <CategoryRow
          title="Studios"
          items={studioCategories}
          viewAllHref="/categories/all/studios"
        />

        {/* 3. Popular Languages */}
        <CategoryRow
          title="Popular Languages"
          items={languageCategories}
          viewAllHref="/categories/all/languages"
        />

        {/* 4. Popular Genres */}
        <CategoryRow
          title="Popular Genres"
          items={genreCategories}
          viewAllHref="/categories/all/genres"
        />
      </div>
    </div>
  );
}

