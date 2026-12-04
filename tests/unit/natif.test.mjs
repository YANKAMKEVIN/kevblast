// Les fixtures de conformité de la version native (natif/spec) doivent refléter le jeu web actuel :
// toute évolution des règles, des bots ou de la sauvegarde casse ce test tant que
// `npm run natif:fixtures` n'a pas été relancé (et la version native mise au même niveau).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { buildFixtures, serialize } from '../../natif/outils/fixtures.mjs';

test('natif/spec est à jour (npm run natif:fixtures)', () => {
  for (const [name, data] of Object.entries(buildFixtures())) {
    const committed = readFileSync(new URL(`../../natif/spec/${name}.json`, import.meta.url), 'utf8');
    assert.ok(committed === serialize(data), `natif/spec/${name}.json n'est plus à jour : lancer npm run natif:fixtures`);
  }
});
