// @ts-check
/** Habillage « étiquettes » : les boutons du jeu sont des étiquettes de paquets de pétards
 * (l'action principale, or imprimé sur rouge, coins coupés) et des tickets de manège
 * (les actions secondaires : papier blanc, encre rouge, encoches et talon perforé).
 * Une seule étiquette d'action (`.go`) par écran ; les tickets ne portent jamais `.go`. */

/** @param {string} s */
const attr = s => s.replace(/&/g, '&amp;').replace(/"/g, '&quot;');

/** Étiquette d'action (or sur rouge), avec la mèche qui grésille si `meche` est donnée.
 * @param {string} id @param {string} texte @param {{classe?:string, testid?:string, meche?:string}} [o] */
export function etiquette(id, texte, o = {}) {
  const b = `<button class="go${o.classe ? ' ' + o.classe : ''}" id="${id}"${o.testid ? ` data-testid="${attr(o.testid)}"` : ''}>${texte}</button>`;
  return o.meche ? `<span class="paquet-meche">${o.meche}${b}</span>` : b;
}

/** Ticket de manège (action secondaire). Le talon porte un petit numéro imprimé, décoratif.
 * @param {string} id @param {string} texte @param {{label?:string, talon?:string}} [o] */
export function ticket(id, texte, o = {}) {
  return `<button class="ticket" id="${id}"${o.label ? ` aria-label="${attr(o.label)}"` : ''}><span class="talon" aria-hidden="true">${o.talon ?? '★'}</span><span class="ticket-txt">${texte}</span></button>`;
}
