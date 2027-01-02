import { meetsRank, RankId } from './ranks'
import { hasGift } from '../store/giftStore'
import { shapeFor, type ShapeBox } from './cosmeticShapes'
import { MODEL_ITEM_DATA, BLOCK_MODELS } from './cosmeticModels.generated'
import { BLOCK_ITEMS } from './blockItems'

export type CosmeticSlot = 'cape' | 'hat' | 'bandana' | 'mask' | 'wings' | 'backpack' | 'aura' | 'pet'

export interface CosmeticDef {
  id: string
  name: string
  slot: CosmeticSlot
  /** Primary colour — drives both the picker swatch and the 3D mesh. */
  color: string
  secondary?: string
  /** Rough silhouette hint for the 3D mesh (per-slot meaning). */
  variant?: string
  /** Omitted = free for everyone. */
  requiredRank?: RankId
  /** A 3D model cosmetic (cosmeticModels.ts) instead of plain boxes. */
  model?: string
  /** Colour variants to choose from; the first is the default. */
  variants?: CosmeticVariant[]
  /** Shown with a "Neu" badge in the grid. */
  isNew?: boolean
  /** Model items: plain boxes per variant for games or servers without model support. */
  fallback?: Record<string, ShapeBox[]>
}

export interface CosmeticVariant {
  id: string
  name: string
  color: string
  secondary?: string
}

/** Which colour variant each item wears, by item id. Items not listed wear their first. */
export type CosmeticVariants = Record<string, string>

export const SLOTS: { id: CosmeticSlot; label: string }[] = [
  { id: 'cape', label: 'Capes' },
  { id: 'hat', label: 'Hüte' },
  { id: 'bandana', label: 'Bandanas' },
  { id: 'mask', label: 'Masken' },
  { id: 'wings', label: 'Wings' },
  { id: 'backpack', label: 'Rucksäcke' },
  { id: 'aura', label: 'Auren' },
  { id: 'pet', label: 'Pets' },
]

export type NonCapeSlot = Exclude<CosmeticSlot, 'cape'>

/**
 * The 3D model cosmetics (defs.cjs), with their colour variants. They sit in
 * front of the block items of their slot.
 */
/** What came with the latest update; replace the list when new ones are added. */
const NEW_MODELS = new Set(['pickle_hat', 'tnt_hat', 'shulker_pack', 'sculk_wings', 'pet_allay', 'pet_creeper'])

const MODEL_ITEMS: CosmeticDef[] = MODEL_ITEM_DATA.map(m => ({
  id: `md-${m.model.replace(/_/g, '-')}`,
  name: m.name,
  slot: m.slot,
  color: m.variants[0].color,
  secondary: m.variants[0].secondary,
  requiredRank: 'crystal_plus' as RankId,
  model: m.model,
  variants: m.variants,
  fallback: m.fallback,
  isNew: NEW_MODELS.has(m.model),
}))

const modelsFor = (slot: NonCapeSlot) => MODEL_ITEMS.filter(m => m.slot === slot).sort((a, b) => Number(b.isNew) - Number(a.isNew))

/**
 * Block items with the textured model gen.cjs made of their boxes. Their boxes
 * (shapeFor) stay the fallback for games and servers without the model.
 */
/** The plainest of the first items; no longer offered. Their models stay for games that still show them. */
const RETIRED = new Set(['ht-antenna', 'ht-bunny', 'ht-catears', 'ht-foxears', 'ht-horns', 'ht-mohawk', 'ht-party', 'ht-unicorn', 'ht-jester', 'ht-headset', 'ht-viking', 'ht-propeller', 'ht-wizard',
  'bd-bow', 'bd-camo', 'bd-ember', 'bd-gold', 'bd-ink', 'bd-mint', 'bd-ninja', 'bd-ocean', 'bd-sakura', 'bd-void',
  'mk-clown', 'mk-hockey', 'mk-kitsune', 'mk-oni', 'mk-plague', 'mk-gas', 'mk-mustache', 'mk-monocle', 'bp-rod', 'bp-lantern', 'bp-jet', 'bp-cube', 'bp-hiker'])

const blocks = (slot: NonCapeSlot) => BLOCK_ITEMS[slot].filter(d => !RETIRED.has(d.id)).map(d => (BLOCK_MODELS[d.id] ? { ...d, model: BLOCK_MODELS[d.id] } : d))

