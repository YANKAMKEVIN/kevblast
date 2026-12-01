// @ts-check
/** Premier geste guidé (logique pure, sans DOM) : à la toute première partie, une main fantôme
 * désigne le bouton BOUM (ou la touche Espace au clavier) jusqu'au premier pétard du joueur 1.
 * Le reste de l'écran s'assombrit ; une fois le geste fait, le guidage ne revient plus
 * (drapeau `guide` de la sauvegarde). */

/** @typedef {import('./state.js').Player} Player */
/** @typedef {{mode:string, paused:boolean, players:Player[], bombs:{owner:Player}[]}} EtatGuide */
/** @typedef {{cible:'tb'|'espace', texte:string}} EtapeGuide */

/** Ce que dit la bulle, selon la commande à désigner. */
export const GUIDE_TEXTE = {
  tb: 'Touche BOUM pour poser un pétard',
  espace: 'Appuie sur Espace pour poser un pétard',
};

/** Mot d'encouragement affiché dans l'arène juste après le premier pétard. */
export const GUIDE_BRAVO = 'Bien ! File à l\'abri !';

/** Le joueur 1 (humain), s'il est en jeu. @param {EtatGuide} st */
export const joueur1 = st => st.players.find(p => p.human === 0);

/** Vrai dès que le joueur 1 a fait son premier geste : il charge ou a posé un pétard.
 * @param {EtatGuide} st */
export function premierGesteFait(st) {
  const p = joueur1(st);
  if (!p) return false;
  return p.charge >= 0 || st.bombs.some(b => b.owner === p);
}

/** L'étape à montrer, ou null : seulement en pleine manche, hors pause, tant que le geste n'est pas fait.
 * @param {EtatGuide} st @param {boolean} dejaVu drapeau de la sauvegarde @param {boolean} tactile
 * @returns {EtapeGuide|null} */
export function guideStep(st, dejaVu, tactile) {
  if (dejaVu || st.mode !== 'play' || st.paused) return null;
  const p = joueur1(st);
  if (!p || !p.alive || premierGesteFait(st)) return null;
  const cible = tactile ? 'tb' : 'espace';
  return { cible, texte: GUIDE_TEXTE[cible] };
}

/** Main fantôme (index pointé vers le haut), dessinée dans une boîte de 64 × 64 ; le bout du doigt est en (29, 7). */
export const HAND_PATH =
  'M24 30V12a5 5 0 0110 0v14l12.6 3.2A6 6 0 0151 35.6L49 50a8 8 0 01-8 7H30.5a8 8 0 01-6.4-3.2L13.6 39.7a4.4 4.4 0 016.8-5.5L24 38z';
export const HAND_TIP = { x: 29, y: 7 };
