// Parcours complet de l'appli Android sur un vrai Android (émulateur de la CI ou
// téléphone branché en USB) : installation, démarrage, visuels et polices
// embarqués, pont natif, partie lancée au doigt, bouton retour, mise en
// arrière-plan, rotation en paysage, cadence d'images, sortie de l'appli.
//
// Lancer : npm run mobile:test -- [chemin/vers/app.apk]
// (APK de debug par défaut : il autorise l'inspection de la WebView par adb)
import { _android as android } from 'playwright';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { ART_FILES } from '../src/art.js';

const ROOT = new URL('..', import.meta.url).pathname;
const { appId: PKG } = JSON.parse(readFileSync(`${ROOT}capacitor.config.json`, 'utf8'));
const { version: VERSION } = JSON.parse(readFileSync(`${ROOT}package.json`, 'utf8'));
const APK = process.argv[2] || `${ROOT}android/app/build/outputs/apk/debug/app-debug.apk`;
const OUT = process.env.SMOKE_SHOTS || 'test-results';
const MIN_FPS = Number(process.env.ANDROID_MIN_FPS || 4); // émulateur logiciel de la CI : lent ; le S24 tient 60
mkdirSync(OUT, { recursive: true });

const sleep = (/** @type {number} */ ms) => new Promise(r => setTimeout(r, ms));
const fails = [];
const check = (ok, msg) => { console.log(`${ok ? 'OK   ' : 'ÉCHEC'} ${msg}`); if (!ok) fails.push(msg); return ok; };

const [device] = await android.devices();
if (!device) { console.error('Aucun appareil Android (adb devices est vide).'); process.exit(1); }
console.log(`Appareil : ${device.model()} (${device.serial()})`);
const sh = async (/** @type {string} */ cmd) => String(await device.shell(cmd));
const shot = async (/** @type {string} */ name) => writeFileSync(`${OUT}/android-${name}.png`, await device.shell('screencap -p'));
/** Attend une condition dans la page. @param {any} page @param {string} what @param {Function} fn @param {number} [ms] */
const until = async (page, what, fn, ms = 15000) => {
  try { await page.waitForFunction(fn, null, { timeout: ms }); return true; } catch { return check(false, `${what} (délai dépassé)`); }
};
/** Touche réelle sur l'écran, au centre d'un élément de la page (amené à l'écran d'abord :
 * le menu défile en portrait). Renvoie l'élément réellement sous le doigt, pour le diagnostic.
 * @param {any} page @param {string} sel */
/** L'appli est-elle au premier plan ? Sinon (écran d'accueil d'Android revenu devant après
 * un « ne répond pas » du lanceur sur l'émulateur lent), on la ramène, partie conservée. */
async function front() {
  if ((await sh('dumpsys activity activities | grep -E "topResumedActivity|ResumedActivity" | head -3')).includes(PKG)) return;
  console.log('      appli passée derrière l\'écran d\'accueil : retour au premier plan');
  await sh(`am start -W -n ${PKG}/.MainActivity`);
  await sleep(1500);
}

/** Touche retour, appli ramenée au premier plan d'abord. */
async function back() {
  await front();
  await sh('input keyevent KEYCODE_BACK');
}

async function tapOn(page, sel, holdMs = 0) {
  await front();
  await page.evaluate((/** @type {string} */ s) => document.querySelector(s).scrollIntoView({ block: 'center', inline: 'center' }), sel);
  await sleep(400);
  const p = await page.evaluate((/** @type {string} */ s) => { const el = document.querySelector(s), r = el.getBoundingClientRect(), cx = r.x + r.width / 2, cy = r.y + r.height / 2;
    const hit = document.elementFromPoint(cx, cy);
    return { x: cx * devicePixelRatio, y: cy * devicePixelRatio, ok: !!hit && (hit === el || el.contains(hit)), hit: hit ? hit.tagName + '#' + hit.id + '.' + hit.className : 'rien', dpr: devicePixelRatio, w: innerWidth, h: innerHeight }; }, sel);
  // La WebView ne commence pas forcément en haut de l'écran : la zone de la caméra perforée
  // (en haut en portrait, à gauche en paysage) est laissée libre par Android.
  const m = (await sh('wm size')).match(/(\d+)x(\d+)\s*$/m);
  let [sw, shh] = m ? [Number(m[1]), Number(m[2])] : [0, 0];
  if (p.w > p.h !== sw > shh) [sw, shh] = [shh, sw];
  const offX = p.w > p.h ? Math.max(0, Math.round(sw - p.w * p.dpr)) : 0, offY = p.w > p.h ? 0 : Math.max(0, Math.round(shh - p.h * p.dpr));
  p.x += offX; p.y += offY;
  console.log(`      toucher ${sel} à ${p.x | 0},${p.y | 0} px (fenêtre ${p.w}x${p.h} à ×${p.dpr}, écran ${sw}x${shh}, décalage ${offX},${offY}, sous le doigt : ${p.hit})`);
  await sh(holdMs ? `input swipe ${p.x | 0} ${p.y | 0} ${p.x | 0} ${p.y | 0} ${holdMs}` : `input tap ${p.x | 0} ${p.y | 0}`);
  return p.ok;
}

