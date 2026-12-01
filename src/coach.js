// @ts-check
/** Main fantôme du premier geste (DOM) : suit `guideStep` à chaque image, n'écrit dans la page
 * que lorsque l'étape change ou que l'écran tourne. La main et la bulle laissent passer les
 * touchers (`pointer-events: none`) : toucher BOUM à travers la main pose bien le pétard. */
import { S } from './state.js';
import { guideStep, premierGesteFait, GUIDE_BRAVO, HAND_PATH, HAND_TIP } from './guide.js';

/** @typedef {import('./guide.js').EtapeGuide} EtapeGuide */

const TAILLE = 76;
/** @type {{vu:()=>boolean, fini:()=>void}} */
let profil = { vu: () => true, fini() {} };
/** @type {HTMLElement} */ let racine;
/** @type {HTMLElement} */ let main;
/** @type {HTMLElement} */ let bulle;
/** @type {string|null} */ let actuelle = null;
let place = true;
/** Images depuis le dernier placement : la main suit la cible si la mise en page bouge. */
let images = 0;

/** Le toucher compte-t-il (téléphone, tablette) ? */
const tactile = () => document.body.classList.contains('touchy');

/** Crée la main et la bulle une seule fois. @param {{vu:()=>boolean, fini:()=>void}} p */
export function initCoach(p) {
  profil = p;
  racine = document.createElement('div');
  racine.id = 'guide'; racine.hidden = true; racine.setAttribute('aria-live', 'polite');
  racine.innerHTML = `<p class="guide-bulle" id="guide-bulle"></p><div class="guide-main" id="guide-main" data-testid="main-guide"><svg viewBox="0 0 64 64" width="${TAILLE}" height="${TAILLE}" aria-hidden="true"><path d="${HAND_PATH}"/></svg></div>`;
  document.body.append(racine);
  main = /** @type {HTMLElement} */ (racine.querySelector('.guide-main'));
  bulle = /** @type {HTMLElement} */ (racine.querySelector('.guide-bulle'));
  addEventListener('resize', () => { place = true; });
}

/** Place la main sur la cible : sur BOUM, ou sur la touche Espace dessinée dans la bulle. @param {EtapeGuide} e */
function placer(e) {
  const k = TAILLE / 64;
  if (e.cible === 'tb') {
    const r = /** @type {HTMLElement} */ (document.getElementById('tb')).getBoundingClientRect();
    const cx = r.left + r.width / 2, cy = r.top + r.height * .55;
    main.style.transform = `translate(${Math.round(cx - HAND_TIP.x * k)}px,${Math.round(cy - HAND_TIP.y * k)}px)`;
    bulle.style.transform = '';
    bulle.style.left = ''; bulle.style.right = `${Math.max(8, innerWidth - r.right)}px`;
    // la bulle va sous le bouton s'il y a la place (elle ne cache pas l'arène), sinon au-dessus
    if (innerHeight - r.bottom > 90) { bulle.style.bottom = ''; bulle.style.top = `${Math.round(r.bottom + 30)}px`; }
    else { bulle.style.top = ''; bulle.style.bottom = `${Math.round(innerHeight - r.top + 14)}px`; }
  } else {
    const st = /** @type {HTMLElement} */ (document.getElementById('stage')).getBoundingClientRect();
    bulle.style.right = ''; bulle.style.left = `${Math.round(st.left + st.width / 2)}px`;
    bulle.style.bottom = ''; bulle.style.top = `${Math.round(st.bottom - 96)}px`;
    bulle.style.transform = 'translateX(-50%)';
    const kb = /** @type {HTMLElement} */ (bulle.querySelector('kbd')).getBoundingClientRect();
    main.style.transform = `translate(${Math.round(kb.left + kb.width / 2 - HAND_TIP.x * k)}px,${Math.round(kb.bottom - 6 - HAND_TIP.y * k)}px)`;
  }
}

/** À chaque image : montre, déplace ou retire le guidage. */
export function updateCoach() {
  if (!racine) return;
  const vu = profil.vu();
  if (!vu && S.mode === 'play' && premierGesteFait(S)) {
    profil.fini();
    S.banner = { text: GUIDE_BRAVO, t: 1.4 };
  }
  const e = guideStep(S, profil.vu(), tactile());
  const cle = e ? e.cible : null;
  if (cle !== actuelle) {
    actuelle = cle; place = true;
    racine.hidden = !e;
    document.body.classList.toggle('guide-on', !!e);
    document.getElementById('tb')?.classList.toggle('guide-cible', cle === 'tb');
    if (e) bulle.innerHTML = e.cible === 'espace' ? 'Appuie sur <kbd>Espace</kbd> pour poser un pétard' : e.texte;
  }
  if (e && (place || ++images > 30)) { place = false; images = 0; placer(e); }
}
