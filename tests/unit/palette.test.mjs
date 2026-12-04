// Palette : textes lisibles (≥ 4,5:1, alpha composé) et couleurs qui portent une règle distinctes
// pour les trois daltonismes (ΔE ≥ 10), jamais seules (forme ou symbole en plus).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { HEROES } from '../../src/config.js';
import { DEFICIENCES, contrast, deltaE, hex, simulate } from '../support/vision.mjs';

const read = (/** @type {string} */ p) => readFileSync(new URL(`../../${p}`, import.meta.url), 'utf8');
// feuilles de style : mise en page (style.css) et habillage, un fichier par composant (src/habillage/)
const css = ['style.css', 'src/habillage/papier.css', 'src/habillage/etiquette.css', 'src/habillage/hud.css', 'src/habillage/meche.css'].map(read).join('\n');
const token = (/** @type {string} */ name) => {
  const m = css.match(new RegExp(`--${name}:\\s*(#[0-9a-fA-F]{6})\\b`));
  if (!m) throw new Error(`jeton introuvable : ${name}`);
  return hex(m[1]);
};
const BLANC = hex('#ffffff');

test('la palette de la planche : rouge papier de pétard, jaune, nuit, blanc', () => {
  assert.deepEqual(token('rouge'), hex('#d9261c'));
  assert.deepEqual(token('jaune'), hex('#f9c80e'));
  assert.deepEqual(token('nuit'), hex('#14203a'));
  assert.deepEqual(token('blanc'), BLANC);
});

test('le papier rouge (fenêtres, étiquettes du HUD) porte un texte blanc à 4,5:1 au moins', () => {
  for (const bg of ['rouge', 'rouge-fonce']) assert.ok(contrast(BLANC, token(bg)) >= 4.5, `blanc sur ${bg} : ${contrast(BLANC, token(bg)).toFixed(2)}`);
  assert.match(css, /\.papier\{[^}]*background-color:var\(--rouge\);color:var\(--blanc\)/);
  assert.match(css, /\.card\{background:var\(--rouge\);color:var\(--blanc\)/);
  // l'or ne porte jamais de petit texte sur le rouge (3,1:1) : il sert de filet, de fond d'étiquette, de vignette
  assert.ok(contrast(token('jaune'), token('rouge')) < 4.5);
  assert.doesNotMatch(css, /color:var\(--jaune\)[^}]*background:var\(--rouge/);
});

test('une seule étiquette d\'action : nuit sur or, jusque dans sa tranche sombre', () => {
  for (const bg of ['jaune', 'jaune-fonce']) assert.ok(contrast(token('nuit'), token(bg)) >= 4.5, `nuit sur ${bg} : ${contrast(token('nuit'), token(bg)).toFixed(2)}`);
  assert.match(css, /\.go\{[^}]*color:var\(--nuit\);background:linear-gradient\(var\(--jaune\)[^)]*\),var\(--jaune-fonce\) 0\)/);
  assert.match(css, /\.seg button\[aria-pressed=true\]\{background:var\(--jaune\);color:var\(--nuit\)/, 'choix retenu : étiquette d\'or');
});

test('le ticket de manège (actions secondaires) : encre rouge sur papier blanc', () => {
  assert.ok(contrast(token('rouge'), BLANC) >= 4.5);
  assert.match(css, /\.ticket\{[^}]*background:var\(--blanc\);color:var\(--rouge\)/);
});

test('la consigne du guide est une étiquette rouge et or, plus une bulle crème', () => {
  assert.match(css, /\.guide-bulle\{[^}]*background:var\(--rouge\);color:var\(--blanc\)/);
  assert.doesNotMatch(css, /#fff6e6/);
});

test('les noms des héros : en blanc sur le papier, la couleur du héros en liseré (jamais seule)', () => {
  const src = read('src/fin.js') + read('src/ui.js') + read('src/menu.js');
  assert.doesNotMatch(src, /color:\$\{[a-z.]*hero\.(col|lt)\}|color:\$\{h\.(col|lt)\}/, 'aucun texte coloré à la teinte du héros sur le rouge');
  assert.match(src, /--hc:\$\{p\.hero\.col\}/, 'liseré à la couleur du héros');
  assert.match(css, /\.card\{[^}]*box-shadow:inset 6px 0 0 var\(--hc/);
});

test('daltonisme : les quatre héros restent distincts (ΔE ≥ 10) et ont aussi un nom et un portrait', () => {
  for (const d of DEFICIENCES) for (let i = 0; i < HEROES.length; i++) for (let j = i + 1; j < HEROES.length; j++) {
    const e = deltaE(simulate(hex(HEROES[i].col), d), simulate(hex(HEROES[j].col), d));
    assert.ok(e >= 10, `${HEROES[i].name} / ${HEROES[j].name} en ${d} : ${e.toFixed(1)}`);
  }
});

test('daltonisme : la flamme de Surcharge (perce les caisses) se distingue de la flamme normale', () => {
  const render = read('src/render.js');
  assert.ok(render.includes("f.lvl>1?['#ff2fa8','#ffb0f0','#fff']:['#ff4a2a','#ffc63a','#fffbe0']"), 'couleurs des flammes');
  assert.ok(render.includes('(1+f.lvl*.08)'), 'la flamme de Surcharge est aussi plus large (forme, pas seulement couleur)');
  for (const d of DEFICIENCES) for (const [a, b] of [['#ff4a2a', '#ff2fa8'], ['#ffc63a', '#ffb0f0']]) {
    const e = deltaE(simulate(hex(a), d), simulate(hex(b), d));
    assert.ok(e >= 10, `${a} / ${b} en ${d} : ${e.toFixed(1)}`);
  }
});

test('jamais la couleur seule : étoiles pleines et vides, symbole devant la raison et la récompense', () => {
  const fin = read('src/fin.js');
  assert.ok(fin.includes("'★'.repeat(p.wins)") && fin.includes("'☆'.repeat("));
  assert.match(css, /\.pourquoi::before\{content:'⚠ '/);
  assert.match(css, /\.suite::before\{content:'★ '\}/);
  assert.match(read('src/menu.js'), /aria-pressed="\$\{/, 'le choix sélectionné est annoncé, pas seulement coloré');
});
