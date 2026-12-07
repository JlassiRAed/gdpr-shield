// @ts-check
import site from './site.js';

/** @type {import('@docusaurus/types').Config} */
const config = {
  title: 'GDPR Shield',
  tagline: 'Protéger les données personnelles en Java, avec ou sans Spring Boot',
  url: site.url,
  baseUrl: site.baseUrl,
  organizationName: site.organizationName,
  projectName: site.projectName,
  // GitHub Pages adds a trailing slash by default: fix the choice to keep links stable.
  trailingSlash: false,
  onBrokenLinks: 'throw',
  onBrokenAnchors: 'throw',
  i18n: {
    defaultLocale: 'fr',
    locales: ['fr', 'en'],
    localeConfigs: { fr: { label: 'Français' }, en: { label: 'English' } },
  },
  markdown: {
    // .md files are plain Markdown: "<" and "{" need no escaping.
    format: 'detect',
    mermaid: true,
    hooks: { onBrokenMarkdownLinks: 'throw' },
  },
  themes: ['@docusaurus/theme-mermaid'],
  clientModules: ['./src/load-d3-transition.js'],
  presets: [
    [
      'classic',
      /** @type {import('@docusaurus/preset-classic').Options} */
      ({
        docs: { routeBasePath: '/', sidebarPath: './sidebars.js' },
        blog: false,
        theme: { customCss: './src/css/custom.css' },
      }),
    ],
  ],
  themeConfig: {
    navbar: {
      title: 'GDPR Shield',
      items: [
        { to: '/demarrage/installation', label: 'Démarrer', position: 'left' },
        { to: '/exemples', label: 'Exemples', position: 'left' },
        { to: '/ia', label: 'Avec une IA', position: 'left' },
        { type: 'localeDropdown', position: 'right' },
        { href: `pathname://${site.baseUrl}llms.txt`, label: 'llms.txt', position: 'right' },
        { href: `https://github.com/${site.organizationName}/${site.projectName}`, label: 'GitHub', position: 'right' },
      ],
    },
    prism: { additionalLanguages: ['java', 'yaml', 'sql', 'hcl', 'bash', 'powershell'] },
  },
};

export default config;
