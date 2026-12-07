// @ts-check
/** Écrans de fin : manche (avec la raison d'une élimination) et partie (victoire ou défaite).
 * Les éléments arrivent en file, toutes les 300 ms, et la prochaine récompense en dernier ;
 * les boutons, eux, sont là tout de suite : la célébration ne bloque jamais la main. */
import { HEROES } from './config.js';
import { S } from './state.js';
import { line } from './rules.js';
import { heroVictory } from './render.js';
import { etiquette, ticket } from './habillage/etiquette.js';
import { estVictoire, titreVictoire, TITRE_DEFAITE, phrasePerformance, pourquoi, prochaineRecompense } from './praise.js';

/** @typedef {import('./state.js').Player} Player */

/** Score de chaque joueur : étoiles pleines et vides (pas seulement la couleur). */
export function scoreHtml(i = -1) {
  return `<div class="score"${i >= 0 ? ` style="--i:${i}"` : ''}>${S.players.map(p => `<div style="--hc:${p.hero.col}">${p.hero.name} ${'★'.repeat(p.wins)}${'☆'.repeat(Math.max(0, (S.cur?.goal ?? 3) - p.wins))}</div>`).join('')}</div>`;
}

/** Pourquoi le joueur 1 a sauté cette manche (un seul humain), sinon rien. */
function raisonManche() {
  if ((S.cur?.humans ?? 0) !== 1) return '';
  const p = S.players.find(q => q.human === 0);
  const t = p && !p.alive ? pourquoi(p, S.players) : '';
  return t ? `<p class="pourquoi">${t}</p>` : '';
}

/** Fin de manche. @param {Player|undefined} w */
export function htmlManche(w) {
  return `<div class="panel papier manche"${w ? ` style="--hc:${w.hero.col}"` : ''}><h2>${w ? w.hero.name + ' remporte la manche !' : 'Égalité, tout le monde a sauté !'}</h2>${w ? `<p class="cri">« ${line(w.hero.win, S.round + w.wins)} »</p>` : ''}${raisonManche()}${scoreHtml()}<p class="sub">Manche suivante…</p></div>`;
}

/** Fin de partie. @param {Player} c champion @param {{matches:number,titles:number[]}} stats palmarès déjà compté */
export function htmlFin(c, stats) {
  const victoire = estVictoire(c), diff = S.cur?.diff ?? 1, goal = S.cur?.goal ?? 3;
  const h = HEROES.indexOf(c.hero);
  const moi = S.players.find(p => p.human === 0);
  const meilleur = Math.max(0, ...S.players.filter(p => p.human >= 0).map(p => p.wins));
  const suite = prochaineRecompense({ victoire, diff, heros: c.hero.name, titres: stats.titles[h] ?? 0, manquait: goal - meilleur });
  /** Chaque élément reçoit son rang dans la file (--i). @type {((i:number)=>string)[]} */
  const file = victoire ? [
    i => `<p class="surtitre" style="--i:${i}" data-testid="surtitre">${titreVictoire(stats.matches - 1)}</p>`,
    i => `<canvas id="champ" style="--i:${i}" width="320" height="320"></canvas>`,
    i => `<h1 style="--i:${i};--hc:${c.hero.col};--hd:${c.hero.dk}">${c.hero.name}</h1>`,
    i => `<p class="cri" style="--i:${i}">« ${line(c.hero.win, S.round)} »</p>`,
    i => `<p class="exploit" style="--i:${i}" data-testid="exploit">${S.cur && S.cur.humans > 1 ? `Joueur ${c.human + 1} : ` : ''}${phrasePerformance(c, S.players, diff)}</p>`,
  ] : [
    i => `<p class="surtitre" style="--i:${i}" data-testid="surtitre">${TITRE_DEFAITE}</p>`,
    i => `<p class="exploit" style="--i:${i}" data-testid="exploit">${phrasePerformance(c, S.players, diff)}</p>`,
  ];
  const raison = moi && !victoire ? pourquoi(moi, S.players) : '';
  if (raison) file.push(i => `<p class="pourquoi" style="--i:${i}" data-testid="pourquoi">${raison}</p>`);
  file.push(i => scoreHtml(i), i => `<p class="suite" style="--i:${i}" data-testid="suite">${suite}</p>`);
  const items = file.map((f, i) => f(i));
  return `<div class="panel papier fin ${victoire ? 'gagne' : 'perdu'}"><div class="file">${items.join('')}</div>
 <div class="actions">${etiquette('again', victoire ? 'Rejouer' : 'Revanche')}${ticket('tomenu', 'Menu')}</div></div>`;
}

/** Dessine la pose de victoire du champion, si l'écran la montre. @param {Player} c */
export function poseChampion(c) {
  const cv = /** @type {HTMLCanvasElement|null} */ (document.getElementById('champ'));
  if (cv) heroVictory(cv, HEROES.indexOf(c.hero), 320);
}
