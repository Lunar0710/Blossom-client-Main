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
const NEW_MODELS = new Set(['clean_wings', 'clean_halo', 'clean_horns', 'clean_band', 'clean_mask', 'clean_blades', 'clean_shards', 'clean_crown', 'clean_orbit', 'clean_quiver', 'moon_crown', 'planet_hat', 'popcorn_hat', 'film_camera', 'sun_disc', 'storm_hammer', 'paper_lanterns', 'glass_mask', 'pet_penguin', 'pet_dragon', 'pet_tonni'])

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
  { id: 'TSUNDERE', name: 'Tsundere', description: 'Nicht, dass ich dich mag!', isNew: true },
  { id: 'VAPE', name: 'Vapen', description: 'Zug, Wolke, drei Ringe', isNew: true },
  { id: 'PEACE', name: 'Peace', description: 'Zwei Finger am Auge', isNew: true },
  { id: 'NEKO', name: 'Katzenpfote', description: 'Pfoten hoch, nya', isNew: true },
  { id: 'TIPTOE', name: 'Anschleichen', description: 'Knie hoch, Pfoten vor', isNew: true },
  { id: 'SKIP', name: 'Hopserlauf', description: 'Hüpfen bei jedem Schritt', isNew: true },
  { id: 'SWAGGER', name: 'Swagger', description: 'Zurückgelehnt und lässig', isNew: true },
  { id: 'STAGGER', name: 'Taumeln', description: 'Alles dreht sich', isNew: true },
  { id: 'TREX', name: 'T-Rex', description: 'Kurze Arme, lautes Brüllen', isNew: true },
  { id: 'CONGA', name: 'Polonaise', description: 'Drei Schritte und ein Kick', isNew: true },
  { id: 'SLOWMO', name: 'Zeitlupe', description: 'Zielgerade in Zeitlupe', isNew: true },
  { id: 'ROCKET', name: 'Rakete', description: 'Schwebt auf vier Düsen', isNew: true },
  { id: 'SPARKLER', name: 'Wunderkerze', description: 'Malt Licht in die Luft', isNew: true },
  { id: 'FIREWORK', name: 'Feuerwerk', description: 'Anzünden, weglaufen, staunen', isNew: true },
  { id: 'COFFEE', name: 'Kaffeepause', description: 'Ein langer Schluck', isNew: true },
  { id: 'POPCORN', name: 'Popcorn', description: 'Wenn es spannend wird', isNew: true },
  { id: 'PHONE', name: 'Am Handy', description: 'Nur noch ein Video', isNew: true },
  { id: 'KARAOKE', name: 'Karaoke', description: 'Strophe leise, Refrain laut', isNew: true },
  { id: 'JUGGLE', name: 'Jonglieren', description: 'Drei Bälle in der Luft', isNew: true },
  { id: 'AURA', name: 'Aura farmen', description: 'Brille auf, Arme an', isNew: true },
  { id: 'KAZOTSKY', name: 'Kasatschok', description: 'Tief in den Knien', isNew: true },
  { id: 'CHEF_KISS', name: "Chef's Kiss", description: 'Einfach perfekt', isNew: true },
  { id: 'PROPOSE', name: 'Antrag', description: 'Willst du mit mir duellieren?', isNew: true },
  { id: 'SNOWBALL', name: 'Schneeball', description: 'Formen, zielen, lachen', isNew: true },
  { id: 'UMBRELLA', name: 'Regenschirm', description: 'Unten bleibt es trocken', isNew: true },
  { id: 'VIOLIN', name: 'Kleinste Geige', description: 'Spielt nur für dich', isNew: true },
  { id: 'MIC_DROP', name: 'Mic Drop', description: 'Alles gesagt', isNew: true },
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