export const COSMETICS_BY_SLOT: Record<NonCapeSlot, CosmeticDef[]> = {
  hat: [...modelsFor('hat'), ...blocks('hat')],
  bandana: [...modelsFor('bandana'), ...blocks('bandana')],
  mask: [...modelsFor('mask'), ...blocks('mask')],
  wings: [...modelsFor('wings'), ...blocks('wings')],
  backpack: [...modelsFor('backpack'), ...blocks('backpack')],
  aura: blocks('aura'),
  pet: [...modelsFor('pet'), ...blocks('pet')],
}

export type EquippedCosmetics = Record<CosmeticSlot, string | null>

export const EMPTY_LOADOUT: EquippedCosmetics = {
  cape: null, hat: null, bandana: null, mask: null, wings: null, backpack: null, aura: null, pet: null,
}

export function findCosmetic(slot: NonCapeSlot, id: string | null): CosmeticDef | null {
  if (!id) return null
  return COSMETICS_BY_SLOT[slot].find(c => c.id === id) ?? null
}

/** The variant an item wears: the chosen one if it still exists, else its first. */
export function variantOf(def: CosmeticDef, variants: CosmeticVariants | undefined): CosmeticVariant | null {
  if (!def.variants?.length) return null
  const chosen = variants?.[def.id]
  return def.variants.find(v => v.id === chosen) ?? def.variants[0]
}

/** The item as it looks in its chosen variant: colours swapped in, the rest the same. */
export function resolveCosmetic(def: CosmeticDef | null, variants: CosmeticVariants | undefined): CosmeticDef | null {
  if (!def) return null
  const v = variantOf(def, variants)
  if (!v || (v.color === def.color && v.secondary === def.secondary)) return def
  return { ...def, color: v.color, secondary: v.secondary ?? def.secondary }
}

/** Whether a player with `rank` may wear this: free, by rank, or given to them. */
export const canUseCosmetic = (rank: RankId | null | undefined, def: CosmeticDef) => !def.requiredRank || meetsRank(rank, def.requiredRank) || hasGift(def.id)

/** One slot's item the way loadout.json, catalog.json and the Blossom server carry it. */
export function gameItem(def: CosmeticDef, variants: CosmeticVariants | undefined) {
  const resolved = resolveCosmetic(def, variants)!
  const variant = variantOf(def, variants)
  if (def.model) {
    const skin = variant?.id ?? 'default'
    return {
      id: def.id,
      color: resolved.color,
      secondary: resolved.secondary,
      // Auras keep their motion style; the model names their particle sprite.
      variant: def.slot === 'aura' ? def.variant ?? null : null,
      plusOnly: !!def.requiredRank && !hasGift(def.id),
      anchor: def.slot === 'wings' ? 'wing' : def.slot === 'backpack' ? 'body' : def.slot === 'pet' ? 'pet' : def.slot === 'aura' ? null : 'head',
      // Older games and servers only know boxes: they draw these instead.
      boxes: def.fallback?.[skin] ?? def.fallback?.default ?? shapeFor(resolved)?.boxes ?? [],
      model: def.model,
      skin,
      vid: skin,
    }
  }
  const shape = shapeFor(resolved)
  return {
    id: def.id,
    color: resolved.color,
    secondary: resolved.secondary,
    variant: def.variant,
    plusOnly: !!def.requiredRank && !hasGift(def.id),
    // The exact boxes the preview draws, so the game renders the same shape.
    anchor: shape?.anchor ?? null,
    boxes: shape?.boxes ?? [],
    // Which colour variant this is, so the in-game menu shows it chosen.
    ...(variant ? { vid: variant.id } : {}),
  }
}

/**
 * Sends hats, masks, wings… to the in-game client (cosmetics/loadout.json).
 * Rank-locked items are flagged so the client hides them if the rank runs out.
 * Called at launcher start and whenever the loadout changes, so equipped items
 * show in-game without having to open the Cosmetics page first.
 */
export function syncLoadoutToGame(loadout: Partial<EquippedCosmetics>, variants?: CosmeticVariants) {
  const items: Record<string, unknown> = {}
  for (const slot of Object.keys(COSMETICS_BY_SLOT) as NonCapeSlot[]) {
    const def = findCosmetic(slot, loadout[slot] ?? null)
    items[slot] = def ? gameItem(def, variants) : null
  }
  ;(window as any).crystal?.syncLoadout(items)
}

