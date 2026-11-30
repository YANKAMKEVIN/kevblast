// Écrit natif/spec/*.json à partir du jeu web (voir fixtures.mjs).
import { mkdirSync, writeFileSync } from 'node:fs';
import { buildFixtures, serialize } from './fixtures.mjs';

const dir = new URL('../spec/', import.meta.url);
mkdirSync(dir, { recursive: true });
for (const [name, data] of Object.entries(buildFixtures())) {
  const text = serialize(data);
  writeFileSync(new URL(`${name}.json`, dir), text);
  console.log(`natif/spec/${name}.json (${Math.round(text.length / 1024)} Ko)`);
}
