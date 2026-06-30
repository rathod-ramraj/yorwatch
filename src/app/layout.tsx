import type { Metadata } from 'next';
import { Inter, Poppins } from 'next/font/google';
import { Header } from '@/components/layout/Header';
import { Footer } from '@/components/layout/Footer';
import { AuthProvider } from '@/contexts/AuthContext';
import './globals.css';
import { site_name } from '../../config.js';

const inter = Inter({
  subsets: ['latin'],
  variable: '--font-inter',
});

const poppins = Poppins({
  subsets: ['latin'],
  weight: ['400', '600', '700', '800', '900'],
  variable: '--font-poppins',
});

export const metadata: Metadata = {
  title: {
    default: `${site_name} - Discover Movies & TV Shows`,
    template: `%s | ${site_name}`,
  },
  description: `Discover and explore movies and TV shows with ${site_name} - a minimal, cinematic browsing experience.`,
  keywords: ['movies', 'tv shows', 'streaming', 'discover', 'trending'],
  authors: [{ name: site_name }],
  icons: {
    icon: '/logo.png',
    shortcut: '/logo.png',
    apple: '/logo.png',
  },
  openGraph: {
    title: site_name,
    description: 'Discover and explore movies and TV shows',
    type: 'website',
    images: ['/logo.png'],
  },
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
        <script
          dangerouslySetInnerHTML={{
            __html: `
              (function() {
                // Layer 1 & 8: Early Detection & Debugger Pause Detection
                const isDevToolsOpen = () => {
                  const start = performance.now();
                  debugger;
                  return performance.now() - start > 100;
                };
                if (isDevToolsOpen()) {
                  window.location.href = 'about:blank';
                }

                // Layer 2: Keyboard Shortcuts Blocking
                const handleKeyDown = (e) => {
                  const isBlocked = 
                    e.key === 'F12' ||
                    (e.key === 'I' && (e.ctrlKey || e.metaKey) && e.shiftKey) ||
                    (e.key === 'J' && (e.ctrlKey || e.metaKey) && e.shiftKey) ||
                    (e.key === 'C' && (e.ctrlKey || e.metaKey) && e.shiftKey) ||
                    (e.key === 'K' && (e.ctrlKey || e.metaKey) && e.shiftKey) ||
                    (e.key === 'u' && (e.ctrlKey || e.metaKey)) ||
                    (e.key === 'p' && (e.ctrlKey || e.metaKey));

                  if (isBlocked) {
                    e.preventDefault();
                    e.stopPropagation();
                    return false;
                  }
                };
                document.addEventListener('keydown', handleKeyDown, true);

                // Layer 3: Right Click Blocking
                document.addEventListener('contextmenu', (e) => {
                  e.preventDefault();
                  e.stopPropagation();
                  return false;
                }, true);

                // Layer 4: Copy/Paste/Cut Blocking
                ['copy', 'cut', 'paste'].forEach(event => {
                  document.addEventListener(event, (e) => {
                    e.preventDefault();
                    return false;
                  }, true);
                });

                // Layer 5 & 9: Disable Text Selection & Drag
                document.addEventListener('selectstart', (e) => {
                  e.preventDefault();
                  return false;
                }, true);
                document.addEventListener('dragstart', (e) => {
                  e.preventDefault();
                  return false;
                }, true);

                // Layer 6: DevTools Window Size Detection
                setInterval(() => {
                  if (
                    window.outerWidth - window.innerWidth > 200 ||
                    window.outerHeight - window.innerHeight > 200
                  ) {
                    document.body.innerHTML = '';
                    window.location.href = 'about:blank';
                  }
                }, 500);

                // Layer 7: Console Override
                try {
                  console.log = () => { window.location.href = 'about:blank'; };
                  console.warn = () => { window.location.href = 'about:blank'; };
                  console.error = () => { window.location.href = 'about:blank'; };
                  console.info = () => { window.location.href = 'about:blank'; };
                } catch (e) {}

                // Layer 10: Continuous Debugger Check Loop
                setInterval(() => {
                  const before = performance.now();
                  debugger;
                  if (performance.now() - before > 50) {
                    window.location.href = 'about:blank';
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
        </AuthProvider>
      </body>
    </html>
  );
}
