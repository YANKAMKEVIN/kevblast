// @ts-check
/** Interface : barre des joueurs, horloge, pause, enchaînement menu -> partie -> fin. */
import { HEROES, COLS, ROWS, ROUND } from './config.js';
import { S, hooks } from './state.js';
import { startMatch, startRound, part } from './rules.js';
import { audio, music, startMusic } from './audio.js';
import { heroPortrait } from './render.js';
import { profil, persist, ecrire, guideVu } from './profil.js';
import { montrerAccueil, fermerReglages, initMenu } from './menu.js';
import { htmlManche, htmlFin, poseChampion, scoreHtml } from './fin.js';
import { initCoach } from './coach.js';
import { majMinuteur } from './habillage/meche.js';
import { etiquette, ticket } from './habillage/etiquette.js';

/** @typedef {import('./state.js').Player} Player */
/** @param {string} id */
const $ = id => /** @type {HTMLElement} */ (document.getElementById(id));
const ov = $('ov'), hud = $('hud'), clockEl = $('clock');
/** Délai entre deux manches (ms) ; réduit par ?turbo pour le robot de la CI. */
export const timing = { between: 2300 };

/** Réglages et palmarès sauvegardés -> état du jeu. */
export function applySave() {
  S.settings = { ...profil.data.settings };
  music.on = profil.data.music;
  $('bMusic').textContent = music.on ? '♪ On' : '♪ Off';
}

/** Démarre une vraie partie depuis l'interface. */
function play() {
  audio(); persist();
  document.activeElement instanceof HTMLElement && document.activeElement.blur();
  clockEl.hidden = false; ov.hidden = true;
  startMatch(false); buildHud(); startMusic();
}

hooks.hud = updateHud;
hooks.roundEnd = w => {
  profil.data.stats.rounds++; ecrire();
  ov.hidden = false; ov.classList.remove('menu');
  ov.innerHTML = htmlManche(w);
  setTimeout(() => { if (S.mode === 'roundEnd') { ov.hidden = true; startRound(); } }, timing.between);
};
hooks.champion = c => {
  const st = profil.data.stats;
  st.rounds++; st.matches++; st.titles[HEROES.indexOf(c.hero)]++; ecrire();
  showEnd(c);
};

/** Horloge de la manche (au-dessus de l'arène) : une mèche qui se consume jusqu'à l'étiquette du temps. */
export function updateClock() { majMinuteur(clockEl, S.time, ROUND); }

export function buildHud() {
  hud.innerHTML = S.players.map(p => `<div class="card" id="c${p.id}" style="--hc:${p.hero.col}"><canvas width="76" height="76"></canvas><div><b>${p.hero.name}</b><small></small></div><div class="stars"></div></div>`).join('');
  S.players.forEach(p => heroPortrait(/** @type {HTMLCanvasElement} */ (hud.querySelector(`#c${p.id} canvas`)), HEROES.indexOf(p.hero), 76));
}
export function updateHud() {
  if (S.mode === 'demo' || !S.cur) return;
  S.players.forEach(p => {
    const el = document.getElementById('c' + p.id); if (!el) return;
    const sm = /** @type {HTMLElement} */ (el.querySelector('small')), st = /** @type {HTMLElement} */ (el.querySelector('.stars'));
    el.classList.toggle('dead', !p.alive);
    sm.textContent = `${p.human >= 0 ? 'J' + (p.human + 1) : 'Bot'} · ●${p.bombs} ✦${p.range} »${Math.round((p.speed - 3.4) / .45)}${p.shield ? ' ◈' : ''}${p.kick ? ' pied' : ''}${p.curse ? ' · maudit' : ''}`;
    st.textContent = '★'.repeat(p.wins);
  });
}

/** Écran du champion : victoire (Rejouer) ou défaite (Revanche), relance en un toucher. @param {Player} c */
function showEnd(c) {
  S.mode = 'over'; ov.hidden = false; ov.classList.remove('menu');
  ov.innerHTML = htmlFin(c, profil.data.stats);
  poseChampion(c);
  $('again').onclick = play; $('tomenu').onclick = showMenu;
  for (let k = 0; k < 80; k++) part(COLS / 2, ROWS / 2, 'confetti');
}

export function showMenu() { persist(); S.paused = false; startMatch(true); clockEl.hidden = true; hud.innerHTML = ''; ov.hidden = false; montrerAccueil(ov); }

export function togglePause() {
  if (!['play', 'countdown'].includes(S.mode)) return;
  S.paused = !S.paused; ov.hidden = !S.paused;
  if (S.paused) {
    ov.classList.remove('menu');
    ov.innerHTML = `<div class="panel papier pause"><h2>Pause</h2>${scoreHtml()}<div class="actions">${etiquette('resume', 'Reprendre')}${ticket('quit', 'Quitter la partie')}</div></div>`;
    $('resume').onclick = togglePause; $('quit').onclick = showMenu;
  }
}
export function toggleMusic() { music.on = !music.on; $('bMusic').textContent = music.on ? '♪ On' : '♪ Off'; persist(); }

/** Échap ferme les réglages ; Tab reste dans la fenêtre ouverte. */
function clavierMenu() {
  addEventListener('keydown', e => {
    if (ov.hidden) return;
    if (e.code === 'Escape' && fermerReglages(ov)) { e.preventDefault(); return; }
    if (e.key !== 'Tab' || !ov.querySelector('[role=dialog]')) return;
    const f = /** @type {HTMLElement[]} */ ([...ov.querySelectorAll('button:not([disabled])')]);
    if (!f.length) return;
    const i = f.indexOf(/** @type {HTMLElement} */ (document.activeElement));
    if (e.shiftKey && i <= 0) { e.preventDefault(); f[f.length - 1].focus(); } else if (!e.shiftKey && (i < 0 || i === f.length - 1)) { e.preventDefault(); f[0].focus(); }
  });
}

/** Fermer les réglages (bouton retour du téléphone) ; vrai si c'était ouvert. */
export const fermerFenetre = () => fermerReglages(ov);

export function initUi() {
  applySave();
  initMenu({ play });
  initCoach({ vu: () => profil.data.guide, fini: guideVu });
  clavierMenu();
  $('bMusic').onclick = () => { audio(); toggleMusic(); };
  $('bPause').onclick = togglePause;
}
