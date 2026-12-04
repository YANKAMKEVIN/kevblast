// Grille tirée du top 10 mobile, mesurée dans Chromium en portrait (412 × 915 et 360 × 640) :
// accueil à un seul gros bouton sous le pouce, un toucher avant de jouer, main fantôme sur BOUM
// (un toucher à travers la main pose le pétard) et premier geste en moins de 10 s, main disparue
// pour de bon, contrastes (alpha composé, au pire sur fond blanc ou noir), cibles d'au moins
// 44 px, fins de partie en file (victoire « Rejouer », défaite « Revanche » qui dit pourquoi).
// Lancer : npm run grille
import { chromium } from 'playwright';
import { spawn } from 'node:child_process';
import { createServer, connect } from 'node:net';
import { mkdirSync } from 'node:fs';
import { TITRES_VICTOIRE, TITRE_DEFAITE } from '../src/praise.js';

const PORT = await new Promise(res => { const s = createServer().listen(0, '127.0.0.1', () => { const p = s.address().port; s.close(() => res(p)); }); });
const BASE = `http://127.0.0.1:${PORT}/index.html`;
const OUT = process.env.SMOKE_SHOTS || 'test-results';
mkdirSync(OUT, { recursive: true });
const server = spawn('python3', ['-m', 'http.server', String(PORT), '--bind', '127.0.0.1'], { stdio: 'ignore' });
const sleep = ms => new Promise(r => setTimeout(r, ms));
for (let i = 0; i < 100; i++) {
  const ok = await new Promise(res => { const c = connect(PORT, '127.0.0.1', () => { c.end(); res(true); }); c.on('error', () => res(false)); });
  if (ok) break; await sleep(100);
}

const fails = [];
const check = (ok, msg) => { console.log(`${ok ? 'OK   ' : 'ÉCHEC'} ${msg}`); if (!ok) fails.push(msg); return ok; };

/** Attend la fin des animations d'entrée (fenêtres, éléments en file) ; les boucles infinies (main) ne comptent pas. */
const posé = page => page.waitForFunction(() => document.getAnimations().filter(a => a.effect?.getTiming().iterations !== Infinity).every(a => a.playState !== 'running'), null, { timeout: 15000 });

