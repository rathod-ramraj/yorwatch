import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatDate(dateString: string): string {
  if (!dateString) return 'TBA';
  const date = new Date(dateString);
  return date.toLocaleDateString('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

export function formatYear(dateString: string): string {
  if (!dateString) return 'TBA';
  return new Date(dateString).getFullYear().toString();
}

export function formatRuntime(minutes: number): string {
  if (!minutes) return '';
  const hours = Math.floor(minutes / 60);
  const mins = minutes % 60;
  return hours > 0 ? `${hours}h ${mins}m` : `${mins}m`;
}

export function formatRating(rating: number): string {
  return rating.toFixed(1);
}

export function getTitle(item: { title?: string; name?: string }): string {
  return item.title || item.name || 'Untitled';
}

export function getDate(item: { release_date?: string; first_air_date?: string }): string {
  return item.release_date || item.first_air_date || '';
}

export function getMediaType(item: {
  media_type?: string;
  title?: string;
  name?: string;
}): 'movie' | 'tv' {
  if (item.media_type) return item.media_type as 'movie' | 'tv';
  return item.title ? 'movie' : 'tv';
}

export function truncateText(text: string, maxLength: number): string {
  if (text.length <= maxLength) return text;
  return text.slice(0, maxLength).trim() + '...';
}

export function isNewContent(dateString?: string | null): boolean {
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

  // Content released/added within the last 7 days (and not future content > 0.5 day)
  return diffDays >= -0.5 && diffDays <= 7;
}

export function isNewItem(item?: {
  release_date?: string;
  first_air_date?: string;
  added_at?: string;
  added_date?: string;
  addition_date?: string;
  created_at?: string;
} | null): boolean {
  if (!item) return false;
  const dateStr =
    item.added_at ||
    item.added_date ||
    item.addition_date ||
    item.created_at ||
    item.release_date ||
    item.first_air_date;
  return isNewContent(dateStr);
}

export function isContentReleased(params: {
  mediaType: 'movie' | 'tv';
  status?: string | null;
  releaseDate?: string | null;
  firstAirDate?: string | null;
}): boolean {
  const { mediaType, status } = params;
  const rawDate = (mediaType === 'movie' ? params.releaseDate : params.firstAirDate || params.releaseDate)?.trim();
  const normalizedStatus = (status || '').trim().toLowerCase();

  // Determine current date in YYYY-MM-DD
  const now = new Date();
  const localToday = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
  const utcToday = now.toISOString().split('T')[0];
  const todayStr = localToday > utcToday ? localToday : utcToday;

  let ymd: string | null = null;
  if (rawDate) {
    if (/^\d{4}-\d{2}-\d{2}$/.test(rawDate)) {
      ymd = rawDate;
    } else {
      const d = new Date(rawDate);
      if (!isNaN(d.getTime())) {
        const yyyy = d.getFullYear();
        const mm = String(d.getMonth() + 1).padStart(2, '0');
        const dd = String(d.getDate()).padStart(2, '0');
        ymd = `${yyyy}-${mm}-${dd}`;
      }
    }
  }

  if (mediaType === 'movie') {
    // Explicit unreleased statuses in TMDB
    const unreleasedStatuses = [
      'in production',
      'post production',
      'planned',
      'rumored',
      'canceled',
      'cancelled',
      'upcoming',
    ];
    if (unreleasedStatuses.includes(normalizedStatus)) {
      return false;
    }

    // Must have a valid release date unless status is explicitly 'released'
    if (!ymd) {
      return normalizedStatus === 'released';
    }

    // If release date is in the future, it is an upcoming theatrical/digital release (unreleased)
    if (ymd > todayStr) {
      return false;
    }

    // If status is provided and explicitly not 'released'
    if (normalizedStatus && normalizedStatus !== 'released') {
      return false;
    }

    return true;
  }

  // TV Series
  if (mediaType === 'tv') {
    const unreleasedTVStatuses = ['in production', 'planned', 'pilot'];
    if (unreleasedTVStatuses.includes(normalizedStatus)) {
      if (!ymd || ymd > todayStr) {
        return false;
      }
    }

    if (!ymd) {
      return ['returning series', 'ended'].includes(normalizedStatus);
    }

    // If first air date is in the future, the show has not premiered yet
    if (ymd > todayStr) {
      return false;
    }

    return true;
  }

  return true;
}

export { getMediaBadge, hasRecentEpisode, recordEpisodeAddition } from './episodeTracker';
export { hasRecentOTTRelease, recordOTTRelease, extractOfficialOTTDate } from './ottTracker';
export type { MediaBadgeType } from './episodeTracker';
