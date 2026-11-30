// @ts-nocheck
/**
 * Banque de sons de la version native, rendue hors ligne par le moteur Web Audio de Chromium
 * à partir du code même du jeu web (src/audio.js) : mêmes oscillateurs, mêmes bruits filtrés,
 * même musique. L'appli native joue ces fichiers avec les lecteurs du système (SoundPool,
 * AVAudioPlayer) : aucune synthèse pendant la partie.
 *
 *   npm run natif:sons    # régénère natif/composeApp/src/commonMain/composeResources/files/sons/*.wav
 *
 * Le hasard des bruits (Math.random dans audio.js) est remplacé par un générateur à graine :
 * deux rendus successifs donnent les mêmes fichiers.
 */
import { createRequire } from 'node:module';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');

const RATE = 44100;
const ROOT = new URL('../../', import.meta.url);
const OUT = new URL('../composeApp/src/commonMain/composeResources/files/sons/', import.meta.url);

/** Sons courts : nom -> [durée rendue (s), appel dans la page]. */
const SOUNDS = {
  pose_0: [0.3, 'sfx.place(0)'], pose_1: [0.3, 'sfx.place(1)'], pose_2: [0.3, 'sfx.place(2)'],
  boum_0: [1.0, 'sfx.boom(0)'], boum_1: [1.1, 'sfx.boom(1)'], boum_2: [1.2, 'sfx.boom(2)'],
  bonus: [0.4, 'sfx.pick()'], ko: [0.7, 'sfx.die()'], bouclier: [0.4, 'sfx.shield()'],
  bip: [0.3, 'sfx.beep(false)'], bip_depart: [0.6, 'sfx.beep(true)'], chute: [0.4, 'sfx.slam()'],
  coup_de_pied: [0.25, 'sfx.kick()'], malediction: [0.6, 'sfx.curse()'],
  gerbe_0: [0.5, 'sfx.pop()'], gerbe_1: [0.5, 'sfx.pop()'], gerbe_2: [0.5, 'sfx.pop()'],
  charge_1: [0.25, 'sfx.charge(1)'], charge_2: [0.25, 'sfx.charge(2)'], victoire: [1.0, 'sfx.win()'],
};

/** Musique : 32 pas de 135 ms (la boucle du jeu web), plus la traîne repliée au début. */
const STEP = 0.135, STEPS = 32, TAIL = 0.6;

function wav(samples) {
  const buf = Buffer.alloc(44 + samples.length * 2);
  buf.write('RIFF', 0); buf.writeUInt32LE(36 + samples.length * 2, 4); buf.write('WAVEfmt ', 8);
  buf.writeUInt32LE(16, 16); buf.writeUInt16LE(1, 20); buf.writeUInt16LE(1, 22); buf.writeUInt32LE(RATE, 24);
  buf.writeUInt32LE(RATE * 2, 28); buf.writeUInt16LE(2, 32); buf.writeUInt16LE(16, 34); buf.write('data', 36);
  buf.writeUInt32LE(samples.length * 2, 40);
  samples.forEach((v, k) => buf.writeInt16LE(Math.round(Math.max(-1, Math.min(1, v)) * 32767), 44 + k * 2));
  return buf;
}

/** Retire le silence final (seuil -66 dB). */
function trim(s) {
  let end = s.length;
  while (end > 1 && Math.abs(s[end - 1]) < 0.0005) end--;
  return s.slice(0, Math.min(s.length, end + Math.round(RATE * 0.01)));
}

/** Page de rendu : audio.js servi tel quel, plus l'export de ses fonctions internes de musique. */
async function page(browser) {
  const p = await browser.newPage();
  await p.route('http://kev.local/**', route => {
    const path = new URL(route.request().url()).pathname.slice(1);
    if (path === 'index.html') return route.fulfill({ contentType: 'text/html', body: '<!doctype html><meta charset="utf-8">' });
    let body = readFileSync(new URL(path, ROOT), 'utf8');
    if (path === 'src/audio.js') body += '\nexport { musicStep };\n';
    return route.fulfill({ contentType: 'text/javascript', body });
  });
  await p.goto('http://kev.local/index.html');
  return p;
}

/** Prépare la page : Math.random à graine, AudioContext remplacé par un contexte hors ligne. */
const SETUP = `
  const mulberry = a => () => { a = (a + 0x6d2b79f5) >>> 0; let t = a; t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61); return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
  Math.random = mulberry(SEED);
  let off = null;
  window.AudioContext = function () { off = new OfflineAudioContext(1, Math.ceil(SECONDS * ${RATE}), ${RATE}); return off; };
  const { S } = await import('./src/state.js');
  const A = await import('./src/audio.js');
  const { sfx, music } = A;
  S.mode = 'play';
  A.audio();
`;

async function renderSound(browser, name, seconds, call, seed) {
  const p = await page(browser);
  const data = await p.evaluate(`(async () => {
    const SEED = ${seed}, SECONDS = ${seconds};
    ${SETUP}
    ${call};
    const out = await off.startRendering();
    return Array.from(out.getChannelData(0));
  })()`);
  await p.close();
  writeFileSync(new URL(`${name}.wav`, OUT), wav(trim(Float32Array.from(data))));
}

async function renderMusic(browser) {
  const p = await page(browser);
  const data = await p.evaluate(`(async () => {
    const SEED = 2026, SECONDS = ${STEPS * STEP + TAIL};
    ${SETUP}
    music.on = true;
    for (let s = 0; s < ${STEPS}; s++) off.suspend(Math.round(s * ${STEP} * ${RATE} / 128) * 128 / ${RATE}).then(() => { A.musicStep(); off.resume(); });
    const out = await off.startRendering();
    return Array.from(out.getChannelData(0));
  })()`);
  await p.close();
  const len = Math.round(STEPS * STEP * RATE);
  const loop = Float32Array.from(data.slice(0, len));
  for (let k = 0; len + k < data.length; k++) loop[k] += data[len + k];
  writeFileSync(new URL('musique.wav', OUT), wav(loop));
}

mkdirSync(OUT, { recursive: true });
const browser = await chromium.launch();
let n = 0;
for (const [name, [seconds, call]] of Object.entries(SOUNDS)) await renderSound(browser, name, seconds, call, 1000 + n++);
await renderMusic(browser);
await browser.close();
console.log(`${n + 1} sons rendus dans natif/composeApp/src/commonMain/composeResources/files/sons/`);
