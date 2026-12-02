import { hasRecentOTTRelease } from './ottTracker';

/**
 * Episode Tracker for TV Shows
 * Tracks TV show episode addition/air dates and determines if a show has a recent new episode.
 * Automatically expires badges after 7 days.
 */

const STORAGE_KEY = 'oneflix-tv-episode-tracker';
const MAX_AGE_DAYS = 7;

export interface TrackedEpisode {
  episodeDate: string; // ISO date string (YYYY-MM-DD or full ISO)
  trackedAt: number;   // Timestamp in ms
}

// In-memory cache for SSR and quick lookup
const memoryTracker: Record<number, TrackedEpisode> = {};

export function isDateWithinDays(dateString?: string | null, days = MAX_AGE_DAYS): boolean {
  if (!dateString) return false;

  let itemTime: number;
  if (/^\d{4}-\d{2}-\d{2}$/.test(dateString)) {
    const [year, month, day] = dateString.split('-').map(Number);
    itemTime = new Date(year, month - 1, day).getTime();
  } else {
    itemTime = new Date(dateString).getTime();
  }

  if (isNaN(itemTime)) return false;

  const now = new Date();
  const diffMs = now.getTime() - itemTime;
  const diffDays = diffMs / (1000 * 60 * 60 * 24);

  // Within the specified days window (allowing -0.5 day buffer for time zones)
  return diffDays >= -0.5 && diffDays <= days;
}

export function getTrackedEpisode(tvId: number): TrackedEpisode | null {
  if (memoryTracker[tvId]) {
    const entry = memoryTracker[tvId];
    if (isDateWithinDays(entry.episodeDate)) {
      return entry;
    }
  }

  if (typeof window === 'undefined') return null;

  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const data: Record<string, TrackedEpisode> = JSON.parse(raw);
    const entry = data[tvId];
    if (entry && isDateWithinDays(entry.episodeDate)) {
      memoryTracker[tvId] = entry;
      return entry;
    }
  } catch {
    // Ignore storage errors
  }

  return null;
}

export function recordEpisodeAddition(tvId: number, dateString?: string): void {
  if (!tvId) return;

  const episodeDate = dateString || new Date().toISOString().split('T')[0];
  const entry: TrackedEpisode = {
    episodeDate,
    trackedAt: Date.now(),
  };

  memoryTracker[tvId] = entry;

  if (typeof window !== 'undefined') {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      const data: Record<string, TrackedEpisode> = raw ? JSON.parse(raw) : {};

      // Clean up entries older than 7 days
      const now = Date.now();
      const cutoff = MAX_AGE_DAYS * 24 * 60 * 60 * 1000;
      Object.keys(data).forEach((key) => {
        if (now - data[key].trackedAt > cutoff || !isDateWithinDays(data[key].episodeDate)) {
          delete data[key];
        }
      });

      data[tvId] = entry;
      localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
      window.dispatchEvent(new CustomEvent('oneflix-episode-update', { detail: { tvId } }));
    } catch {
      // Ignore storage errors
    }
  }
}

export function hasRecentEpisode(item?: {
  id?: number;
  media_type?: string;
  title?: string;
  name?: string;
  has_new_episode?: boolean;
  is_new_episode?: boolean;
  episode_added_at?: string;
  episode_addition_date?: string;
  latest_episode_date?: string;
  last_episode_date?: string;
  last_air_date?: string;
  first_air_date?: string;
  last_episode_to_air?: { air_date?: string };
} | null): boolean {
  if (!item) return false;

  // Never show on movie cards
  const isMovie = item.media_type === 'movie' || (!!item.title && !item.name && item.media_type !== 'tv');
  if (isMovie) return false;

  // Explicit flag
  if (item.has_new_episode || item.is_new_episode) {
    return true;
  }

  // Check explicit episode date fields on the item
  const episodeDate =
    item.episode_added_at ||
    item.episode_addition_date ||
    item.latest_episode_date ||
    item.last_episode_date ||
    item.last_episode_to_air?.air_date;

  if (episodeDate && isDateWithinDays(episodeDate)) {
    if (item.id) recordEpisodeAddition(item.id, episodeDate);
    return true;
  }

  // Check last_air_date (ensure it's not simply the pilot release of a brand new show)
  if (item.last_air_date && isDateWithinDays(item.last_air_date)) {
    if (item.first_air_date && item.last_air_date !== item.first_air_date) {
      if (item.id) recordEpisodeAddition(item.id, item.last_air_date);
      return true;
    }
  }

  // Check client tracker
  if (item.id) {
    const tracked = getTrackedEpisode(item.id);
    if (tracked) return true;
  }

  return false;
}

export type MediaBadgeType = 'ott-release' | 'new-episode' | 'new' | null;

export function getMediaBadge(item?: any): MediaBadgeType {
  if (!item) return null;

  // 1. Check official OTT release date within the last 7 days (movies & TV shows)
  if (hasRecentOTTRelease(item)) {
    return 'ott-release';
  }

  // 2. Check TV show "New Episode" (only for TV shows, never movies)
  if (hasRecentEpisode(item)) {
    return 'new-episode';
  }

  // 3. Check "NEW" badge for recently added movies and newly released shows
  const contentDate =
    item.added_at ||
    item.added_date ||
    item.addition_date ||
    item.created_at ||
    item.release_date ||
    item.first_air_date;

  if (isDateWithinDays(contentDate)) {
    return 'new';
  }

  return null;
}