/** Diagnostic d'un échec : fenêtre qui a le focus et dernières lignes utiles du journal. @param {string} what */
async function diag(what) {
  const focus = (await sh('dumpsys window | grep -E "mCurrentFocus|mFocusedApp" | head -2')).trim().replace(/\s+/g, ' ');
  const log = (await sh('logcat -d -v time')).split('\n').filter(l => !/AppsFilter|ImeTracker|InputMethod/.test(l)).filter(l => /KEVBLAST|Capacitor\/AppPlugin|Capacitor\/Console|Firing change|backButton|ANR in|not responding|AndroidRuntime|ActivityTaskManager.*(kevblast|finish)|kevblast.*(died|Kill)|InputDispatcher.*(drop|focus)/i.test(l)).slice(-25);
  console.log(`      ${what}\n      focus : ${focus}\n${log.map(l => '      | ' + l.trim()).join('\n')}`);
}

try {
  await device.installApk(readFileSync(APK));
  await sh(`pm clear ${PKG}`);
  await sh('settings put system accelerometer_rotation 0; settings put system user_rotation 0');
  // Bulle « Plein écran : balayez vers le bas pour quitter » qu'Android montre une seule fois
  // par appli : tant qu'elle est là, elle prend le focus et la touche retour (sur un vrai
  // téléphone on la ferme d'un toucher). On la marque comme déjà vue.
  await sh('settings put secure immersive_mode_confirmations confirmed');
  // L'émulateur logiciel de la CI est si lent que l'écran d'accueil d'Android finit parfois
  // en « Application ne répond pas » : la fenêtre d'alerte vole alors le focus et les touches.
  await sh('settings put global hide_error_dialogs 1');
  // Laisse l'écran d'accueil d'Android finir de démarrer avant d'ouvrir l'appli : sinon il
  // repasse parfois devant elle en sortant d'un « ne répond pas ».
  await sh('input keyevent KEYCODE_HOME');
  await sleep(4000);
  await sh('logcat -c');
  const t0 = Date.now();
  await sh(`am start -W -n ${PKG}/.MainActivity`);
  const webview = await device.webView({ pkg: PKG }, { timeout: 30000 });
  const page = await webview.page();
  await until(page, 'le jeu démarre', () => window.__kev && document.getElementById('play'), 30000);
  check(true, `appli ouverte et menu affiché en ${((Date.now() - t0) / 1000).toFixed(1)} s`);

  await until(page, 'visuels chargés', () => window.__kev.art !== undefined);
  // Le jeu n'attend ses visuels que 4 s avant de démarrer (repli dessiné) ; sur l'émulateur
  // logiciel, plus lent qu'un vrai téléphone, on vérifie qu'ils finissent tous par arriver.
  const artOk = await page.waitForFunction(n => new Set(performance.getEntriesByType('resource').map(e => e.name).filter(u => /\/art\/[^/]+\.webp$/.test(u))).size >= n, ART_FILES.length, { timeout: 30000 }).then(() => true, () => false);
  check(artOk, `les ${ART_FILES.length} visuels peints sont embarqués et chargés (${await page.evaluate(() => window.__kev.art)} prêts dans les 4 s du démarrage)`);
  await page.evaluate(() => document.fonts.ready);
  check(await page.evaluate(() => document.fonts.check('20px "Rubik Mono One"') && [...document.fonts].some(f => f.family.includes('Rubik Mono One') && f.status === 'loaded')), 'polices embarquées chargées (hors ligne)');
  check(await page.evaluate(() => window.Capacitor?.isNativePlatform() && document.documentElement.classList.contains('natif')), 'pont natif Capacitor actif');
  check((await sh('logcat -d -s Capacitor/Console:*')).includes(`KEVBLAST natif prêt v${VERSION}`), `plugin App branché (journal : « natif prêt v${VERSION} »)`);
  check(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), 'portrait : aucun débordement horizontal');
  await shot('1-menu');

  // Partie lancée au doigt
  // Sur l'émulateur logiciel très chargé, un toucher peut se perdre (le lanceur d'Android qui
  // ne répond plus retient parfois les entrées) : comme un joueur, on touche de nouveau.
  const started = () => page.evaluate(() => ['play', 'countdown'].includes(window.__kev.S.mode) && document.getElementById('ov').hidden);
  for (let essai = 1; essai <= 3 && !(await started()); essai++) {
    if (essai > 1) { console.log(`      « Allumer la mèche » sans effet (état ${JSON.stringify(await page.evaluate(() => ({ mode: window.__kev.S.mode, paused: window.__kev.S.paused, ov: !document.getElementById("ov").hidden })))}) : nouveau toucher`); await diag('toucher perdu'); }
    await tapOn(page, '#play');
    await page.waitForFunction(() => ['play', 'countdown'].includes(window.__kev.S.mode) && document.getElementById('ov').hidden, null, { timeout: 15000 }).catch(() => {});
  }
  check(await started(), 'la partie démarre au toucher de « Allumer la mèche »');
  check(await page.evaluate(() => document.body.classList.contains('touchy') && getComputedStyle(document.getElementById('touch')).display !== 'none'), 'joystick et bouton BOUM affichés');
  // Compte à rebours de 3 s en temps de jeu : bien plus long en temps réel sur l'émulateur
  // logiciel (pas de carte graphique), d'où la marge.
  if (!await until(page, 'fin du compte à rebours', () => window.__kev.S.mode === 'play', 60000)) throw new Error('la partie n\'a pas démarré');
  const me = () => page.evaluate(() => { const p = window.__kev.S.players.find(q => q.human === 0); return { x: p.x, y: p.y }; });
  const screenH = Number(((await sh('wm size')).match(/x(\d+)\s*$/m) || [0, 0])[1]);
  const before = await me();
  for (const [dx, dy] of [[1, 0], [0, 1], [-1, 0], [0, -1]]) {
    const c = await page.evaluate(() => { const r = document.getElementById('pad').getBoundingClientRect(); return { x: (r.x + r.width / 2) * devicePixelRatio, y: (r.y + r.height / 2) * devicePixelRatio, d: 45 * devicePixelRatio, h: innerHeight * devicePixelRatio }; });
    c.y += screenH - c.h;
    await sh(`input swipe ${c.x | 0} ${c.y | 0} ${(c.x + dx * c.d) | 0} ${(c.y + dy * c.d) | 0} 900`);
    const now = await me();
    if (Math.hypot(now.x - before.x, now.y - before.y) > .3) break;
  }
  const after = await me();
  check(Math.hypot(after.x - before.x, after.y - before.y) > .3, 'le joystick déplace le héros');
  const state = () => page.evaluate(() => { const S = window.__kev.S, p = S.players.find(q => q.human === 0); return { mode: S.mode, paused: S.paused, alive: !!p && p.alive }; });

  // Mesure de la cadence pendant 3 s de partie
  const fps = await page.evaluate(() => new Promise(res => { let n = 0; const t = performance.now(); const f = () => { n++; if (performance.now() - t < 3000) requestAnimationFrame(f); else res(n / 3); }; requestAnimationFrame(f); }));
  check(fps >= MIN_FPS, `cadence en partie : ${fps.toFixed(0)} images/s (minimum ${MIN_FPS} sur l'émulateur sans carte graphique)`);

  // Bouton retour du téléphone (avant de poser un pétard : le héros est encore en vie)
  console.log(`      état avant retour : ${JSON.stringify(await state())}`);
  await back();
  if (await until(page, 'retour en partie : pause', () => window.__kev.S.paused && !!document.getElementById('resume'), 8000)) check(true, 'retour en partie : pause (l\'appli ne se ferme pas)');
  else await diag(`état après retour : ${JSON.stringify(await state())}`);
  await shot('3-pause');
  await back();
  if (await until(page, 'retour en pause : reprise', () => !window.__kev.S.paused, 8000)) check(true, 'retour en pause : la partie reprend');

  // Arrière-plan (bouton accueil) puis retour dans l'appli
  await sh('input keyevent KEYCODE_HOME');
  await sleep(2000);
  await sh(`am start -W -n ${PKG}/.MainActivity`);
  await page.waitForFunction(() => window.__kev.S.paused, null, { timeout: 10000 }).catch(() => {});
  const bg = await state();
  if (!check(bg.paused && bg.mode !== 'menu', `après un passage en arrière-plan : partie conservée, en pause (${JSON.stringify(bg)})`)) await diag('après accueil');

  // Paysage (Galaxy S24 tenu à l'horizontale)
  await sh('settings put system user_rotation 1; wm user-rotation lock 1');
  await page.waitForFunction(() => innerWidth > innerHeight, null, { timeout: 20000 }).catch(() => {});
  await sleep(2000);
  const vis = (/** @type {string[]} */ ids) => page.evaluate((/** @type {string[]} */ ids) => ids.every(id => { const el = document.getElementById(id); if (!el) return false; const r = el.getBoundingClientRect(); return r.width > 0 && r.left >= -1 && r.right <= innerWidth + 1 && r.top >= -1 && r.bottom <= innerHeight + 1; }), ids);
  const land = await page.evaluate(() => { const r = document.getElementById('resume')?.getBoundingClientRect(); return { w: innerWidth, h: innerHeight, landscape: innerWidth > innerHeight, overflow: document.documentElement.scrollWidth > innerWidth + 1, resume: r ? [Math.round(r.left), Math.round(r.top), Math.round(r.right), Math.round(r.bottom)] : null, paused: window.__kev.S.paused }; });
  check(land.landscape && !land.overflow && await vis(['resume']), `paysage : mise en page adaptée, bouton « Reprendre » à l'écran (${JSON.stringify(land)})`);
  if (await page.locator('#resume').isVisible().catch(() => false)) await page.click('#resume', { timeout: 5000 }).catch(() => {});
  await sleep(800);
  check(await vis(['pad', 'tb', 'cv']), 'paysage : arène, joystick et BOUM visibles en entier');
  await shot('4-paysage');
  await sh('settings put system user_rotation 0; wm user-rotation lock 0');
  await page.waitForFunction(() => innerWidth < innerHeight, null, { timeout: 10000 }).catch(() => {});
  await sleep(1000);

  // Bouton BOUM : un vrai pétard posé au doigt
  if ((await state()).mode === 'play') {
    const bombs0 = await page.evaluate(() => window.__kev.S.bombs.length);
    await tapOn(page, '#tb', 150);
    check(await page.waitForFunction(n => window.__kev.S.bombs.length > n, bombs0, { timeout: 8000 }).then(() => true, () => false), 'le bouton BOUM pose un pétard');
    await shot('2-partie');
  } else check(false, `le bouton BOUM pose un pétard (partie plus en cours : ${JSON.stringify(await state())})`);

  // Revenir au menu (le héros a peut-être sauté sur son pétard), puis sortir par le bouton retour
  for (let i = 0; i < 60; i++) {
    const st = await state();
    if (st.mode === 'menu' || st.mode === 'demo') break;
    // Clic direct dans la page : l'émulateur logiciel est trop lent pour les clics de Playwright
    // (délai de 3 s dépassé à chaque tour). Les vrais touchers sont vérifiés plus haut.
    const clicked = await page.evaluate(() => { for (const id of ['quit', 'tomenu']) { const b = document.getElementById(id); if (b && b.offsetParent) { b.click(); return id; } } return null; });
    if (!clicked && (st.mode === 'play' || st.mode === 'countdown') && !st.paused) await back();
    await sleep(1000);
  }
  check(await page.locator('#play').isVisible().catch(() => false), 'retour au menu depuis la partie');
  await back();
  await sleep(2000);
  const top = await sh('dumpsys activity activities | grep -E "topResumedActivity|ResumedActivity" | head -3');
  if (!check(!top.includes(PKG), 'retour depuis le menu : l\'appli se ferme')) await diag('retour au menu');

  const log = await sh('logcat -d');
  const crash = log.split('\n').filter(l => /FATAL EXCEPTION|AndroidRuntime.*dev\.kevin|Fatal signal|Force removing ActivityRecord.*dev\.kevin.*app died/.test(l));
  check(crash.length === 0, `aucun plantage natif${crash.length ? ' : ' + crash.slice(0, 2).join(' | ') : ''}`);
  const jsErr = log.split('\n').filter(l => /Capacitor\/Console/.test(l) && /\sE\s|Uncaught|TypeError|ReferenceError/.test(l));
  check(jsErr.length === 0, `aucune erreur JavaScript${jsErr.length ? ' : ' + jsErr.slice(0, 3).join(' | ') : ''}`);
  writeFileSync(`${OUT}/android-logcat.txt`, log);
} catch (e) {
  check(false, `parcours interrompu : ${e instanceof Error ? e.message : e}`);
  await shot('erreur').catch(() => {});
  await diag('après l\'interruption').catch(() => {});
} finally {
  await device.close();
}
console.log(fails.length ? `\n${fails.length} échec(s) sur Android.` : '\nParcours Android réussi.');
process.exit(fails.length ? 1 : 0);
