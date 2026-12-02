import Link from 'next/link';
import Image from 'next/image';
import { site_name, site_brand } from '../../../config.js';
import { DownloadButton } from './DownloadButton';

export function Footer() {
  return (
    <footer className="bg-black border-t border-white/5 mt-16">
      <div className="px-4 md:px-8 lg:px-12 py-10">
        <div className="max-w-7xl mx-auto space-y-8">
          {/* Top Section */}
          <div className="flex flex-col md:flex-row items-center justify-between gap-6">
            {/* Left - Logo and Description */}
            <div className="flex flex-col items-center md:items-start gap-3">
              <Link href="/" className="flex items-center gap-2">
                <div className="w-9 h-9 rounded-full overflow-hidden ring-2 ring-primary/30">
                  <Image
                    src="/logo.png"
                    alt={site_name}
                    width={36}
                    height={36}
                    className="w-full h-full object-cover"
                  />
                </div>
                <span className="text-xl font-bold bg-gradient-to-r from-primary to-red-400 bg-clip-text text-transparent">
                  {site_name}
                </span>
              </Link>
              <p className="text-white/40 text-sm text-center md:text-left max-w-sm">
                Stream and discover the latest movies, popular TV shows, and trending web series online on {site_brand}.
              </p>
            </div>

            {/* Right - Credits and App Download */}
            <div className="flex flex-col items-center md:items-end gap-3">
              <div className="flex items-center gap-1 text-sm text-white/50">
                <span>Made with</span>
                <span className="text-red-500">❤️</span>
                <span>by</span>
                <span className="text-white font-medium">DIAMOND STAR</span>
              </div>
              <DownloadButton />
            </div>
          </div>

          {/* Quick Links / Crawl Pathways for SEO */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-6 pt-6 border-t border-white/5 text-xs">
            <div className="space-y-2">
              <div className="font-semibold text-white/70 uppercase tracking-wider">Explore</div>
              <ul className="space-y-1.5 text-white/40">
                <li><Link href="/" className="hover:text-white transition-colors">Home</Link></li>
                <li><Link href="/movie" className="hover:text-white transition-colors">Movies</Link></li>
                <li><Link href="/tv" className="hover:text-white transition-colors">TV Shows</Link></li>
                <li><Link href="/categories" className="hover:text-white transition-colors">Categories</Link></li>
                <li><Link href="/search" className="hover:text-white transition-colors">Search Titles</Link></li>
              </ul>
            </div>

            <div className="space-y-2">
              <div className="font-semibold text-white/70 uppercase tracking-wider">Movie Genres</div>
              <ul className="space-y-1.5 text-white/40">
                <li><Link href="/genre/28" className="hover:text-white transition-colors">Action Movies</Link></li>
                <li><Link href="/genre/35" className="hover:text-white transition-colors">Comedy Movies</Link></li>
                <li><Link href="/genre/18" className="hover:text-white transition-colors">Drama Movies</Link></li>
                <li><Link href="/genre/878" className="hover:text-white transition-colors">Sci-Fi Movies</Link></li>
                <li><Link href="/genre/27" className="hover:text-white transition-colors">Horror Movies</Link></li>
              </ul>
            </div>

            <div className="space-y-2">
              <div className="font-semibold text-white/70 uppercase tracking-wider">Series Genres</div>
              <ul className="space-y-1.5 text-white/40">
                <li><Link href="/tv/genre/10759" className="hover:text-white transition-colors">Action & Adventure</Link></li>
                <li><Link href="/tv/genre/35" className="hover:text-white transition-colors">Comedy Series</Link></li>
                <li><Link href="/tv/genre/18" className="hover:text-white transition-colors">Drama Series</Link></li>
                <li><Link href="/tv/genre/80" className="hover:text-white transition-colors">Crime Series</Link></li>
                <li><Link href="/tv/genre/10765" className="hover:text-white transition-colors">Sci-Fi & Fantasy</Link></li>
              </ul>
            </div>

            <div className="space-y-2">
              <div className="font-semibold text-white/70 uppercase tracking-wider">Networks & Studios</div>
              <ul className="space-y-1.5 text-white/40">
                <li><Link href="/network/213" className="hover:text-white transition-colors">Netflix</Link></li>
                <li><Link href="/network/2739" className="hover:text-white transition-colors">Disney+</Link></li>
                <li><Link href="/network/49" className="hover:text-white transition-colors">HBO</Link></li>
                <li><Link href="/studio/420" className="hover:text-white transition-colors">Marvel Studios</Link></li>
                <li><Link href="/studio/174" className="hover:text-white transition-colors">Warner Bros.</Link></li>
              </ul>
            </div>
          </div>

          {/* Bottom - Powered by TMDB & Disclaimer */}
          <div className="flex flex-col items-center justify-center gap-3 pt-6 border-t border-white/5 text-center">
            <div className="flex items-center gap-3 text-white/30 text-xs">
              <span>Powered by</span>
              <a
                href="https://www.themoviedb.org/"
                target="_blank"
                rel="noopener noreferrer"
                className="text-white/50 hover:text-white transition-colors"
              >
                <img
                  src="/tmdb.svg"
                  alt="The Movie Database"
                  className="h-3 md:h-4 w-auto"
                  draggable={false}
                />
              </a>
            </div>
            <p className="text-white/30 text-[11px] sm:text-xs leading-relaxed max-w-2xl">
              Disclaimer: This product uses the TMDB API but is not endorsed or certified by TMDB. {site_brand} does not host, upload, or store any content on its servers — we only aggregate publicly available metadata and third-party links.
            </p>
          </div>
        </div>
      </div>
    </footer>
  );
}
