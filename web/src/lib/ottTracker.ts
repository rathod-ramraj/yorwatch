/**
 * OTT Release Tracker
 * Detects and tracks official OTT / Digital release dates from available metadata.
 * Strictly uses official OTT release dates (TMDB Type 4 Digital releases or streaming originals),
 * NOT the date content was added to OneFlix.
 * Automatically expires after 7 days.
 */

const OTT_STORAGE_KEY = 'oneflix-ott-release-tracker';
const MAX_AGE_DAYS = 7;

export interface TrackedOTTRelease {
  ottReleaseDate: string; // ISO date string (YYYY-MM-DD or full ISO)
  trackedAt: number;      // Timestamp in ms
}

// In-memory cache for SSR and fast lookup
const memoryOTTTracker: Record<number, TrackedOTTRelease> = {};

// Major OTT / Streaming network IDs in TMDB
export const OTT_NETWORK_IDS = new Set([
  213,   // Netflix
  1024,  // Amazon Prime Video
  2739,  // Disney+
  2552,  // Apple TV+
  4330,  // Paramount+
  3353,  // Peacock
  453,   // Hulu
  49,    // HBO / Max
  3186,  // HBO Max
  2076,  // JioCinema
  384,   // Hotstar
  3919,  // ZEE5
  3624,  // SonyLIV
]);

export function isDateWithin7Days(dateString?: string | null): boolean {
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

  // Official OTT release date within the last 7 days (and not future > 0.5 days)
  return diffDays >= -0.5 && diffDays <= MAX_AGE_DAYS;
}

export function getTrackedOTTRelease(id: number): TrackedOTTRelease | null {
  if (memoryOTTTracker[id]) {
    const entry = memoryOTTTracker[id];
    if (isDateWithin7Days(entry.ottReleaseDate)) {
      return entry;
    }
  }

  if (typeof window === 'undefined') return null;

  try {
    const raw = localStorage.getItem(OTT_STORAGE_KEY);
    if (!raw) return null;
    const data: Record<string, TrackedOTTRelease> = JSON.parse(raw);
    const entry = data[id];
    if (entry && isDateWithin7Days(entry.ottReleaseDate)) {
      memoryOTTTracker[id] = entry;
      return entry;
    }
  } catch {
    // Ignore storage errors
  }

  return null;
}

export function recordOTTRelease(id: number, ottReleaseDate: string): void {
  if (!id || !ottReleaseDate) return;

  const entry: TrackedOTTRelease = {
    ottReleaseDate,
    trackedAt: Date.now(),
  };

  memoryOTTTracker[id] = entry;

  if (typeof window !== 'undefined') {
    try {
      const raw = localStorage.getItem(OTT_STORAGE_KEY);
      const data: Record<string, TrackedOTTRelease> = raw ? JSON.parse(raw) : {};

      // Cleanup entries older than 7 days
      const now = Date.now();
      const cutoff = MAX_AGE_DAYS * 24 * 60 * 60 * 1000;
      Object.keys(data).forEach((key) => {
        if (now - data[key].trackedAt > cutoff || !isDateWithin7Days(data[key].ottReleaseDate)) {
          delete data[key];
        }
      });

      data[id] = entry;
      localStorage.setItem(OTT_STORAGE_KEY, JSON.stringify(data));
      window.dispatchEvent(new CustomEvent('oneflix-ott-update', { detail: { id } }));
    } catch {
      // Ignore storage errors
    }
  }
}

export function extractOfficialOTTDate(item: any): string | null {
  if (!item) return null;

  // 1. Explicit metadata fields
  if (item.ott_release_date) return item.ott_release_date;
  if (item.digital_release_date) return item.digital_release_date;
  if (item.streaming_release_date) return item.streaming_release_date;

  // 2. TMDB release_dates metadata (Type 4 = Digital / OTT release)
  if (item.release_dates?.results && Array.isArray(item.release_dates.results)) {
    for (const country of item.release_dates.results) {
      if (Array.isArray(country.release_dates)) {
        for (const rd of country.release_dates) {
          if (rd.type === 4 && rd.release_date) {
            const dateStr = rd.release_date.split('T')[0];
            if (isDateWithin7Days(dateStr)) {
              return dateStr;
            }
          }
        }
      }
    }
  }

  // 3. For movies/series released directly on streaming networks (Netflix, Prime, Disney+, etc.)
  const hasStreamingNetwork =
    (Array.isArray(item.networks) && item.networks.some((n: any) => OTT_NETWORK_IDS.has(n.id))) ||
    (Array.isArray(item.network_ids) && item.network_ids.some((id: number) => OTT_NETWORK_IDS.has(id)));

  if (hasStreamingNetwork || item.is_ott || item.is_ott_original) {
    const premiere = item.release_date || item.first_air_date;
    if (premiere && isDateWithin7Days(premiere)) {
      return premiere;
    }
  }

  return null;
}

export function hasRecentOTTRelease(item?: any): boolean {
  if (!item) return false;

  // Explicit flag from OTT endpoints/discoveries
  if (item.is_ott_release || item.has_ott_release) {
    return true;
  }

  const ottDate = extractOfficialOTTDate(item);
  if (ottDate && isDateWithin7Days(ottDate)) {
    if (item.id) recordOTTRelease(item.id, ottDate);
    return true;
  }

  if (item.id) {
    const tracked = getTrackedOTTRelease(item.id);
    if (tracked) return true;
  }

  return false;
}

