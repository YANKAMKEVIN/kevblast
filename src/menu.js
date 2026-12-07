// @ts-check
/** Accueil à un seul gros bouton, « Allumer la mèche » (le héros choisi au-dessus, les réglages en
 * ticket discret), et fenêtre des réglages et commandes. L'accueil est un paquet de pétards :
 * étiquette rouge et or pour le titre, étiquette d'action et sa mèche, tickets de manège. */
import { HEROES, VERSION } from './config.js';
import { S } from './state.js';
import { clamp } from './rng.js';
import { heroPortrait } from './render.js';
import { bots } from './praise.js';
import { profil, persist } from './profil.js';
import { VERBE, htmlMecheBouton } from './habillage/meche.js';
import { etiquette, ticket } from './habillage/etiquette.js';
import { URL_CONFIDENTIALITE } from './liens.js';

/** @param {string} id */
const $ = id => /** @type {HTMLElement} */ (document.getElementById(id));
/** Vue affichée dans le menu. */
const vue = { reglages: false };
/** @type {{play:()=>void}} */
let actions = { play() {} };

/** @param {string} name @param {[number,string][]} opts @param {number} val @param {number[]} [dis] */
function seg(name, opts, val, dis = []) {
  return `<div class="seg" data-k="${name}">${opts.map(([v, l]) => `<button aria-pressed="${v === val}" data-v="${v}" ${dis.includes(v) ? 'disabled' : ''}>${l}</button>`).join('')}</div>`;
}
/** Présentation du héros choisi : qui il est, son caractère, son pouvoir. @param {number} i */
function heroCard(i) { const h = HEROES[i]; return `<p class="pow" style="--hc:${h.col}"><b>${h.name}, ${h.kind}.</b> ${h.tag}<br><b>${h.pw} :</b> ${h.pd}</p>`; }
/** @param {string} k @param {number} val @param {number} taken */
function heroPick(k, val, taken) {
  return `<div class="heroes" data-k="${k}">${HEROES.map((h, i) => `<button aria-pressed="${i === val}" data-v="${i}" style="--hc:${h.col}" ${i === taken ? 'disabled' : ''}><canvas data-h="${i}" width="88" height="88"></canvas>${h.name}</button>`).join('')}</div>`;
}

/** Palmarès sauvegardé (vide tant qu'aucune partie n'est finie). */
function palmares() {
  const st = profil.data.stats; if (!st.matches) return '';
  return `<p class="sub palm">${st.matches} partie${st.matches > 1 ? 's' : ''} jouée${st.matches > 1 ? 's' : ''} · titres : ${HEROES.map((h, i) => `<b>${h.name} ${st.titles[i]}</b>`).join(' · ')}</p>`;
}

/** Réglages cohérents (héros différents, 2 à 4 joueurs). */
function corriger() {
  const s = S.settings; if (s.h2 === s.h1) s.h2 = (s.h1 + 1) % 4;
  const maxB = 4 - s.humans, minB = s.humans === 1 ? 1 : 0; s.bots = clamp(s.bots, minB, maxB);
  return { minB, maxB };
}

/** Accueil : l'étiquette du paquet (titre), le héros choisi, une seule étiquette d'action avec sa
 * mèche, les réglages sur un ticket de manège. */
function accueil() {
  const s = S.settings, h = HEROES[s.h1];
  const qui = `${s.humans > 1 ? '2 joueurs' : '1 joueur'}${s.bots ? ' contre ' + bots(s.bots, s.diff) : ''} · ${s.goal} manches`;
  return `<div class="home">
 <div class="home-haut papier etiquette-paquet"><p class="bandeau">Grand Festival · 5 arènes</p><h1 data-logo>KEV<span>BLAST</span></h1><p class="sub">Le festival des pétards</p><p class="ver poincon">v${VERSION}</p></div>
 <div class="home-heros">
  <button class="fleche" id="hPrec" aria-label="Héros précédent">‹</button>
  <figure><canvas data-h="${s.h1}" width="320" height="320"></canvas><figcaption class="papier" style="--hc:${h.col}"><b>${h.name}</b><span>${h.pw} : ${h.pd}</span></figcaption></figure>
  <button class="fleche" id="hSuiv" aria-label="Héros suivant">›</button>
 </div>
 <div class="home-action">${etiquette('play', VERBE, { classe: 'principal', testid: 'principal', meche: htmlMecheBouton() })}</div>
 <div class="home-bas"><p class="qui">${qui}</p>${ticket('reglages', 'Réglages et commandes')}</div>
 <div class="home-pied">${palmares()}</div>
</div>`;
}

