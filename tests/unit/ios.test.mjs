// Appli iOS : projet Xcode cohérent avec Android et package.json, réglages de jeu plein écran, icône App Store.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import sharp from 'sharp';
import { buildNumber, PLIST_KEYS, setPlist, setVersion } from '../../mobile/ios.mjs';

const ROOT = new URL('../../', import.meta.url).pathname;
const read = (/** @type {string} */ p) => readFileSync(join(ROOT, p), 'utf8');
const cap = JSON.parse(read('capacitor.config.json'));
const pkg = JSON.parse(read('package.json'));
const pbx = read('ios/App/App.xcodeproj/project.pbxproj');
const plist = read('ios/App/App/Info.plist');

test('même identifiant que l\'appli Android, nom affiché sous l\'icône', () => {
  assert.ok(pbx.includes(`PRODUCT_BUNDLE_IDENTIFIER = ${cap.appId};`), 'identifiant iOS');
  assert.match(plist, new RegExp(`<key>CFBundleDisplayName</key>\\s*<string>${cap.appName}</string>`));
});

test('version et numéro de build tirés de package.json (comme versionName et versionCode)', () => {
  assert.ok(pbx.includes(`MARKETING_VERSION = ${pkg.version};`), 'npm run mobile:ios met la version à jour');
  assert.ok(pbx.includes(`CURRENT_PROJECT_VERSION = ${buildNumber(pkg.version)};`));
  assert.equal(buildNumber('1.5.0'), 10500);
  assert.equal(setVersion('MARKETING_VERSION = 1.0;\nCURRENT_PROJECT_VERSION = 1;', '2.3.4'), 'MARKETING_VERSION = 2.3.4;\nCURRENT_PROJECT_VERSION = 20304;');
});

test('jeu plein écran : barre d\'état masquée, pas de multifenêtre, iPhone 64 bits, déclaration de chiffrement', () => {
  for (const k of Object.keys(PLIST_KEYS)) assert.match(plist, new RegExp(`<key>${k}</key>`), k);
  assert.doesNotMatch(plist, /armv7/);
  const deux = setPlist(setPlist(plist));
  assert.equal(deux, plist, 'réglages idempotents (relancer mobile:ios ne duplique rien)');
  assert.equal(cap.ios.contentInset, 'never', 'la page passe sous l\'encoche : les marges viennent de env(safe-area-inset-*)');
  assert.equal(cap.ios.scrollEnabled, false, 'pas de rebond de la page');
});

test('contrôleur de jeu : barre d\'état masquée, geste du bas différé, glisser du bord gauche = retour, arrière-plan', () => {
  const swift = read('ios/App/App/SceneDelegate.swift');
  assert.match(swift, /class KevViewController: CAPBridgeViewController/);
  assert.match(swift, /rootViewController = KevViewController\(\)/);
  for (const m of ['prefersStatusBarHidden', 'preferredScreenEdgesDeferringSystemGestures', 'UIScreenEdgePanGestureRecognizer', 'kevretour', 'kevpause', 'kevreprise']) assert.ok(swift.includes(m), m);
  // Capacitor fixe déjà l'indicateur d'accueil (propriété non surchargeable hors de son module : Xcode refuse) ;
  // il le masque grâce au module SystemBars.
  assert.doesNotMatch(swift, /override var prefersHomeIndicatorAutoHidden/);
  assert.equal(JSON.parse(read('capacitor.config.json')).plugins.SystemBars.hidden, true);
});

test('icône App Store : 1024 px, carrée, sans transparence', async () => {
  const m = await sharp(join(ROOT, 'ios/App/App/Assets.xcassets/AppIcon.appiconset/AppIcon-512@2x.png')).metadata();
  assert.equal(m.width, 1024); assert.equal(m.height, 1024);
  assert.equal(m.hasAlpha, false);
});

test('les marges de l\'encoche et de la barre d\'accueil sont respectées par l\'interface', () => {
  const css = read('style.css');
  for (const c of ['top', 'bottom', 'left', 'right']) assert.ok(css.includes(`env(safe-area-inset-${c})`), c);
  const www = read('mobile/build-www.mjs');
  assert.match(www, /viewport-fit=cover/);
});