// ---------------------------------------------------------------- emotes

export interface EmoteDef {
  /** The name the game and the Blossom server use (Emote.java). */
  id: string
  name: string
  description: string
  isNew?: boolean
}

export const EMOTES: EmoteDef[] = [
  { id: 'WAVE', name: 'Winken', description: 'Hallo sagen' },
  { id: 'CHEER', name: 'Jubeln', description: 'Beide Arme hoch' },
  { id: 'CLAP', name: 'Klatschen', description: 'Applaus' },
  { id: 'DANCE', name: 'Tanzen', description: 'Läuft, bis du dich bewegst' },
  { id: 'BOW', name: 'Verbeugen', description: 'Nach einem guten Kampf' },
  { id: 'FACEPALM', name: 'Facepalm', description: 'Wenn es wieder schiefging' },
  { id: 'POINT', name: 'Zeigen', description: 'Da drüben!' },
  { id: 'SALUTE', name: 'Salutieren', description: 'Hand an die Stirn' },
  { id: 'SHRUG', name: 'Schulterzucken', description: 'Keine Ahnung' },
  { id: 'THINK', name: 'Nachdenken', description: 'Hand am Kinn' },
  { id: 'LAUGH', name: 'Lachen', description: 'Hält sich den Bauch' },
  { id: 'SIT', name: 'Hinsetzen', description: 'Bleibt sitzen, bis du dich bewegst' },
  { id: 'TWIRL', name: 'Drehung', description: 'Zweimal um sich selbst' },
  { id: 'SIX_SEVEN', name: '67', description: 'Six seven' },
  { id: 'DAB', name: 'Dab', description: 'Kopf in den Ellenbogen' },
  { id: 'FLOSS', name: 'Floss', description: 'Arme links, Hüfte rechts' },
  { id: 'GRIDDY', name: 'Griddy', description: 'Hacken, Arme, Brille' },
  { id: 'ROBOT', name: 'Roboter', description: 'Eckig und mit Pausen' },
  { id: 'DISCO', name: 'Disco', description: 'Finger hoch, Finger runter' },
  { id: 'GUITAR', name: 'Luftgitarre', description: 'Solo ohne Gitarre' },
  { id: 'HEADBANG', name: 'Headbang', description: 'Nur für Metal' },
  { id: 'JACKS', name: 'Hampelmann', description: 'Kurz aufwärmen' },
  { id: 'PUSHUPS', name: 'Liegestütze', description: 'Noch zehn' },
  { id: 'SLEEP', name: 'Schlafen', description: 'Legt sich hin' },
  { id: 'CRY', name: 'Weinen', description: 'Beide Hände vors Gesicht' },
  { id: 'CHICKEN', name: 'Huhn', description: 'Gack gack' },
  { id: 'BACKFLIP', name: 'Rückwärtssalto', description: 'Einmal rückwärts' },
  { id: 'HANDSTAND', name: 'Handstand', description: 'Die Welt steht kopf' },
  { id: 'HEART', name: 'Herz', description: 'Arme über dem Kopf' },
  { id: 'BOXING', name: 'Boxen', description: 'Schattenboxen' },
  { id: 'KICK', name: 'Karate', description: 'Tritt nach vorne' },
  { id: 'ZOMBIE', name: 'Zombie', description: 'Gehirne ...' },
  { id: 'PENGUIN', name: 'Pinguin', description: 'Watscheln' },
  { id: 'HELICOPTER', name: 'Hubschrauber', description: 'Dreht sich immer schneller' },
  { id: 'T_POSE', name: 'T-Pose', description: 'Dominanz zeigen' },
  { id: 'FLEX', name: 'Muskeln', description: 'Links, rechts, beide' },
  { id: 'NINJA', name: 'Ninja-Lauf', description: 'Arme nach hinten' },
  { id: 'SUPERHERO', name: 'Superheld', description: 'Eine Faust voraus' },
  { id: 'SWIM', name: 'Schwimmen', description: 'Kraulen auf dem Trockenen' },
  { id: 'MEDITATE', name: 'Meditieren', description: 'Schwebt in Ruhe' },
  { id: 'MOONWALK', name: 'Moonwalk', description: 'Rückwärts und doch vorwärts' },
  { id: 'CARTWHEEL', name: 'Radschlag', description: 'Einmal zur Seite' },
  { id: 'PLANE', name: 'Flugzeug', description: 'Bitte anschnallen' },
  { id: 'CONDUCTOR', name: 'Dirigieren', description: 'Das Orchester bist du' },
  { id: 'DRUMS', name: 'Schlagzeug', description: 'Trommelsolo' },
  { id: 'SNEEZE', name: 'Niesen', description: 'Ha ... tschi!' },
  { id: 'SHIVER', name: 'Frieren', description: 'Viel zu kalt hier' },
  { id: 'RAGE', name: 'Ausrasten', description: 'Lag! Das war Lag!' },
  { id: 'KISS', name: 'Luftkuss', description: 'Mit viel Schwung' },
  { id: 'BEG', name: 'Bitte bitte', description: 'Hände gefaltet' },
  { id: 'NOPE', name: 'Nein', description: 'Auf keinen Fall' },
  { id: 'NOD', name: 'Nicken', description: 'Ja, genau' },
  { id: 'WINDMILL', name: 'Windmühle', description: 'Arme im Kreis' },
  { id: 'ARCHER', name: 'Bogenschütze', description: 'Spannen und los' },
  { id: 'GOLF', name: 'Golf', description: 'Abschlag' },
  { id: 'HOOPS', name: 'Korbwurf', description: 'Nur Netz' },
  { id: 'HULA', name: 'Hula-Hoop', description: 'Die Hüfte kreist' },
  { id: 'SNOW_ANGEL', name: 'Schneeengel', description: 'Geht auch ohne Schnee' },
  { id: 'LASSO', name: 'Cowboy', description: 'Lasso über dem Kopf' },
  { id: 'MONKEY', name: 'Affe', description: 'Uh uh ah ah' },
  { id: 'SURF', name: 'Surfen', description: 'Auf der perfekten Welle' },
  { id: 'FAINT', name: 'Umfallen', description: 'Dramatisch ohnmächtig' },
  { id: 'SCUBA', name: 'Scuba', description: 'Nase zuhalten und abtauchen' },
  { id: 'ORANGE', name: 'Orange', description: 'Arme schwingen, Knie im Takt' },
  { id: 'RIDER', name: 'Reiter', description: 'Auf dem unsichtbaren Pferd, mit Lasso' },
  { id: 'SPRINKLER', name: 'Rasensprenger', description: 'Ruckweise rum und in einem Zug zurück' },
  { id: 'SHUFFLE', name: 'Shuffle', description: 'Running Man mit Drehung' },
  { id: 'LOSER', name: 'Take the L', description: 'Hüpfen mit dem L an der Stirn' },
  { id: 'MACARENA', name: 'Macarena', description: 'Arme vor, Schulter, Kopf, Hüfte' },
  { id: 'BREAKDANCE', name: 'Breakdance', description: 'Auf dem Rücken im Kreis' },
  { id: 'TWIST', name: 'Twist', description: 'Runter in die Knie und wieder hoch' },
  { id: 'JUMP_ROPE', name: 'Seilspringen', description: 'Jeder vierte Sprung über Kreuz' },
  { id: 'SQUATS', name: 'Kniebeugen', description: 'Die fünfte wackelt' },
  { id: 'SPLITS', name: 'Spagat', description: 'Sprung, Spagat, Applaus' },
  { id: 'SELFIE', name: 'Selfie', description: 'Handy hoch und lächeln' },
  { id: 'ENERGY', name: 'Energiewelle', description: 'Aufladen und raus damit' },
  { id: 'MATRIX', name: 'Matrix', description: 'Nach hinten unter allem durch' },
  { id: 'SAMURAI', name: 'Samurai', description: 'Ziehen, Schnitt, wegstecken' },
  { id: 'BALLET', name: 'Ballett', description: 'Pirouette auf einem Bein' },
  { id: 'CRAB', name: 'Krebs', description: 'Seitwärts mit Scheren' },
  { id: 'CANCAN', name: 'Cancan', description: 'Beine hoch im Takt' },
  { id: 'BOWLING', name: 'Bowling', description: 'Anlauf und Strike' },
  { id: 'SKATE', name: 'Eislaufen', description: 'Gleiten mit Schwung' },
  { id: 'CATWALK', name: 'Laufsteg', description: 'Hüfte, Pose, Drehung' },
  { id: 'TSUNDERE', name: 'Tsundere', description: 'Nicht, dass ich dich mag!' },
  { id: 'BLOOM', name: 'Aufblühen', description: 'Acht Blüten gehen um dich auf' },
  { id: 'VAPE', name: 'Vapen', description: 'Zug, Wolke, drei Ringe' },
  { id: 'PEACE', name: 'Peace', description: 'Zwei Finger am Auge' },
  { id: 'NEKO', name: 'Katzenpfote', description: 'Pfoten hoch, nya' },
  { id: 'TIPTOE', name: 'Anschleichen', description: 'Knie hoch, Pfoten vor' },
  { id: 'SKIP', name: 'Hopserlauf', description: 'Hüpfen bei jedem Schritt' },
  { id: 'SWAGGER', name: 'Swagger', description: 'Zurückgelehnt und lässig' },
  { id: 'STAGGER', name: 'Taumeln', description: 'Alles dreht sich' },
  { id: 'TREX', name: 'T-Rex', description: 'Kurze Arme, lautes Brüllen' },
  { id: 'CONGA', name: 'Polonaise', description: 'Drei Schritte und ein Kick' },
  { id: 'SLOWMO', name: 'Zeitlupe', description: 'Zielgerade in Zeitlupe' },
  { id: 'ROCKET', name: 'Rakete', description: 'Schwebt auf vier Düsen' },
  { id: 'SPARKLER', name: 'Wunderkerze', description: 'Malt Licht in die Luft' },
  { id: 'FIREWORK', name: 'Feuerwerk', description: 'Anzünden, weglaufen, staunen' },
  { id: 'COFFEE', name: 'Kaffeepause', description: 'Ein langer Schluck' },
  { id: 'POPCORN', name: 'Popcorn', description: 'Wenn es spannend wird' },
  { id: 'PHONE', name: 'Am Handy', description: 'Nur noch ein Video' },
  { id: 'KARAOKE', name: 'Karaoke', description: 'Strophe leise, Refrain laut' },
  { id: 'JUGGLE', name: 'Jonglieren', description: 'Drei Bälle in der Luft' },
  { id: 'AURA', name: 'Aura farmen', description: 'Brille auf, Arme an' },
  { id: 'KAZOTSKY', name: 'Kasatschok', description: 'Tief in den Knien' },
  { id: 'CHEF_KISS', name: "Chef's Kiss", description: 'Einfach perfekt' },
  { id: 'PROPOSE', name: 'Antrag', description: 'Willst du mit mir duellieren?' },
  { id: 'SNOWBALL', name: 'Schneeball', description: 'Formen, zielen, lachen' },
  { id: 'UMBRELLA', name: 'Regenschirm', description: 'Unten bleibt es trocken' },
  { id: 'VIOLIN', name: 'Kleinste Geige', description: 'Spielt nur für dich' },
  { id: 'MIC_DROP', name: 'Mic Drop', description: 'Alles gesagt' },
  { id: 'TOAST', name: 'Anstoßen', description: 'Prost auf alle' },
  { id: 'THRONE', name: 'Thron', description: 'Winkt nur müde zurück' },
  { id: 'FISHING', name: 'Angeln', description: 'Beißt nichts, beißt nichts, doch!' },
  { id: 'PAINT', name: 'Malen', description: 'Das Bild wird wirklich fertig' },
  { id: 'LASER', name: 'Lichtschwert', description: 'Vier Hiebe und eine Deckung' },
  { id: 'HOMERUN', name: 'Homerun', description: 'Fliegt noch immer' },
  { id: 'PIZZA', name: 'Pizza', description: 'Der Käse zieht Fäden' },
  { id: 'BOOMBOX', name: 'Ghettoblaster', description: 'Musik auf der Schulter' },
  { id: 'CARPET', name: 'Fliegender Teppich', description: 'Auch beim Laufen' },
  { id: 'READ', name: 'Lesen', description: 'Gleich kommt die gute Stelle' },
  { id: 'GRILL', name: 'Grillmeister', description: 'Einer fliegt hoch' },
  { id: 'YOYO', name: 'Jo-Jo', description: 'Einmal um die Welt' },
  { id: 'MAGIC', name: 'Zaubertrick', description: 'Der Hut war leer, ehrlich' },
  { id: 'WEIGHTS', name: 'Gewichtheben', description: 'Zittert, aber hält' },
  { id: 'YANDERE', name: 'Yandere', description: 'Nur ich darf dich ansehen' },
  { id: 'KUUDERE', name: 'Kuudere', description: 'Brille hoch, Blick aus Eis' },
  { id: 'DANDERE', name: 'Dandere', description: 'Viel zu schüchtern' },
  { id: 'DEREDERE', name: 'Deredere', description: 'Du bist da! Umarmung!' },
  { id: 'LOVE_LETTER', name: 'Liebesbrief', description: 'Bitte nimm ihn an!' },
  { id: 'CHUUNI', name: 'Dunkle Macht', description: 'Das Siegel bricht' },
  { id: 'OJOU', name: 'Ohohoho!', description: 'Das Lachen der feinen Dame' },
  { id: 'MAGICAL', name: 'Magical Girl', description: 'Verwandlung mit Zauberstab' },
  { id: 'MOE', name: 'Moe Moe Kyun', description: 'Herz links, Herz rechts, Kyun!' },
  { id: 'SULK', name: 'Schmollen', description: 'Mit eigener Regenwolke' },
  { id: 'IDOL_FAN', name: 'Idol-Fan', description: 'Leuchtstäbe in der ersten Reihe' },
  { id: 'SENPAI', name: 'Senpai!', description: 'Schau doch mal her' },
  { id: 'MINE', name: 'Diamanten!', description: 'Vier Schläge bis zum Fund' },
  { id: 'GAMER', name: 'Rage Quit', description: 'Die Tastatur kann nichts dafür' },
  { id: 'CAMPFIRE', name: 'Lagerfeuer', description: 'Marshmallow, leicht verbrannt' },
  { id: 'DJ', name: 'DJ', description: 'Warte auf den Drop' },
  { id: 'RAMEN', name: 'Ramen', description: 'Nudeln, Ei und die ganze Brühe' },
  { id: 'BUBBLE_TEA', name: 'Bubble Tea', description: 'Mit extra Perlen' },
  { id: 'BALLOONS', name: 'Luftballons', description: 'Geht gut, bis einer platzt' },
  { id: 'TNT', name: 'TNT', description: 'Warum blinkt das denn?' },
  { id: 'FROZEN', name: 'Eingefroren', description: 'Nur der Kopf schaut noch raus' },
  { id: 'GRAVE', name: 'R.I.P.', description: 'Mit Grabstein, Blume und Geist' },
  { id: 'PANDA', name: 'Panda', description: 'Sitzen, kauen, umkippen' },
  { id: 'PIANO', name: 'Klavier', description: 'Erst leise, dann mit Wucht' },
  { id: 'MONEY', name: 'Geldregen', description: 'Scheine für alle' },
  { id: 'DETECTIVE', name: 'Detektiv', description: 'Der Spur nach, mit Lupe' },
  { id: 'TOTEM', name: 'Totem', description: 'Ein halbes Herz, dann zurück' },
  { id: 'BONES', name: 'Knochenregen', description: 'Davon kann man nie genug haben', isNew: true },
  { id: 'CRYSTAL', name: 'Kristall-Magie', description: 'Schwebt, leuchtet, explodiert nicht', isNew: true },
  { id: 'HIMEDERE', name: 'Himedere', description: 'Auf die Knie, Fußvolk!', isNew: true },
  { id: 'MAID', name: 'Zu Diensten', description: 'Ein Knicks und ein Stück Kuchen', isNew: true },
  { id: 'BATH', name: 'Schaumbad', description: 'Mit Quietscheente', isNew: true },
  { id: 'BOX', name: 'Nur ein Karton', description: 'Hier ist niemand', isNew: true },
  { id: 'TROMBONE', name: 'Traurige Posaune', description: 'Wah wah wah waaaah', isNew: true },
  { id: 'AIRHORN', name: 'Airhorn', description: 'Drei kurze, ein langer', isNew: true },
  { id: 'FART', name: 'Pups', description: 'Ich war das nicht', isNew: true },
  { id: 'BURP', name: 'Rülpser', description: 'Eine ganze Dose auf ex', isNew: true },
  { id: 'GOAT', name: 'Schreiziege', description: 'Kaut. Kaut. SCHREIT.', isNew: true },
  { id: 'VILLAGER', name: 'Hmm', description: 'Der Preis ist ihm zu niedrig', isNew: true },
  { id: 'CREEPER', name: 'Creeper', description: 'Tssssss …', isNew: true },
  { id: 'BRUH', name: 'Bruh', description: 'Dazu fällt einem nichts ein', isNew: true },
  { id: 'CRICKETS', name: 'Grillenzirpen', description: 'Wenn keiner über den Witz lacht', isNew: true },
  { id: 'RIMSHOT', name: 'Ba Dum Tss', description: 'Für schlechte Witze', isNew: true },
  { id: 'JUMPSCARE', name: 'Jumpscare', description: 'Steht ganz ruhig da. Noch.', isNew: true },
  { id: 'SUS', name: 'Sus', description: 'Da stimmt doch was nicht', isNew: true },
  { id: 'GRASS', name: 'Gras anfassen', description: 'Zum ersten Mal seit Wochen', isNew: true },
  { id: 'CLOWN', name: 'Clown', description: 'Möp möp', isNew: true },
  { id: 'LAG', name: 'Lag', description: '9000 Ping und ein Balken', isNew: true },
  { id: 'NPC', name: 'NPC', description: 'Hat eine Aufgabe für dich', isNew: true },
  { id: 'BRAIN', name: 'Riesenhirn', description: 'Denkt, bis es abhebt', isNew: true },
  { id: 'STONKS', name: 'Stonks', description: 'Es geht nur nach oben', isNew: true },
  { id: 'DUCK', name: 'Quietscheente', description: 'Quietsch. Quietsch.', isNew: true },
  { id: 'BANANA', name: 'Bananenschale', description: 'Wer hat die denn da hingelegt?', isNew: true },
  { id: 'TOILET', name: 'Stilles Örtchen', description: 'Mit Zeitung und Spülung', isNew: true },
  { id: 'MEWING', name: 'Mewing', description: 'Kann gerade nicht reden', isNew: true },
  { id: 'CAT_VIBE', name: 'Vibende Katze', description: 'Kopf im Takt, Kopfhörer auf', isNew: true },
  { id: 'BONK', name: 'Bonk', description: 'Eins auf die Melone', isNew: true },
  { id: 'TABLE_FLIP', name: 'Tischwurf', description: 'Ganz ruhig bleiben. Nein.', isNew: true },
  { id: 'DRAMA', name: 'Dun Dun Duuun', description: 'Mehr Drama geht nicht', isNew: true },
  { id: 'GHOST', name: 'Bettlaken-Geist', description: 'Buh!', isNew: true },
  { id: 'ASCEND', name: 'Erleuchtung', description: 'Hat das Spiel durchgespielt', isNew: true },
  { id: 'POTATO', name: 'Heilige Kartoffel', description: 'Die schönste von allen', isNew: true },
  { id: 'WORM', name: 'Der Wurm', description: 'Einmal durch den Staub', isNew: true },
  { id: 'SPEEN', name: 'Speeeen', description: 'Schneller. Schneller. Schwindlig.', isNew: true },
  { id: 'RAINCLOUD', name: 'Privatregen', description: 'Regnet nur auf dich, mit Blitz', isNew: true },
  { id: 'COPIUM', name: 'Copium', description: 'Es war nur der Lag', isNew: true },
  { id: 'SALT', name: 'Prise Salz', description: 'Korn für Korn, mit viel Stil', isNew: true },
  { id: 'CART', name: 'Einkaufswagen', description: 'Hat keine Bremsen', isNew: true },
  { id: 'ROOMBA', name: 'Saugroboter', description: 'Fährt, rummst, dreht um', isNew: true },
  { id: 'CACTUS', name: 'Kaktus-Umarmung', description: 'Jeder braucht mal Liebe', isNew: true },
  { id: 'MICROWAVE', name: 'Mikrowelle', description: 'Dreh dich, 800 Watt, Ping!', isNew: true },
  { id: 'ALARM', name: 'Fünf Minuten noch', description: 'Der Wecker hat verloren', isNew: true },
  { id: 'GOOSE', name: 'Böse Gans', description: 'Honk. Sie will deinen Loot', isNew: true },
  { id: 'GG', name: 'GG', description: 'Gutes Spiel, mit Schild und Konfetti', isNew: true },
  { id: 'UFO', name: 'Entführt', description: 'Sie kommen in Frieden. Angeblich.', isNew: true },
  { id: 'MIME', name: 'Pantomime', description: 'Da ist eine Wand. Wirklich.', isNew: true },
  { id: 'STAIRS', name: 'Unsichtbare Treppe', description: 'Runter zu Fuß, hoch mit dem Lift', isNew: true },
  { id: 'CANNON', name: 'Menschliche Kanonenkugel', description: 'Lunte an, Kopf einziehen, Bumm', isNew: true },
  { id: 'TRAIN', name: 'Tschu Tschu', description: 'Die Lok bist du, auch beim Laufen', isNew: true },
  { id: 'JETPACK', name: 'Jetpack', description: 'Schwebt mit dir mit', isNew: true },
  { id: 'LOOTBOX', name: 'Lootbox', description: 'Diesmal ist es wirklich Gold', isNew: true },
  { id: 'PUPPET', name: 'Marionette', description: 'Wer zieht hier die Fäden?', isNew: true },
  { id: 'PEARL', name: 'Enderperle', description: 'Weg. Da. Wieder weg.', isNew: true },
  { id: 'SLIME', name: 'Schleimblock', description: 'Boing, boing, Salto', isNew: true },
  { id: 'PHOENIX', name: 'Phönix', description: 'Aus der Asche, mit Flügeln', isNew: true },
  { id: 'ANGEL', name: 'Engel und Teufel', description: 'Auf jeder Schulter sitzt einer', isNew: true },
  { id: 'VENDING', name: 'Getränkeautomat', description: 'Klemmt. Treten hilft.', isNew: true },
  { id: 'TREASURE', name: 'Schatzkiste', description: 'Licht, Juwelen und eine Krone', isNew: true },
  { id: 'SNOWMAN', name: 'Schneemann bauen', description: 'Mit Hut, Schal und Karotte', isNew: true },
  { id: 'REVERSE', name: 'Zurück an dich', description: 'Die Karte, die alles umdreht', isNew: true },
  { id: 'BLACK_HOLE', name: 'Schwarzes Loch', description: 'Zieht alles an, sogar das Schaf', isNew: true },
  { id: 'SHARK', name: 'Hai-Alarm', description: 'Erst die Flosse, dann der Sprung', isNew: true },
  { id: 'TORNADO', name: 'Wirbelsturm', description: 'Du bist das Auge des Sturms', isNew: true },
]

