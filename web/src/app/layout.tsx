import type { Metadata } from 'next';
import { Inter, Poppins } from 'next/font/google';
import { Header } from '@/components/layout/Header';
import { Footer } from '@/components/layout/Footer';
import { AuthProvider } from '@/contexts/AuthContext';
import { OneFlixCompanion, AdBlockNoticeModal } from '@/components/ui';
import './globals.css';
import { site_name, site_brand, site_url } from '../../config.js';

const inter = Inter({
  subsets: ['latin'],
  variable: '--font-inter',
});

const poppins = Poppins({
  subsets: ['latin'],
  weight: ['400', '600', '700', '800', '900'],
  variable: '--font-poppins',
});

export const runtime = 'edge';

export const metadata: Metadata = {
  metadataBase: new URL(site_url),
  title: {
    default: `${site_brand} - Watch Movies, TV Shows & Series Online`,
    template: `%s | ${site_brand}`,
  },
  description: `${site_brand} is your premier streaming destination to discover and watch the latest movies, popular TV shows, and trending web series online. Explore top-rated films, genres, and network series on ${site_brand}.`,
  keywords: [
    site_brand,
    `${site_brand} movies`,
    `${site_brand} TV shows`,
    `${site_brand} series`,
    `${site_brand} movie`,
    `${site_brand} web series`,
    `${site_brand} latest movies`,
    `${site_brand} latest TV shows`,
    `${site_brand} streaming`,
    `${site_brand} watch movies`,
    `${site_brand} watch TV shows`,
    'watch movies online',
    'stream movies',
    'stream series',
    'trending TV shows',
    'watch web series free',
  ],
  authors: [{ name: site_brand, url: site_url }],
  creator: site_brand,
  publisher: site_brand,
  icons: {
    icon: '/logo.png',
    shortcut: '/logo.png',
    apple: '/logo.png',
  },
  openGraph: {
    title: `${site_brand} - Watch Movies, TV Shows & Series Online`,
    description: `Stream the latest movies, trending TV shows, and web series on ${site_brand}. Explore popular titles and top-rated entertainment.`,
    url: site_url,
    siteName: site_brand,
    locale: 'en_US',
    type: 'website',
    images: [
      {
        url: `${site_url}/api/og/list?kind=home`,
        width: 1200,
        height: 630,
        type: 'image/png',
        alt: `${site_brand} - Trending Movies and TV Shows`,
      },
    ],
  },
  twitter: {
    card: 'summary_large_image',
    title: `${site_brand} - Watch Movies, TV Shows & Series Online`,
    description: `Stream the latest movies, trending TV shows, and web series on ${site_brand}.`,
    images: [`${site_url}/api/og/list?kind=home`],
  },
  robots: {
    index: true,
    follow: true,
    googleBot: {
      index: true,
      follow: true,
      'max-video-preview': -1,
      'max-image-preview': 'large',
      'max-snippet': -1,
    },
  },
  alternates: {
    canonical: site_url,
  },
};

