'use client';

import { useState, useEffect } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { motion } from 'framer-motion';
import { getImageUrl } from '@/lib/tmdb';
import type { CategoryItem } from '@/lib/categories-data';

interface CategoryCardProps {
  item: CategoryItem;
  priority?: boolean;
  fillWidth?: boolean;
  className?: string;
}

export function CategoryCard({ item, priority = false, fillWidth = false, className = '' }: CategoryCardProps) {
  const primaryPath = item.backdrop || item.fallbackBackdrop || '/vL5LR6WdxWPjLPFRLe133jXWsh5.jpg';
  const fallbackPath = item.fallbackBackdrop || '/vL5LR6WdxWPjLPFRLe133jXWsh5.jpg';

  const [currentSrc, setCurrentSrc] = useState<string>(getImageUrl(primaryPath, 'w780'));
  const fallbackUrl = getImageUrl(fallbackPath, 'w780');

  useEffect(() => {
    setCurrentSrc(getImageUrl(primaryPath, 'w780'));
  }, [primaryPath]);

  const handleImageError = () => {
    if (currentSrc !== fallbackUrl) {
      setCurrentSrc(fallbackUrl);
    }
  };

  return (
    <motion.div
      whileHover={{ y: -6, scale: 1.04, zIndex: 20 }}
      transition={{ duration: 0.25, ease: 'easeOut' }}
      className={`relative hover:z-20 ${fillWidth ? 'w-full' : 'shrink-0'}`}
      style={{ zIndex: 1 }}
    >
      <Link
        href={item.href}
        className={`group relative block overflow-hidden rounded-2xl border border-white/10 bg-zinc-900 shadow-xl transition-all duration-300 group-hover:border-primary/50 group-hover:shadow-2xl group-hover:shadow-primary/10 focus:outline-none focus-visible:ring-2 focus-visible:ring-primary ${
          fillWidth
            ? 'w-full h-40 sm:h-44 md:h-48'
            : 'w-64 sm:w-72 md:w-80 h-36 sm:h-40 md:h-44'
        } ${className}`}
        aria-label={item.name}
      >
        {/* Background Image with smooth zoom on hover */}
        <div className="absolute inset-0">
          <Image
            src={currentSrc}
            alt={item.name}
            fill
            sizes="(max-width: 640px) 256px, (max-width: 768px) 288px, 320px"
            className="object-cover transition-transform duration-500 ease-out group-hover:scale-110"
            priority={priority}
            onError={handleImageError}
          />
        </div>

        {/* Ambient Dark/Gradient Overlay */}
        <div className="absolute inset-0 bg-gradient-to-t from-black/95 via-black/55 to-black/20 transition-opacity duration-300 group-hover:via-black/45" />

        {/* Glow tint on hover */}
        <div className="absolute inset-0 opacity-0 transition-opacity duration-300 group-hover:opacity-100 bg-gradient-to-tr from-primary/20 via-transparent to-white/5 pointer-events-none" />

        {/* Top-Right Badge or Logo */}
        <div className="absolute top-3 right-3 z-10 flex items-center gap-1.5">
          {item.logo ? (
            <div className="relative h-6 w-16 sm:h-7 sm:w-20">
              <Image
                src={getImageUrl(item.logo, 'w185')}
                alt=""
                fill
                className={`object-contain ${
                  item.preserveColor
                    ? 'opacity-90 group-hover:opacity-100'
                    : 'filter brightness-0 invert opacity-75 group-hover:opacity-100'
                }`}
                sizes="80px"
              />
            </div>
          ) : item.badge ? (
            <span className="rounded-full border border-white/15 bg-black/60 px-2.5 py-0.5 text-[11px] font-medium text-white/80 backdrop-blur-md transition-colors group-hover:border-primary/40 group-hover:text-white">
              {item.badge}
            </span>
          ) : null}
        </div>

        {/* Bottom Content Area */}
        <div className="absolute inset-x-0 bottom-0 z-10 p-4 sm:p-5 flex flex-col justify-end">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-lg sm:text-xl md:text-2xl font-bold text-white tracking-wide drop-shadow-md transition-colors group-hover:text-white">
              {item.name}
            </h3>

            {/* Subtle Arrow on hover */}
            <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-white/10 text-white/70 opacity-0 transition-all duration-300 group-hover:opacity-100 group-hover:translate-x-1 group-hover:bg-primary group-hover:text-white">
              <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
              </svg>
            </span>
          </div>

          {item.subtitle && (
            <p className="mt-1 text-xs text-white/60 line-clamp-1 drop-shadow transition-colors group-hover:text-white/80">
              {item.subtitle}
            </p>
          )}
        </div>
      </Link>
    </motion.div>
  );
}
