'use client';

import { useState, useEffect, useCallback } from 'react';
import { MediaRow, MediaRowSkeleton } from './MediaRow';
import { site_name } from '../../../config.js';
import { MediaItem } from '@/types/tmdb';

const CONTINUE_WATCHING_KEY = `${site_name}-continuewatching`;

interface WatchItem {
  id: number;
  type: 'movie' | 'tv' | string;
  title: string;
  poster?: string | null;
  backdrop?: string | null;
  timestamp?: number;
  progress?: number;
  currentTime?: number;
  duration?: number;
  season?: number;
  episode?: number;
  server?: string;
  serverLabel?: string;
  completed?: boolean;
  servers?: Record<string, any>;
}

interface PersonalRowData {
  id: string;
  title: string;
  items: MediaItem[];
}

export interface PersonalizedRecommendationsProps {
  currentTitle?: {
    id: number;
    type: 'movie' | 'tv';
    title: string;
  };
}

export function PersonalizedRecommendations({ currentTitle }: PersonalizedRecommendationsProps = {}) {
  const [row, setRow] = useState<PersonalRowData | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const analyzeAndRecommend = useCallback(async (fullHistory: WatchItem[]) => {
    if (!Array.isArray(fullHistory) || fullHistory.length === 0) {
      setRow(null);
      setIsLoading(false);
      return;
    }

    setIsLoading(true);

    // 1. Full Watch History Exclusion: Never recommend titles the user has already watched
    const watchedIds = new Set<number>(
      fullHistory.map((w) => w.id).filter(Boolean)
    );
    if (currentTitle?.id) {
      watchedIds.add(currentTitle.id);
    }

    // 2. Select representative titles from full history
    // Prioritize recent titles + high-engagement titles (re-watched or high progress)
    const uniqueHistoryMap = new Map<number, WatchItem & { frequency: number }>();
    fullHistory.forEach((item) => {
      if (!item?.id) return;
      const existing = uniqueHistoryMap.get(item.id);
      if (existing) {
        existing.frequency += 1;
        if ((item.progress || 0) > (existing.progress || 0)) {
          existing.progress = item.progress;
        }
      } else {
        uniqueHistoryMap.set(item.id, { ...item, frequency: 1 });
      }
    });

    const uniqueHistoryList = Array.from(uniqueHistoryMap.values());

    // Sample up to 8 diverse titles to keep network requests performant while honoring the full history
    const sampleItems = uniqueHistoryList.slice(0, 8);

    try {
      // 3. Parallel extraction of signals (recommendations, similar, and title details)
      const detailsPromises = sampleItems.map(async (item, index) => {
        const type = (item.type === 'tv' ? 'tv' : 'movie') as 'movie' | 'tv';
        // Recency decay: newest titles have higher influence, tempered by watch frequency, completion and server engagement
        const recencyDecay = Math.pow(0.88, index);
        const isFinished = item.completed || (item.progress || 0) >= 85;
        const isAbandoned = !item.completed && (item.progress || 0) < 5;
        const progressBonus = isFinished ? 1.45 : isAbandoned ? 0.6 : (item.progress || 0) > 40 ? 1.2 : 1.0;
        const multiServerBonus = item.servers && Object.keys(item.servers).length > 1 ? 1.2 : 1.0;
        const frequencyMultiplier = Math.min(item.frequency || 1, 3);
        const weight = recencyDecay * progressBonus * multiServerBonus * frequencyMultiplier;

        const [recRes, simRes, detailsRes] = await Promise.allSettled([
          fetch(`/api/more-like-this?id=${item.id}&type=${type}&source=recommendations`).then((r) => r.json()),
          fetch(`/api/more-like-this?id=${item.id}&type=${type}&source=similar`).then((r) => r.json()),
          fetch(`/api/details?id=${item.id}&type=${type}`).then((r) => r.json()),
        ]);

        return {
          item,
          weight,
          type,
          recommendations: recRes.status === 'fulfilled' && Array.isArray(recRes.value?.results) ? recRes.value.results : [],
          similar: simRes.status === 'fulfilled' && Array.isArray(simRes.value?.results) ? simRes.value.results : [],
          details: detailsRes.status === 'fulfilled' ? detailsRes.value : null,
        };
      });

      const processedTitles = await Promise.all(detailsPromises);

      // 4. Build comprehensive user profile across watch history
      const genreWeights = new Map<number, number>();
      const genreNames = new Map<number, string>();
      const languageWeights = new Map<string, number>();
      const actorWeights = new Map<number, { name: string; score: number }>();
      const directorWeights = new Map<number, { name: string; score: number }>();
      const watchedReleaseYears: number[] = [];
      let totalWeightSum = 0;

      processedTitles.forEach(({ weight, details }) => {
        totalWeightSum += weight;

        if (details) {
          // Genre signals
          if (Array.isArray(details.genres)) {
            details.genres.forEach((g: { id: number; name: string }) => {
              if (g?.id) {
                genreWeights.set(g.id, (genreWeights.get(g.id) || 0) + weight);
                if (g.name) genreNames.set(g.id, g.name);
              }
            });
          }

          // Language signals
          if (details.original_language) {
            const lang = details.original_language;
            languageWeights.set(lang, (languageWeights.get(lang) || 0) + weight);
          }

          // Release year signals
          const releaseStr = details.release_date || details.first_air_date;
          if (releaseStr) {
            const yr = parseInt(releaseStr.slice(0, 4), 10);
            if (!isNaN(yr)) watchedReleaseYears.push(yr);
          }

          // Key Actors
          if (Array.isArray(details.credits?.cast)) {
            details.credits.cast.slice(0, 4).forEach((castMember: { id: number; name: string }) => {
              if (castMember?.id) {
                const prev = actorWeights.get(castMember.id);
                if (prev) {
                  prev.score += weight;
                } else {
                  actorWeights.set(castMember.id, { name: castMember.name, score: weight });
                }
              }
            });
          }

          // Directors
          const crew = details.credits?.crew;
          if (Array.isArray(crew)) {
            const director = crew.find((c: { job?: string; department?: string }) => c.job === 'Director' || c.department === 'Directing') || details.created_by?.[0];
            if (director?.id) {
              const prev = directorWeights.get(director.id);
              if (prev) {
                prev.score += weight * 1.5;
              } else {
                directorWeights.set(director.id, { name: director.name, score: weight * 1.5 });
              }
            }
          }
        }
      });

      // Calculate mean release year of watched titles
      const avgReleaseYear = watchedReleaseYears.length > 0
        ? watchedReleaseYears.reduce((a, b) => a + b, 0) / watchedReleaseYears.length
        : new Date().getFullYear();

      // Find top genre and primary language
      let topGenreId: number | null = null;
      let maxGenreScore = 0;
      genreWeights.forEach((score, gId) => {
        if (score > maxGenreScore) {
          maxGenreScore = score;
          topGenreId = gId;
        }
      });

      let topLanguage: string | null = null;
      let maxLangScore = 0;
      languageWeights.forEach((score, lang) => {
        if (score > maxLangScore) {
          maxLangScore = score;
          topLanguage = lang;
        }
      });

      // 5. Intelligent Multi-Signal Candidate Scoring & Cross-Title Similarity
      interface CandidateEntry {
        item: MediaItem;
        score: number;
        sourcesCount: number;
      }

      const candidateMap = new Map<number, CandidateEntry>();

      processedTitles.forEach(({ weight, type, recommendations, similar }) => {
        // Recommendations Pool (Collab / Algorithmic)
        recommendations.forEach((item: MediaItem) => {
          if (!item || !item.id || watchedIds.has(item.id)) return;
          if (!item.poster_path && !item.backdrop_path) return;

          const basePoints = 5.0 * weight;
          const existing = candidateMap.get(item.id);
          if (existing) {
            existing.score += basePoints;
            existing.sourcesCount += 1;
          } else {
            candidateMap.set(item.id, {
              item: { ...item, media_type: (item.media_type || type) as 'movie' | 'tv' },
              score: basePoints,
              sourcesCount: 1,
            });
          }
        });

        // Similar Content Pool
        similar.forEach((item: MediaItem) => {
          if (!item || !item.id || watchedIds.has(item.id)) return;
          if (!item.poster_path && !item.backdrop_path) return;

          const basePoints = 3.0 * weight;
          const existing = candidateMap.get(item.id);
          if (existing) {
            existing.score += basePoints;
            existing.sourcesCount += 1;
          } else {
            candidateMap.set(item.id, {
              item: { ...item, media_type: (item.media_type || type) as 'movie' | 'tv' },
              score: basePoints,
              sourcesCount: 1,
            });
          }
        });
      });

      // Supplementary discovery if candidate pool is sparse
      if (candidateMap.size < 15 && topGenreId) {
        try {
          const primaryType = (sampleItems[0]?.type === 'tv' ? 'tv' : 'movie') as 'movie' | 'tv';
          const genreRes = await fetch(`/api/discover/${primaryType}?genre=${topGenreId}&page=1`);
          if (genreRes.ok) {
            const genreData = await genreRes.json();
            if (Array.isArray(genreData?.results)) {
              genreData.results.forEach((item: MediaItem) => {
                if (!item || !item.id || watchedIds.has(item.id) || candidateMap.has(item.id)) return;
                if (!item.poster_path && !item.backdrop_path) return;
                candidateMap.set(item.id, {
                  item: { ...item, media_type: (item.media_type || primaryType) as 'movie' | 'tv' },
                  score: 2.5,
                  sourcesCount: 1,
                });
              });
            }
          }
        } catch {
          // Ignore discovery fallback failure
        }
      }

      // 6. Multi-Factor Relevance Scoring Adjustments
      candidateMap.forEach((entry) => {
        const { item, sourcesCount } = entry;

        // Cross-title similarity multiplier (content recommended by multiple watched titles)
        if (sourcesCount > 1) {
          entry.score += (sourcesCount - 1) * 3.5;
        }

        // Common Genre Alignment
        if (Array.isArray(item.genre_ids)) {
          let matchingGenreCount = 0;
          item.genre_ids.forEach((gId) => {
            const gWeight = genreWeights.get(gId);
            if (gWeight) {
              entry.score += (gWeight / (totalWeightSum || 1)) * 4.5;
              matchingGenreCount++;
            }
          });
          // Multiple genre overlap bonus
          if (matchingGenreCount >= 2) {
            entry.score += 2.0;
          }
        }

        // Language Match Alignment
        if (item.original_language && item.original_language === topLanguage) {
          entry.score += 1.5;
        }

        // Release Year Era Proximity
        const candidateDateStr = ('release_date' in item ? item.release_date : undefined) || ('first_air_date' in item ? item.first_air_date : undefined);
        if (candidateDateStr) {
          const candidateYear = parseInt(candidateDateStr.slice(0, 4), 10);
          if (!isNaN(candidateYear)) {
            const diff = Math.abs(candidateYear - avgReleaseYear);
            // Titles within 6 years receive up to +1.8 points
            const proximityScore = Math.max(0, 1.8 - (diff / 6) * 0.9);
            entry.score += proximityScore;
          }
        }

        // Quality and Rating Weight
        if (typeof item.vote_average === 'number' && item.vote_average > 0) {
          entry.score += item.vote_average * 0.25;
          // High rating quality boost
          if (item.vote_average >= 7.5) {
            entry.score += 1.2;
          }
        }

        // Popularity normalization factor
        if (typeof item.popularity === 'number' && item.popularity > 0) {
          entry.score += Math.min(Math.log10(item.popularity + 1), 2.5) * 0.4;
        }
      });

      // 7. Rank and deduplicate top recommendations
      const rankedCandidates = Array.from(candidateMap.values())
        .sort((a, b) => b.score - a.score)
        .map((entry) => entry.item)
        .slice(0, 20);

      if (rankedCandidates.length === 0) {
        setRow(null);
        setIsLoading(false);
        return;
      }

      // 8. Row Title
      const dynamicTitle = 'Recommended For You';

      setRow({
        id: 'personalized-recommendations',
        title: dynamicTitle,
        items: rankedCandidates,
      });
    } catch {
      setRow(null);
    } finally {
      setIsLoading(false);
    }
  }, [currentTitle]);

  const loadHistoryAndRecommend = useCallback(() => {
    try {
      const stored = localStorage.getItem(CONTINUE_WATCHING_KEY);
      let historyList: WatchItem[] = [];

      if (stored) {
        const parsed = JSON.parse(stored);
        if (Array.isArray(parsed)) {
          historyList = parsed.filter((item) => item?.id && item?.title);
        }
      }

      if (currentTitle?.id && currentTitle?.title) {
        const filtered = historyList.filter((item) => item.id !== currentTitle.id);
        historyList = [currentTitle, ...filtered];
      }

      if (historyList.length > 0) {
        analyzeAndRecommend(historyList);
        return;
      }
    } catch {
      // Ignore storage read error
    }

    setRow(null);
    setIsLoading(false);
  }, [currentTitle, analyzeAndRecommend]);

  useEffect(() => {
    loadHistoryAndRecommend();

    const handleStorageChange = () => loadHistoryAndRecommend();
    window.addEventListener('storage', handleStorageChange);
    window.addEventListener('focus', handleStorageChange);
    window.addEventListener('oneflix-history-update', handleStorageChange);

    return () => {
      window.removeEventListener('storage', handleStorageChange);
      window.removeEventListener('focus', handleStorageChange);
      window.removeEventListener('oneflix-history-update', handleStorageChange);
    };
  }, [loadHistoryAndRecommend]);

  if (isLoading) {
    return (
      <div className="relative z-10 pt-4">
        <MediaRowSkeleton />
      </div>
    );
  }

  if (!row || row.items.length === 0) {
    return null;
  }

  return (
    <div className="relative z-10 pt-4">
      <MediaRow title={row.title} items={row.items} />
    </div>
  );
}
