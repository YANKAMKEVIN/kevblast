// Fin de partie : titres qui varient, phrase qui nomme la performance, raison d'une élimination, prochaine récompense.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { TITRES_VICTOIRE, TITRE_DEFAITE, titreVictoire, estVictoire, bots, phrasePerformance, pourquoi, prochaineRecompense } from '../../src/praise.js';
import { kill, explode, placeBomb, update } from '../../src/rules.js';
import { newMatch, emptyArena } from './helpers.mjs';

test('6 à 8 titres de victoire, tous différents, qui changent d\'une partie à l\'autre', () => {
  assert.ok(TITRES_VICTOIRE.length >= 6 && TITRES_VICTOIRE.length <= 8);
  assert.equal(new Set(TITRES_VICTOIRE).size, TITRES_VICTOIRE.length);
  for (let n = 0; n < 20; n++) assert.notEqual(titreVictoire(n), titreVictoire(n + 1));
  assert.equal(new Set(Array.from({ length: TITRES_VICTOIRE.length }, (_, n) => titreVictoire(n))).size, TITRES_VICTOIRE.length);
  assert.ok(TITRES_VICTOIRE.includes(titreVictoire(-3)), 'jamais d\'indice hors liste');
  assert.ok(!TITRES_VICTOIRE.includes(TITRE_DEFAITE));
});

test('victoire seulement quand le champion est un joueur', () => {
  const S = newMatch({ humans: 1, bots: 3 });
  assert.equal(estVictoire(S.players[0]), true);
  assert.equal(estVictoire(S.players[1]), false);
});

test('les bots au singulier et au pluriel', () => {
  assert.equal(bots(1, 0), '1 bot Tranquille');
  assert.equal(bots(3, 1), '3 bots Malins');
  assert.equal(bots(2, 2), '2 bots Infernaux');
});

test('la phrase nomme le score et l\'adversaire', () => {
  const S = newMatch({ humans: 1, bots: 3 });
  const [moi, nova] = S.players;
  moi.wins = 3; nova.wins = 1;
  assert.equal(phrasePerformance(moi, S.players, 1), 'Victoire 3 manches à 1 contre 3 bots Malins.');
  nova.wins = 0;
  assert.equal(phrasePerformance(moi, S.players, 2), 'Sans perdre une seule manche contre 3 bots Infernaux : 3 manches à 0 !');
  moi.wins = 1; nova.wins = 3;
  assert.equal(phrasePerformance(nova, S.players, 1), `${nova.hero.name} l'emporte 3 manches à 1.`);
});

test('pourquoi : sa propre flamme, celle d\'un autre, ou la Finale', () => {
  const S = emptyArena([[3, 3], [3, 5]]);
  const [moi, autre] = S.players;
  placeBomb(moi, 0); explode(S.bombs[0]); update(0.01);
  assert.equal(moi.alive, false);
  assert.deepEqual(moi.ko, { kind: 'flamme', by: moi.id });
  assert.match(pourquoi(moi, S.players), /^Ta propre flamme/);
  assert.equal(autre.alive, false, 'la flamme de portée 2 atteint aussi la case (3, 5)');
  assert.match(pourquoi(autre, S.players), new RegExp(`^La flamme de ${moi.hero.name}`));
  const S2 = emptyArena([[1, 1]]);
  const p = S2.players[0];
  S2.falls.push({ x: 1, y: 1, t: 0.34 }); update(0.02);
  assert.equal(p.alive, false);
  assert.match(pourquoi(p, S2.players), /Finale/);
  p.alive = true; p.ko = null;
  assert.equal(pourquoi(p, S2.players), '');
  kill(p);
  assert.equal(pourquoi(p, S2.players), '', 'élimination sans cause connue : rien d\'inventé');
});

test('le bouclier absorbe la flamme : pas de raison à donner', () => {
  const S = emptyArena([[3, 3]]);
  const p = S.players[0]; p.shield = true;
  placeBomb(p, 0); explode(S.bombs[0]); update(0.01);
  assert.equal(p.alive, true); assert.equal(p.ko, null);
});

test('la prochaine récompense : défi suivant, palier de titres, ou revanche à portée', () => {
  assert.equal(prochaineRecompense({ victoire: true, diff: 0, heros: 'Kev', titres: 1, manquait: 0 }), 'Prochain défi : les bots Malins, dans les Réglages.');
  assert.equal(prochaineRecompense({ victoire: true, diff: 1, heros: 'Kev', titres: 1, manquait: 0 }), 'Prochain défi : les bots Infernaux, dans les Réglages.');
  assert.equal(prochaineRecompense({ victoire: true, diff: 2, heros: 'Nova', titres: 1, manquait: 0 }), 'Nova : 1 titre. Encore 2 pour en avoir 3.');
  assert.equal(prochaineRecompense({ victoire: true, diff: 2, heros: 'Pip', titres: 7, manquait: 0 }), 'Pip : 7 titres. Encore 3 pour en avoir 10.');
  assert.match(prochaineRecompense({ victoire: true, diff: 2, heros: 'Mox', titres: 120, manquait: 0 }), /légende/);
  assert.match(prochaineRecompense({ victoire: false, diff: 1, heros: 'Nova', titres: 1, manquait: 1 }), /qu'une manche/);
  assert.match(prochaineRecompense({ victoire: false, diff: 1, heros: 'Nova', titres: 1, manquait: 3 }), /Encore 3 manches/);
});
