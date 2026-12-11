// Builds llms.txt (index) and llms-full.txt (whole documentation) from the pages, in sidebar order.
const fs = require('node:fs');
const site = require('../site.js');
const path = require('node:path');

const root = path.join(__dirname, '..');
// llms.txt is read outside the site: its links must be absolute.
const siteUrl = site.url + site.baseUrl.replace(/\/$/, '');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8').replace(/\r\n/g, '\n');

function main() {
  const sidebars = require('../sidebars.js');
  const ids = (items) => items.flatMap((item) => (typeof item === 'string' ? [item] : ids(item.items)));

  const pages = ids(sidebars.docs).map((id) => {
    const [, header, body] = read(`docs/${id}.md`).match(/^---\n([\s\S]*?)\n---\n([\s\S]*)$/);
    const field = (name) => header.match(new RegExp(`^${name}: (.*)$`, 'm'))?.[1] ?? '';
    const url = field('slug') || `/${id}`;
    return { url, title: field('title'), description: field('description'), body: body.trim() };
  });

  const summary = '# GDPR Shield\n\n> Bibliothèque Java, avec ou sans Spring Boot, qui chiffre les données personnelles, '
    + 'avec une clé par personne et un effacement cryptographique. Version 0.1.0-SNAPSHOT, non publiée.\n';
  const index = pages.map((page) => `- [${page.title}](${siteUrl}${page.url}): ${page.description}`).join('\n');
  const full = pages.map((page) => `<!-- ${page.url} -->\n${page.body}`).join('\n\n---\n\n');

  // static/ only holds these ignored files, so it is absent from a fresh clone.
  fs.mkdirSync(path.join(root, 'static'), { recursive: true });
  fs.writeFileSync(path.join(root, 'static/llms.txt'),`${summary}\n## Documentation\n\n${index}\n`);
  fs.writeFileSync(path.join(root, 'static/llms-full.txt'), `${summary}\n${full}\n`);
}

main();