const jsonLd = {
  '@context': 'https://schema.org',
  '@graph': [
    {
      '@type': 'WebSite',
      '@id': `${site_url}/#website`,
      url: site_url,
      name: site_brand,
      description: `Stream and discover the latest movies, TV shows, and web series online on ${site_brand}.`,
      publisher: {
        '@id': `${site_url}/#organization`,
      },
      potentialAction: [
        {
          '@type': 'SearchAction',
          target: {
            '@type': 'EntryPoint',
            urlTemplate: `${site_url}/search?q={search_term_string}`,
          },
          'query-input': 'required name=search_term_string',
        },
      ],
    },
    {
      '@type': 'Organization',
      '@id': `${site_url}/#organization`,
      name: site_brand,
      url: site_url,
      logo: {
        '@type': 'ImageObject',
        url: `${site_url}/logo.png`,
        width: 512,
        height: 512,
      },
      sameAs: [],
    },
    {
      '@type': 'SiteNavigationElement',
      '@id': `${site_url}/#navigation`,
      name: ['Home', 'Movies', 'TV Shows', 'Categories', 'My List'],
      url: [
        `${site_url}/`,
        `${site_url}/movie`,
        `${site_url}/tv`,
        `${site_url}/categories`,
        `${site_url}/my-list`,
      ],
    },
  ],
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en" className={`${inter.variable} ${poppins.variable}`}>
      <head>
        <link rel="manifest" href="/manifest.json" />
        <meta name="theme-color" content="#dc2626" />
        <link rel="preconnect" href="https://wsrv.nl" crossOrigin="anonymous" />
        <link rel="dns-prefetch" href="https://wsrv.nl" />
        <link rel="preconnect" href="https://image.tmdb.org" crossOrigin="anonymous" />
        <link rel="dns-prefetch" href="https://image.tmdb.org" />
        <link rel="preconnect" href="https://api.themoviedb.org" />
        <link rel="dns-prefetch" href="https://api.themoviedb.org" />
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd) }}
        />
        <script
          disable-devtool-auto=""
          src="https://cdn.jsdelivr.net/npm/disable-devtool@latest/disable-devtool.min.js"
          {...{ url: "about:blank" }}
        />
        <script
          dangerouslySetInnerHTML={{
            __html: `
              (function() {
                var isMobileOrTablet = /Android|webOS|iPhone|iPad|iPod|BlackBerry|IEMobile|Opera Mini|Mobile|Tablet|Kindle|Silk|PlayBook|BB10/i.test(navigator.userAgent) ||
                  (navigator.maxTouchPoints && navigator.maxTouchPoints > 2 && /Macintosh/.test(navigator.userAgent));

                if (isMobileOrTablet) return;

                function isInputElement(target) {
                  return !!(target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.isContentEditable));
                }

                /* Disable Right Click outside inputs */
                document.addEventListener("contextmenu", function(e) {
                  if (isInputElement(e.target)) return;
                  e.preventDefault();
                });

                /* Disable Keyboard Shortcuts outside inputs */
                document.addEventListener("keydown", function (e) {
                  if (isInputElement(e.target)) return;
                  const key = e.key.toLowerCase();
                  const code = e.code.toLowerCase();
                  if (
                    e.key === "F12" ||
                    ((e.ctrlKey || e.metaKey) && e.shiftKey && ["i","c","j","k","u"].includes(key)) ||
                    ((e.ctrlKey || e.metaKey) && e.shiftKey && ["keyi","keyc","keyj","keyk","keyu"].includes(code)) ||
                    (e.metaKey && e.altKey && ["i","j"].includes(key)) ||
                    (e.metaKey && e.altKey && ["keyi","keyj"].includes(code)) ||
                    ((e.ctrlKey || e.metaKey) && key === "u") ||
                    ((e.ctrlKey || e.metaKey) && code === "keyu")
                  ) {
                    e.preventDefault();
                  }
                });

                /* Disable Copy / Cut / Paste outside inputs */
                ["copy","cut","paste"].forEach(function(event) {
                  document.addEventListener(event, function(e) {
                    if (isInputElement(e.target)) return;
                    e.preventDefault();
                  });
                });

                /* Disable Text Selection outside inputs */
                document.addEventListener("selectstart", function(e) {
                  if (isInputElement(e.target)) return;
                  e.preventDefault();
                });

                /* Disable Drag */
                document.addEventListener("dragstart", e => e.preventDefault());

                /* Detect DevTools Open */
                setInterval(() => {
                  if (
                    window.outerHeight - window.innerHeight > 150 ||
                    window.outerWidth - window.innerWidth > 150
                  ) {
                    document.body.innerHTML = "<h1 style='color:white;background:black;height:100vh;display:flex;align-items:center;justify-content:center;'>DevTools not allowed</h1>";
                  }
                }, 1000);
              })();
            `
          }}
        />
      </head>
      <body className="font-sans antialiased bg-background min-h-screen flex flex-col">
        <AuthProvider>
          <Header />
          <main className="flex-1">{children}</main>
          <Footer />
          <OneFlixCompanion />
          <AdBlockNoticeModal />
        </AuthProvider>
      </body>
    </html>
  );
}
