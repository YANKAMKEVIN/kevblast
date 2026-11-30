// @ts-nocheck
/**
 * Fixtures de conformité : le jeu web (JavaScript) est la référence exécutable.
 * Ce module en tire des cas figés que la version native (Kotlin, natif/core) doit reproduire
 * à l'identique : arènes générées, souffles des pétards, parties complètes simulées image par image
 * (bots seuls, démo du menu, humains pilotés par un script d'entrées), sauvegarde.
 *
 * Un test (tests/unit/natif.test.mjs) vérifie que natif/spec/ est à jour : toute évolution des règles
 * web casse la CI tant que les fixtures (et donc la version native) ne suivent pas.
 *
 *   npm run natif:fixtures      # régénère natif/spec/*.json
 */
import { COLS, ROWS } from '../../src/config.js';
import { S, hooks } from '../../src/state.js';
import { seed } from '../../src/rng.js';
import { genMap, blastCells, chargeLevel, drawPow, startMatch, startRound, update, part, pressBomb, releaseBomb, spiral } from '../../src/rules.js';
import * as Save from '../../src/save.js';

/** Pas de simulation (60 images par seconde) et délai entre deux manches (comme l'interface web). */
export const DT = 1 / 60;
export const BETWEEN = 2.3;

/** Générateur indépendant du jeu (mulberry32), pour les scripts d'entrées et les cas aléatoires. */
function mulberry(a) {
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/** FNV-1a 32 bits (unités UTF-16), comme kit:core. */
export function fnv1a(text) {
  let h = 0x811c9dc5;
  for (let i = 0; i < text.length; i++) { h ^= text.charCodeAt(i); h = Math.imul(h, 0x01000193); }
  return (h >>> 0).toString(16).padStart(8, '0');
}

/** Nombre quantifié au millionième (arrondi « Math.round » : demis vers +∞), écrit en entier. */
const q = v => String(Math.floor(v * 1e6 + 0.5));
const ORIENT = { c: 0, h: 1, v: 2 };
const KINDS = { chip: 0, confetti: 1, spark: 2, rocket: 3, burst: 4 };
const POWS = ['bomb', 'fire', 'speed', 'shield', 'kick', 'curse', 'max'];
const CURSE_TYPES = ['reverse', 'slow', 'dropper', 'tiny'];
const MODES = ['menu', 'demo', 'countdown', 'play', 'roundEnd', 'over'];

/**
 * Empreinte canonique de l'état : tout ce qui fait la partie (grille, joueurs, cerveaux des bots,
 * pétards, flammes, bonus, Finale, particules et textes flottants). Les positions des particules
 * (calculées avec sin/cos) n'y figurent pas : seul leur nombre, leur nature et leur âge comptent.
 */
export function digest() {
  const o = [];
  o.push(MODES.indexOf(S.mode), S.round, S.arena, q(S.time), q(S.cd), S.lastBeep, q(S.endT), q(S.shake), S.ff, q(S.slow), q(S.fwT || 0));
  o.push(S.sdQueue.length, q(S.sdT), S.sdBuilt ? 1 : 0, S.banner ? q(S.banner.t) : '-');
  o.push(S.grid.map(r => r.join('')).join(''));
  for (const p of S.players) {
    const c = p.curse;
    o.push(p.id, q(p.x), q(p.y), p.alive ? 1 : 0, q(p.speed), p.bombs, p.range, p.shield ? 1 : 0, q(p.inv), q(p.charge), p.chargeLvl,
      p.active, p.wins, p.kick ? 1 : 0, c ? CURSE_TYPES.indexOf(c.type) : -1, c ? q(c.t) : '-', q(p.curseCd || 0), p.dir.x, p.dir.y,
      q(p.walk), q(p.deadT), p.ai.path.length, p.ai.path.map(n => n.x + ':' + n.y).join(','), q(p.ai.t), q(p.ai.chargeT), q(p.ai.stuck),
      p.ai.flee ? 1 : 0, p.moving ? 1 : 0);
  }
  for (const b of S.bombs) o.push('b', b.x, b.y, q(b.t), b.owner.id, b.lvl, b.range, b.pierce, b.vx, b.vy, q(b.off), q(b.age));
  for (const f of S.flames) o.push('f', f.x, f.y, ORIENT[f.o], q(f.t), f.lvl);
  for (const w of S.pows) o.push('w', w.x, w.y, POWS.indexOf(w.type), q(w.t));
  for (const b of S.breaks) o.push('k', b.x, b.y, q(b.t));
  for (const f of S.falls) o.push('l', f.x, f.y, q(f.t), f.done ? 1 : 0);
  o.push('p', S.parts.length, S.parts.map(p => KINDS[p.kind] + ':' + q(p.life) + ':' + q(p.max)).join(','));
  o.push('t', S.texts.length, S.texts.map(t => q(t.t)).join(','));
  return o.join('|');
}

/** Repart d'un état neutre (le module web garde un seul état partagé entre les parties). */
function reset(graine) {
  seed(graine);
  Object.assign(S, { paused: false, shake: 0, fwT: 0, banner: null, texts: [], focus: null, slow: 0, parts: [], sdBuilt: false, sdQueue: [], sdT: 0, cd: 0, lastBeep: 4, endT: 0 });
}

/**
 * Script d'entrées d'un humain : à intervalles irréguliers, une nouvelle direction (ou aucune),
 * et des pressions de la touche bombe tenues plus ou moins longtemps (Surcharge comprise).
 * Codes : 0 aucune direction, 1 haut, 2 bas, 3 gauche, 4 droite, 5 appui bombe, 6 relâchement.
 */
function inputScript(humans, frames, graine) {
  const r = mulberry(graine * 7919 + 13), ev = [];
  for (let h = 0; h < humans; h++) {
    let f = 4;
    while (f < frames) {
      ev.push([f, h, Math.floor(r() * 5)]);
      if (r() < 0.45) {
        const press = f + Math.floor(r() * 8), hold = Math.floor(r() * 80);
        ev.push([press, h, 5], [press + 1 + hold, h, 6]);
      }
      f += 6 + Math.floor(r() * 40);
    }
  }
  return ev.sort((a, b) => a[0] - b[0] || a[1] - b[1] || a[2] - b[2]);
}

const DIRS = [null, 'u', 'd', 'l', 'r'];

/** Une image du jeu web (main.js : ralenti, puis accéléré ×3 quand les humains sont tous éliminés). */
function step(dt) {
  if (S.slow > 0) { S.slow -= dt; dt *= 0.3; }
  if (S.paused) return;
  update(dt);
  if (S.mode === 'play' && S.cur && S.cur.humans > 0 && !S.players.some(p => p.human >= 0 && p.alive)) {
    if (!S.ff) { S.ff = 1; S.banner = { text: 'Éliminé ! Accéléré ×3', t: 1.6 }; }
    update(dt); update(dt);
  }
}

/**
 * Partie simulée de bout en bout. L'empreinte est relevée toutes les `every` images ;
 * l'état complet (texte) l'est toutes les `full` images, pour diagnostiquer un écart.
 */
function simulate({ name, graine, demo = false, humans = 0, bots = 4, diff = 1, goal = 2, h1 = 0, h2 = 1, frames = 70000, after = 150, scripted = true }) {
  reset(graine);
  const events = [];
  let champion = -1, pending = false, between = 0, overFrames = -1;
  hooks.hud = () => {};
  hooks.roundEnd = w => { events.push(['manche', frame, w ? w.id : -1]); pending = true; between = 0; };
  hooks.champion = c => {
    events.push(['champion', frame, c.id]); champion = c.id; overFrames = 0;
    // Écran du champion (ui.js showEnd) : la partie passe à « over » et lance 80 confettis.
    S.mode = 'over';
    for (let k = 0; k < 80; k++) part(COLS / 2, ROWS / 2, 'confetti');
  };
  S.settings = { humans, bots, diff, goal, h1, h2 };
  startMatch(demo);
  const inputs = humans && scripted ? inputScript(humans, frames, graine) : [];
  const checkpoints = [], full = [];
  let frame = 0, ii = 0;
  checkpoints.push(fnv1a(digest()));
  for (frame = 1; frame <= frames; frame++) {
    while (ii < inputs.length && inputs[ii][0] === frame) {
      const [, h, code] = inputs[ii++];
      const p = S.players.find(x => x.human === h);
      if (!p) continue;
      if (code <= 4) p.dirs = DIRS[code] ? [DIRS[code]] : [];
      else if (code === 5) pressBomb(p);
      else releaseBomb(p);
    }
    step(DT);
    if (pending) { between += DT; if (between >= BETWEEN) { pending = false; if (S.mode === 'roundEnd') startRound(); } }
    if (frame % 10 === 0) checkpoints.push(fnv1a(digest()));
    if (frame % 3000 === 0) full.push(digest());
    if (overFrames >= 0 && ++overFrames >= after) break;
  }
  return {
    name, graine, demo, settings: { humans, bots, diff, goal, h1, h2 }, inputs,
    frames: Math.min(frame, frames), champion, events, checkpoints, final: digest(), full,
  };
}

function matchesFixture() {
  const list = [];
  for (const diff of [0, 1, 2]) for (const graine of [1, 2]) list.push(simulate({ name: `bots-niveau${diff}-graine${graine}`, graine, diff, goal: 2 }));
  list.push(simulate({ name: 'trois-bots-objectif3', graine: 11, bots: 3, diff: 2, goal: 3 }));
  list.push(simulate({ name: 'demo-menu', graine: 5, demo: true, frames: 5400 }));
  list.push(simulate({ name: 'un-humain-malin', graine: 7, humans: 1, bots: 3, diff: 1, goal: 2, h1: 2 }));
  list.push(simulate({ name: 'un-humain-infernal', graine: 8, humans: 1, bots: 3, diff: 2, goal: 3, h1: 3 }));
  list.push(simulate({ name: 'deux-humains', graine: 9, humans: 2, bots: 0, diff: 1, goal: 2, h1: 1, h2: 0 }));
  list.push(simulate({ name: 'deux-humains-deux-bots', graine: 10, humans: 2, bots: 2, diff: 0, goal: 2, h1: 3, h2: 2 }));
  list.push(simulate({ name: 'humain-immobile', graine: 12, humans: 1, bots: 1, diff: 1, goal: 2, scripted: false }));
  return list;
}

/** Arènes générées (les trois plans, plusieurs graines) et ordre de la Finale. */
function mapsFixture() {
  const out = [];
  for (let kind = 0; kind < 3; kind++) for (const graine of [1, 2, 3, 99]) {
    seed(graine);
    const g = genMap(kind);
    S.grid = g;
    out.push({ kind, graine, grid: g.map(r => r.join('')), spiral: spiral().map(c => [c.x, c.y]) });
  }
  return out;
}

/** Souffles : grilles aléatoires, toutes portées et perçages. */
function blastsFixture() {
  const r = mulberry(4242), out = [];
  for (let n = 0; n < 60; n++) {
    const g = Array.from({ length: ROWS }, (_, y) => Array.from({ length: COLS }, (_, x) =>
      (x === 0 || y === 0 || x === COLS - 1 || y === ROWS - 1) ? 1 : (r() < 0.2 ? 1 : r() < 0.35 ? 2 : 0)));
    const x = 1 + Math.floor(r() * (COLS - 2)), y = 1 + Math.floor(r() * (ROWS - 2));
    const range = 1 + Math.floor(r() * 9), pierce = [0, 0, 2][Math.floor(r() * 3)];
    const cells = blastCells(x, y, range, pierce, g).map(c => [c.x, c.y, ORIENT[c.o], c.end ? 1 : 0, c.soft ? 1 : 0]);
    out.push({ grid: g.map(row => row.join('')), x, y, range, pierce, cells });
  }
  const charge = [0, 0.1, 0.49, 0.5, 0.75, 1.09, 1.1, 2].map(t => [t, chargeLevel(t)]);
  const pows = Array.from({ length: 41 }, (_, i) => i / 40 - 1e-9).map(v => [v, drawPow(Math.max(0, v))]);
  return { blasts: out, charge, pows };
}

/** Sauvegarde : valeurs par défaut (octet pour octet) et verdict du jeu web sur des cas valides et abîmés. */
function saveFixture() {
  const def = Save.defaults();
  const base = JSON.stringify(def);
  const mod = f => { const d = structuredClone(def); f(d); return JSON.stringify(d); };
  const cases = [
    base,
    mod(d => { d.settings = { humans: 2, bots: 2, diff: 2, goal: 5, h1: 3, h2: 0 }; d.music = false; d.stats = { matches: 12, rounds: 40, titles: [3, 4, 5, 0] }; }),
    mod(d => { d.settings.humans = 2; d.settings.bots = 0; }),
    mod(d => { d.settings.humans = 1; d.settings.bots = 0; }),
    mod(d => { d.settings.humans = 2; d.settings.bots = 3; }),
    mod(d => { d.settings.humans = 3; }),
    mod(d => { d.settings.bots = -1; }),
    mod(d => { d.settings.diff = 3; }),
    mod(d => { d.settings.diff = 1.5; }),
    mod(d => { d.settings.goal = 4; }),
    mod(d => { d.settings.goal = '3'; }),
    mod(d => { d.settings.h1 = 4; }),
    mod(d => { d.settings.h2 = -1; }),
    mod(d => { d.music = 1; }),
    mod(d => { d.stats.matches = -1; }),
    mod(d => { d.stats.rounds = 2.5; }),
    mod(d => { d.stats.titles = [1, 2, 3]; }),
    mod(d => { d.stats.titles = [1, 2, 3, 'x']; }),
    mod(d => { d.stats = null; }),
    mod(d => { delete d.settings; }),
    mod(d => { d.version = 2; }),
    mod(d => { d.version = 0; }),
    mod(d => { d.version = '1'; }),
    mod(d => { d.extra = { a: 1 }; }),
    '[]', 'null', '42', '"texte"', '{', '', '{"version":1}',
  ].map(text => {
    const d = Save.parse(text);
    return { text, ok: !!d, value: d ? JSON.stringify(d) : null };
  });
  return { key: Save.KEY, version: Save.SAVE_VERSION, defaults: base, cases };
}

export function buildFixtures() {
  return { arenes: mapsFixture(), souffles: blastsFixture(), parties: matchesFixture(), sauvegarde: saveFixture() };
}

/** JSON stable et lisible (une partie par ligne de premier niveau). */
export function serialize(data) {
  return JSON.stringify(data) + '\n';
}
