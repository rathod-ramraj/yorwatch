import { Metadata } from 'next';
import Link from 'next/link';
import { InfiniteScrollWrapper } from './infinite-scroll-wrapper';
import { getMediaByLanguage } from '@/lib/tmdb';
import { site_brand, site_url } from '../../../../config.js';

interface LanguagePageProps {
  params: { code: string };
}

const LANGUAGE_NAMES: Record<string, { name: string; native?: string }> = {
  hi: { name: 'Hindi', native: 'हिन्दी' },
  te: { name: 'Telugu', native: 'తెలుగు' },
  ta: { name: 'Tamil', native: 'தமிழ்' },
  ml: { name: 'Malayalam', native: 'മലയാളം' },
  kn: { name: 'Kannada', native: 'ಕನ್ನಡ' },
  en: { name: 'English' },
  ja: { name: 'Japanese', native: '日本語' },
  ko: { name: 'Korean', native: '한국어' },
  es: { name: 'Spanish', native: 'Español' },
  fr: { name: 'French', native: 'Français' },
  de: { name: 'German', native: 'Deutsch' },
  it: { name: 'Italian', native: 'Italiano' },
  zh: { name: 'Chinese', native: '中文' },
  tr: { name: 'Turkish', native: 'Türkçe' },
  th: { name: 'Thai', native: 'ไทย' },
  pt: { name: 'Portuguese', native: 'Português' },
  ru: { name: 'Russian', native: 'Русский' },
  ar: { name: 'Arabic', native: 'العربية' },
  id: { name: 'Indonesian', native: 'Bahasa Indonesia' },
};

export async function generateMetadata({ params }: LanguagePageProps): Promise<Metadata> {
  const code = params.code.toLowerCase();
  const lang = LANGUAGE_NAMES[code];
  const langName = lang?.name || code.toUpperCase();
  const title = `${langName} Movies & TV Shows - Watch on ${site_brand}`;
  const description = `Stream the best ${langName} movies and TV shows online on ${site_brand}. Discover trending, popular, and top-rated ${langName} cinema.`;

  return {
    title,
    description,
    keywords: [
      `${langName} movies`,
      `${langName} shows`,
      `watch ${langName.toLowerCase()} movies`,
      `stream ${langName.toLowerCase()} movies`,
      `${site_brand} ${langName.toLowerCase()}`,
      site_brand,
    ],
    alternates: {
      canonical: `${site_url}/language/${code}`,
    },
    openGraph: {
      title,
      description,
      url: `${site_url}/language/${code}`,
      siteName: site_brand,
    },
  };
}

export default async function LanguagePage({ params }: LanguagePageProps) {
  const code = params.code.toLowerCase();
  const lang = LANGUAGE_NAMES[code];
  const langName = lang?.name || code.toUpperCase();
  const initialData = await getMediaByLanguage(code, 1);

  return (
    <div className="min-h-screen pt-24 md:pt-28 pb-16">
      <div className="px-4 md:px-8 lg:px-12">
        {/* Breadcrumb */}
        <div className="flex items-center gap-2 text-sm text-white/50 mb-4">
          <Link
            href="/categories"
            className="inline-flex items-center gap-1.5 transition-colors hover:text-white"
          >
            <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 19l-7-7 7-7" />
            </svg>
            <span>Categories</span>
          </Link>
          <span>/</span>
          <Link
            href="/categories/all/languages"
            className="transition-colors hover:text-white"
          >
            Languages
          </Link>
          <span>/</span>
          <span className="text-white/80 font-medium">{langName}</span>
        </div>

        {/* Title */}
        <div className="mb-8">
          <h1 className="text-3xl md:text-4xl font-extrabold text-white tracking-tight flex items-baseline gap-3">
            <span>{langName} Movies & TV Shows</span>
            {lang?.native && (
              <span className="text-lg md:text-xl text-primary font-semibold">
                ({lang.native})
              </span>
            )}
          </h1>
          <p className="mt-1 text-sm md:text-base text-white/60">
            Stream popular, top-rated, and latest releases in {langName}
          </p>
        </div>

        <InfiniteScrollWrapper
          initialItems={initialData.results.map((item) => ({
            ...item,
            media_type: ('media_type' in item ? (item as any).media_type : ('title' in item ? 'movie' : 'tv')) as 'movie' | 'tv',
          }))}
          languageCode={code}
        />
      </div>
    </div>
  );
}
