// @ts-check

/** @type {import('@docusaurus/types').Config} */
const config = {
  title: 'Spring GDPR',
  tagline: 'Protéger les données personnelles en Java et Spring Boot',
  // To be changed once the site is published.
  url: 'http://localhost:3000',
  baseUrl: '/',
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
      title: 'Spring GDPR',
      items: [
        { to: '/demarrage/installation', label: 'Démarrer', position: 'left' },
        { to: '/exemples', label: 'Exemples', position: 'left' },
        { to: '/ia', label: 'Avec une IA', position: 'left' },
        { type: 'localeDropdown', position: 'right' },
        { href: 'pathname:///llms.txt', label: 'llms.txt', position: 'right' },
      ],
    },
    prism: { additionalLanguages: ['java', 'yaml', 'sql', 'hcl', 'bash', 'powershell'] },
  },
};

export default config;