/** Mesures dans la page : cibles trop petites et textes sous 4,5:1 (alpha composé, fonds en dégradé : la pire couleur). */
function mesurer() {
  const lum = c => { const f = v => (v /= 255) <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4; return .2126 * f(c[0]) + .7152 * f(c[1]) + .0722 * f(c[2]); };
  const ratio = (a, b) => { const [h, l] = [lum(a), lum(b)].sort((x, y) => y - x); return (h + .05) / (l + .05); };
  const rgba = s => { const m = s.match(/[\d.]+/g).map(Number); return [m[0], m[1], m[2], m[3] ?? 1]; };
  const mix = (c, base) => base.map((v, k) => c[k] * c[3] + v * (1 - c[3]));
  const visible = el => { const r = el.getBoundingClientRect(), cs = getComputedStyle(el); return r.width > 0 && r.height > 0 && cs.visibility !== 'hidden' && !el.closest('[hidden]'); };
  const petits = [], illisibles = [];
  for (const el of document.querySelectorAll('button,[role=button],a[href]')) {
    if (!visible(el) || el.disabled) continue;
    const r = el.getBoundingClientRect();
    if (r.width < 44 - .5 || r.height < 44 - .5) petits.push(`${el.id || el.textContent.trim().slice(0, 16)} ${Math.round(r.width)}×${Math.round(r.height)}`);
  }
  const zones = [...document.querySelectorAll('#ov:not([hidden]), #guide:not([hidden]), #hud, #touch')];
  for (const el of zones.flatMap(z => [...z.querySelectorAll('*')])) {
    if (![...el.childNodes].some(n => n.nodeType === 3 && n.textContent.trim()) || !visible(el)) continue;
    // commandes inactives, joueurs éliminés et logotype (dessiné avec son contour) : exemptés, comme dans les WCAG
    if (el.closest(':disabled, .dead, [data-logo]')) continue;
    // couches de fond, de l'élément vers le haut, jusqu'à la première opaque ; dégradés : chaque arrêt
    const couches = []; let opaque = false;
    // le décor peint (image, ou body::before derrière l'arène) peut être n'importe quoi : on s'arrête là, au pire
    for (let a = el; a && !opaque && a !== document.body; a = a.parentElement) {
      const cs = getComputedStyle(a);
      if (cs.backgroundImage.includes('url(')) { const st = (cs.backgroundImage.split('url(')[0].match(/rgba?\([^)]*\)/g) || []).map(rgba); if (st.length) couches.push(st); break; }
      const stops = (cs.backgroundImage.match(/rgba?\([^)]*\)/g) || []).map(rgba);
      const bg = rgba(cs.backgroundColor);
      if (stops.length) { couches.push(stops); opaque = stops.every(c => c[3] >= 1); } else if (bg[3] > 0) { couches.push([bg]); opaque = bg[3] >= 1; }
    }
    // sans couche opaque, le décor peint peut être n'importe quoi : au pire blanc ou noir
    let fonds = opaque ? [[0, 0, 0]] : [[255, 255, 255], [0, 0, 0]];
    for (const c of couches.reverse()) fonds = fonds.flatMap(f => c.map(s => mix(s, f)));
    const cs = getComputedStyle(el); let alpha = 1; for (let a = el; a; a = a.parentElement) alpha *= Number(getComputedStyle(a).opacity);
    const t = rgba(cs.color); t[3] *= alpha;
    const pire = Math.min(...fonds.map(f => ratio(mix(t, f), f)));
    if (pire < 4.5) illisibles.push(`« ${el.textContent.trim().slice(0, 24)} » ${pire.toFixed(2)}`);
  }
  return { petits, illisibles };
}
async function lisibleEtTouchable(page, ecran) {
  const m = await page.evaluate(mesurer);
  check(m.petits.length === 0, `${ecran} : cibles d'au moins 44 × 44 px${m.petits.length ? ' — trop petites : ' + m.petits.join(', ') : ''}`);
  check(m.illisibles.length === 0, `${ecran} : textes à 4,5:1 au moins${m.illisibles.length ? ' — ' + m.illisibles.join(', ') : ''}`);
}
const S = (page, f) => page.evaluate(f);

