// Fiche Google Play versionnée : règles de la Play Console et fiche réelle du dépôt.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { cpSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { dimensions, longueur, verifierFiche, verifierImage } from '../../mobile/play-fiche.mjs';

const ROOT = new URL('../../', import.meta.url).pathname;
const FICHE = join(ROOT, 'fastlane/metadata/android');
const pkg = JSON.parse(readFileSync(join(ROOT, 'package.json'), 'utf8'));
const [ma = 0, mi = 0, pa = 0] = String(pkg.version).split(/[.-]/).map(Number);
const versionCode = ma * 10000 + mi * 100 + pa; // même calcul que android/app/build.gradle

/** En-tête PNG minimal. @param {number} w @param {number} h @param {number} [type] 2 = RGB, 6 = RGBA */
function png(w, h, type = 6) {
  const b = Buffer.alloc(33);
  b.writeUInt32BE(0x89504e47, 0); b.write('\r\n\x1a\n', 4, 'latin1');
  b.writeUInt32BE(13, 8); b.write('IHDR', 12, 'ascii');
  b.writeUInt32BE(w, 16); b.writeUInt32BE(h, 20); b[24] = 8; b[25] = type;
  return b;
}
/** En-tête JPEG minimal (APP0 puis SOF0). @param {number} w @param {number} h */
function jpeg(w, h) {
  const b = Buffer.from([0xff, 0xd8, 0xff, 0xe0, 0, 4, 0, 0, 0xff, 0xc0, 0, 11, 8, 0, 0, 0, 0, 3, 0, 0, 0]);
  b.writeUInt16BE(h, 13); b.writeUInt16BE(w, 15);
  return b;
}
function copie() {
  const d = mkdtempSync(join(tmpdir(), 'fiche-'));
  cpSync(FICHE, d, { recursive: true });
  return d;
}

test('la fiche du dépôt passe les règles de la Play Console pour la version en cours', () => {
  const { erreurs, avertissements } = verifierFiche(FICHE, versionCode);
  assert.deepEqual(erreurs, []);
  assert.deepEqual(avertissements, [], 'notes de la version, icône, bannière et captures présentes');
});

test('compte les caractères comme Google (texte rogné, un emoji = 1)', () => {
  assert.equal(longueur('  BOUM ★ \n'), 6);
  assert.equal(longueur('🔥🔥'), 2);
});

test('lit les dimensions des PNG et des JPEG', () => {
  assert.deepEqual(dimensions(png(512, 512)), { format: 'png', w: 512, h: 512, alpha: true });
  assert.deepEqual(dimensions(png(1024, 500, 2)), { format: 'png', w: 1024, h: 500, alpha: false });
  assert.deepEqual(dimensions(jpeg(1080, 1920)), { format: 'jpeg', w: 1080, h: 1920, alpha: false });
  assert.equal(dimensions(Buffer.from('GIF89a')), null);
});

test('refuse les images hors format', () => {
  assert.equal(verifierImage('icon', png(512, 512)), null);
  assert.match(String(verifierImage('icon', png(500, 500))), /512/);
  assert.match(String(verifierImage('icon', jpeg(512, 512))), /PNG/);
  assert.equal(verifierImage('featureGraphic', jpeg(1024, 500)), null);
  assert.match(String(verifierImage('featureGraphic', png(1024, 500, 6))), /transparence/);
  assert.equal(verifierImage('screenshot', png(1080, 1920)), null);
  assert.match(String(verifierImage('screenshot', png(1080, 2400))), /deux fois/); // capture brute d'un Pixel 7
  assert.match(String(verifierImage('screenshot', png(200, 400))), /320/);
});

test('signale un titre trop long, une note de version mal nommée et une capture seule', () => {
  const d = copie();
  writeFileSync(join(d, 'fr-FR/title.txt'), 'Un titre beaucoup trop long pour Google Play');
  writeFileSync(join(d, 'fr-FR/changelogs/v1.txt'), 'note');
  rmSync(join(d, 'fr-FR/images/phoneScreenshots'), { recursive: true, force: true });
  mkdirSync(join(d, 'fr-FR/images/phoneScreenshots'));
  cpSync(join(d, 'fr-FR/images/icon.png'), join(d, 'fr-FR/images/phoneScreenshots/1.png'));
  const erreurs = verifierFiche(d).erreurs.join('\n');
  assert.match(erreurs, /title\.txt : \d+ caractères pour 30/);
  assert.match(erreurs, /v1\.txt : nommer/);
  assert.match(erreurs, /2 captures/);
});

test('se rabat sur default.txt quand la note de la version manque', () => {
  const { erreurs, avertissements } = verifierFiche(FICHE, 999999);
  assert.deepEqual(erreurs, []);
  assert.match(avertissements.join('\n'), /default\.txt sera utilisé/);
});
