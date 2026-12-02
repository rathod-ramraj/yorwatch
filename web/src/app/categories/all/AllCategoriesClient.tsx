'use client';

import { useState, useMemo } from 'react';
import Link from 'next/link';
import { CategoryCard } from '@/components/ui/CategoryCard';
import {
  BROWSE_CATEGORIES,
  STUDIO_CATEGORIES,
  LANGUAGE_CATEGORIES,
  GENRE_CATEGORIES,
  CategoryItem,
} from '@/lib/categories-data';

type CategoryTab = 'all' | 'studios' | 'languages' | 'genres' | 'browse';

interface AllCategoriesClientProps {
  initialData?: {
    browseCategories: CategoryItem[];
    studioCategories: CategoryItem[];
    languageCategories: CategoryItem[];
    genreCategories: CategoryItem[];
  };
}

export function AllCategoriesClient({ initialData }: AllCategoriesClientProps = {}) {
  const [activeTab, setActiveTab] = useState<CategoryTab>('all');
  const [searchQuery, setSearchQuery] = useState('');

  const browseList = initialData?.browseCategories || BROWSE_CATEGORIES;
  const studioList = initialData?.studioCategories || STUDIO_CATEGORIES;
  const languageList = initialData?.languageCategories || LANGUAGE_CATEGORIES;
  const genreList = initialData?.genreCategories || GENRE_CATEGORIES;

  const allItems = useMemo(() => {
    return [
      ...studioList,
      ...languageList,
      ...genreList,
      ...browseList,
    ];
  }, [studioList, languageList, genreList, browseList]);

  const tabItems = useMemo(() => {
    switch (activeTab) {
      case 'studios':
        return studioList;
      case 'languages':
        return languageList;
      case 'genres':
        return genreList;
      case 'browse':
        return browseList;
      case 'all':
      default:
        return allItems;
    }
  }, [activeTab, allItems, studioList, languageList, genreList, browseList]);

  const filteredItems = useMemo(() => {
    if (!searchQuery.trim()) return tabItems;
    const query = searchQuery.toLowerCase().trim();
    return tabItems.filter(
      (item) =>
        item.name.toLowerCase().includes(query) ||
        item.subtitle?.toLowerCase().includes(query) ||
        item.badge?.toLowerCase().includes(query)
    );
  }, [tabItems, searchQuery]);

  const tabs: { id: CategoryTab; label: string; count: number }[] = [
    { id: 'all', label: 'All Categories', count: allItems.length },
    { id: 'studios', label: 'Studios & Networks', count: studioList.length },
    { id: 'languages', label: 'Languages', count: languageList.length },
    { id: 'genres', label: 'Genres', count: genreList.length },
    { id: 'browse', label: 'Browse', count: browseList.length },
  ];

  return (
    <div className="space-y-8">
      {/* Header & Breadcrumb */}
      <div className="space-y-4">
        <div className="flex items-center gap-2 text-sm text-white/50">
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
          <span className="text-white/80 font-medium">All Categories</span>
        </div>

        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
          <div>
            <h1 className="text-3xl md:text-4xl font-extrabold text-white tracking-tight">
              All Categories
            </h1>
            <p className="mt-1.5 text-sm md:text-base text-white/60">
              Browse the complete library of studios, languages, genres, and special feeds
            </p>
          </div>

          {/* Search Box */}
          <div className="relative w-full md:w-80">
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search all categories..."
              className="w-full h-10 pl-10 pr-9 rounded-xl border border-white/10 bg-white/5 text-sm text-white placeholder-white/40 backdrop-blur-sm transition-all focus:border-primary/50 focus:bg-white/10 focus:outline-none focus:ring-1 focus:ring-primary/50 select-text"
            />
            <svg
              className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-white/40"
              fill="none"
              stroke="currentColor"
              viewBox="0 0 24 24"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"
              />
            </svg>
            {searchQuery && (
              <button
                onClick={() => setSearchQuery('')}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-white/40 hover:text-white"
                aria-label="Clear search"
              >
                <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                </svg>
              </button>
            )}
          </div>
        </div>

        {/* Category Tabs */}
        <div className="flex items-center gap-2 overflow-x-auto pb-1 scrollbar-none">
          {tabs.map((tab) => {
            const isSelected = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                onClick={() => setActiveTab(tab.id)}
                className={`whitespace-nowrap px-4 py-2 rounded-xl text-xs sm:text-sm font-semibold transition-all ${
                  isSelected
                    ? 'bg-primary text-white shadow-lg shadow-primary/25'
                    : 'bg-white/5 text-white/60 hover:bg-white/10 hover:text-white border border-white/10'
                }`}
              >
                {tab.label}
                <span
                  className={`ml-1.5 text-xs ${
                    isSelected ? 'text-white/80' : 'text-white/40'
                  }`}
                >
                  ({tab.count})
                </span>
              </button>
            );
          })}
        </div>

        {/* Count indicator */}
        <div className="text-xs font-medium text-white/40">
          Showing {filteredItems.length} of {tabItems.length} {tabItems.length === 1 ? 'item' : 'items'}
        </div>
      </div>

      {/* Grid */}
      {filteredItems.length > 0 ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4 sm:gap-6 py-4">
          {filteredItems.map((item, index) => (
            <CategoryCard
              key={`${item.id}-${item.name}`}
              item={item}
              fillWidth
              priority={index < 8}
            />
          ))}
        </div>
      ) : (
        <div className="flex flex-col items-center justify-center py-20 text-center">
          <div className="h-12 w-12 rounded-full bg-white/5 flex items-center justify-center text-white/40 mb-3">
            <svg className="h-6 w-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M9.172 16.172a4 4 0 015.656 0M9 10h.01M15 10h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
              />
            </svg>
          </div>
          <p className="text-white/80 font-medium">No categories found</p>
          <p className="text-white/40 text-sm mt-1">
            No items matched &ldquo;{searchQuery}&rdquo;. Try another term or tab.
          </p>
          <button
            onClick={() => {
              setSearchQuery('');
              setActiveTab('all');
            }}
            className="mt-4 px-4 py-2 rounded-lg bg-primary/20 text-primary hover:bg-primary/30 text-sm font-medium transition-colors"
          >
            Reset Filters
          </button>
        </div>
      )}
    </div>
  );
}

