'use client';

import { useState, useEffect, useCallback, useRef, useMemo } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { IconServer, IconPlayerPlay, IconMaximize, IconMinimize, IconMovie } from '@tabler/icons-react';
import { MediaActions } from './MediaActions';
import { CircularRating } from './CircularRating';
import { WatchProvidersSection } from './WatchProvidersSection';
import { WatchProviderCountry, Episode } from '@/types/tmdb';
import { getImageUrl } from '@/lib/tmdb';
import { formatDate, formatRuntime, isContentReleased } from '@/lib/utils';
import serversData from '../../../servers.json';
import { site_name } from '../../../config.js';

interface Server {
  name: string;
  label: string;
  imdbSupported: boolean;
  tmdbSupported: boolean;
  moviePattern: string;
  tvPattern: string;
  active?: boolean;
}

interface Season {
  id: number;
  name: string;
  season_number: number;
  episode_count: number;
}

interface StreamingSectionProps {
  mediaId: number;
  mediaType: 'movie' | 'tv';
  title: string;
  overview: string;
  voteAverage: number;
  genres: { id: number; name: string }[];
  posterPath: string | null;
  backdropPath: string | null;
  imdbId?: string | null;
  seasons?: Season[];
  runtime?: number;
  watchProviders?: WatchProviderCountry | null;
  initialEpisodes?: Episode[];
  releaseDate?: string;
  firstAirDate?: string;
  status?: string;
  isReleased?: boolean;
}