const browser = await chromium.launch(process.env.CI ? {} : { executablePath: '/opt/pw-browsers/chromium' });
try {
  for (const [w, h] of [[412, 915], [360, 640]]) {
    console.log(`▶ téléphone ${w} × ${h}`);
    const ctx = await browser.newContext({ viewport: { width: w, height: h }, isMobile: true, hasTouch: true, deviceScaleFactor: 2 });
    const page = await ctx.newPage();
    const errors = [];
    page.on('pageerror', e => errors.push(String(e)));
    const t0 = Date.now();
    await page.goto(BASE);
    const play = page.locator('#play');
    await play.waitFor();
    await page.evaluate(() => document.fonts.ready);
    await posé(page);

    const tAccueil = Date.now() - t0;
    // Accueil : un seul gros bouton d'action, centré entre 72 et 79 % de la hauteur, 240 × 52 au moins.
    const b = await play.boundingBox();
    const centre = (b.y + b.height / 2) / h;
    check(centre >= .72 && centre <= .79, `bouton « Allumer la mèche » centré à ${(centre * 100).toFixed(1)} % de la hauteur (72 à 79 %)`);
    check(b.width >= 240 && b.height >= 52, `bouton « Allumer la mèche » de ${Math.round(b.width)} × ${Math.round(b.height)} px (240 × 52 au moins)`);
    check(await page.locator('#ov .go:visible').count() === 1, 'une seule couleur d\'action à l\'accueil : un seul gros bouton');
    check(await S(page, () => document.documentElement.scrollWidth <= innerWidth && document.getElementById('play').getBoundingClientRect().bottom <= innerHeight), 'accueil entier à l\'écran, sans défiler');

    // Un seul toucher entre l'accueil et le jeu.
    const tJouer = Date.now() - t0;
    await play.tap();
    check(await S(page, () => document.getElementById('ov').hidden && ['countdown', 'play'].includes(window.__kev.S.mode)), 'un toucher sur « Allumer la mèche » lance la partie (1 écran avant de jouer)');
    await page.waitForFunction(() => window.__kev.S.mode === 'play', null, { timeout: 10000 });
    const tManche = Date.now() - t0;

    // Main fantôme sur BOUM, cible éclairée, reste assombri ; elle ne vole aucun toucher.
    const main = page.locator('#guide-main');
    await main.waitFor({ state: 'visible', timeout: 3000 });
    check(true, 'main fantôme visible dès le début de la manche');
    check(await S(page, () => document.getElementById('tb').classList.contains('guide-cible') && getComputedStyle(document.getElementById('hud')).filter.includes('brightness') && getComputedStyle(document.getElementById('tb')).filter === 'none'), 'BOUM éclairé, le reste assombri (filter)');
    check(await S(page, () => getComputedStyle(document.getElementById('guide')).pointerEvents === 'none' && getComputedStyle(document.getElementById('guide-main')).pointerEvents === 'none'), 'la main laisse passer les touchers (pointer-events: none)');
    const hb = await main.boundingBox();
    check(hb.x >= 0 && hb.y >= 0 && hb.x + hb.width <= w && hb.y + hb.height <= h, 'main entière à l\'écran');
    // les mesures du test (contrastes, capture) ne comptent pas dans le chrono du joueur
    const m0 = Date.now();
    await lisibleEtTouchable(page, 'en jeu');
    if (w === 412) await page.screenshot({ path: `${OUT}/grille-2-main.png` });
    const mesures = Date.now() - m0;
    // Toucher le bout du doigt de la main : c'est BOUM, à travers la main.
    await page.touchscreen.tap(hb.x + 29 * hb.width / 64, hb.y + 7 * hb.height / 64 + 6);
    const posa = await page.waitForFunction(() => window.__kev.S.bombs.some(b => b.owner.human === 0), null, { timeout: 3000 }).then(() => true, () => false);
    const t1 = Date.now() - t0 - mesures;
    check(posa, 'un toucher bref à travers la main pose un pétard (aucun toucher sans effet)');
    console.log(`      étapes : accueil prêt ${(tAccueil / 1000).toFixed(1)} s, partie lancée ${(tJouer / 1000).toFixed(1)} s, manche ouverte ${(tManche / 1000).toFixed(1)} s`);
    check(t1 < 10000, `premier geste en ${(t1 / 1000).toFixed(1)} s depuis l'ouverture, hors mesures du test (moins de 10 s)`);
    check(await main.isHidden(), 'la main disparaît après le premier geste');
    check(await S(page, () => JSON.parse(localStorage.getItem('kevblast.sauvegarde')).guide === true), 'premier geste retenu dans la sauvegarde');

    // Elle ne revient pas : nouvelle partie après rechargement (l'accueil et les réglages sont mesurés en passant,
    // hors du chronomètre du premier geste).
    await page.reload();
    await play.waitFor();
    await page.evaluate(() => document.fonts.ready);
    await posé(page);
    await lisibleEtTouchable(page, 'accueil');
    if (w === 412) await page.screenshot({ path: `${OUT}/grille-1-accueil.png` });
    await page.tap('#reglages');
    await page.locator('#fermer').waitFor();
    await posé(page);
    await lisibleEtTouchable(page, 'réglages');
    if (w === 412) await page.screenshot({ path: `${OUT}/grille-1b-reglages.png` });
    await page.tap('#fermer');
    await play.waitFor();
    await play.tap();
    await page.waitForFunction(() => window.__kev.S.mode === 'play', null, { timeout: 10000 });
    await sleep(800);
    check(await main.isHidden() && !(await S(page, () => document.body.classList.contains('guide-on'))), 'après rechargement, la main ne revient pas');
    check(errors.length === 0, `aucune erreur${errors.length ? ' : ' + errors.join(' | ') : ''}`);
    await ctx.close();
  }

  // Fins de partie, au doigt, en accéléré : victoire puis défaite.
  console.log('▶ fins de partie (412 × 915)');
  const ctx = await browser.newContext({ viewport: { width: 412, height: 915 }, isMobile: true, hasTouch: true, deviceScaleFactor: 2 });
  const page = await ctx.newPage();
  await page.goto(`${BASE}?turbo=4&graine=7`);
  await page.locator('#play').waitFor();
  await page.tap('#reglages');
  await page.tap('.seg[data-k=goal] button[data-v="2"]');
  await page.tap('#retour');
  await page.tap('#play');
  // Victoire : le joueur 1 est intouchable, les bots tombent à chaque manche.
  for (let i = 0; i < 2; i++) {
    await page.waitForFunction(() => window.__kev.S.mode === 'play', null, { timeout: 20000 });
    await S(page, () => { for (const p of window.__kev.S.players) { if (p.human >= 0) p.inv = 99; else p.alive = false; } });
    await page.waitForFunction(() => window.__kev.S.mode !== 'play', null, { timeout: 20000 });
  }
  const again = page.locator('#again');
  await again.waitFor({ timeout: 20000 });
  check(await again.isVisible() && Number(await again.evaluate(e => getComputedStyle(e).opacity)) === 1, 'les boutons sont là tout de suite : la célébration ne bloque pas la main');
  await posé(page);
  const titre = await page.locator('[data-testid=surtitre]').innerText();
  check(TITRES_VICTOIRE.includes(titre), `titre de victoire « ${titre} »`);
  check(/Sans perdre une seule manche contre 3 bots Malins/.test(await page.locator('[data-testid=exploit]').innerText()), 'la phrase nomme la performance');
  const rangs = await page.locator('.fin .file [style*="--i"]').evaluateAll(els => els.map(e => Number(e.style.getPropertyValue('--i'))));
  check(rangs.length >= 6 && rangs.every((r, i) => r === i), `${rangs.length} éléments en file, dans l'ordre`);
  const der = page.locator('.fin .file [style*="--i"]').last();
  check(await der.getAttribute('data-testid') === 'suite', 'la prochaine récompense arrive en dernier');
  const delai = parseFloat(await der.evaluate(e => getComputedStyle(e).animationDelay));
  check(Math.abs(delai - (rangs.length - 1) * .3) < .01, `un élément toutes les 300 ms (dernier à ${delai} s)`);
  check(await again.innerText() === 'Rejouer', 'après une victoire : « Rejouer » (pas « Revanche »)');
  await lisibleEtTouchable(page, 'victoire');
  await page.screenshot({ path: `${OUT}/grille-3-victoire.png` });
  await again.tap();
  check(await S(page, () => document.getElementById('ov').hidden), 'Rejouer relance en un toucher');

  // Défaite : le joueur 1 pose un pétard sous lui et reste là ; un seul bot reste debout.
  for (let i = 0; i < 2; i++) {
    await page.waitForFunction(() => window.__kev.S.mode === 'play', null, { timeout: 20000 });
    await S(page, () => { const ps = window.__kev.S.players; ps.forEach(p => { p.shield = false; p.inv = 0; }); ps.filter(p => p.human < 0).slice(1).forEach(p => { p.alive = false; }); ps.filter(p => p.human < 0)[0].inv = 99; });
    const tb = await page.locator('#tb').boundingBox();
    await page.touchscreen.tap(tb.x + tb.width / 2, tb.y + tb.height / 2);
    await page.waitForFunction(() => window.__kev.S.mode !== 'play', null, { timeout: 20000 });
  }
  await again.waitFor({ timeout: 20000 });
  await posé(page);
  check(await page.locator('[data-testid=surtitre]').innerText() === TITRE_DEFAITE, 'défaite : un écran court');
  const raison = await page.locator('[data-testid=pourquoi]').innerText().catch(() => '');
  check(/Ta propre flamme t'a eu/.test(raison), `la défaite dit pourquoi : « ${raison} »`);
  check(await again.innerText() === 'Revanche', 'après une défaite : « Revanche »');
  await lisibleEtTouchable(page, 'défaite');
  await page.screenshot({ path: `${OUT}/grille-4-defaite.png` });
  await again.tap();
  check(await S(page, () => document.getElementById('ov').hidden && ['countdown', 'play'].includes(window.__kev.S.mode)), 'Revanche relance en un toucher');
  await ctx.close();

  // Ordinateur : la bulle désigne la touche Espace ; Espace pose le pétard et la main s'en va.
  console.log('▶ ordinateur 1280 × 800');
  const pc = await browser.newPage({ viewport: { width: 1280, height: 800 } });
  await pc.goto(BASE);
  await pc.locator('#play').click();
  await pc.waitForFunction(() => window.__kev.S.mode === 'play', null, { timeout: 10000 });
  await pc.locator('#guide-main').waitFor({ state: 'visible', timeout: 3000 });
  check((await pc.locator('#guide-bulle').innerText()).includes('Espace'), 'au clavier, la bulle désigne la touche Espace');
  await pc.keyboard.press('Space');
  check(await pc.waitForFunction(() => window.__kev.S.bombs.some(b => b.owner.human === 0), null, { timeout: 3000 }).then(() => true, () => false), 'Espace pose le pétard');
  check(await pc.locator('#guide-main').isHidden(), 'la main s\'en va après le premier geste');
  await pc.close();

  // Habillage : le verbe, les tickets accessibles, le focus visible, la mèche qui grésille
  // (coupée en mouvement réduit) et le minuteur-mèche qui se consume.
  console.log('▶ habillage (412 × 915)');
  for (const reduit of [false, true]) {
    const hc = await browser.newContext({ viewport: { width: 412, height: 915 }, isMobile: true, hasTouch: true, reducedMotion: reduit ? 'reduce' : 'no-preference' });
    const hp = await hc.newPage();
    await hp.goto(`${BASE}?turbo=6&graine=5`);
    await hp.locator('#play').waitFor();
    const anim = () => hp.evaluate(() => document.getAnimations().filter(a => a.effect?.target?.closest?.('.meche-cta') && a.playState === 'running').length);
    if (!reduit) {
      check(await hp.locator('#play').innerText() === 'ALLUMER LA MÈCHE' || await hp.locator('#play').textContent() === 'Allumer la mèche', 'le bouton principal dit « Allumer la mèche »');
      check(await hp.getByRole('button', { name: 'Allumer la mèche' }).count() === 1, 'nom accessible du bouton principal : le verbe seul (la mèche est décorative)');
      check(await hp.getByRole('button', { name: /Réglages et commandes/ }).count() === 1 && await hp.locator('#reglages').evaluate(e => e.classList.contains('ticket')), 'les réglages sont un ticket de manège accessible');
      check(await hp.locator('.meche-cta').getAttribute('aria-hidden') === 'true', 'la mèche est cachée aux lecteurs d\'écran');
      check(await anim() >= 3, 'la mèche grésille au repos (cordelette, étincelle, braises)');
      const avant = await hp.locator('#play').evaluate(e => getComputedStyle(e).boxShadow);
      for (let i = 0; i < 6 && !(await hp.evaluate(() => document.activeElement?.id === 'play')); i++) await hp.keyboard.press('Tab');
      const apres = await hp.locator('#play').evaluate(e => getComputedStyle(e).boxShadow);
      check(await hp.evaluate(() => document.activeElement?.id === 'play') && apres !== avant && apres.includes('inset'), 'focus clavier visible sur l\'étiquette d\'action (filet intérieur)');
      await hp.locator('#reglages').focus();
      check((await hp.locator('#reglages').evaluate(e => getComputedStyle(e).boxShadow)).includes('inset'), 'focus clavier visible sur le ticket');
      await hp.tap('#play');
      await hp.waitForFunction(() => window.__kev.S.mode === 'play', null, { timeout: 10000 });
      await hp.waitForFunction(() => window.__kev.S.time < 110, null, { timeout: 15000 });
      const m = await hp.evaluate(() => { const c = document.getElementById('clock'); return { reste: Number(c.style.getPropertyValue('--reste')), t: c.querySelector('[data-temps]').textContent, s: window.__kev.S.time }; });
      check(m.reste > 0 && m.reste < 1 && Math.abs(m.reste - m.s / 120) < .02, `le minuteur est une mèche qui se consume (reste ${m.reste.toFixed(3)})`);
      check(/^1:\d\d$/.test(m.t), `l'étiquette du temps suit la mèche (« ${m.t} »)`);
      await hp.screenshot({ path: `${OUT}/grille-5-meche.png` });
    } else {
      check(await anim() === 0, 'mouvement réduit : la mèche ne bouge plus (aucune animation en cours)');
      check(await hp.locator('.meche-cta .etincelle').isVisible(), 'mouvement réduit : l\'étincelle reste visible, immobile');
    }
    await hc.close();
  }
} finally {
  await browser.close(); server.kill();
}
console.log(fails.length ? `\n${fails.length} échec(s).` : '\nGrille tenue.');
process.exit(fails.length ? 1 : 0);
