// @ts-check
/** Appli Android (Capacitor) : bouton retour, mise en arrière-plan, écran allumé.
 *
 * Dans le navigateur, seul le passage en arrière-plan (onglet caché) est géré :
 * le jeu se met en pause et coupe le son. Dans l'appli, le bouton retour du
 * téléphone suit backAction() au lieu de fermer le jeu en pleine manche. */
import { S } from './state.js';
import { VERSION } from './config.js';
import { suspendAudio, audio } from './audio.js';

/** @typedef {'pause'|'resume'|'menu'|'exit'|'none'} BackAction */

/** Que fait le bouton retour du téléphone dans cet état du jeu ?
 * @param {string} mode @param {boolean} paused @returns {BackAction} */
export function backAction(mode, paused) {
  if (mode === 'play' || mode === 'countdown') return paused ? 'resume' : 'pause';
  if (mode === 'over') return 'menu';
  if (mode === 'menu' || mode === 'demo') return 'exit';
  return 'none';
}

/** Le pont natif de Capacitor, s'il existe (absent dans le navigateur). */
function capacitor() {
  const C = /** @type {any} */ (window).Capacitor;
  return C && typeof C.isNativePlatform === 'function' && C.isNativePlatform() ? C : null;
}

/** Vrai dans l'appli (Android ou iOS). */
export const isNative = () => !!capacitor();

/** @param {{togglePause:()=>void, showMenu:()=>void, fermerFenetre?:()=>boolean}} ui */
export function initNatif(ui) {
  const toBackground = () => {
    if ((S.mode === 'play' || S.mode === 'countdown') && !S.paused) ui.togglePause();
    suspendAudio();
  };
  document.addEventListener('visibilitychange', () => { if (document.hidden) toBackground(); else audio(true); });

  const C = capacitor();
  if (!C) return;
  const ios = typeof C.getPlatform === 'function' && C.getPlatform() === 'ios';
  document.documentElement.classList.add('natif', ios ? 'ios' : 'android');
  // Toujours passer par registerPlugin : il renvoie le mandataire qui parle au plugin natif
  // (un éventuel Capacitor.Plugins.App hérité n'enregistre pas les écouteurs).
  const App = typeof C.registerPlugin === 'function' ? C.registerPlugin('App') : C.Plugins && C.Plugins.App;
  if (App && typeof App.addListener === 'function') {
    // Retour et arrière-plan : événements « kevretour » / « kevpause » / « kevreprise » envoyés au document
    // par MainActivity. Les écouteurs du plugin App peuvent être effacés par Capacitor au démarrage de la page.
    document.addEventListener('kevretour', () => {
      const a = backAction(S.mode, S.paused);
      console.info(`KEVBLAST retour : ${a}`);
      // Réglages ouverts sur l'accueil : le retour les ferme (sans quitter l'appli).
      if (a === 'exit' && ui.fermerFenetre?.()) return;
      if (a === 'pause' || a === 'resume') ui.togglePause();
      else if (a === 'menu') ui.showMenu();
      // iOS : une appli ne se ferme jamais d'elle-même (règle de l'App Store) ; le glisser du bord gauche ne quitte pas.
      else if (a === 'exit' && !ios) App.exitApp();
    });
    // « pause » arrive dès que l'activité passe derrière (bouton accueil, appel) ; appStateChange
    // peut n'arriver qu'au retour dans l'appli.
    document.addEventListener('kevpause', () => toBackground());
    App.addListener('appStateChange', (/** @type {{isActive:boolean}} */ st) => { if (!st.isActive) toBackground(); });
  }
  console.info(`KEVBLAST natif prêt v${VERSION}`);
}
