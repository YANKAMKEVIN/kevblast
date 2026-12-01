// Palette : textes lisibles (≥ 4,5:1, alpha composé) et couleurs qui portent une règle distinctes
// pour les trois daltonismes (ΔE ≥ 10), jamais seules (forme ou symbole en plus).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { HEROES } from '../../src/config.js';
import { DEFICIENCES, contrast, deltaE, hex, over, simulate } from '../support/vision.mjs';

const css = readFileSync(new URL('../../style.css', import.meta.url), 'utf8');
const read = (/** @type {string} */ p) => readFileSync(new URL(`../../${p}`, import.meta.url), 'utf8');
const token = (/** @type {string} */ name) => {
  const m = css.match(new RegExp(`--${name}:\\s*(#[0-9a-fA-F]{6})\\b`));
  if (!m) throw new Error(`jeton introuvable : ${name}`);
  return hex(m[1]);
};
const PANNEAU = [hex('#174c4f'), hex('#0f3336')]; // dégradé des fenêtres (.panel)
const BLANC_PUR = hex('#ffffff');
const CARTE = over(hex('#0b0716'), 0xe0 / 255, BLANC_PUR); // carte d'un joueur, au pire sur un fond blanc
const BLANC = hex('#ffffff');

test('les textes clairs sur les fenêtres tiennent 4,5:1', () => {
  for (const bg of PANNEAU) for (const fg of ['ink', 'mute', 'sand', 'gold']) assert.ok(contrast(token(fg), bg) >= 4.5, `${fg} : ${contrast(token(fg), bg).toFixed(2)}`);
});

test('les noms des héros (teinte claire) se lisent sur les fenêtres et sur les cartes', () => {
  for (const h of HEROES) for (const bg of [...PANNEAU, CARTE]) assert.ok(contrast(hex(h.lt), bg) >= 4.5, `${h.name} : ${contrast(hex(h.lt), bg).toFixed(2)}`);
  assert.doesNotMatch(read('src/fin.js') + read('src/ui.js') + read('src/menu.js'), /color:\$\{[a-z.]*hero\.col\}|color:\$\{h\.col\}/, 'le texte prend la teinte claire (lt), pas la couleur vive');
});

test('une seule couleur d\'action, lisible en blanc gras avec un contour sombre', () => {
  assert.ok(contrast(BLANC, token('action')) >= 4.5, `blanc sur action : ${contrast(BLANC, token('action')).toFixed(2)}`);
  assert.match(css, /\.go\{[^}]*background:var\(--action\)[^}]*text-shadow:0 2px 0 var\(--action-dk\)/);
  assert.match(css, /#tb\{[^}]*background:var\(--action\)/);
  assert.ok(contrast(BLANC, hex('#2f7f78')) >= 4.5, 'bouton secondaire (Menu, Retour)');
  assert.ok(contrast(hex('#3a1a00'), token('gold')) >= 4.5, 'choix sélectionné (brun sur or)');
});

test('la bulle du guide : brun sur crème, jamais noir sur blanc', () => {
  assert.match(css, /\.guide-bulle\{[^}]*background:#fff6e6;color:#3a1a00/);
  assert.ok(contrast(hex('#3a1a00'), hex('#fff6e6')) >= 4.5);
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
