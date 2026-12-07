// @ts-check

const category = (label, items) => ({ type: 'category', label, collapsed: false, items });

/** @type {import('@docusaurus/plugin-content-docs').SidebarsConfig} */
const sidebars = {
  docs: [
    'introduction',
    'concepts',
    category('Démarrer', [
      'demarrage/installation',
      'demarrage/java',
      'demarrage/spring-boot',
    ]),
    category("Guide d'utilisation", ['guide/annotations', 'guide/proprietaire', 'guide/types']),
    category('Intégrations', [
      'integrations/jpa',
      'integrations/jdbc',
      'integrations/mongodb',
      'integrations/redis',
      'integrations/mybatis-jooq-r2dbc',
      'integrations/keycloak',
      'integrations/kms',
    ]),
    category('Fonctions', [
      'fonctions/effacement',
      'fonctions/recherche',
      'fonctions/export',
      'fonctions/retention',
      'fonctions/audit',
      'fonctions/migration',
      'fonctions/cles',
    ]),
    category('Référence', [
      'reference/configuration',
      'reference/api',
      'reference/adaptateurs',
      'reference/compatibilite',
    ]),
    'securite',
    'production',
    'depannage',
    'exemples',
    'ia',
  ],
};

module.exports = sidebars;