/** Réglages et commandes (fenêtre par-dessus l'accueil). */
function reglages() {
  const s = S.settings, { minB, maxB } = corriger();
  const dis = [0, 1, 2, 3].filter(v => v < minB || v > maxB);
  return `<div class="panel papier reglages" role="dialog" aria-modal="true" aria-labelledby="titreReglages">
 <div class="tete"><h2 id="titreReglages">Réglages</h2>${ticket('fermer', '✕', { label: 'Fermer les réglages', talon: '' })}</div>
 <div class="row"><span>Joueurs</span>${seg('humans', [[1, '1 joueur'], [2, '2 joueurs']], s.humans)}</div>
 <div class="row"><span>Héros joueur 1</span>${heroPick('h1', s.h1, -1)}</div>${heroCard(s.h1)}
 ${s.humans > 1 ? `<div class="row"><span>Héros joueur 2</span>${heroPick('h2', s.h2, s.h1)}</div>${heroCard(s.h2)}` : ''}
 <div class="row"><span>Bots</span>${seg('bots', [[0, '0'], [1, '1'], [2, '2'], [3, '3']], s.bots, dis)}</div>
 <div class="row"><span>Niveau des bots</span>${seg('diff', [[0, 'Tranquille'], [1, 'Malin'], [2, 'Infernal']], s.diff)}</div>
 <div class="row"><span>Manches à gagner</span>${seg('goal', [[2, '2'], [3, '3'], [5, '5']], s.goal)}</div>
 <div class="sig"><b>La Surcharge :</b> garde la touche bombe enfoncée pour charger ton pétard. À moitié : explosion +2 cases. À fond : flamme rose qui traverse 2 caisses. Mais tu ralentis pendant la charge !</div>
 <div class="keys"><div style="--hc:${HEROES[s.h1].col}"><b>Joueur 1</b><br><kbd>Z</kbd><kbd>Q</kbd><kbd>S</kbd><kbd>D</kbd> (ou WASD) pour bouger<br><kbd>Espace</kbd> bombe</div>
 <div style="--hc:${HEROES[s.h2].col}"><b>Joueur 2</b><br><kbd>↑</kbd><kbd>←</kbd><kbd>↓</kbd><kbd>→</kbd> pour bouger<br><kbd>Entrée</kbd> bombe</div></div>
 <p class="sub aide">Manettes acceptées (bouton A pour poser, Start pour lancer). Sur téléphone, joystick et bouton BOUM sous l'arène.</p>
 <p class="sub aide">Bonus : bombe en plus, portée, vitesse, bouclier, coup de pied (pousse les bombes), étoile (flamme max). Attention à la spirale violette : une malédiction que tu peux refiler en touchant un adversaire ! Après 2 minutes, la Finale referme l'arène.</p>
 ${palmares()}
 <p class="sub aide liens"><a class="lien-confidentialite" href="${URL_CONFIDENTIALITE}" target="_blank" rel="noopener">Politique de confidentialité</a></p>
 ${ticket('retour', 'Retour à l\'accueil')}</div>`;
}

/** Dessine le menu (accueil ou réglages) dans le voile `ov`. @param {HTMLElement} ov */
export function renderMenu(ov) {
  corriger();
  ov.classList.add('menu');
  ov.innerHTML = vue.reglages ? reglages() : accueil();
  ov.querySelectorAll('canvas[data-h]').forEach(cn => heroPortrait(/** @type {HTMLCanvasElement} */ (cn), Number(/** @type {HTMLElement} */ (cn).dataset.h), /** @type {HTMLCanvasElement} */ (cn).width));
  const s = /** @type {any} */ (S.settings);
  ov.querySelectorAll('.seg,.heroes').forEach(sg => sg.addEventListener('click', e => {
    const b = /** @type {HTMLButtonElement|null} */ (/** @type {HTMLElement} */ (e.target).closest('button'));
    if (!b || b.disabled) return;
    s[/** @type {string} */ (/** @type {HTMLElement} */ (sg).dataset.k)] = Number(b.dataset.v);
    persist(); renderMenu(ov);
    /** @type {HTMLElement|null} */ (ov.querySelector(`[data-k="${/** @type {HTMLElement} */ (sg).dataset.k}"] [data-v="${b.dataset.v}"]`))?.focus();
  }));
  if (vue.reglages) {
    $('fermer').onclick = () => ouvrirReglages(ov, false);
    $('retour').onclick = () => ouvrirReglages(ov, false);
    return;
  }
  /** @param {number} d */
  const tourner = d => { S.settings.h1 = (S.settings.h1 + d + 4) % 4; persist(); renderMenu(ov); };
  $('hPrec').onclick = () => { tourner(-1); $('hPrec').focus(); };
  $('hSuiv').onclick = () => { tourner(1); $('hSuiv').focus(); };
  $('reglages').onclick = () => ouvrirReglages(ov, true);
  $('play').onclick = () => actions.play();
}

/** Ouvre ou ferme les réglages ; le focus suit. @param {HTMLElement} ov @param {boolean} ouvert */
export function ouvrirReglages(ov, ouvert) {
  vue.reglages = ouvert; renderMenu(ov);
  $(ouvert ? 'fermer' : 'reglages').focus();
}

/** Vrai si les réglages étaient ouverts (Échap ou bouton retour du téléphone les ferment). @param {HTMLElement} ov */
export function fermerReglages(ov) {
  if (!vue.reglages || ov.hidden || !ov.classList.contains('menu')) return false;
  ouvrirReglages(ov, false); return true;
}

/** Accueil (réglages fermés). @param {HTMLElement} ov */
export function montrerAccueil(ov) { vue.reglages = false; renderMenu(ov); }

/** @param {{play:()=>void}} a */
export function initMenu(a) { actions = a; }
