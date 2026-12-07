// @ts-check
/** Habillage « mèche » : la mèche qui grésille à côté du bouton principal (le mouvement signature)
 * et le minuteur de manche, une mèche tendue au-dessus de l'arène qui se consume jusqu'au paquet.
 * Le minuteur n'écrit dans la page que lorsque l'affichage change (seconde ou demi-pas de mèche),
 * et la mèche ne bouge qu'en `transform` (aucune mise en page à chaque image). */

/** Le verbe du jeu, à la place de « Jouer ». */
export const VERBE = 'Allumer la mèche';

/** Pas de consomption de la mèche (1/240 de la manche : une demi-seconde sur 2 minutes). */
const PAS = 240;

/** Étincelle : une étoile à huit branches et son cœur, dans une boîte de 24 × 24 centrée sur (12, 12). */
const ETINCELLE = '<svg class="etincelle" viewBox="0 0 24 24" aria-hidden="true"><path class="eclats" d="M12 0l1.6 8.4L20.5 3.5 15.6 10.4 24 12l-8.4 1.6 4.9 6.9-6.9-4.9L12 24l-1.6-8.4-6.9 4.9 4.9-6.9L0 12l8.4-1.6L3.5 3.5l6.9 4.9z"/><circle class="coeur" cx="12" cy="12" r="3.6"/></svg>';

/** Mèche du bouton principal : une cordelette torsadée qui sort du paquet et grésille au bout.
 * Purement décorative (aria-hidden) : le bouton porte seul le verbe. */
export function htmlMecheBouton() {
  return `<span class="meche-cta" aria-hidden="true"><svg class="cordelette" viewBox="0 0 64 40"><path class="corde-fond" d="M50 40C50 28 38 30 32 21S20 6 8 8"/><path class="corde-torsade" d="M50 40C50 28 38 30 32 21S20 6 8 8"/></svg><span class="feu">${ETINCELLE}<i class="braise b1"></i><i class="braise b2"></i><i class="braise b3"></i></span></span>`;
}

/** Contenu du minuteur : l'étiquette du temps, puis la mèche qui brûle vers elle. */
export function htmlMinuteur() {
  return `<b class="temps" data-temps>2:00</b><span class="piste" aria-hidden="true"><i class="corde"></i><i class="flamme">${ETINCELLE}</i></span>`;
}

/** Temps affiché (« 1:58 », ou « FINALE ! » quand la mèche est consumée). @param {number} t secondes restantes */
export function texteTemps(t) {
  return t > 0 ? `${Math.floor(t / 60)}:${String(Math.floor(t % 60)).padStart(2, '0')}` : 'FINALE !';
}

/** Part de mèche restante, arrondie au pas (0 à 1). @param {number} t @param {number} total */
export function resteMeche(t, total) {
  return Math.max(0, Math.min(1, Math.ceil(t / total * PAS) / PAS));
}

/** Dernier état écrit, par minuteur. @type {WeakMap<HTMLElement,{texte:string,reste:number}>} */
const ecrit = new WeakMap();

/** Met le minuteur à jour (à chaque image ; n'écrit que ce qui change).
 * @param {HTMLElement} el @param {number} t secondes restantes @param {number} total durée de la manche */
export function majMinuteur(el, t, total) {
  let temps = /** @type {HTMLElement|null} */ (el.querySelector('[data-temps]'));
  if (!temps) { el.innerHTML = htmlMinuteur(); temps = /** @type {HTMLElement} */ (el.querySelector('[data-temps]')); }
  const avant = ecrit.get(el) || { texte: '', reste: -1 };
  const texte = texteTemps(t), reste = resteMeche(t, total);
  if (texte !== avant.texte) { temps.textContent = texte; el.classList.toggle('final', t <= 0); el.setAttribute('aria-label', t > 0 ? `Temps restant ${texte}` : 'Finale'); }
  if (reste !== avant.reste) el.style.setProperty('--reste', String(reste));
  ecrit.set(el, { texte, reste });
}
