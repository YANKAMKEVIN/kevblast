// Contrôle de la fiche Google Play versionnée (fastlane/metadata/android) avant envoi :
// longueurs imposées par Google, notes de version, dimensions et format des images.
// Sans dépendance, pour être copié tel quel dans les autres dépôts de Kevin.
//   node mobile/play-fiche.mjs [dossier] [versionCode]   -> code 1 si la fiche serait refusée
import { existsSync, readFileSync, readdirSync, statSync } from 'node:fs';
import { join } from 'node:path';

/** Limites de la Play Console (en caractères). */
export const LIMITES = { 'title.txt': 30, 'short_description.txt': 80, 'full_description.txt': 4000, changelog: 500 };
const OBLIGATOIRES = ['title.txt', 'short_description.txt', 'full_description.txt'];

/** Nombre de caractères tel que Google le compte (texte rogné, emoji = 1). @param {string} s */
export const longueur = s => [...s.trim()].length;

/**
 * Largeur, hauteur et transparence d'une image PNG ou JPEG, lues dans l'en-tête.
 * @param {Buffer} b @returns {{ format: 'png' | 'jpeg', w: number, h: number, alpha: boolean } | null}
 */
export function dimensions(b) {
  if (b.length > 24 && b.readUInt32BE(0) === 0x89504e47 && b.toString('ascii', 12, 16) === 'IHDR') {
    const type = b[25] ?? 0; // 4 et 6 : avec canal alpha ; 6 = RGBA 32 bits
    return { format: 'png', w: b.readUInt32BE(16), h: b.readUInt32BE(20), alpha: type === 6 || type === 4 };
  }
  if (b.length > 4 && b[0] === 0xff && b[1] === 0xd8) {
    for (let i = 2; i + 9 < b.length;) {
      if (b[i] !== 0xff) return null;
      const m = b[i + 1] ?? 0;
      if (m >= 0xc0 && m <= 0xcf && m !== 0xc4 && m !== 0xc8 && m !== 0xcc) {
        return { format: 'jpeg', w: b.readUInt16BE(i + 7), h: b.readUInt16BE(i + 5), alpha: false };
      }
      i += 2 + b.readUInt16BE(i + 2);
    }
  }
  return null;
}

/**
 * Règles d'image de la Play Console.
 * @param {'icon' | 'featureGraphic' | 'screenshot'} sorte @param {Buffer} b @returns {string | null} problème
 */
export function verifierImage(sorte, b) {
  const d = dimensions(b);
  if (!d) return 'ni PNG ni JPEG lisible';
  if (sorte === 'icon') {
    if (d.format !== 'png' || d.w !== 512 || d.h !== 512) return `icône : PNG 512 × 512 attendu (reçu ${d.format} ${d.w} × ${d.h})`;
    if (b.length > 1024 * 1024) return 'icône : 1 Mo au plus';
    return null;
  }
  if (sorte === 'featureGraphic') {
    if (d.w !== 1024 || d.h !== 500) return `bannière : 1024 × 500 attendu (reçu ${d.w} × ${d.h})`;
    if (d.alpha) return 'bannière : pas de transparence';
    return null;
  }
  const [petit, grand] = [Math.min(d.w, d.h), Math.max(d.w, d.h)];
  if (petit < 320 || grand > 3840) return `capture : côtés entre 320 et 3840 px (reçu ${d.w} × ${d.h})`;
  if (grand > 2 * petit) return `capture : le grand côté dépasse deux fois le petit (${d.w} × ${d.h})`;
  if (b.length > 8 * 1024 * 1024) return 'capture : 8 Mo au plus';
  return null;
}

/** @param {string} dir @returns {string[]} */
const fichiers = dir => (existsSync(dir) ? readdirSync(dir).filter(n => !n.startsWith('.')).sort() : []);

/**
 * Contrôle toutes les langues d'un dossier fastlane/metadata/android.
 * @param {string} racine @param {number} [versionCode] @returns {{ erreurs: string[], avertissements: string[] }}
 */
export function verifierFiche(racine, versionCode) {
  const erreurs = [], avertissements = [];
  const langues = fichiers(racine).filter(n => statSync(join(racine, n)).isDirectory());
  if (langues.length === 0) erreurs.push(`aucune langue dans ${racine}`);
  for (const lang of langues) {
    const dir = join(racine, lang);
    for (const nom of OBLIGATOIRES) {
      const p = join(dir, nom);
      if (!existsSync(p)) { erreurs.push(`${lang}/${nom} manquant`); continue; }
      const n = longueur(readFileSync(p, 'utf8'));
      const max = LIMITES[/** @type {keyof typeof LIMITES} */ (nom)];
      if (n === 0) erreurs.push(`${lang}/${nom} vide`);
      if (n > max) erreurs.push(`${lang}/${nom} : ${n} caractères pour ${max} au plus`);
    }
    const notes = join(dir, 'changelogs');
    for (const nom of fichiers(notes)) {
      if (!/^(\d+|default)\.txt$/.test(nom)) erreurs.push(`${lang}/changelogs/${nom} : nommer <versionCode>.txt ou default.txt`);
      const n = longueur(readFileSync(join(notes, nom), 'utf8'));
      if (n > LIMITES.changelog) erreurs.push(`${lang}/changelogs/${nom} : ${n} caractères pour ${LIMITES.changelog} au plus`);
    }
    if (versionCode && !existsSync(join(notes, `${versionCode}.txt`))) {
      if (existsSync(join(notes, 'default.txt'))) avertissements.push(`${lang} : pas de changelogs/${versionCode}.txt, default.txt sera utilisé`);
      else erreurs.push(`${lang} : ni changelogs/${versionCode}.txt ni default.txt`);
    }
    const images = join(dir, 'images');
    for (const [nom, sorte] of /** @type {const} */ ([['icon', 'icon'], ['featureGraphic', 'featureGraphic']])) {
      const f = fichiers(images).find(n => n.replace(/\.(png|jpe?g)$/i, '') === nom);
      if (!f) { avertissements.push(`${lang} : images/${nom}.png absente (à fournir dans la console)`); continue; }
      const pb = verifierImage(sorte, readFileSync(join(images, f)));
      if (pb) erreurs.push(`${lang}/images/${f} : ${pb}`);
    }
    const captures = fichiers(join(images, 'phoneScreenshots'));
    if (captures.length > 8) erreurs.push(`${lang} : ${captures.length} captures téléphone pour 8 au plus`);
    if (captures.length > 0 && captures.length < 2) erreurs.push(`${lang} : 2 captures téléphone au moins`);
    if (captures.length === 0) avertissements.push(`${lang} : aucune capture téléphone (2 au moins avant la production)`);
    for (const c of captures) {
      const pb = verifierImage('screenshot', readFileSync(join(images, 'phoneScreenshots', c)));
      if (pb) erreurs.push(`${lang}/images/phoneScreenshots/${c} : ${pb}`);
    }
  }
  return { erreurs, avertissements };
}

if (import.meta.url === `file://${process.argv[1]}`) {
  const racine = process.argv[2] ?? 'fastlane/metadata/android';
  const vc = process.argv[3] ? Number(process.argv[3]) : undefined;
  const { erreurs, avertissements } = verifierFiche(racine, vc);
  for (const a of avertissements) console.log(`::warning::Fiche Play : ${a}`);
  for (const e of erreurs) console.log(`::error::Fiche Play : ${e}`);
  console.log(erreurs.length ? `Fiche Play refusée (${erreurs.length} problème(s)).` : 'Fiche Play conforme.');
  process.exit(erreurs.length ? 1 : 0);
}
