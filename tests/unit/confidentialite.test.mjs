// Page de confidentialité exigée par Google Play, publiée avec le site (GitHub Pages).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { CONTACT, URL_CONFIDENTIALITE } from '../../src/liens.js';

const page = readFileSync(new URL('../../confidentialite.html', import.meta.url), 'utf8');
const menu = readFileSync(new URL('../../src/menu.js', import.meta.url), 'utf8');

test('donne une adresse de contact joignable, la même que celle du jeu', () => {
  assert.ok(page.includes(`mailto:${CONTACT}`));
});

test('nomme le jeu et son éditeur', () => {
  assert.ok(page.includes('KEVBLAST'));
  assert.ok(page.includes('Kevin Creations'));
  assert.ok(!/Kevlegende/i.test(page), 'aucun reste de la page d\'un autre jeu');
});

test('est en français, lisible sur mobile et sans script ni traceur', () => {
  assert.match(page, /<html lang="fr">/);
  assert.ok(page.includes('name="viewport"'));
  assert.doesNotMatch(page, /<script/i);
  assert.doesNotMatch(page, /\b(?:src|href)="https?:/i, 'rien n\'est chargé d\'un autre site');
});

test('les réglages ouvrent la page publiée dans le navigateur', () => {
  assert.equal(URL_CONFIDENTIALITE, 'https://yankamkevin.github.io/kevblast/confidentialite.html');
  assert.match(menu, /href="\$\{URL_CONFIDENTIALITE\}" target="_blank" rel="noopener"/);
});
