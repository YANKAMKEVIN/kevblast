// @ts-check
/** Fin de partie (logique pure, sans DOM) : titres de victoire qui changent d'une partie à
 * l'autre, phrase qui nomme la performance, raison d'une élimination et prochaine récompense.
 * Les choix se font par compteur (parties jouées), jamais par le hasard de la partie. */

/** @typedef {import('./state.js').Player} Player */
/** @typedef {import('./state.js').Ko} Ko */

/** Surtitres de victoire : un différent à chaque partie gagnée. */
export const TITRES_VICTOIRE = [
  'Champion du festival',
  'Roi des pétards',
  'Bouquet final !',
  'Dernier debout !',
  'Mèche d\'or',
  'Maître de l\'arène',
  'Feu d\'artifice !',
  'Tonnerre de fête',
];
export const TITRE_DEFAITE = 'Pas cette fois…';

/** Niveaux des bots, au singulier et au pluriel. */
const NIVEAUX = [['Tranquille', 'Tranquilles'], ['Malin', 'Malins'], ['Infernal', 'Infernaux']];
/** Paliers du nombre de titres d'un héros. */
const PALIERS = [1, 3, 5, 10, 25, 50, 100];

/** @param {number} n @param {string} un @param {string} plusieurs */
const pl = (n, un, plusieurs) => `${n} ${n > 1 ? plusieurs : un}`;

/** Surtitre de victoire, qui change à chaque partie. @param {number} n parties déjà jouées */
export function titreVictoire(n) {
  const i = ((Math.floor(n) % TITRES_VICTOIRE.length) + TITRES_VICTOIRE.length) % TITRES_VICTOIRE.length;
  return TITRES_VICTOIRE[i];
}

/** Victoire pour l'écran de fin : le champion est un joueur humain. @param {Player} champion */
export const estVictoire = champion => champion.human >= 0;

/** « 3 bots Malins », « 1 bot Infernal ». @param {number} n @param {number} diff */
export function bots(n, diff) {
  const [un, plusieurs] = NIVEAUX[Math.max(0, Math.min(2, diff))];
  return `${pl(n, 'bot', 'bots')} ${n > 1 ? plusieurs : un}`;
}

/** Une phrase qui nomme la performance du champion (ou ce qui a manqué au joueur).
 * @param {Player} champion @param {Player[]} players @param {number} diff */
export function phrasePerformance(champion, players, diff) {
  const autres = players.filter(p => p !== champion);
  const second = Math.max(0, ...autres.map(p => p.wins));
  const nbBots = players.filter(p => p.human < 0).length;
  const score = `${champion.wins} manche${champion.wins > 1 ? 's' : ''} à ${second}`;
  if (estVictoire(champion)) {
    const contre = nbBots ? ` contre ${bots(nbBots, diff)}` : '';
    if (second === 0) return `Sans perdre une seule manche${contre} : ${score} !`;
    return `Victoire ${score}${contre}.`;
  }
  const moi = Math.max(0, ...players.filter(p => p.human >= 0).map(p => p.wins));
  return `${champion.hero.name} l'emporte ${champion.wins} manche${champion.wins > 1 ? 's' : ''} à ${moi}.`;
}

/** Pourquoi le joueur a sauté : la règle qu'il a enfreinte, en une phrase.
 * @param {Player} p @param {Player[]} players */
export function pourquoi(p, players) {
  const ko = p.ko;
  if (!ko) return '';
  if (ko.kind === 'finale') return 'La Finale t\'a écrasé : après 2 minutes, l\'arène se referme vers le centre.';
  if (ko.by === p.id) return 'Ta propre flamme t\'a eu : sors de la ligne de ton pétard avant qu\'il saute.';
  const auteur = players.find(q => q.id === ko.by);
  if (auteur) return `La flamme de ${auteur.hero.name} t'a eu : ne reste jamais dans la ligne d'un pétard.`;
  return 'Une flamme t\'a eu : ne reste jamais dans la ligne d\'un pétard.';
}

/** Ce qui attend le joueur, affiché en dernier.
 * @param {{victoire:boolean, diff:number, heros:string, titres:number, manquait:number}} o
 * `titres` : titres du héros champion après cette partie ; `manquait` : manches qu'il manquait au joueur. */
export function prochaineRecompense(o) {
  if (!o.victoire) {
    if (o.manquait <= 1) return 'Il ne te manquait qu\'une manche : la revanche est à ta portée.';
    return `Encore ${o.manquait} manches à prendre pour le titre : la revanche commence tout de suite.`;
  }
  if (o.diff < 2) return `Prochain défi : les bots ${NIVEAUX[o.diff + 1][1]}, dans les Réglages.`;
  const palier = PALIERS.find(n => n > o.titres);
  if (!palier) return `${o.heros} compte ${o.titres} titres : une légende du festival.`;
  return `${o.heros} : ${pl(o.titres, 'titre', 'titres')}. Encore ${palier - o.titres} pour en avoir ${palier}.`;
}