/** Emotes on the in-game wheel, in order. At most this many. */
export const MAX_WHEEL_EMOTES = 8
export const DEFAULT_WHEEL: string[] = ['WAVE', 'CHEER', 'CLAP', 'DANCE', 'BOW', 'FACEPALM', 'POINT', 'SALUTE']

// ---------------------------------------------------------------- in-game menu

/**
 * Everything the in-game Cosmetics menu (CosmeticsScreen.java) offers, written
 * to cosmetics/catalog.json: every item already resolved to what the game
 * draws, for each of its variants, whether it's locked for this player, and
 * the saved outfits. The menu then equips things without the launcher.
 */
export function buildGameCatalog(opts: {
  canUse: (def: CosmeticDef) => boolean
  capes: { id: string; name: string; locked: boolean }[]
  outfits: { name: string; loadout: Partial<EquippedCosmetics>; variants?: CosmeticVariants }[]
}) {
  const slots = (Object.keys(COSMETICS_BY_SLOT) as NonCapeSlot[]).map(slot => ({
    slot,
    items: COSMETICS_BY_SLOT[slot].map(def => {
      const variants: CosmeticVariant[] = def.variants?.length ? def.variants : [{ id: 'default', name: 'Standard', color: def.color, secondary: def.secondary }]
      return {
        id: def.id,
        name: def.name,
        locked: !opts.canUse(def),
        plus: !!def.requiredRank,
        isNew: !!def.isNew,
        model: def.model ?? null,
        variants: variants.map(v => ({
          id: v.id,
          name: v.name,
          color: v.color,
          secondary: v.secondary ?? v.color,
          item: gameItem(def, { [def.id]: v.id }),
        })),
      }
    }),
  }))
  return {
    version: 1,
    slots,
    capes: opts.capes,
    emotes: EMOTES.map(e => ({ id: e.id, name: e.name })),
    outfits: opts.outfits,
  }
}
