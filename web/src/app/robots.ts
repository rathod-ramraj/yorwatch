import { MetadataRoute } from 'next';
import { site_url } from '../../config.js';

export default function robots(): MetadataRoute.Robots {
  const baseUrl = site_url;

  return {
    rules: [
      {
        userAgent: '*',
        allow: '/',
        disallow: [
          '/api/',
          '/play',
          '/my-list',
          '/login',
        ],
      },
    ],
    sitemap: `${baseUrl}/sitemap.xml`,
  };
}
