// @ts-check
/** Profil du joueur : la sauvegarde chargée au démarrage (réglages, musique, guide, palmarès). */
import { S } from './state.js';
import { music } from './audio.js';
import * as Save from './save.js';

const store = Save.browserStore();
/** Données sauvegardées, partagées par l'interface. */
export const profil = { data: Save.load(store) };

/** Réglages et musique de l'état du jeu -> sauvegarde. */
export function persist() {
  profil.data.settings = { ...S.settings }; profil.data.music = music.on;
  Save.save(store, profil.data);
}

/** Écrit la sauvegarde telle quelle (palmarès, drapeau du guide). */
export function ecrire() { Save.save(store, profil.data); }

/** Le premier geste guidé est fait : la main ne reviendra plus. */
export function guideVu() { profil.data.guide = true; ecrire(); }
