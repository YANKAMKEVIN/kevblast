// Premier geste guidé : la main désigne BOUM (ou Espace) tant que le joueur 1 n'a pas posé de pétard.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { guideStep, premierGesteFait, GUIDE_TEXTE, HAND_PATH, HAND_TIP } from '../../src/guide.js';
import { pressBomb, releaseBomb } from '../../src/rules.js';
import { newMatch } from './helpers.mjs';

const partie = () => newMatch({ humans: 1, bots: 3 });

test('nouvelle partie en cours : la main désigne BOUM au doigt, Espace au clavier', () => {
  const S = partie();
  assert.deepEqual(guideStep(S, false, true), { cible: 'tb', texte: GUIDE_TEXTE.tb });
  assert.deepEqual(guideStep(S, false, false), { cible: 'espace', texte: GUIDE_TEXTE.espace });
  assert.match(GUIDE_TEXTE.tb, /BOUM/);
});

test('pas de main pendant le compte à rebours, la pause, le menu, ni si le joueur a sauté', () => {
  const S = partie();
  for (const mode of ['countdown', 'demo', 'menu', 'roundEnd', 'over']) assert.equal(guideStep({ ...S, mode }, false, true), null, mode);
  assert.equal(guideStep({ ...S, paused: true }, false, true), null);
  S.players[0].alive = false;
  assert.equal(guideStep(S, false, true), null);
});

test('déjà vu (sauvegarde) : la main ne revient jamais', () => assert.equal(guideStep(partie(), true, true), null));

test('premier geste : charger puis poser un pétard fait disparaître la main', () => {
  const S = partie(), p = S.players[0];
  assert.equal(premierGesteFait(S), false);
  pressBomb(p);
  assert.equal(premierGesteFait(S), true, 'dès que le doigt est posé (la Surcharge commence)');
  assert.equal(guideStep(S, false, true), null);
  releaseBomb(p);
  assert.ok(S.bombs.some(b => b.owner === p));
  assert.equal(premierGesteFait(S), true, 'pétard posé');
});

test('les pétards des bots ne comptent pas', () => {
  const S = partie();
  S.bombs.push(/** @type {any} */ ({ owner: S.players[1] }));
  assert.equal(premierGesteFait(S), false);
});

test('sans joueur humain (démo) : rien à guider', () => {
  const S = newMatch({ humans: 0, bots: 4 });
  assert.equal(guideStep(S, false, true), null);
  assert.equal(premierGesteFait(S), false);
});

test('la main fantôme est un chemin SVG fermé, bout du doigt dans la boîte 64 × 64', () => {
  assert.match(HAND_PATH, /^M[\d .a-zA-Z-]+z$/);
  assert.ok(HAND_TIP.x > 0 && HAND_TIP.x < 64 && HAND_TIP.y > 0 && HAND_TIP.y < 64);
});
