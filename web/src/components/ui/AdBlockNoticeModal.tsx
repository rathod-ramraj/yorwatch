'use client';

import { useState, useEffect, useCallback } from 'react';
import { createPortal } from 'react-dom';
import Image from 'next/image';
import { usePathname } from 'next/navigation';
import { motion, AnimatePresence } from 'framer-motion';
import { IconX, IconShieldCheck, IconExternalLink } from '@tabler/icons-react';
import { site_name, site_brand } from '../../../config.js';

const DISMISS_KEY = `${site_name}-adblock-modal-dismissed`;
const CONTINUE_WATCHING_KEY = `${site_name}-continuewatching`;

const UBLOCK_LITE_URL =
  'https://chromewebstore.google.com/detail/ublock-origin-lite/ddkjiahejlhfcafbddmgiahcphecmpfh';
const BRAVE_DOWNLOAD_URL = 'https://brave.com/download/';

export function AdBlockNoticeModal() {
  const pathname = usePathname();
  const [isMounted, setIsMounted] = useState(false);
  const [isOpen, setIsOpen] = useState(false);

  const handleDismiss = useCallback(() => {
    setIsOpen(false);
    try {
      localStorage.setItem(DISMISS_KEY, 'true');
    } catch {
      // Ignore storage errors
    }
  }, []);

  useEffect(() => {
    setIsMounted(true);
  }, []);

  useEffect(() => {
    if (!isMounted) return;

    let cancelled = false;
    let pollTimer: NodeJS.Timeout | undefined;
    let openTimer: NodeJS.Timeout | undefined;

    const checkAndShow = async () => {
      try {
        if (localStorage.getItem(DISMISS_KEY) === 'true') {
          return;
        }

        // Do not interrupt existing returning users who already have watch history
        const existingHistory = localStorage.getItem(CONTINUE_WATCHING_KEY);
        if (existingHistory) {
          try {
            const parsed = JSON.parse(existingHistory);
            if (Array.isArray(parsed) && parsed.length > 0) {
              localStorage.setItem(DISMISS_KEY, 'true');
              return;
            }
          } catch {
            // Ignore parse errors
          }
        }

        // Skip if already browsing in Brave
        const nav = navigator as Navigator & {
          brave?: { isBrave?: () => Promise<boolean> };
        };
        if (nav.brave?.isBrave) {
          const isBrave = await nav.brave.isBrave().catch(() => false);
          if (isBrave) {
            localStorage.setItem(DISMISS_KEY, 'true');
            return;
          }
        }
      } catch {
        return;
      }

      if (cancelled) return;

      const scheduleOpen = (delayMs: number) => {
        openTimer = setTimeout(() => {
          if (!cancelled) {
            setIsOpen(true);
          }
        }, delayMs);
      };

      // On '/', wait for SplashProvider's intro splash to finish before showing
      let waitingForSplash = false;
      try {
        if (pathname === '/' && sessionStorage.getItem('introPlayed') !== 'true') {
          waitingForSplash = true;
        }
      } catch {
        // Ignore storage errors
      }

      if (!waitingForSplash) {
        scheduleOpen(450);
        return;
      }

      const startedAt = Date.now();
      pollTimer = setInterval(() => {
        if (cancelled) return;
        let introDone = false;
        try {
          introDone = sessionStorage.getItem('introPlayed') === 'true';
        } catch {
          introDone = true;
        }
        if (introDone || Date.now() - startedAt > 5000) {
          if (pollTimer) clearInterval(pollTimer);
          scheduleOpen(300);
        }
      }, 250);
    };

    checkAndShow();

    return () => {
      cancelled = true;
      if (pollTimer) clearInterval(pollTimer);
      if (openTimer) clearTimeout(openTimer);
    };
  }, [isMounted, pathname]);

  useEffect(() => {
    if (!isOpen) return;

    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        handleDismiss();
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen, handleDismiss]);

  if (!isMounted || typeof document === 'undefined') {
    return null;
  }

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          className="fixed inset-0 z-[99999] flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="adblock-notice-title"
        >
          {/* Backdrop */}
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={handleDismiss}
            className="absolute inset-0 bg-black/80 backdrop-blur-md"
          />

          {/* Modal Card */}
          <motion.div
            initial={{ opacity: 0, scale: 0.92, y: 24 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.92, y: 24 }}
            transition={{ type: 'spring', stiffness: 400, damping: 30 }}
            className="relative w-full max-w-lg mx-auto"
          >
            <div className="relative bg-gradient-to-b from-[#1a1a1a] to-[#0a0a0a] rounded-3xl border border-white/10 p-6 sm:p-8 shadow-[0_25px_80px_rgba(0,0,0,0.85)]">
              {/* Top-Right Close Button */}
              <button
                type="button"
                onClick={handleDismiss}
                aria-label="Dismiss recommendation"
                className="absolute top-4 right-4 p-2 rounded-full bg-white/5 hover:bg-white/10 text-white/50 hover:text-white transition-colors"
              >
                <IconX className="w-5 h-5" />
              </button>

              {/* Header */}
              <div className="text-center mb-6">
                <div className="w-14 h-14 mx-auto mb-4 rounded-2xl bg-primary/15 border border-primary/30 flex items-center justify-center shadow-lg shadow-primary/10">
                  <IconShieldCheck className="w-7 h-7 text-primary" />
                </div>
                <h2
                  id="adblock-notice-title"
                  className="text-xl sm:text-2xl font-bold text-white mb-2"
                >
                  Block Ads &amp; Popups
                </h2>
                <p className="text-white/60 text-sm leading-relaxed">
                  Third-party video players may show popups or redirects. For the cleanest {site_brand} streaming experience, we recommend:
                </p>
              </div>

              {/* Recommendation Cards */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 mb-6">
                <a
                  href={BRAVE_DOWNLOAD_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="group flex sm:flex-col items-center sm:text-center gap-3.5 sm:gap-3 p-4 rounded-2xl bg-white/5 hover:bg-white/10 border border-white/10 hover:border-primary/40 transition-all"
                >
                  <div className="relative w-11 h-11 flex-shrink-0 rounded-xl bg-black border border-white/10 p-1.5 flex items-center justify-center">
                    <Image
                      src="/Brave-web-browser.webp"
                      alt="Brave Browser"
                      width={32}
                      height={32}
                      className="w-8 h-8 object-contain"
                    />
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="text-sm font-semibold text-white group-hover:text-primary-light transition-colors">
                      Brave Browser
                    </div>
                    <p className="text-xs text-white/50 mt-0.5">
                      Built-in ad &amp; popup blocker
                    </p>
                  </div>
                  <span className="inline-flex items-center gap-1 text-xs font-medium text-primary-light flex-shrink-0">
                    Get Brave
                    <IconExternalLink className="w-3.5 h-3.5" />
                  </span>
                </a>

                <a
                  href={UBLOCK_LITE_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="group flex sm:flex-col items-center sm:text-center gap-3.5 sm:gap-3 p-4 rounded-2xl bg-white/5 hover:bg-white/10 border border-white/10 hover:border-primary/40 transition-all"
                >
                  <div className="relative w-11 h-11 flex-shrink-0 rounded-xl bg-black/40 border border-white/10 p-1.5 flex items-center justify-center">
                    <Image
                      src="/ublock-origin.svg"
                      alt="uBlock Origin Lite"
                      width={32}
                      height={32}
                      className="w-8 h-8 object-contain"
                    />
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="text-sm font-semibold text-white group-hover:text-primary-light transition-colors">
                      uBlock Origin Lite
                    </div>
                    <p className="text-xs text-white/50 mt-0.5">
                      Lightweight Chrome extension
                    </p>
                  </div>
                  <span className="inline-flex items-center gap-1 text-xs font-medium text-primary-light flex-shrink-0">
                    Add Extension
                    <IconExternalLink className="w-3.5 h-3.5" />
                  </span>
                </a>
              </div>

              {/* Primary Dismiss Button */}
              <button
                type="button"
                onClick={handleDismiss}
                className="w-full py-3.5 rounded-xl bg-primary hover:bg-primary-light text-white font-semibold text-sm transition-all hover:scale-[1.01] active:scale-[0.99] shadow-lg shadow-primary/30"
              >
                Got it, Continue to {site_brand}
              </button>
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>,
    document.body
  );
}