export function StreamingSection({
  mediaId,
  mediaType,
  title,
  overview,
  voteAverage,
  genres,
  posterPath,
  backdropPath,
  imdbId,
  seasons = [],
  runtime,
  watchProviders = null,
  initialEpisodes = [],
  releaseDate,
  firstAirDate,
  status,
  isReleased: propIsReleased,
}: StreamingSectionProps) {
  const [isPlaying, setIsPlaying] = useState(false);
  const [autoNext] = useState(true);
  const playerContainerRef = useRef<HTMLDivElement>(null);
  const playerWrapperRef = useRef<HTMLDivElement>(null);
  const playerIframeRef = useRef<HTMLIFrameElement>(null);
  const [isFullscreen, setIsFullscreen] = useState(false);

  const isReleased = useMemo(() => {
    if (typeof propIsReleased === 'boolean') return propIsReleased;
    return isContentReleased({
      mediaType,
      status,
      releaseDate,
      firstAirDate,
    });
  }, [propIsReleased, mediaType, status, releaseDate, firstAirDate]);

  useEffect(() => {
    const handleFsChange = () => {
      setIsFullscreen(Boolean(
        document.fullscreenElement ||
        (document as any).webkitFullscreenElement ||
        (document as any).mozFullScreenElement
      ));
    };
    document.addEventListener('fullscreenchange', handleFsChange);
    document.addEventListener('webkitfullscreenchange', handleFsChange);
    document.addEventListener('mozfullscreenchange', handleFsChange);
    return () => {
      document.removeEventListener('fullscreenchange', handleFsChange);
      document.removeEventListener('webkitfullscreenchange', handleFsChange);
      document.removeEventListener('mozfullscreenchange', handleFsChange);
    };
  }, []);

  const toggleFullscreen = useCallback(() => {
    if (document.fullscreenElement || (document as any).webkitFullscreenElement) {
      if (document.exitFullscreen) {
        document.exitFullscreen().catch(() => {});
      } else if ((document as any).webkitExitFullscreen) {
        (document as any).webkitExitFullscreen();
      }
    } else {
      const target = playerIframeRef.current || playerWrapperRef.current;
      if (!target) return;
      if (target.requestFullscreen) {
        target.requestFullscreen().catch(() => {
          playerWrapperRef.current?.requestFullscreen?.().catch(() => {});
        });
      } else if ((target as any).webkitRequestFullscreen) {
        (target as any).webkitRequestFullscreen();
      }
    }
  }, []);

  const fallbackDuration = runtime && runtime > 0 ? runtime * 60 : (mediaType === 'movie' ? 7200 : 2700);
  const currentTimeRef = useRef<number>(0);
  const durationRef = useRef<number>(fallbackDuration);
  const initialSeekTimeRef = useRef<number>(0);
  const [savedProgressTime, setSavedProgressTime] = useState<number>(0);
  
  // Filter servers based on active status and media type support
  const servers = useMemo(() => {
    return (serversData.servers as Server[]).filter((server) =>
      server.active === true && (mediaType === 'movie' ? !!server.moviePattern : !!server.tvPattern)
    );
  }, [mediaType]);

  // Default to "Main 1" server, or fallback to the first available
  const defaultServer = useMemo(() => {
    return servers.find(s => s.label === 'Main 1') || servers[0];
  }, [servers]);

  const [activeServer, setActiveServer] = useState<Server>(defaultServer);

  // Filter seasons to only include valid ones (season_number > 0)
  const validSeasons = useMemo(() => {
    return seasons.filter((s) => s && s.season_number > 0);
  }, [seasons]);

  const [selectedSeason, setSelectedSeason] = useState<number>(() => {
    return validSeasons[0]?.season_number || 1;
  });
  const [selectedEpisode, setSelectedEpisode] = useState<number>(1);

  const currentSeasonDetails = useMemo(() => {
    return validSeasons.find(
      (s) => s.season_number === selectedSeason
    ) || validSeasons[0];
  }, [validSeasons, selectedSeason]);

  const [episodes, setEpisodes] = useState<Episode[]>(() => {
    if (mediaType === 'tv' && initialEpisodes && initialEpisodes.length > 0) {
      return initialEpisodes;
    }
    return [];
  });
  const [loadingEpisodes, setLoadingEpisodes] = useState(false);
  const episodesCacheRef = useRef<Record<number, Episode[]>>({});

  // Seed cache with initialEpisodes if matching initial season
  useEffect(() => {
    if (initialEpisodes && initialEpisodes.length > 0) {
      const initSeason = initialEpisodes[0]?.season_number || validSeasons[0]?.season_number || 1;
      episodesCacheRef.current[initSeason] = initialEpisodes;
    }
  }, [initialEpisodes, validSeasons]);

  // Fetch season episodes whenever selectedSeason changes
  useEffect(() => {
    if (mediaType !== 'tv' || !mediaId) return;

    if (episodesCacheRef.current[selectedSeason]?.length) {
      setEpisodes(episodesCacheRef.current[selectedSeason]);
      return;
    }

    let isMounted = true;
    setLoadingEpisodes(true);

    fetch(`/api/tv/season?id=${mediaId}&season=${selectedSeason}`)
      .then((res) => {
        if (!res.ok) throw new Error('Failed to fetch season');
        return res.json();
      })
      .then((data) => {
        if (!isMounted) return;
        if (data?.episodes && Array.isArray(data.episodes)) {
          episodesCacheRef.current[selectedSeason] = data.episodes;
          setEpisodes(data.episodes);
        }
      })
      .catch((err) => {
        console.error('Failed to load season episodes:', err);
      })
      .finally(() => {
        if (isMounted) setLoadingEpisodes(false);
      });

    return () => {
      isMounted = false;
    };
  }, [mediaType, mediaId, selectedSeason]);

  const displayEpisodes = useMemo(() => {
    if (episodes.length > 0) return episodes;
    return Array.from(
      { length: Math.max(1, currentSeasonDetails?.episode_count || 1) },
      (_, i) => ({
        id: i + 1,
        episode_number: i + 1,
        season_number: selectedSeason,
        name: `Episode ${i + 1}`,
        overview: '',
        vote_average: 0,
        vote_count: 0,
        air_date: null,
        still_path: null,
        runtime: null,
      })
    );
  }, [episodes, currentSeasonDetails, selectedSeason]);

  // URL query sync helper with season and episode (keep server hidden from URL)
  const updateUrlParams = useCallback((seasonNum?: number, episodeNum?: number, _serverName?: string) => {
    if (typeof window === 'undefined') return;
    try {
      const url = new URL(window.location.href);
      if (mediaType === 'tv') {
        if (seasonNum !== undefined) url.searchParams.set('season', String(seasonNum));
        if (episodeNum !== undefined) url.searchParams.set('episode', String(episodeNum));
      }
      url.searchParams.delete('server');
      window.history.replaceState(null, '', url.toString());
    } catch {
      // ignore
    }
  }, [mediaType]);

  // Initialize from URL params or localStorage ONCE on mount
  const isInitializedRef = useRef(false);
  useEffect(() => {
    if (isInitializedRef.current) return;
    isInitializedRef.current = true;

    try {
      const CONTINUE_WATCHING_KEY = `${site_name}-continuewatching`;
      const stored = localStorage.getItem(CONTINUE_WATCHING_KEY);
      const urlParams = new URLSearchParams(window.location.search);
      const paramSeason = urlParams.get('season');
      const paramEpisode = urlParams.get('episode');
      const autoPlayParam = urlParams.get('play');
      const paramServer = urlParams.get('server');

      let savedSeason = 1;
      let savedEpisode = 1;
      let existingItem: any = null;

      if (stored) {
        const watchList = JSON.parse(stored);
        existingItem = watchList.find(
          (item: any) => item.id === mediaId && item.type === mediaType
        );
        if (existingItem) {
          if (existingItem.season) savedSeason = Number(existingItem.season);
          if (existingItem.episode) savedEpisode = Number(existingItem.episode);
        }
      }

      let targetSeason = 1;
      let targetEpisode = 1;

      if (paramSeason && !isNaN(Number(paramSeason))) {
        targetSeason = Number(paramSeason);
      } else if (savedSeason > 0) {
        targetSeason = savedSeason;
      }

      if (paramEpisode && !isNaN(Number(paramEpisode))) {
        targetEpisode = Number(paramEpisode);
      } else if (savedEpisode > 0) {
        targetEpisode = savedEpisode;
      }

      if (mediaType === 'tv' && validSeasons.length > 0) {
        const seasonMatch = validSeasons.find(s => s.season_number === targetSeason) || validSeasons[0];
        targetSeason = seasonMatch.season_number;
        const maxEp = Math.max(1, seasonMatch.episode_count || 1);
        if (targetEpisode > maxEp || targetEpisode < 1) {
          targetEpisode = 1;
        }
      }

      // Automatically restore the last watched server for this specific movie or episode
      let targetServer: Server | undefined;

      // 1. Direct URL param takes top priority
      if (paramServer) {
        targetServer = servers.find((s) => s.name === paramServer);
      }

      // 2. Specific episode server (for TV) or specific movie server
      if (!targetServer && typeof window !== 'undefined') {
        if (mediaType === 'tv') {
          const epKey = `s${targetSeason}e${targetEpisode}`;
          const savedEpServer = localStorage.getItem(`${site_name}-last-server-tv-${mediaId}-${epKey}`) ||
                                existingItem?.episodes?.[epKey]?.server;
          if (savedEpServer) {
            targetServer = servers.find((s) => s.name === savedEpServer);
          }
        }
        if (!targetServer) {
          const savedItemServer = localStorage.getItem(`${site_name}-last-server-${mediaType}-${mediaId}`) ||
                                  existingItem?.server;
          if (savedItemServer) {
            targetServer = servers.find((s) => s.name === savedItemServer);
          }
        }
      }

      // 3. Fallback to global preferred server
      if (!targetServer) {
        const savedServerName = localStorage.getItem(`${site_name}-preferred-server`);
        if (savedServerName) {
          targetServer = servers.find((s) => s.name === savedServerName);
        }
      }

      // 4. Default fallback
      if (!targetServer) {
        targetServer = defaultServer;
      }

      if (targetServer) {
        setActiveServer(targetServer);
      }

      // Restore saved timestamp for this specific movie or episode
      let restoredTime = 0;
      let restoredDur = fallbackDuration;

      if (existingItem) {
        const sName = targetServer ? targetServer.name : activeServer.name;
        const epKey = mediaType === 'tv' ? `s${targetSeason}e${targetEpisode}` : undefined;
        const epData = epKey ? existingItem.episodes?.[epKey] : undefined;
        const srvProg = existingItem.servers?.[sName];

        // First check episode-specific record
        if (epData && !epData.completed) {
          if (epData.currentTime !== undefined) restoredTime = Number(epData.currentTime);
          if (epData.duration) restoredDur = Number(epData.duration);
        }
        // Second check server-specific record for the same episode/movie
        else if (srvProg && !srvProg.completed) {
          const isSameEp = mediaType !== 'tv' || (
            (srvProg.season === undefined || Number(srvProg.season) === targetSeason) &&
            (srvProg.episode === undefined || Number(srvProg.episode) === targetEpisode)
          );
          if (isSameEp) {
            if (srvProg.currentTime !== undefined) restoredTime = Number(srvProg.currentTime);
            if (srvProg.duration) restoredDur = Number(srvProg.duration);
          }
        }
        // Third fallback to top-level item if same episode/movie
        else if (!existingItem.completed && !existingItem.nextEpisode) {
          const isSameEp = mediaType !== 'tv' || (
            (existingItem.season === undefined || Number(existingItem.season) === targetSeason) &&
            (existingItem.episode === undefined || Number(existingItem.episode) === targetEpisode)
          );
          if (isSameEp) {
            if (existingItem.currentTime !== undefined) restoredTime = Number(existingItem.currentTime);
            if (existingItem.duration) restoredDur = Number(existingItem.duration);
          }
        }

        // Validate time against duration (ignore if completed or near end)
        if (restoredDur > 0 && restoredTime >= restoredDur * 0.95) {
          restoredTime = 0;
        }
      }

      currentTimeRef.current = restoredTime;
      durationRef.current = restoredDur;
      initialSeekTimeRef.current = restoredTime;
      if (restoredTime > 5) {
        setSavedProgressTime(restoredTime);
      }

      setSelectedSeason(targetSeason);
      setSelectedEpisode(targetEpisode);

      const hasPlaybackUrlContext =
        autoPlayParam === 'true' ||
        Boolean(paramServer) ||
        Boolean(paramSeason) ||
        Boolean(paramEpisode);

      if (isReleased && hasPlaybackUrlContext) {
        updateUrlParams(targetSeason, targetEpisode, targetServer?.name);
      }

      if (autoPlayParam === 'true' && isReleased) {
        setIsPlaying(true);
        setTimeout(() => {
          playerContainerRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }, 150);
      }
    } catch (e) {
      console.error('Failed to initialize streaming state', e);
    }
  }, [mediaId, mediaType, servers, validSeasons, activeServer.name, defaultServer, fallbackDuration, updateUrlParams, isReleased]);

  // Keep season and episode within valid bounds if seasons list loads or changes
  useEffect(() => {
    if (mediaType !== 'tv' || validSeasons.length === 0) return;
    const isSeasonValid = validSeasons.some((s) => s.season_number === selectedSeason);
    if (!isSeasonValid) {
      const fallbackSeason = validSeasons[0].season_number;
      setSelectedSeason(fallbackSeason);
      setSelectedEpisode(1);
      if (isPlaying) {
        updateUrlParams(fallbackSeason, 1, activeServer.name);
      }
    } else if (currentSeasonDetails && currentSeasonDetails.episode_count > 0) {
      if (selectedEpisode > currentSeasonDetails.episode_count || selectedEpisode < 1) {
        setSelectedEpisode(1);
        if (isPlaying) {
          updateUrlParams(selectedSeason, 1, activeServer.name);
        }
      }
    }
  }, [mediaType, validSeasons, selectedSeason, selectedEpisode, currentSeasonDetails, activeServer.name, isPlaying, updateUrlParams]);

  // Flush progress state to localStorage with independent server tracking & episode tracking
  const flushProgress = useCallback((
    explicitTime?: number,
    explicitDuration?: number,
    isCompleted?: boolean,
    explicitSeason?: number,
    explicitEpisode?: number,
    explicitServer?: Server
  ) => {
    if (!mediaId || !mediaType) return;

    const curSeason = explicitSeason !== undefined ? explicitSeason : selectedSeason;
    const curEpisode = explicitEpisode !== undefined ? explicitEpisode : selectedEpisode;
    const curServer = explicitServer || activeServer;

    const current = explicitTime !== undefined ? explicitTime : currentTimeRef.current;
    const dur = explicitDuration !== undefined ? explicitDuration : (durationRef.current || fallbackDuration);
    const progress = dur > 0 ? Math.min(100, Math.max(1, Math.round((current / dur) * 100))) : 1;
    const completed = isCompleted !== undefined ? isCompleted : progress >= 90;
    const currentServerName = curServer.name;
    const currentServerLabel = curServer.label;

    try {
      const CONTINUE_WATCHING_KEY = `${site_name}-continuewatching`;
      const stored = localStorage.getItem(CONTINUE_WATCHING_KEY);
      let watchList: any[] = stored ? JSON.parse(stored) : [];

      const existingIndex = watchList.findIndex(
        (item) => item.id === mediaId && item.type === mediaType
      );

      const existing = existingIndex >= 0 ? watchList[existingIndex] : null;
      const existingServers = existing?.servers || {};
      const existingEpisodes = existing?.episodes || {};

      let nextSeason: number | undefined;
      let nextEpisode: number | undefined;

      if (mediaType === 'tv' && validSeasons.length > 0) {
        const currentSeasonInfo = validSeasons.find((s) => s.season_number === curSeason);
        if (currentSeasonInfo && curEpisode < currentSeasonInfo.episode_count) {
          nextSeason = curSeason;
          nextEpisode = curEpisode + 1;
        } else {
          const curIdx = validSeasons.findIndex((s) => s.season_number === curSeason);
          if (curIdx !== -1 && curIdx < validSeasons.length - 1) {
            nextSeason = validSeasons[curIdx + 1].season_number;
            nextEpisode = 1;
          }
        }
      }

      const hasNextEp = completed && mediaType === 'tv' && nextEpisode !== undefined;

      const serverEntry = {
        currentTime: hasNextEp ? 0 : current,
        duration: dur,
        progress: hasNextEp ? 0 : progress,
        timestamp: Date.now(),
        completed,
        season: mediaType === 'tv' ? (hasNextEp ? nextSeason : curSeason) : undefined,
        episode: mediaType === 'tv' ? (hasNextEp ? nextEpisode : curEpisode) : undefined,
        lastWatchedSeason: mediaType === 'tv' ? curSeason : undefined,
        lastWatchedEpisode: mediaType === 'tv' ? curEpisode : undefined,
        nextSeason: hasNextEp ? nextSeason : undefined,
        nextEpisode: hasNextEp ? nextEpisode : undefined,
      };

      const updatedServers = {
        ...existingServers,
        [currentServerName]: serverEntry,
      };

      const epKey = mediaType === 'tv' ? `s${curSeason}e${curEpisode}` : undefined;
      const updatedEpisodes = epKey ? {
        ...existingEpisodes,
        [epKey]: {
          currentTime: hasNextEp ? 0 : current,
          duration: dur,
          progress: hasNextEp ? 0 : progress,
          server: currentServerName,
          serverLabel: currentServerLabel,
          timestamp: Date.now(),
          completed,
          season: curSeason,
          episode: curEpisode,
        }
      } : existingEpisodes;

      const watchItem = {
        id: mediaId,
        type: mediaType,
        title: title || 'Unknown',
        poster: posterPath || null,
        backdrop: backdropPath || null,
        timestamp: Date.now(),
        progress: hasNextEp ? 0 : progress,
        currentTime: hasNextEp ? 0 : current,
        duration: dur,
        season: mediaType === 'tv' ? (hasNextEp ? nextSeason : curSeason) : undefined,
        episode: mediaType === 'tv' ? (hasNextEp ? nextEpisode : curEpisode) : undefined,
        lastWatchedSeason: mediaType === 'tv' ? curSeason : undefined,
        lastWatchedEpisode: mediaType === 'tv' ? curEpisode : undefined,
        nextSeason: hasNextEp ? nextSeason : undefined,
        nextEpisode: hasNextEp ? nextEpisode : undefined,
        server: currentServerName,
        serverLabel: currentServerLabel,
        completed,
        servers: updatedServers,
        episodes: updatedEpisodes,
      };

      if (existingIndex >= 0) {
        const updatedItem = {
          ...watchList[existingIndex],
          ...watchItem,
        };
        watchList.splice(existingIndex, 1);
        watchList.unshift(updatedItem);
      } else {
        watchList.unshift(watchItem);
      }

      watchList = watchList.slice(0, 30);
      localStorage.setItem(CONTINUE_WATCHING_KEY, JSON.stringify(watchList));

      // Also persist dedicated quick-lookup keys for instant restoration
      localStorage.setItem(`${site_name}-last-server-${mediaType}-${mediaId}`, currentServerName);
      if (epKey) {
        localStorage.setItem(`${site_name}-last-server-tv-${mediaId}-${epKey}`, currentServerName);
      }

      if (typeof window !== 'undefined') {
        window.dispatchEvent(new Event('storage'));
        window.dispatchEvent(new Event('oneflix-history-update'));
      }
    } catch (e) {
      console.error('Failed to save watch progress:', e);
    }
  }, [mediaId, mediaType, title, posterPath, backdropPath, selectedSeason, selectedEpisode, fallbackDuration, activeServer, validSeasons]);

  // Handle switching streaming servers while preserving server-independent progress
  const handleServerChange = useCallback((e: React.ChangeEvent<HTMLSelectElement>) => {
    const s = servers.find((srv) => srv.name === e.target.value);
    if (!s) return;

    // Flush current server's progress before switching
    flushProgress();

    setActiveServer(s);
    try {
      localStorage.setItem(`${site_name}-preferred-server`, s.name);
      localStorage.setItem(`${site_name}-last-server-${mediaType}-${mediaId}`, s.name);
      if (mediaType === 'tv') {
        const epKey = `s${selectedSeason}e${selectedEpisode}`;
        localStorage.setItem(`${site_name}-last-server-tv-${mediaId}-${epKey}`, s.name);
      }
    } catch (err) {
      console.error('Failed to save preferred server', err);
    }

    // Update URL with newly selected server
    updateUrlParams(selectedSeason, selectedEpisode, s.name);

    // Load independent progress for the selected server or inherit current timestamp
    let resumeTime = currentTimeRef.current;
    try {
      const CONTINUE_WATCHING_KEY = `${site_name}-continuewatching`;
      const stored = localStorage.getItem(CONTINUE_WATCHING_KEY);
      if (stored) {
        const watchList = JSON.parse(stored);
        const existing = watchList.find(
          (item: any) => item.id === mediaId && item.type === mediaType
        );
        if (existing?.servers?.[s.name]) {
          const srvProg = existing.servers[s.name];
          const isSameEp = mediaType !== 'tv' || (
            (srvProg.season === undefined || Number(srvProg.season) === selectedSeason) &&
            (srvProg.episode === undefined || Number(srvProg.episode) === selectedEpisode)
          );
          if (isSameEp && srvProg.currentTime !== undefined && Number(srvProg.currentTime) > 0) {
            resumeTime = Number(srvProg.currentTime);
          }
          if (srvProg.duration) {
            durationRef.current = Number(srvProg.duration);
          }
        }
      }
      currentTimeRef.current = resumeTime;
      initialSeekTimeRef.current = resumeTime;
    } catch {
      // Ignore
    }

    // Immediately flush progress with the new active server explicitly
    flushProgress(resumeTime, undefined, false, selectedSeason, selectedEpisode, s);
  }, [servers, mediaId, mediaType, selectedSeason, selectedEpisode, updateUrlParams, flushProgress]);

  const handleSeasonChange = useCallback((e: React.ChangeEvent<HTMLSelectElement>) => {
    const newSeason = Number(e.target.value);
    if (isNaN(newSeason)) return;

    // Flush progress before switching season if actively playing
    if (isPlaying) {
      flushProgress();
    }

    // Determine target episode for this season (check if an episode in this season was previously watched)
    let targetEp = 1;
    let epTime = 0;
    let epDur = fallbackDuration;
    let epServer = activeServer;

    try {
      const CONTINUE_WATCHING_KEY = `${site_name}-continuewatching`;
      const stored = localStorage.getItem(CONTINUE_WATCHING_KEY);
      if (stored) {
        const watchList = JSON.parse(stored);
        const existing = watchList.find((item: any) => item.id === mediaId && item.type === mediaType);
        if (existing?.episodes) {
          const seasonEps = Object.values(existing.episodes as Record<string, any>)
            .filter((ep: any) => ep.season === newSeason)
            .sort((a: any, b: any) => (b.timestamp || 0) - (a.timestamp || 0));
          if (seasonEps.length > 0) {
            const latest = seasonEps[0];
            targetEp = latest.episode || 1;
            if (!latest.completed && latest.currentTime > 5) {
              const dur = Number(latest.duration || fallbackDuration);
              if (dur <= 0 || latest.currentTime < dur * 0.95) {
                epTime = Number(latest.currentTime);
                epDur = dur;
              }
            }
            if (latest.server) {
              const matchedServer = servers.find((s) => s.name === latest.server);
              if (matchedServer) {
                epServer = matchedServer;
                setActiveServer(matchedServer);
              }
            }
          }
        }
      }
    } catch {
      // Ignore
    }

    currentTimeRef.current = epTime;
    durationRef.current = epDur;
    initialSeekTimeRef.current = epTime;
    setSavedProgressTime(epTime);

    setSelectedSeason(newSeason);
    setSelectedEpisode(targetEp);
    if (isPlaying) {
      updateUrlParams(newSeason, targetEp, epServer.name);
      flushProgress(epTime, epDur, false, newSeason, targetEp, epServer);
    }
  }, [isPlaying, activeServer, servers, mediaId, mediaType, fallbackDuration, updateUrlParams, flushProgress]);

  const playNextEpisode = useCallback(() => {
    if (mediaType !== 'tv') return;

    if (currentSeasonDetails && selectedEpisode < currentSeasonDetails.episode_count) {
      const nextEp = selectedEpisode + 1;
      setSelectedEpisode(nextEp);
      currentTimeRef.current = 0;
      initialSeekTimeRef.current = 0;
      setSavedProgressTime(0);
      updateUrlParams(selectedSeason, nextEp, activeServer.name);
    } else {
      // Find next season
      const currentSeasonIndex = validSeasons.findIndex(
        (s) => s.season_number === selectedSeason
      );
      if (currentSeasonIndex !== -1 && currentSeasonIndex < validSeasons.length - 1) {
        const nextSeason = validSeasons[currentSeasonIndex + 1];
        setSelectedSeason(nextSeason.season_number);
        setSelectedEpisode(1);
        currentTimeRef.current = 0;
        initialSeekTimeRef.current = 0;
        setSavedProgressTime(0);
        updateUrlParams(nextSeason.season_number, 1, activeServer.name);
      }
    }
  }, [mediaType, selectedEpisode, selectedSeason, currentSeasonDetails, validSeasons, activeServer.name, updateUrlParams]);

  // Save progress from external player messages across ALL available providers
  const saveExternalProgress = useCallback((progressData: any, isCompleted?: boolean) => {
    if (!mediaId || !mediaType || !progressData) return;
    
    const currentTime = Number(progressData.currentTime ?? progressData.time ?? progressData.seconds ?? 0);
    const duration = Number(progressData.duration ?? progressData.totalTime ?? progressData.total_time ?? 0);

    if (duration > 0) {
      durationRef.current = duration;
    }
    if (currentTime > 0) {
      currentTimeRef.current = currentTime;
    }

    flushProgress(currentTime > 0 ? currentTime : undefined, duration > 0 ? duration : undefined, isCompleted);
  }, [mediaId, mediaType, flushProgress]);

  // Active playback timer while isPlaying is active across ALL servers
  useEffect(() => {
    if (!isPlaying) return;

    // Immediately record initial playback state
    flushProgress();

    const interval = setInterval(() => {
      if (typeof document !== 'undefined' && document.visibilityState === 'hidden') {
        return;
      }
      currentTimeRef.current += 1;
      flushProgress();
    }, 1000);

    const handleVisibility = () => {
      flushProgress();
    };

    window.addEventListener('visibilitychange', handleVisibility);
    window.addEventListener('beforeunload', handleVisibility);
    window.addEventListener('pagehide', handleVisibility);

    return () => {
      clearInterval(interval);
      window.removeEventListener('visibilitychange', handleVisibility);
      window.removeEventListener('beforeunload', handleVisibility);
      window.removeEventListener('pagehide', handleVisibility);
      flushProgress();
    };
  }, [isPlaying, flushProgress]);

  const handlePlayClick = () => {
    if (!isReleased) return;
    shouldScrollToPlayerRef.current = true;
    setIsPlaying(true);
    updateUrlParams(selectedSeason, selectedEpisode, activeServer.name);
    flushProgress();
    setTimeout(() => {
      playerContainerRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 120);
  };

  const handleRestartClick = useCallback(() => {
    if (!isReleased) return;
    currentTimeRef.current = 0;
    initialSeekTimeRef.current = 0;
    setSavedProgressTime(0);
    updateUrlParams(selectedSeason, selectedEpisode, activeServer.name);
    flushProgress(0, undefined, false, selectedSeason, selectedEpisode, activeServer);
    shouldScrollToPlayerRef.current = true;
    setIsPlaying(true);
    setTimeout(() => {
      playerContainerRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 120);
  }, [isReleased, selectedSeason, selectedEpisode, activeServer, updateUrlParams, flushProgress]);

  const shouldScrollToPlayerRef = useRef(false);

  useEffect(() => {
    if (shouldScrollToPlayerRef.current && isPlaying && playerContainerRef.current) {
      shouldScrollToPlayerRef.current = false;
      playerContainerRef.current.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }, [isPlaying, selectedEpisode, selectedSeason]);

  const handleEpisodeSelect = useCallback((epNum: number) => {
    if (!isReleased) return;
    // Flush current progress before switching episode
    flushProgress();

    // Check if newly selected episode has saved progress and its own last-watched server
    const epKey = `s${selectedSeason}e${epNum}`;
    let epTime = 0;
    let epDur = fallbackDuration;
    let epServer = activeServer;

    try {
      const CONTINUE_WATCHING_KEY = `${site_name}-continuewatching`;
      const stored = localStorage.getItem(CONTINUE_WATCHING_KEY);
      if (stored) {
        const watchList = JSON.parse(stored);
        const existing = watchList.find((item: any) => item.id === mediaId && item.type === mediaType);
        const epData = existing?.episodes?.[epKey];
        if (epData && !epData.completed && epData.currentTime > 5) {
          const dur = Number(epData.duration || fallbackDuration);
          if (dur <= 0 || epData.currentTime < dur * 0.95) {
            epTime = Number(epData.currentTime);
            epDur = dur;
          }
        }

        // Restore episode's last-watched server if saved
        const savedEpServer = localStorage.getItem(`${site_name}-last-server-tv-${mediaId}-${epKey}`) || epData?.server;
        if (savedEpServer) {
          const matchedServer = servers.find((s) => s.name === savedEpServer);
          if (matchedServer) {
            epServer = matchedServer;
            setActiveServer(matchedServer);
          }
        }
      }
    } catch {
      // Ignore
    }

    currentTimeRef.current = epTime;
    durationRef.current = epDur;
    initialSeekTimeRef.current = epTime;
    setSavedProgressTime(epTime);

    setSelectedEpisode(epNum);
    updateUrlParams(selectedSeason, epNum, epServer.name);
    shouldScrollToPlayerRef.current = true;
    setIsPlaying(true);

    setTimeout(() => {
      flushProgress(epTime, epDur, false, selectedSeason, epNum, epServer);
      if (playerContainerRef.current) {
        playerContainerRef.current.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }
    }, 120);
  }, [isReleased, selectedSeason, activeServer, servers, mediaId, mediaType, fallbackDuration, updateUrlParams, flushProgress]);

  const handleIframeLoad = useCallback(() => {
    const seekSec = initialSeekTimeRef.current;
    if (seekSec && seekSec > 5 && playerIframeRef.current?.contentWindow) {
      try {
        const win = playerIframeRef.current.contentWindow;
        win.postMessage({ type: 'seek', time: seekSec, seconds: seekSec }, '*');
        win.postMessage({ type: 'vidrift:seek', time: seekSec, seconds: seekSec }, '*');
        win.postMessage({ action: 'seek', time: seekSec }, '*');
        win.postMessage({ event: 'command', func: 'seekTo', args: [seekSec, true] }, '*');
      } catch {
        // Ignore cross-origin error
      }
    }
  }, []);

  // Universal message event listener for ALL streaming iframe providers
  useEffect(() => {
    const handleMessage = (event: MessageEvent) => {
      let data;
      try {
        data = typeof event.data === 'string' ? JSON.parse(event.data) : event.data;
      } catch (e) {
        return; // Ignore invalid or non-JSON data
      }

      if (!data) return;

      let currentTime: number | undefined;
      let duration: number | undefined;
      let isEnded = false;

      // Parse time and duration across all known streaming embed schemas
      if (data.type === 'vidrift:progress') {
        currentTime = Number(data.currentTime);
        duration = Number(data.duration);
      } else if (data.type === 'MEDIA_DATA' && data.data) {
        currentTime = Number(data.data.currentTime ?? data.data.time);
        duration = Number(data.data.duration ?? data.data.totalTime);
      } else if (data.type === 'VIDLINK_EVENT' && data.data) {
        currentTime = Number(data.data.currentTime ?? data.data.time ?? data.data.seconds);
        duration = Number(data.data.duration ?? data.data.totalTime);
      } else if (data.event === 'timeupdate' || data.event === 'time' || data.type === 'timeupdate') {
        const payload = data.data || data;
        currentTime = Number(payload.currentTime ?? payload.time ?? payload.seconds);
        duration = Number(payload.duration ?? payload.totalTime ?? payload.total_time);
      } else if (data.type === 'current_time' || data.action === 'timeupdate') {
        currentTime = Number(data.time ?? data.currentTime);
        duration = Number(data.duration ?? data.totalTime);
      } else if (typeof data.currentTime === 'number' || typeof data.time === 'number') {
        currentTime = Number(data.currentTime ?? data.time);
        duration = typeof data.duration === 'number' ? data.duration : undefined;
      } else if (data.info && (typeof data.info.currentTime === 'number' || typeof data.info.duration === 'number')) {
        currentTime = Number(data.info.currentTime);
        duration = Number(data.info.duration);
      }

      if (data.type === 'vidrift:paused' || data.event === 'pause') {
        flushProgress();
      }

      // Check ended events across providers
      isEnded = Boolean(
        data.event === 'ended' ||
        data.type === 'ended' ||
        data.event === 'video_ended' ||
        data.event === 'complete' ||
        (data.type === 'PLAYER_EVENT' && data.data?.event === 'ended') ||
        (data.data && data.data.event === 'ended')
      );

      if ((currentTime !== undefined && !isNaN(currentTime) && currentTime > 0) || (duration !== undefined && !isNaN(duration) && duration > 0)) {
        if (duration && duration > 0) durationRef.current = duration;
        if (currentTime && currentTime > 0) currentTimeRef.current = currentTime;
        saveExternalProgress({ currentTime, duration }, isEnded || undefined);
      } else if (isEnded) {
        saveExternalProgress({ currentTime: currentTimeRef.current, duration: durationRef.current }, true);
      }

      if (isEnded && autoNext) {
        playNextEpisode();
      }
    };

    window.addEventListener('message', handleMessage);
    return () => window.removeEventListener('message', handleMessage);
  }, [autoNext, playNextEpisode, saveExternalProgress, flushProgress]);

  // Construct play trailer URL params
  const playParams = new URLSearchParams({
    id: mediaId.toString(),
    type: mediaType,
    title: title,
    poster: posterPath || '',
    backdrop: backdropPath || '',
  });

  // Construct streaming embed URL with initial resume timestamp
  const getEmbedUrl = () => {
    const pattern = mediaType === 'movie' ? activeServer.moviePattern : activeServer.tvPattern;
    const origin = typeof window !== 'undefined' ? window.location.origin : '';
    const logoUrl = origin ? `${origin}/logo.png` : '';
    const backUrl = origin ? `${origin}/${mediaType}/${mediaId}` : '';
    let url = pattern
      .replace('{tmdbId}', String(mediaId))
      .replace('{imdbId}', imdbId || '')
      .replace('{season}', String(selectedSeason))
      .replace('{episode}', String(selectedEpisode))
      .replace('{hex}', 'dc2626') // Red branding
      .replace('{logo}', encodeURIComponent(logoUrl))
      .replace('{backbutton}', encodeURIComponent(backUrl));

    const resumeSeconds = initialSeekTimeRef.current;
    if (resumeSeconds && resumeSeconds > 5) {
      const s = Math.floor(resumeSeconds);
      const sep = url.includes('?') ? '&' : '?';
      url += `${sep}startAt=${s}&start=${s}&t=${s}`;
    }

    return url;
  };

  const embedUrl = getEmbedUrl();

  return (
    <div className="space-y-6 md:space-y-8">
      {/* Score & Actions Row */}
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:gap-6">
        <div className="flex items-center gap-4">
          <CircularRating rating={voteAverage} size="lg" />
          <div>
            <div className="text-xl sm:text-2xl font-bold text-white">
              {Math.round(voteAverage * 10)}%
            </div>
            <div className="text-xs sm:text-sm text-white/50">User Score</div>
          </div>
        </div>
        <div className="hidden sm:block h-10 w-px bg-white/10" />
        <div className="flex items-center gap-3 flex-wrap">
          {/* Play / Resume Button */}
          {isReleased && (
            <button
              onClick={handlePlayClick}
              className={`inline-flex items-center justify-center gap-2 px-6 py-3 bg-primary hover:bg-primary-light text-white font-semibold rounded-xl transition-all hover:scale-105 shadow-lg ${
                isPlaying ? 'ring-2 ring-primary shadow-primary/40' : 'shadow-primary/30'
              }`}
            >
              <svg className="w-5 h-5" fill="currentColor" viewBox="0 0 20 20">
                <path d="M6.3 2.841A1.5 1.5 0 004 4.11v11.78a1.5 1.5 0 002.3 1.269l9.344-5.89a1.5 1.5 0 000-2.538L6.3 2.84z" />
              </svg>
              <span>{savedProgressTime > 5 && !isPlaying ? 'Resume' : 'Play'}</span>
            </button>
          )}

          {/* Restart Button */}
          {isReleased && savedProgressTime > 5 && !isPlaying && (
            <button
              onClick={handleRestartClick}
              title="Start from beginning"
              className="inline-flex items-center justify-center gap-1.5 px-4 py-3 bg-white/10 hover:bg-white/20 text-white/80 hover:text-white text-sm font-medium rounded-xl border border-white/10 transition-all hover:scale-105 shadow-md"
            >
              <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
              </svg>
              <span>Restart</span>
            </button>
          )}

          {/* Trailer Button */}
          <Link
            href={`/play?${playParams.toString()}`}
            className="inline-flex items-center justify-center gap-2 px-6 py-3 bg-primary hover:bg-primary-light text-white font-semibold rounded-xl transition-all hover:scale-105 shadow-lg shadow-primary/30"
          >
            <IconMovie className="w-5 h-5" />
            <span>Trailer</span>
          </Link>          <MediaActions mediaType={mediaType} mediaId={mediaId} />
        </div>
      </div>

      {/* Genres */}
      <div className="flex flex-wrap gap-2">
        {genres.map((genre) => (
          <Link
            key={genre.id}
            href={`/${mediaType}/genre/${genre.id}`}
            className="px-3 sm:px-4 py-1.5 sm:py-2 bg-white/5 hover:bg-primary/20 border border-white/10 hover:border-primary/40 rounded-full text-xs sm:text-sm text-white/80 hover:text-white transition-all duration-300"
          >
            {genre.name}
          </Link>
        ))}
      </div>

      {/* Server Selector (renders only when playing) */}
      {isPlaying && isReleased && (
        <div ref={playerContainerRef} className="space-y-4 scroll-mt-28">
          {/* Server Selector & Player Controls */}
          <div className="flex items-center justify-end gap-2.5 sm:gap-3">
            <span className="text-white/60 text-sm font-semibold flex items-center gap-1.5">
              <IconServer className="w-4 h-4 text-primary flex-shrink-0" />
              Server
            </span>
            <div className="relative">
              <select
                value={activeServer.name}
                onChange={handleServerChange}
                className="appearance-none bg-zinc-900/80 hover:bg-zinc-800 text-white px-3.5 py-1.5 pr-8 rounded-xl border border-white/10 hover:border-white/20 focus:border-primary/50 focus:outline-none text-sm font-semibold cursor-pointer transition-colors min-w-[150px]"
              >
                {servers.map((srv) => (
                  <option key={srv.name} value={srv.name} className="bg-zinc-900 text-white">
                    {srv.label}
                  </option>
                ))}
              </select>
              <div className="pointer-events-none absolute inset-y-0 right-0 flex items-center px-2.5 text-white/50">
                <svg className="fill-current h-3.5 w-3.5" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20">
                  <path d="M9.293 12.95l.707.707L15.657 8l-1.414-1.414L10 10.828 5.757 6.586 4.343 8z" />
                </svg>
              </div>
            </div>

            {/* Direct Fullscreen Toggle Button */}
            <button
              type="button"
              onClick={toggleFullscreen}
              aria-label={isFullscreen ? 'Exit Fullscreen' : 'Enter Fullscreen'}
              title={isFullscreen ? 'Exit Fullscreen' : 'Fullscreen'}
              className="flex items-center justify-center p-2 rounded-xl bg-zinc-900/80 hover:bg-zinc-800 text-white/80 hover:text-white border border-white/10 hover:border-white/20 transition-all hover:scale-105 active:scale-95 shadow-sm"
            >
              {isFullscreen ? (
                <IconMinimize className="w-4 h-4 text-primary" />
              ) : (
                <IconMaximize className="w-4 h-4 text-primary" />
              )}
            </button>
          </div>

          {/* Video Player */}
          <div ref={playerWrapperRef} className="relative w-full aspect-video rounded-2xl overflow-hidden shadow-2xl border border-white/10 bg-zinc-950">
            <iframe
              ref={playerIframeRef}
              key={`player-${activeServer.name}-${selectedSeason}-${selectedEpisode}`}
              src={embedUrl}
              onLoad={handleIframeLoad}
              className="w-full h-full border-none"
              allowFullScreen
              {...{
                webkitallowfullscreen: 'true',
                mozallowfullscreen: 'true',
              }}
              allow="autoplay *; encrypted-media *; fullscreen *; picture-in-picture *; accelerometer *; gyroscope *; clipboard-write *"
            />
          </div>
        </div>
      )}

      {/* TV Episode Selector */}
      {mediaType === 'tv' && validSeasons.length > 0 && (
        <div className="space-y-4 pt-2">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-2 border-b border-white/10">
            <div className="flex items-center gap-3">
              <h2 className="text-lg sm:text-xl font-semibold text-white flex items-center gap-2">
                <span className="w-1 h-4 sm:h-5 bg-primary rounded-full" />
                Episodes
              </h2>
              <span className="text-xs sm:text-sm text-white/50 font-normal">
                ({displayEpisodes.length} {displayEpisodes.length === 1 ? 'Episode' : 'Episodes'})
              </span>
            </div>

            {/* Season Selector in Episode Header */}
            {validSeasons.length > 1 && (
              <div className="flex items-center gap-2.5">
                <span className="text-xs sm:text-sm text-white/60 font-medium">Season</span>
                <div className="relative">
                  <select
                    value={selectedSeason}
                    onChange={handleSeasonChange}
                    className="appearance-none bg-zinc-900 hover:bg-zinc-800 text-white text-xs sm:text-sm font-semibold px-3.5 py-1.5 pr-8 rounded-xl border border-white/10 hover:border-white/20 focus:border-primary/50 focus:outline-none cursor-pointer transition-colors"
                  >
                    {validSeasons.map((s) => (
                      <option key={`ep-hdr-season-${s.season_number}`} value={s.season_number} className="bg-zinc-900 text-white">
                        {s.name || `Season ${s.season_number}`}
                      </option>
                    ))}
                  </select>
                  <div className="pointer-events-none absolute inset-y-0 right-0 flex items-center px-2.5 text-white/50">
                    <svg className="fill-current h-3.5 w-3.5" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20">
                      <path d="M9.293 12.95l.707.707L15.657 8l-1.414-1.414L10 10.828 5.757 6.586 4.343 8z" />
                    </svg>
                  </div>
                </div>
              </div>
            )}
          </div>

          {/* Episode Cards Grid */}
          {loadingEpisodes && episodes.length === 0 ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4 sm:gap-5">
              {Array.from({ length: Math.min(Math.max(currentSeasonDetails?.episode_count || 4, 1), 8) }).map((_, i) => (
                <div key={`skel-ep-${i}`} className="rounded-2xl p-3 border border-white/5 bg-zinc-900/40 animate-pulse space-y-3">
                  <div className="aspect-video w-full rounded-xl bg-white/5" />
                  <div className="h-4 bg-white/10 rounded w-3/4" />
                  <div className="h-3 bg-white/5 rounded w-1/2" />
                </div>
              ))}
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4 sm:gap-5">
              {displayEpisodes.map((ep) => {
                const isSelected = selectedEpisode === ep.episode_number;
                const stillUrl = ep.still_path
                  ? getImageUrl(ep.still_path, 'w500')
                  : backdropPath
                  ? getImageUrl(backdropPath, 'w500')
                  : null;

                return (
                  <button
                    key={`episode-card-${selectedSeason}-${ep.episode_number}`}
                    type="button"
                    onClick={() => handleEpisodeSelect(ep.episode_number)}
                    className={`group relative text-left rounded-2xl p-3 border transition-all duration-300 flex flex-col justify-between ${
                      isSelected
                        ? 'bg-zinc-900/95 border-primary ring-2 ring-primary/50 shadow-[0_0_25px_rgba(220,38,38,0.25)]'
                        : 'bg-zinc-900/40 hover:bg-zinc-800/80 border-white/5 hover:border-white/20 hover:shadow-xl hover:shadow-black/40 hover:-translate-y-1'
                    }`}
                  >
                    <div className="w-full">
                      {/* Thumbnail Container */}
                      <div className="relative aspect-video w-full rounded-xl overflow-hidden bg-zinc-950 mb-3 ring-1 ring-white/10 group-hover:ring-white/20">
                        {stillUrl ? (
                          <Image
                            src={stillUrl}
                            alt={ep.name || `Episode ${ep.episode_number}`}
                            fill
                            className="object-cover transition-transform duration-500 ease-out group-hover:scale-105"
                            sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, (max-width: 1280px) 33vw, 25vw"
                          />
                        ) : (
                          <div className="w-full h-full flex items-center justify-center bg-zinc-900 text-white/20">
                            <IconPlayerPlay className="w-8 h-8" />
                          </div>
                        )}

                        {/* Gradient Overlay */}
                        <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent pointer-events-none" />

                        {/* Top-Left Badge: Episode Number */}
                        <div className="absolute top-2.5 left-2.5 z-10 pointer-events-none">
                          <span className="px-2 py-0.5 rounded-md bg-black/75 backdrop-blur-md border border-white/15 text-white text-[11px] font-bold tracking-wider shadow-sm">
                            EP {ep.episode_number}
                          </span>
                        </div>

                        {/* Top-Right: Circular Rating (matching homepage movie/show cards) */}
                        {ep.vote_average > 0 && (
                          <div className="absolute top-2 right-2 z-10 drop-shadow-md pointer-events-none">
                            <CircularRating rating={ep.vote_average} size="sm" />
                          </div>
                        )}

                        {/* Runtime Badge (bottom-right of thumbnail) */}
                        {ep.runtime && ep.runtime > 0 ? (
                          <div className="absolute bottom-2 right-2 z-10 px-1.5 py-0.5 rounded bg-black/80 backdrop-blur-md border border-white/10 text-[11px] text-white/90 font-medium pointer-events-none">
                            {formatRuntime(ep.runtime)}
                          </div>
                        ) : null}

                        {/* Play Button Overlay (hover only) */}
                        {isReleased && (
                          <div className="absolute inset-0 flex items-center justify-center opacity-0 group-hover:opacity-100 bg-black/40 transition-all duration-300 pointer-events-none">
                            <div className="w-11 h-11 rounded-full flex items-center justify-center shadow-xl bg-white/20 backdrop-blur-md text-white border border-white/30 group-hover:scale-110 transition-transform duration-300">
                              <IconPlayerPlay className="w-5 h-5 fill-current ml-0.5" />
                            </div>
                          </div>
                        )}
                      </div>

                      {/* Episode Title & Details */}
                      <div className="space-y-1.5">
                        <h3
                          className={`text-sm sm:text-base font-semibold line-clamp-1 transition-colors ${
                            isSelected ? 'text-primary' : 'text-white group-hover:text-primary'
                          }`}
                        >
                          {ep.episode_number}. {ep.name || `Episode ${ep.episode_number}`}
                        </h3>

                        {/* Metadata: Air date & Runtime */}
                        <div className="flex items-center gap-2 text-xs text-white/50 font-medium">
                          {ep.air_date && <span>{formatDate(ep.air_date)}</span>}
                          {ep.air_date && ep.runtime && ep.runtime > 0 && (
                            <span className="w-1 h-1 rounded-full bg-white/30" />
                          )}
                          {ep.runtime && ep.runtime > 0 && (
                            <span>{formatRuntime(ep.runtime)}</span>
                          )}
                        </div>

                        {/* Episode Overview snippet (clamped to 2 lines) */}
                        {ep.overview ? (
                          <p className="text-xs text-white/50 line-clamp-2 leading-relaxed pt-0.5">
                            {ep.overview}
                          </p>
                        ) : null}
                      </div>
                    </div>
                  </button>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* OTT / Watch Providers */}
      <WatchProvidersSection providers={watchProviders} />

      {/* Overview */}
      <div className="space-y-2 sm:space-y-3">
        <h2 className="text-lg sm:text-xl font-semibold text-white flex items-center gap-2">
          <span className="w-1 h-4 sm:h-5 bg-primary rounded-full" />
          Overview
        </h2>
        <p className="text-sm sm:text-base lg:text-lg text-white/70 leading-relaxed">
          {overview || 'No overview available.'}
        </p>
      </div>
    </div>
  );
}
