// Habillage « papier de pétard et fête foraine » : le verbe, les étiquettes et tickets, la mèche
// (minuteur et mouvement signature), coupée sous prefers-reduced-motion, et la police embarquée.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync } from 'node:fs';
import { VERBE, htmlMecheBouton, htmlMinuteur, resteMeche, texteTemps } from '../../src/habillage/meche.js';
import { etiquette, ticket } from '../../src/habillage/etiquette.js';
import { ROUND } from '../../src/config.js';

const read = (/** @type {string} */ p) => readFileSync(new URL(`../../${p}`, import.meta.url), 'utf8');

test('le verbe du jeu remplace « Jouer » sur le bouton principal de l\'accueil', () => {
  assert.equal(VERBE, 'Allumer la mèche');
  const menu = read('src/menu.js');
  assert.match(menu, /etiquette\('play', VERBE, \{ classe: 'principal', testid: 'principal', meche: htmlMecheBouton\(\) \}\)/);
  assert.doesNotMatch(menu, />Jouer</);
  assert.match(menu, /ticket\('reglages', 'Réglages et commandes'\)/, 'les réglages restent une seule entrée, sur un ticket');
  assert.match(menu, /aria-label="Héros précédent"/); assert.match(menu, /aria-label="Héros suivant"/);
});

test('étiquette d\'action : un vrai bouton .go, la mèche à côté (décorative, hors du bouton)', () => {
  const h = etiquette('play', VERBE, { classe: 'principal', testid: 'principal', meche: htmlMecheBouton() });
  assert.match(h, /<button class="go principal" id="play" data-testid="principal">Allumer la mèche<\/button>/);
  assert.match(h, /<span class="meche-cta" aria-hidden="true">/);
  assert.ok(h.indexOf('meche-cta') < h.indexOf('<button'), 'la mèche n\'est pas dans le bouton : son nom accessible reste le verbe');
  assert.equal(etiquette('again', 'Rejouer'), '<button class="go" id="again">Rejouer</button>');
});

test('ticket de manège : bouton secondaire sans .go, talon décoratif, nom accessible explicite si besoin', () => {
  const t = ticket('tomenu', 'Menu');
  assert.match(t, /^<button class="ticket" id="tomenu">/);
  assert.doesNotMatch(t, /class="go/);
  assert.match(t, /<span class="talon" aria-hidden="true">★<\/span><span class="ticket-txt">Menu<\/span>/);
  const f = ticket('fermer', '✕', { label: 'Fermer les réglages', talon: '' });
  assert.match(f, /aria-label="Fermer les réglages"/);
  assert.match(ticket('x', 'a', { label: 'dit "oui" & non' }), /aria-label="dit &quot;oui&quot; &amp; non"/);
});

test('une seule étiquette d\'action par écran (fins de partie, pause) : la suite est un ticket', () => {
  for (const f of ['src/fin.js', 'src/ui.js']) {
    const src = read(f);
    assert.doesNotMatch(src, /class="go alt"/, `${f} : plus de bouton secondaire sombre`);
  }
  assert.match(read('src/fin.js'), /etiquette\('again', victoire \? 'Rejouer' : 'Revanche'\)\}\$\{ticket\('tomenu', 'Menu'\)\}/);
  assert.match(read('src/ui.js'), /etiquette\('resume', 'Reprendre'\)\}\$\{ticket\('quit', 'Quitter la partie'\)\}/);
});

test('minuteur : le temps affiché, puis la Finale quand la mèche est consumée', () => {
  assert.equal(texteTemps(120), '2:00');
  assert.equal(texteTemps(61.4), '1:01');
  assert.equal(texteTemps(9.9), '0:09');
  assert.equal(texteTemps(0), 'FINALE !');
  assert.equal(texteTemps(-3), 'FINALE !');
  assert.match(htmlMinuteur(), /data-temps/);
});

