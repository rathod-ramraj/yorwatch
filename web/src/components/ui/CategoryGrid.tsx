'use client';

import { useState, useMemo } from 'react';
import Link from 'next/link';
import { CategoryCard } from './CategoryCard';
import type { CategoryItem } from '@/lib/categories-data';

interface CategoryGridProps {
  title: string;
  subtitle?: string;
  items: CategoryItem[];
  searchPlaceholder?: string;
  backHref?: string;
  backLabel?: string;
}

export function CategoryGrid({
  title,
  subtitle,
  items,
  searchPlaceholder = 'Search categories...',
  backHref = '/categories',
  backLabel = 'Categories',
}: CategoryGridProps) {
  const [searchQuery, setSearchQuery] = useState('');

  const filteredItems = useMemo(() => {
    if (!searchQuery.trim()) return items;
    const query = searchQuery.toLowerCase().trim();
    return items.filter(
      (item) =>
        item.name.toLowerCase().includes(query) ||
        item.subtitle?.toLowerCase().includes(query) ||
        item.badge?.toLowerCase().includes(query)
    );
  }, [items, searchQuery]);

  return (
    <div className="space-y-8">
      {/* Top Header & Breadcrumb */}
      <div className="space-y-4">
        <div className="flex items-center gap-2 text-sm text-white/50">
          <Link
            href={backHref}
            className="inline-flex items-center gap-1.5 transition-colors hover:text-white"
          >
            <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 19l-7-7 7-7" />
            </svg>
            <span>{backLabel}</span>
          </Link>
          <span>/</span>
          <span className="text-white/80 font-medium">{title}</span>
        </div>

        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
          <div>
            <h1 className="text-3xl md:text-4xl font-extrabold text-white tracking-tight">
              {title}
            </h1>
            {subtitle && (
              <p className="mt-1.5 text-sm md:text-base text-white/60">
                {subtitle}
              </p>
            )}
          </div>

          {/* Search Box */}
          <div className="relative w-full md:w-72">
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder={searchPlaceholder}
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

        {/* Count indicator */}
        <div className="text-xs font-medium text-white/40">
          Showing {filteredItems.length} of {items.length} {items.length === 1 ? 'item' : 'items'}
        </div>
      </div>

      {/* Grid of Cards */}
      {filteredItems.length > 0 ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4 sm:gap-6 py-4">
          {filteredItems.map((item, index) => (
            <CategoryCard
              key={item.id}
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
            No items matched &ldquo;{searchQuery}&rdquo;. Try another term.
          </p>
          <button
            onClick={() => setSearchQuery('')}
            className="mt-4 px-4 py-2 rounded-lg bg-primary/20 text-primary hover:bg-primary/30 text-sm font-medium transition-colors"
          >
            Clear Search
          </button>
        </div>
      )}
    </div>
  );
}

