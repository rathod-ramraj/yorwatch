'use client';

import { useRef, useState, useEffect } from 'react';
import Link from 'next/link';
import { CategoryCard } from './CategoryCard';
import type { CategoryItem } from '@/lib/categories-data';

interface CategoryRowProps {
  title: string;
  items: CategoryItem[];
  viewAllHref?: string;
  viewAllLabel?: string;
}

export function CategoryRow({
  title,
  items,
  viewAllHref,
  viewAllLabel = 'View all',
}: CategoryRowProps) {
  const scrollRef = useRef<HTMLDivElement>(null);
  const [canScrollLeft, setCanScrollLeft] = useState(false);
  const [canScrollRight, setCanScrollRight] = useState(true);

  const checkScroll = () => {
    if (!scrollRef.current) return;
    const { scrollLeft, scrollWidth, clientWidth } = scrollRef.current;
    setCanScrollLeft(scrollLeft > 10);
    setCanScrollRight(scrollLeft < scrollWidth - clientWidth - 10);
  };

  useEffect(() => {
    checkScroll();
    window.addEventListener('resize', checkScroll);
    return () => window.removeEventListener('resize', checkScroll);
  }, [items]);

  const scroll = (direction: 'left' | 'right') => {
    if (scrollRef.current) {
      const scrollAmount = direction === 'left' ? -500 : 500;
      scrollRef.current.scrollBy({ left: scrollAmount, behavior: 'smooth' });
    }
  };

  return (
    <section className="relative group/section space-y-2">
      {/* Header */}
      <div className="flex items-center justify-between px-4 md:px-8 lg:px-12">
        <h2 className="text-xl md:text-2xl font-bold text-white tracking-tight">
          {title}
        </h2>

        {viewAllHref && (
          <Link
            href={viewAllHref}
            className="group flex items-center gap-1.5 text-sm font-semibold text-white/60 transition-colors hover:text-primary"
            aria-label={`${viewAllLabel} ${title}`}
          >
            <span>{viewAllLabel}</span>
            <svg
              className="h-4 w-4 transition-transform duration-200 group-hover:translate-x-1"
              fill="none"
              stroke="currentColor"
              viewBox="0 0 24 24"
            >
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
            </svg>
          </Link>
        )}
      </div>

      {/* Row with Scroll Controls */}
      <div className="relative">
        {/* Left Scroll Button */}
        {canScrollLeft && (
          <button
            onClick={() => scroll('left')}
            className="absolute left-0 top-0 bottom-0 z-30 hidden md:flex w-16 items-center justify-start pl-4 bg-gradient-to-r from-black/90 via-black/50 to-transparent transition-opacity"
            aria-label="Scroll left"
          >
            <div className="flex h-10 w-10 items-center justify-center rounded-full bg-zinc-900/90 border border-white/20 text-white shadow-xl transition-transform hover:scale-110 hover:bg-zinc-800">
              <svg className="h-5 w-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 19l-7-7 7-7" />
              </svg>
            </div>
          </button>
        )}

        {/* Right Scroll Button */}
        {canScrollRight && (
          <button
            onClick={() => scroll('right')}
            className="absolute right-0 top-0 bottom-0 z-30 hidden md:flex w-16 items-center justify-end pr-4 bg-gradient-to-l from-black/90 via-black/50 to-transparent transition-opacity"
            aria-label="Scroll right"
          >
            <div className="flex h-10 w-10 items-center justify-center rounded-full bg-zinc-900/90 border border-white/20 text-white shadow-xl transition-transform hover:scale-110 hover:bg-zinc-800">
              <svg className="h-5 w-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
              </svg>
            </div>
          </button>
        )}

        {/* Horizontally Scrollable Cards Container */}
        <div
          ref={scrollRef}
          onScroll={checkScroll}
          className="flex gap-4 sm:gap-5 overflow-x-auto scrollbar-hide px-4 md:px-8 lg:px-12 pt-5 pb-5 sm:pt-6 sm:pb-6 scroll-smooth"
          style={{ scrollbarWidth: 'none', msOverflowStyle: 'none' }}
        >
          {items.map((item, index) => (
            <CategoryCard key={`${item.id}-${index}`} item={item} priority={index < 4} />
          ))}
        </div>
      </div>
    </section>
  );
}