test('minuteur : la mèche se consume de 1 à 0, par pas, sans jamais sortir des bornes', () => {
  assert.equal(resteMeche(ROUND, ROUND), 1);
  assert.equal(resteMeche(0, ROUND), 0);
  assert.equal(resteMeche(-5, ROUND), 0);
  assert.equal(resteMeche(ROUND + 5, ROUND), 1);
  let avant = 1;
  for (let t = ROUND; t >= 0; t -= 0.1) { const r = resteMeche(t, ROUND); assert.ok(r <= avant + 1e-9); avant = r; }
  // pas d'une demi-seconde : la page n'est réécrite que 240 fois par manche
  assert.equal(new Set(Array.from({ length: 1201 }, (_, i) => resteMeche(i / 10, ROUND))).size, 241);
});

test('le mouvement signature ne bouge qu\'en transform/opacity et s\'arrête en prefers-reduced-motion', () => {
  const css = read('src/habillage/meche.css');
  for (const k of ['ondule', 'gresille', 'braise', 'braise2', 'pulse']) {
    const m = css.match(new RegExp(`@keyframes ${k}\\{([\\s\\S]*?)\\}\\}`));
    assert.ok(m, `@keyframes ${k}`);
    for (const [, prop] of m[1].matchAll(/([a-z-]+):/g)) assert.ok(['transform', 'opacity'].includes(prop), `${k} anime ${prop}`);
  }
  const rm = css.slice(css.indexOf('@media(prefers-reduced-motion:reduce)'));
  assert.ok(rm.length > 30, 'bloc prefers-reduced-motion présent');
  for (const sel of ['.cordelette', '.etincelle .eclats', '.braise', '#clock.final .temps']) assert.ok(rm.includes(sel), `${sel} coupé en mouvement réduit`);
  assert.match(rm, /animation:none/);
  assert.doesNotMatch(css, /transition/, 'la mèche du minuteur avance par pas, sans transition en continu');
  assert.match(css, /#clock\[hidden\]\{display:none\}/);
});

test('la police de titre Rubik Mono One est embarquée (latin + latin-ext, woff2), avec sa licence OFL', () => {
  for (const f of ['rubik-mono-one-latin.woff2', 'rubik-mono-one-latin-ext.woff2', 'OFL-rubik-mono-one.txt']) assert.ok(existsSync(new URL(`../../fonts/${f}`, import.meta.url)), f);
  assert.match(read('fonts/OFL-rubik-mono-one.txt'), /SIL Open Font License, Version 1\.1/);
  const fonts = read('fonts/fonts.css');
  assert.equal((fonts.match(/font-family:'Rubik Mono One'/g) || []).length, 2);
  assert.doesNotMatch(fonts + read('style.css'), /Lilita/, 'l\'ancienne police de titre est retirée');
  assert.doesNotMatch(read('src/render.js'), /Lilita/);
});

test('composants retirés : plus de bouton secondaire sombre, plus de flou plein écran', () => {
  const css = ['style.css', 'src/habillage/papier.css', 'src/habillage/etiquette.css', 'src/habillage/hud.css', 'src/habillage/meche.css'].map(read).join('\n');
  assert.doesNotMatch(css, /\.go\.alt/);
  assert.doesNotMatch(css, /backdrop-filter/);
  assert.doesNotMatch(css, /\.lien\{/);
  // cibles tactiles : 48 px au moins pour les nouveaux boutons
  assert.match(css, /\.ticket\{[^}]*min-height:48px/);
  assert.match(css, /\.ib,\.fleche\{[^}]*min-width:48px;height:48px/);
  assert.match(css, /\.seg button\{[^}]*min-width:48px;min-height:48px/);
  // focus clavier visible, dessiné à l'intérieur (clip-path et mask coupent l'extérieur)
  for (const sel of ['.go:focus-visible', '.ticket:focus-visible', '.ib:focus-visible,.fleche:focus-visible', '.seg button:focus-visible', '.heroes button:focus-visible']) assert.ok(css.includes(`${sel}{box-shadow:inset`), sel);
});
