// Captures téléphone de la fiche Google Play (1080 × 1920, portrait) prises dans le vrai jeu :
// accueil, partie en cours, Surcharge et explosions, réglages.
// Lancer : npm run play:captures   (les PNG produits sont versionnés dans fastlane/metadata)
// Chromium : celui de Playwright, ou PW_CHROMIUM=/chemin/vers/chromium.
import { chromium } from 'playwright';
import { mkdirSync, rmSync } from 'node:fs';
import { createServer } from 'node:net';
import { spawn } from 'node:child_process';
import { join } from 'node:path';

const ROOT = new URL('..', import.meta.url).pathname;
const OUT = join(ROOT, 'fastlane/metadata/android/fr-FR/images/phoneScreenshots');
const sleep = (/** @type {number} */ ms) => new Promise(r => setTimeout(r, ms));
/** @type {number} */
const PORT = await new Promise(res => { const s = createServer().listen(0, '127.0.0.1', () => { const a = s.address(); const p = typeof a === 'object' && a ? a.port : 0; s.close(() => res(p)); }); });
const serveur = spawn('python3', ['-m', 'http.server', String(PORT), '--bind', '127.0.0.1'], { cwd: ROOT, stdio: 'ignore' });
await sleep(800);

rmSync(OUT, { recursive: true, force: true });
mkdirSync(OUT, { recursive: true });
const navigateur = await chromium.launch(process.env.PW_CHROMIUM ? { executablePath: process.env.PW_CHROMIUM } : {});
// 360 × 640 à la densité 3 : 1080 × 1920, le format 9:16 attendu par Google Play.
const ctx = await navigateur.newContext({ viewport: { width: 360, height: 640 }, deviceScaleFactor: 3, isMobile: true, hasTouch: true });
// Premier geste guidé déjà vu : pas de main fantôme sur les captures de partie.
await ctx.addInitScript(() => {
  localStorage.setItem('kevblast.sauvegarde', JSON.stringify({ version: 2, settings: { humans: 1, bots: 3, diff: 1, goal: 3, h1: 0, h2: 1 },
    music: true, guide: true, stats: { matches: 0, rounds: 0, titles: [0, 0, 0, 0] } }));
});
const page = await ctx.newPage();
/** Kev intouchable pendant la mise en scène (le clignotement est coupé juste avant la photo). @param {number} inv */
const intouchable = inv => page.evaluate(v => { const p = /** @type {any} */ (window).__kev.S.players[0]; if (p) p.inv = v; }, inv);
let n = 0;
/** Un pas de côté puis un vers le bas (ou l'inverse) : hors de portée de la croix de flammes. @param {boolean} [retour] */
const esquive = async (retour = false) => {
  for (const k of retour ? ['ArrowLeft', 'ArrowUp'] : ['ArrowRight', 'ArrowDown']) { await page.keyboard.down(k); await sleep(320); await page.keyboard.up(k); }
};
const capture = async () => {
  // Jeu figé le temps de la photo (dessin seul), Kev sans clignotement, puis la partie reprend.
  const figer = (/** @type {boolean} */ f) => page.evaluate(([f]) => { const S = /** @type {any} */ (window).__kev.S; S.paused = f; if (S.players[0]) S.players[0].inv = f ? 0 : 1e6; }, [f]);
  await figer(true); await sleep(150);
  await page.screenshot({ path: join(OUT, `${++n}.png`) }); console.log(`capture ${n}`);
  await figer(false);
};

try {
  await page.goto(`http://127.0.0.1:${PORT}/index.html`);
  await page.locator('#play').waitFor({ state: 'visible' });
  await sleep(1500);
  await capture(); // 1. accueil : Kev et « Allumer la mèche »

  // Graine posée juste avant le lancement (la démo de l'accueil tire aussi au hasard) :
  // la même partie à chaque fois, sur la Place du Marché au crépuscule.
  await page.evaluate(async () => (await import('/src/rng.js')).seed(4));
  await page.locator('#play').tap();
  // Après le compte à rebours (le début de manche remet les compteurs à zéro).
  await page.waitForFunction(() => /** @type {any} */ (window).__kev.S.mode === 'play');
  await intouchable(1e6);
  // Un pétard posé, puis Kev s'abrite derrière un mur.
  await page.keyboard.down('Space'); await sleep(120); await page.keyboard.up('Space');
  await esquive();
  await sleep(2300);
  await capture(); // 2. l'arène du festival et la première explosion

  // Surcharge : la touche bombe gardée enfoncée allonge la flamme.
  await page.keyboard.down('Space'); await sleep(900); await page.keyboard.up('Space');
  await esquive(true);
  await sleep(1900);
  await capture(); // 3. flamme d'un pétard chargé, bots en mouvement

  await page.reload();
  await page.locator('#reglages').waitFor({ state: 'visible' });
  await page.locator('#reglages').tap();
  await sleep(1200);
  await capture(); // 4. réglages : joueurs, héros, bots, manches
} finally {
  await navigateur.close();
  serveur.kill();
}
console.log(`${n} captures écrites dans ${OUT}`);
