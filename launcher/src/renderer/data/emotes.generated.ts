// Written by scripts/emotes.cjs from the game's Emote.java. Don't edit.
/* eslint-disable */
import type { Props, Rig } from './emoteRig'

const PI = Math.PI
const sin = (v: number): number => { return Math.sin(v);  }
const ease = (v: number): number => {
        v = Math.max(0, Math.min(1, v));
        return v * v * (3 - 2 * v); }
const snap = (v: number): number => {
        v = Math.max(0, Math.min(1, v)) - 1;
        return 1 + 2.4 * v * v * v + 1.4 * v * v; }
const lerp = (a: number, b: number, k: number): number => { return a + (b - a) * k;  }
const jab = (v: number): number => { return v <= 0 || v >= 1 ? 0 : sin(PI * ease(v));  }
const robot = (beat: number): number => {
        let i = (((Math.trunc(beat)) % 4) + 4) % 4;
        return i == 0 ? 1 : i == 1 ? -0.4 : i == 2 ? -1 : 0.5; }

export const EMOTE_MOVES: Record<string, { seconds: number; looping: boolean; pose(r: Rig, t: number): void; props?(h: Props, t: number): void }> = {
  WAVE: { seconds: 2.8, looping: false, pose(r, t) {
    let inn = ease(t / 0.35), swing = sin(t * 11);
    r.side = -0.8 * inn;
    r.tilt = 0.07 * inn + 0.015 * swing;
    r.headZ = 0.14 * inn;
    r.headX = -0.08 * inn;
    r.right(-0.15 * inn, 0, (2.45 + 0.28 * swing) * inn);
    r.left(0.06 * inn, 0, 0.12 + 0.03 * sin(t * 3));
    r.legs(0, 0, 0.05 * inn);
  } },
  CHEER: { seconds: 3, looping: false, pose(r, t) {
    // Three jumps; the arms are thrown up with each and sink a little when landing.
    let hop = Math.abs(sin(t * 6.3)), up = hop * hop;
    r.up = 4.5 * up;
    r.lean = 0.12 * (1 - up) - 0.14 * up;
    r.headX = -0.35 * up;
    let arms = 2.1 + 0.75 * up;
    r.right(-0.1, 0, arms);
    r.left(-0.1, 0, arms);
    r.legs(0.55 * up, 0.2 * up, 0.1 + 0.08 * up);
  } },
  CLAP: { seconds: 3, looping: false, pose(r, t) {
    // Quick together, slower apart, like real hands.
    let phase = t * 2.6 % 1, open = phase < 0.25 ? 1 - ease(phase / 0.25) : ease((phase - 0.25) / 0.75);
    let beat = 1 - open;
    r.lean = 0.05 + 0.05 * beat;
    r.up = 0.5 * open;
    r.headX = 0.1 * beat;
    r.headZ = 0.06 * sin(t * 4);
    r.right(-1.35 - 0.12 * open, -0.42 + 0.5 * open, 0);
    r.left(-1.35 - 0.12 * open, 0.42 - 0.5 * open, 0);
    r.legs(0, 0, 0.05);
  } },
  DANCE: { seconds: 0, looping: true, pose(r, t) {
    // Two parts of eight beats that melt into each other: a side step, then arms inn the air.
    let beats = t * 2.1, p = beats * PI, part = beats % 16;
    let b = ease((part - 7.5) / 0.8) * (1 - ease((part - 15.2) / 0.8)), a = 1 - b;
    let step = sin(p / 2), bounce = Math.abs(sin(p)), roll = sin(p / 2 - 0.6);
    r.side = 2.2 * step;
    r.up = 0.9 * bounce;
    r.turn = 0.32 * roll * a + 0.12 * roll * b;
    r.tilt = -0.1 * step * a + 0.16 * step * b;
    r.lean = 0.08 * a * bounce;
    r.headY = -0.2 * roll;
    r.headX = 0.12 * bounce - 0.05;
    r.headZ = 0.12 * step;
    // Side step: one fist up inn front, the other back, inn turns.
    let pump = sin(p / 2 + 0.4);
    r.right(a * (-0.9 - 0.9 * pump) + b * -0.2, -0.25 * a, a * 0.15 + b * (2.3 + 0.35 * step));
    r.left(a * (-0.9 + 0.9 * pump) + b * -0.2, 0.25 * a, a * 0.15 + b * (2.3 - 0.35 * step));
    r.rightLeg(0.38 * Math.max(0, step), 0.05 + 0.16 * Math.max(0, -step));
    r.leftLeg(0.38 * Math.max(0, -step), 0.05 + 0.16 * Math.max(0, step));
  } },
  BOW: { seconds: 2.8, looping: false, pose(r, t) {
    // Down, a moment of rest, and up again; one hand on the heart, the other behind the back.
    let d = ease(t / 0.7) * (1 - ease((t - 1.9) / 0.7));
    r.lean = 0.85 * d;
    r.headX = 0.25 * d;
    r.right(-0.95 * d, -0.75 * d, 0.1);
    r.left(0.55 * d, 0.45 * d, 0.12);
    r.leftLeg(0.22 * d, 0.03);
    r.rightLeg(-0.12 * d, 0.03);
  } },
  FACEPALM: { seconds: 2.8, looping: false, pose(r, t) {
    // Looks up inn disbelief, then the hand lands and the head shakes inn it.
    let up = ease(t / 0.35) * (1 - ease((t - 0.45) / 0.2)), hit = ease((t - 0.45) / 0.18);
    let shake = hit * sin((t - 0.6) * 6) * Math.max(0, 1 - (t - 0.6) / 2.2);
    r.lean = -0.08 * up + 0.2 * hit;
    r.headX = -0.5 * up + 0.42 * hit;
    r.headY = 0.2 * shake;
    r.right(-0.8 * up - 2.15 * hit, -0.62 * hit + 0.1 * shake, 0.35 * up);
    r.left(0.1 * hit, 0, 0.1 + 0.35 * up);
    r.legs(0, 0, 0.04);
  } },
  POINT: { seconds: 2.4, looping: false, pose(r, t) {
    // Winds up, thrusts forward a little too far and settles.
    let wind = ease(t / 0.28) * (1 - ease((t - 0.28) / 0.16)), out = snap((t - 0.28) / 0.3);
    r.turn = 0.35 * wind - 0.28 * out;
    r.lean = -0.06 * wind + 0.16 * out;
    r.headY = 0.2 * out - 0.2 * wind;
    r.right(0.5 * wind - 1.5 * out, 0.22 * out, 0.1 + 0.3 * wind);
    r.left(0.2 * out, 0, 0.35 * out + 0.1);
    r.rightLeg(-0.32 * out, 0.04);
    r.leftLeg(0.3 * out, 0.04);
  } },
  SALUTE: { seconds: 2.6, looping: false, pose(r, t) {
    // Heels together, chest out, the hand snaps to the brow and stays there.
    let up = snap(t / 0.28), cut = ease((t - 2.1) / 0.2), hand = up * (1 - cut);
    r.lean = -0.07 * up;
    r.headX = -0.06 * up;
    r.up = 0.35 * up;
    r.right(-1.75 * hand - 0.9 * cut, -0.55 * hand, 0.75 * hand + 0.1);
    r.left(0.02, 0, 0.02);
  } },
  SHRUG: { seconds: 2.2, looping: false, pose(r, t) {
    let up = snap(t / 0.4) * (1 - ease((t - 1.6) / 0.4));
    r.shoulders = 1.3 * up;
    r.headZ = 0.3 * up;
    r.headX = -0.05 * up;
    r.lean = -0.06 * up;
    r.side = 0.5 * up;
    r.right(-0.75 * up, 0.55 * up, 0.55 * up + 0.05);
    r.left(-0.75 * up, -0.55 * up, 0.55 * up + 0.05);
    r.legs(0, 0, 0.05);
  } },
  THINK: { seconds: 4, looping: false, pose(r, t) {
    // Weight on one leg, hand at the chin, looks up and to the side; the foot taps.
    let inn = ease(t / 0.45), look = ease((t - 1.3) / 0.5) * (1 - ease((t - 3) / 0.4));
    r.side = 0.9 * inn;
    r.tilt = -0.05 * inn;
    r.headX = 0.14 * inn - 0.38 * look;
    r.headY = -0.12 * inn + 0.42 * look;
    r.headZ = -0.12 * inn;
    r.right(-1.95 * inn, -0.72 * inn, 0.1);
    r.left(-0.75 * inn, 0.95 * inn, 0);
    r.rightLeg(-0.12 * inn * Math.max(0, sin(t * 9)), 0.12 * inn);
    r.leftLeg(0, 0.03);
  } },
  LAUGH: { seconds: 3, looping: false, pose(r, t) {
    // Bent over, both hands on the belly, shaking; then the head goes back.
    let inn = ease(t / 0.3), back = ease((t - 1.5) / 0.35), shake = sin(t * 21);
    r.lean = inn * (0.42 - 0.62 * back) + 0.03 * shake;
    r.headX = inn * (0.2 - 0.65 * back) + 0.05 * shake;
    r.shoulders = 0.35 + 0.35 * shake;
    r.right(-0.85 * inn, -0.68 * inn, 0.12);
    r.left(-0.85 * inn, 0.68 * inn, 0.12);
    r.legs(0, 0, 0.07);
  } },
  SIT: { seconds: 0, looping: true, pose(r, t) {
    // Down onto the ground, leaning back on both hands, breathing.
    let inn = ease(t / 0.45), breath = sin(t * 1.7);
    r.up = -10 * inn;
    r.lean = (-0.3 + 0.02 * breath) * inn;
    r.headX = 0.2 * inn;
    r.headY = 0.3 * sin(t * 0.5) * inn;
    r.right(0.85 * inn, 0, 0.22);
    r.left(0.85 * inn, 0, 0.22);
    r.rightLeg(-1.5 * inn, 0.14 * inn);
    r.leftLeg((-1.5 + 0.12 * Math.max(0, sin(t * 2.4))) * inn, 0.14 * inn);
  } },
  TWIRL: { seconds: 2, looping: false, pose(r, t) {
    // Takes a swing, turns around itself twice on one leg and lands with open arms.
    let wind = ease(t / 0.3) * (1 - ease((t - 0.3) / 0.15)), go = ease((t - 0.3) / 1.1), land = ease((t - 1.3) / 0.25);
    let air = go * (1 - land);
    r.spin = (-0.5 * wind + 4 * PI * go) % (2 * PI);
    r.up = 1.6 * sin(PI * go);
    r.lean = 0.08 * wind;
    r.headX = -0.12 * air;
    let out = 1.1 * wind + 2.6 * air + 1.25 * land;
    r.right(-0.35 * land, 0, out);
    r.left(-0.35 * land, 0, out);
    r.rightLeg(0.75 * air, 0.05);
    r.leftLeg(0, 0.04);
  } },
  SIX_SEVEN: { seconds: 0, looping: true, pose(r, t) {
    // Both palms up, weighing one against the other.
    let s = sin(t * 6.5), inn = ease(t / 0.25);
    r.right((-1.15 - 0.42 * s) * inn, 0.12 * inn, 0.1);
    r.left((-1.15 + 0.42 * s) * inn, -0.12 * inn, 0.1);
    r.tilt = 0.07 * s;
    r.shoulders = 0.3 + 0.3 * Math.abs(s);
    r.headZ = -0.14 * s;
    r.headX = -0.06;
    r.up = 0.5 * Math.abs(s);
    r.legs(0, 0, 0.07);
  } },
  DAB: { seconds: 2, looping: false, pose(r, t) {
    let d = snap(t / 0.25);
    r.lean = 0.16 * d;
    r.tilt = 0.12 * d;
    r.headX = 0.5 * d;
    r.headY = 0.55 * d;
    r.right(-1.95 * d, -0.75 * d, 0.1);
    r.left(0, 0, 2.05 * d);
    r.rightLeg(0, 0.2 * d);
    r.leftLeg(0, 0.1 * d);
  } },
  FLOSS: { seconds: 0, looping: true, pose(r, t) {
    // The arms swing past the hips, one side inn front and the next behind.
    let p = t * 9, s = sin(p), front = sin(p / 2 + 0.8);
    r.side = -1.7 * s;
    r.tilt = 0.12 * s;
    r.right(-0.45 * front, 0, 0.8 * s);
    r.left(-0.45 * front, 0, -0.8 * s);
    r.headZ = -0.1 * s;
    r.rightLeg(0, 0.12 - 0.1 * s);
    r.leftLeg(0, 0.12 + 0.1 * s);
  } },
  GRIDDY: { seconds: 0, looping: true, pose(r, t) {
    // Heel taps with swinging arms, then the hands make glasses.
    let p = t * 8, s = sin(p), part = t % 4, eyes = ease((part - 2.4) / 0.25) * (1 - ease((part - 3.7) / 0.25)), a = 1 - eyes;
    r.up = 1.6 * Math.abs(s);
    r.lean = 0.14 + 0.05 * s;
    r.turn = 0.12 * sin(p / 2);
    r.headX = 0.08 * s;
    let arms = 0.1 + 0.8 * sin(p / 2);
    r.right(arms * a - 2.0 * eyes, -0.5 * eyes, 0.12);
    r.left(arms * a - 2.0 * eyes, 0.5 * eyes, 0.12);
    r.rightLeg(-0.55 * Math.max(0, s), 0.05);
    r.leftLeg(-0.55 * Math.max(0, -s), 0.05);
  } },
  ROBOT: { seconds: 0, looping: true, pose(r, t) {
    // Snaps from pose to pose and holds each for a moment.
    let beat = t * 1.9, step = Math.floor(beat), k = ease((beat - step) / 0.3);
    let a = lerp(robot(step - 1), robot(step), k), b = lerp(robot(step + 1), robot(step + 2), k);
    r.turn = 0.4 * a;
    r.headY = -0.7 * a;
    r.tilt = 0.06 * b;
    r.right(-0.8 - 0.8 * a, 0, 0.15);
    r.left(-0.8 + 0.8 * a, 0, 0.15 + 0.6 * Math.max(0, b));
    r.legs(-0.2 * Math.max(0, a), -0.2 * Math.max(0, -a), 0.06);
  } },
  DISCO: { seconds: 0, looping: true, pose(r, t) {
    let p = t * 6, up = ease(0.5 + 0.9 * sin(p / 2)), bounce = Math.abs(sin(p / 2));
    r.side = 1.6 * (1 - 2 * up);
    r.up = 0.7 * bounce;
    r.turn = 0.3 * (1 - 2 * up);
    r.tilt = 0.12 * (2 * up - 1);
    r.headX = 0.2 - 0.45 * up;
    r.headY = 0.3 - 0.6 * up;
    r.right(-0.35, -0.65 * (1 - up), 2.4 * up + 0.1);
    r.left(0.2, 0.4, 0.55);
    r.rightLeg(0, 0.08 + 0.16 * up);
    r.leftLeg(0, 0.08 + 0.16 * (1 - up));
  } },
  GUITAR: { seconds: 0, looping: true, pose(r, t) {
    let strum = sin(t * 15), sway = sin(t * 3.4), nod = Math.abs(sin(t * 7.5));
    r.lean = -0.16 + 0.1 * sway;
    r.turn = 0.25;
    r.tilt = -0.1;
    r.headX = 0.35 * nod;
    r.right(-0.6 + 0.22 * strum, -0.55, 0.15);
    r.left(-1.15 + 0.08 * sway, -0.35 + 0.15 * sway, 0.35);
    r.rightLeg(0.2, 0.12);
    r.leftLeg(-0.32 - 0.12 * nod, 0.14);
  } },
  HEADBANG: { seconds: 0, looping: true, pose(r, t) {
    let b = sin(t * 11);
    r.lean = 0.3 + 0.16 * b;
    r.headX = 0.25 + 0.65 * b;
    r.right(-2.5 + 0.2 * b, 0, 0.35);
    r.left(-2.5 + 0.2 * b, 0, 0.35);
    r.legs(-0.15, 0.2, 0.16);
  } },
  JACKS: { seconds: 0, looping: true, pose(r, t) {
    let o = 0.5 - 0.5 * Math.cos(t * 9);
    r.up = 2.4 * Math.abs(sin(t * 9));
    r.right(-0.05, 0, 0.1 + 2.75 * o);
    r.left(-0.05, 0, 0.1 + 2.75 * o);
    r.legs(0, 0, 0.42 * o);
  } },
  PUSHUPS: { seconds: 0, looping: true, pose(r, t) {
    // Lies on hands and toes; the arms fold by turning out as it goes down.
    let inn = ease(t / 0.4), down = inn * (0.5 - 0.5 * Math.cos(Math.max(0, t - 0.4) * 4.2));
    r.air = true;
    r.up = -6.5 * inn - 3 * down;
    r.lean = 1.1 * inn + 0.3 * down;
    r.headX = -0.45 * inn;
    r.right(-r.lean, 0, 1.14 * down);
    r.left(-r.lean, 0, 1.14 * down);
    r.legs(1.09 * inn + 0.27 * down, 1.09 * inn + 0.27 * down, 0.03);
  } },
  SLEEP: { seconds: 0, looping: true, pose(r, t) {
    // On the back, hands behind the head, breathing.
    let inn = ease(t / 0.6), breath = sin(t * 1.5);
    r.air = true;
    r.up = -10 * inn + 0.25 * breath * inn;
    r.lean = -1.32 * inn;
    r.headX = -0.75 * inn + 0.03 * breath;
    r.right(-2.75 * inn, 0, 0.55 * inn);
    r.left(-2.75 * inn, 0, 0.55 * inn);
    r.legs(-1.5 * inn, -1.5 * inn, 0.08);
  } },
  CRY: { seconds: 3.6, looping: false, pose(r, t) {
    let inn = ease(t / 0.4), sob = Math.max(0, sin(t * 9)) * inn;
    r.lean = 0.26 * inn + 0.05 * sob;
    r.headX = 0.42 * inn + 0.08 * sob;
    r.headZ = 0.06 * sin(t * 2.2) * inn;
    r.shoulders = 0.9 * sob;
    r.right(-2.05 * inn, -0.5 * inn, 0.05);
    r.left(-2.05 * inn, 0.5 * inn, 0.05);
    r.legs(0, 0, 0.03);
  } },
  CHICKEN: { seconds: 0, looping: true, pose(r, t) {
    let flap = Math.abs(sin(t * 10)), peck = Math.max(0, sin(t * 5)), walk = sin(t * 10);
    r.lean = 0.35 + 0.12 * peck;
    r.headX = -0.35 + 0.5 * peck;
    r.up = 0.8 * flap;
    r.turn = 0.12 * walk;
    r.right(0.65, 0, 0.35 + 0.75 * flap);
    r.left(0.65, 0, 0.35 + 0.75 * flap);
    r.legs(-0.35 * Math.max(0, walk), -0.35 * Math.max(0, -walk), 0.08);
  } },
  BACKFLIP: { seconds: 1.8, looping: false, pose(r, t) {
    // Bends, jumps, goes over backwards inn one piece and lands with the arms up.
    let wind = ease(t / 0.3) * (1 - ease((t - 0.3) / 0.12)), go = ease((t - 0.35) / 0.7), land = ease((t - 1.05) / 0.2);
    let over = -2 * PI * go % (2 * PI), arc = sin(PI * go);
    r.air = true;
    r.up = 15 * arc;
    r.lean = over + 0.3 * wind;
    r.headX = 0.6 * over;
    let arms = 2.7 * Math.max(arc, land * 0.95);
    r.right(0.7 * wind, 0, arms + 0.1);
    r.left(0.7 * wind, 0, arms + 0.1);
    r.legs(over - 0.7 * arc, over - 0.7 * arc, 0.05);
  } },
  HANDSTAND: { seconds: 0, looping: true, pose(r, t) {
    let up = ease(t / 0.7), wob = sin(t * 2.3) * up;
    r.air = true;
    r.up = 8.5 * up;
    r.lean = (PI + 0.04 * wob) * up;
    r.headX = 0.45 * PI * up;
    r.right(-PI * up, 0, 0.12);
    r.left(-PI * up, 0, 0.12);
    r.legs((PI + 0.25 + 0.15 * wob) * up, (PI - 0.25 - 0.15 * wob) * up, 0.08);
  } },
  HEART: { seconds: 2.8, looping: false, pose(r, t) {
    let inn = snap(t / 0.4), beat = Math.abs(sin(t * 5));
    r.right(-0.05, 0, 2.72 * inn);
    r.left(-0.05, 0, 2.72 * inn);
    r.shoulders = 0.6 * inn;
    r.headZ = 0.16 * sin(t * 2.5) * inn;
    r.side = 0.8 * sin(t * 2.5) * inn;
    r.up = 0.5 * beat;
    r.legs(0, 0, 0.04);
  } },
  BOXING: { seconds: 0, looping: true, pose(r, t) {
    // Guard up, light on the feet; left, right, pause.
    let p = t * 1.5 % 1, l = jab(p / 0.22), h = jab((p - 0.25) / 0.28);
    r.up = 0.9 * Math.abs(sin(t * 7));
    r.lean = 0.12 + 0.08 * h;
    r.turn = -0.3 * l + 0.5 * h;
    r.headY = -r.turn;
    r.headX = 0.1;
    r.right(-1.95 + 0.45 * h, -0.35 + 0.1 * h, 0.1);
    r.left(-1.95 + 0.45 * l, 0.35 - 0.1 * l, 0.1);
    r.legs(0.28, -0.28, 0.08);
  } },
  KICK: { seconds: 2, looping: false, pose(r, t) {
    let guard = ease(t / 0.3), kick = snap((t - 0.5) / 0.2) * (1 - ease((t - 1.0) / 0.3));
    r.lean = 0.08 * guard - 0.5 * kick;
    r.headX = 0.35 * kick;
    r.right(-1.7 * guard + 1.2 * kick, -0.3 * guard, 0.1 + 0.5 * kick);
    r.left(-1.3 * guard, 0.4 * guard, 0.1 + 0.4 * kick);
    r.rightLeg(0.25 * guard - 1.95 * kick, 0.04);
    r.leftLeg(-0.15 * guard + 0.2 * kick, 0.04);
  } },
  ZOMBIE: { seconds: 0, looping: true, pose(r, t) {
    let s = sin(t * 2.6), jerk = sin(t * 7.3) * 0.05;
    r.lean = 0.14;
    r.tilt = 0.12 * s;
    r.side = 0.8 * s;
    r.headZ = 0.35 + 0.08 * s;
    r.headX = -0.1 + jerk;
    r.right(-1.55 + 0.12 * s + jerk, -0.05, 0.05);
    r.left(-1.3 - 0.12 * s, 0.05, 0.05);
    r.legs(-0.22 * Math.max(0, s), -0.22 * Math.max(0, -s), 0.05);
  } },
  PENGUIN: { seconds: 0, looping: true, pose(r, t) {
    let s = sin(t * 6);
    r.tilt = 0.2 * s;
    r.side = 1.1 * s;
    r.headZ = -0.12 * s;
    r.right(0.1, 0, 0.55 + 0.12 * s);
    r.left(0.1, 0, 0.55 - 0.12 * s);
    r.rightLeg(0, 0.06 + 0.22 * Math.max(0, s));
    r.leftLeg(0, 0.06 + 0.22 * Math.max(0, -s));
  } },
  HELICOPTER: { seconds: 0, looping: true, pose(r, t) {
    let inn = ease(t / 0.8), speed = Math.min(t, 2);
    r.spin = (3 * speed * speed + 12 * Math.max(0, t - 2)) % (2 * PI);
    r.up = 1.2 * inn + 0.8 * sin(t * 4) * inn;
    r.lean = 0.05 * inn;
    r.headX = -0.2 * inn;
    r.right(0, 0, 1.57 * inn);
    r.left(0, 0, 1.57 * inn);
    r.legs(0.12 * inn, -0.12 * inn, 0.03);
  } },
  T_POSE: { seconds: 0, looping: true, pose(r, t) {
    let inn = ease(t / 0.3);
    r.up = 0.6 * inn + 0.4 * sin(t * 1.6) * inn;
    r.headX = -0.1 * inn;
    r.right(0, 0, 1.57 * inn);
    r.left(0, 0, 1.57 * inn);
  } },
  FLEX: { seconds: 3.6, looping: false, pose(r, t) {
    let l = ease(t / 0.3) * (1 - ease((t - 1.1) / 0.3)), h = ease((t - 1.1) / 0.3) * (1 - ease((t - 2.2) / 0.3)), both = ease((t - 2.2) / 0.3);
    let pump = 0.12 * sin(t * 12);
    r.turn = -0.4 * l + 0.4 * h;
    r.headY = 0.6 * l - 0.6 * h;
    r.lean = -0.1 * both;
    r.shoulders = 0.6 * (both + 0.4);
    r.right(-0.2, 0, 0.35 + (1.75 + pump) * Math.max(h, both));
    r.left(-0.2, 0, 0.35 + (1.75 + pump) * Math.max(l, both));
    r.legs(0, 0, 0.14);
  } },
  NINJA: { seconds: 0, looping: true, pose(r, t) {
    let s = sin(t * 14);
    r.lean = 0.55;
    r.headX = -0.45;
    r.up = 1.2 * Math.abs(s);
    r.turn = 0.06 * s;
    r.right(0.95 + 0.05 * s, 0, 0.22);
    r.left(0.95 - 0.05 * s, 0, 0.22);
    r.legs(0.95 * s, -0.95 * s, 0.02);
  } },
  SUPERHERO: { seconds: 0, looping: true, pose(r, t) {
    // Hangs inn the air face down, one fist ahead.
    let inn = ease(t / 0.6), wob = sin(t * 2.2) * inn;
    r.air = true;
    r.up = 4 * inn + 0.8 * wob;
    r.lean = 1.35 * inn + 0.04 * wob;
    r.tilt = 0.06 * wob;
    r.headX = -0.95 * inn;
    r.right(-2.95 * inn, 0, 0.05);
    r.left(0.1 * inn, 0, 0.12);
    r.legs(1.4 * inn + 0.05 * wob, 1.4 * inn - 0.05 * wob, 0.04);
  } },
  SWIM: { seconds: 0, looping: true, pose(r, t) {
    let inn = ease(t / 0.5), a = t * 5 % (2 * PI), kick = sin(t * 15);
    r.air = true;
    r.up = 1 * inn + 0.4 * sin(t * 5) * inn;
    r.lean = 1.4 * inn;
    r.turn = 0.12 * sin(a) * inn;
    r.headX = -0.55 * inn;
    r.headY = 0.35 * sin(a) * inn;
    r.right(-a * inn, 0, 0.15);
    r.left((-a - PI) % (2 * PI) * inn, 0, 0.15);
    r.legs((1.45 + 0.25 * kick) * inn, (1.45 - 0.25 * kick) * inn, 0.04);
  } },
  MEDITATE: { seconds: 0, looping: true, pose(r, t) {
    let inn = ease(t / 0.8), breath = sin(t * 1.4) * inn;
    r.air = true;
    r.up = -4 * inn + 1.2 * breath;
    r.headX = 0.12 * inn;
    r.right(-0.75 * inn, 0.2 * inn, 0.35 * inn);
    r.left(-0.75 * inn, -0.2 * inn, 0.35 * inn);
    r.legs(-1.4 * inn, -1.4 * inn, 0.5 * inn);
  } },
  MOONWALK: { seconds: 0, looping: true, pose(r, t) {
    let s = sin(t * 5), tip = Math.max(0, sin(t * 2.5 - 1.2));
    r.side = 0.5 * s;
    r.lean = 0.1;
    r.headX = 0.3 - 0.1 * s;
    r.headY = 0.25;
    r.turn = 0.15 * s;
    r.right(0.55 * s - 1.9 * tip * (1 - Math.abs(s) * 0.2), -0.5 * tip, 0.08);
    r.left(-0.55 * s, 0, 0.08);
    r.legs(0.5 * s, -0.5 * s, 0.03);
  } },
  CARTWHEEL: { seconds: 1.9, looping: false, pose(r, t) {
    let wind = ease(t / 0.3), go = ease((t - 0.35) / 0.95), land = ease((t - 1.45) / 0.25);
    let over = 2 * PI * go % (2 * PI);
    r.air = true;
    r.up = 9 * sin(PI * go) * sin(PI * go);
    r.tilt = over;
    r.headZ = 0.6 * over;
    let arms = 2.6 * wind * (1 - land);
    r.right(0, 0, arms + 0.1);
    r.left(0, 0, arms + 0.1);
    let open = 0.55 * sin(PI * go);
    r.rightLeg(0, over + open);
    r.leftLeg(0, -over + open);
  } },
  PLANE: { seconds: 0, looping: true, pose(r, t) {
    let inn = ease(t / 0.4), bank = sin(t * 1.8) * inn;
    r.tilt = 0.32 * bank;
    r.lean = 0.35 * inn;
    r.headX = -0.3 * inn;
    r.headZ = -0.15 * bank;
    r.side = 1.5 * bank;
    r.right(0.25 * inn, 0, 1.5 * inn);
    r.left(0.25 * inn, 0, 1.5 * inn);
    let run = sin(t * 11) * inn;
    r.legs(0.35 * run, -0.35 * run, 0.05);
  } },
  CONDUCTOR: { seconds: 0, looping: true, pose(r, t) {
    let p = t * 4.4, a = sin(p), b = sin(p * 2);
    r.turn = 0.12 * a;
    r.headX = 0.1 * b;
    r.headY = 0.2 * a;
    r.right(-1.45 - 0.45 * b, 0.1, 0.2 + 0.4 * Math.max(-0.4, a));
    r.left(-1.45 + 0.45 * b, -0.1, 0.2 + 0.4 * Math.max(-0.4, a));
    r.legs(0, 0, 0.05);
  } },
  DRUMS: { seconds: 0, looping: true, pose(r, t) {
    let s = sin(t * 13), cym = Math.max(0, sin(t * 3.25));
    r.lean = 0.2;
    r.headX = 0.12 + 0.2 * Math.abs(s);
    r.turn = 0.2 * sin(t * 3.25);
    r.right(-1.15 - 0.4 * s, -0.15, 0.15 + 0.45 * cym);
    r.left(-1.15 + 0.4 * s, 0.15, 0.15);
    r.rightLeg(-0.3 * Math.max(0, sin(t * 6.5)), 0.16);
    r.leftLeg(0, 0.16);
  } },
  SNEEZE: { seconds: 2.6, looping: false, pose(r, t) {
    let back = ease(t / 0.9) * (1 - ease((t - 1.1) / 0.1)), go = snap((t - 1.1) / 0.14) * (1 - ease((t - 1.6) / 0.6));
    r.lean = -0.24 * back + 0.75 * go;
    r.headX = -0.45 * back + 0.4 * go;
    r.shoulders = 0.8 * back;
    r.right(-0.5 * back - 1.7 * go, -0.55 * go, 0.2);
    r.left(-0.2 * back + 0.6 * go, 0, 0.2);
    r.rightLeg(0.2 * go, 0.05);
    r.leftLeg(-0.2 * go, 0.05);
  } },
  SHIVER: { seconds: 0, looping: true, pose(r, t) {
    let inn = ease(t / 0.3), z = sin(t * 38), slow = sin(t * 2);
    r.lean = 0.18 * inn;
    r.side = 0.18 * z;
    r.shoulders = 0.9 * inn;
    r.headX = 0.15 * inn;
    r.headY = 0.05 * z + 0.15 * slow;
    r.right(-1.05 * inn, -0.75 * inn, 0.05 + 0.02 * z);
    r.left(-1.2 * inn, 0.75 * inn, 0.05 - 0.02 * z);
    r.legs(0.03 * z, -0.03 * z, -0.02);
  } },
  RAGE: { seconds: 0, looping: true, pose(r, t) {
    let s = sin(t * 12);
    r.lean = 0.24 + 0.06 * s;
    r.headX = -0.1;
    r.headY = 0.35 * sin(t * 9);
    r.up = 0.7 * Math.abs(s);
    r.right(-1.5 - 0.75 * s, 0, 0.3);
    r.left(-1.5 + 0.75 * s, 0, 0.3);
    r.legs(-0.55 * Math.max(0, s), -0.55 * Math.max(0, -s), 0.08);
  } },
  KISS: { seconds: 2.4, looping: false, pose(r, t) {
    let mouth = ease(t / 0.4) * (1 - ease((t - 0.9) / 0.35)), out = ease((t - 0.9) / 0.35);
    r.lean = 0.05 * mouth + 0.12 * out;
    r.headX = 0.12 * mouth - 0.12 * out;
    r.headZ = 0.16 * out;
    r.right(-2.05 * mouth - 1.45 * out, -0.6 * mouth + 0.35 * out, 0.1);
    r.left(0.35, 0.35, 0.1);
    r.rightLeg(0, 0.03);
    r.leftLeg(0.35 * out, 0.03);
  } },
  BEG: { seconds: 0, looping: true, pose(r, t) {
    let inn = ease(t / 0.35), s = sin(t * 8);
    r.lean = 0.2 * inn + 0.05 * s;
    r.headX = -0.28 * inn;
    r.headZ = 0.14 * sin(t * 2) * inn;
    r.up = 0.3 * Math.abs(s);
    r.right((-1.4 + 0.12 * s) * inn, -0.42 * inn, 0);
    r.left((-1.4 + 0.12 * s) * inn, 0.42 * inn, 0);
    r.legs(0, 0, 0.02);
  } },
  NOPE: { seconds: 2.4, looping: false, pose(r, t) {
    let inn = ease(t / 0.25), s = sin(t * 9);
    r.headY = 0.5 * s * inn;
    r.lean = -0.06 * inn;
    r.right(-1.45 * inn, (-0.1 - 0.4 * s) * inn, 0.05);
    r.left(-1.45 * inn, (0.1 + 0.4 * s) * inn, 0.05);
    r.legs(0, 0, 0.06);
  } },
  NOD: { seconds: 2, looping: false, pose(r, t) {
    let inn = ease(t / 0.2), s = sin(t * 9.5);
    r.headX = (0.12 + 0.32 * s) * inn;
    r.lean = 0.05 * inn + 0.03 * s;
    r.right(-1.35 * inn, 0.1 * inn, 0.05);
    r.left(0.3 * inn, 0.3 * inn, 0.1);
    r.legs(0, 0, 0.04);
  } },
  WINDMILL: { seconds: 0, looping: true, pose(r, t) {
    let a = t * 8 % (2 * PI);
    r.lean = 0.06 * sin(a);
    r.up = 0.4 + 0.4 * sin(a);
    r.right(-a, 0, 0.12);
    r.left((-a - PI) % (2 * PI), 0, 0.12);
    r.legs(0, 0, 0.1);
  } },
  ARCHER: { seconds: 2.6, looping: false, pose(r, t) {
    let aim = ease(t / 0.4), pull = ease((t - 0.45) / 0.8) * (1 - ease((t - 1.6) / 0.08)), loose = ease((t - 1.6) / 0.1);
    r.turn = -0.9 * aim;
    r.headY = 0.85 * aim;
    r.lean = -0.06 * pull;
    r.left(-1.55 * aim, 0.85 * aim, 0.05);
    r.right(-1.5 * aim, (0.55 - 0.6 * pull + 0.5 * loose) * aim, 0.1 + 0.35 * loose);
    r.rightLeg(0.22 * aim, 0.12);
    r.leftLeg(-0.22 * aim, 0.12);
  } },
  GOLF: { seconds: 2.8, looping: false, pose(r, t) {
    let set = ease(t / 0.4), wind = ease((t - 0.5) / 0.7) * (1 - ease((t - 1.3) / 0.16)), hit = ease((t - 1.3) / 0.24);
    r.lean = 0.3 * set - 0.25 * hit;
    r.turn = -0.75 * wind + 0.9 * hit;
    r.headY = 0.75 * wind - 0.55 * hit;
    r.headX = 0.25 * set - 0.4 * hit;
    let arms = -0.75 * set - 0.9 * wind - 1.4 * hit;
    r.right(arms, -0.3, 0);
    r.left(arms, 0.3, 0);
    r.rightLeg(0.25 * hit, 0.16);
    r.leftLeg(0, 0.16);
  } },
  HOOPS: { seconds: 2.2, looping: false, pose(r, t) {
    let dip = ease(t / 0.45) * (1 - ease((t - 0.45) / 0.2)), shot = ease((t - 0.45) / 0.25), fall = ease((t - 1.0) / 0.3);
    r.lean = 0.25 * dip - 0.06 * shot;
    r.up = 6 * sin(PI * Math.max(0, Math.min(1, (t - 0.5) / 0.65)));
    r.headX = 0.1 * dip - 0.3 * shot;
    r.right(-0.9 * dip - (2.6 - 0.7 * fall) * shot, -0.15, 0.05);
    r.left(-0.9 * dip - (2.4 - 2.1 * fall) * shot, 0.15, 0.05);
    r.legs(0.25 * shot * (1 - fall), 0.1 * shot * (1 - fall), 0.06);
  } },
  HULA: { seconds: 0, looping: true, pose(r, t) {
    let p = t * 7;
    r.side = 1.5 * sin(p);
    r.tilt = -0.14 * sin(p);
    r.lean = 0.12 * Math.cos(p);
    r.headZ = 0.1 * sin(p);
    r.right(-0.1, 0, 1.35);
    r.left(-0.1, 0, 1.35);
    r.rightLeg(0, 0.12 + 0.06 * sin(p));
    r.leftLeg(0, 0.12 - 0.06 * sin(p));
  } },
  SNOW_ANGEL: { seconds: 0, looping: true, pose(r, t) {
    let inn = ease(t / 0.6), o = 0.5 - 0.5 * Math.cos(Math.max(0, t - 0.5) * 3.5);
    r.air = true;
    r.up = -8.2 * inn;
    r.lean = -1.5 * inn;
    r.headX = -0.9 * inn;
    r.right(0, (0.2 + 2 * o) * inn, 0);
    r.left(0, (-0.2 - 2 * o) * inn, 0);
    r.legs(-1.5 * inn, -1.5 * inn, 0.05);
  } },
  LASSO: { seconds: 0, looping: true, pose(r, t) {
    let p = t * 8, s = sin(t * 8);
    r.up = 0.9 * Math.abs(sin(t * 4));
    r.lean = 0.1;
    r.turn = 0.12 * sin(t * 4);
    r.headX = -0.1;
    r.right(-2.8 + 0.28 * s, 0, 0.2 + 0.28 * Math.cos(p));
    r.left(-0.85 + 0.12 * s, 0.35, 0.05);
    r.legs(-0.15, -0.15, 0.3);
  } },
  MONKEY: { seconds: 0, looping: true, pose(r, t) {
    let s = sin(t * 7);
    r.lean = 0.42;
    r.headX = -0.35;
    r.headZ = 0.18 * s;
    r.tilt = 0.12 * s;
    r.up = 0.9 * Math.abs(s);
    r.right(-0.42, 0, 0.35 + 1.9 * Math.max(0, s));
    r.left(-0.42, 0, 0.35 + 1.9 * Math.max(0, -s));
    r.legs(0, 0, 0.28);
  } },
  SURF: { seconds: 0, looping: true, pose(r, t) {
    let s = sin(t * 2.4), q = sin(t * 5.1);
    r.turn = 0.75;
    r.headY = -0.65;
    r.lean = 0.2 + 0.1 * s;
    r.tilt = 0.14 * s;
    r.side = 1 * s;
    r.right(-0.15, 0, 1.35 + 0.25 * q);
    r.left(-0.15, 0, 1.35 - 0.25 * q);
    r.legs(0.12, -0.12, 0.42);
  } },
  FAINT: { seconds: 0, looping: true, pose(r, t) {
    // Hand to the brow, sways, and falls over backwards; stays down.
    let brow = ease(t / 0.4), k = Math.max(0, Math.min(1, (t - 1.1) / 0.6)), fall = k * k;
    let bump = t > 1.7 ? Math.abs(sin((t - 1.7) * 12)) * Math.max(0, 1 - (t - 1.7) * 2.5) : 0;
    r.air = true;
    r.up = -8.2 * fall + 1.2 * bump;
    r.side = 0.8 * sin(t * 4) * brow * (1 - fall);
    r.lean = -0.12 * brow * (1 - fall) - 1.5 * fall;
    r.headX = -0.25 * brow * (1 - fall) - 0.9 * fall;
    r.right(-2.2 * brow * (1 - fall), -0.55 * brow * (1 - fall) + 1.4 * fall, 0.1);
    r.left(0, -1.1 * fall, 0.15);
    r.legs(-1.5 * fall, -1.5 * fall, 0.05 + 0.15 * fall);
  } },
  SCUBA: { seconds: 0, looping: true, pose(r, t) {
    // Holds its nose, waves and wiggles all the way under, then pops back up.
    let inn = ease(t / 0.3), part = t % 4;
    let under = ease((part - 0.9) / 1.7) * (1 - snap((part - 3.1) / 0.4));
    let wiggle = sin(t * 12), sway = sin(t * 6);
    let knee = 0.95 * under, apart = 0.06 + 0.3 * under;
    r.air = true;
    r.up = -12 * (1 - (Math.cos(knee) * Math.cos(apart)));
    r.side = (1.1 + 0.5 * under) * wiggle;
    r.turn = 0.22 * sway;
    r.tilt = -0.09 * wiggle;
    r.lean = 0.06 + 0.2 * under;
    r.headZ = 0.16 * sway * inn;
    r.headX = -0.16 * inn - 0.12 * under;
    r.right(-2.05 * inn, -0.66 * inn, 0.06);
    r.left((-0.25 - 0.2 * sway) * inn, 0, (2.55 + 0.35 * wiggle) * inn);
    r.legs(-knee, -knee, apart);
  } },
  ORANGE: { seconds: 0, looping: true, pose(r, t) {
    // Arms swing across the body while the knees go inn and out.
    let p = t * 7.5, s = sin(p), c = sin(p + PI / 2), hop = Math.abs(sin(p));
    let inn = ease(t / 0.25);
    r.up = 1.1 * hop;
    r.side = 1.4 * s;
    r.turn = 0.3 * c;
    r.tilt = -0.14 * s;
    r.lean = 0.1 + 0.06 * hop;
    r.headZ = 0.2 * sin(p - 0.7);
    r.headX = -0.06 * hop;
    r.right((-0.8 - 0.6 * c) * inn, -0.55 * s * inn, (0.45 + 0.75 * s) * inn);
    r.left((-0.8 + 0.6 * c) * inn, -0.55 * s * inn, (0.45 - 0.75 * s) * inn);
    r.rightLeg(-0.45 * Math.max(0, c), 0.08 + 0.22 * Math.max(0, -s));
    r.leftLeg(-0.45 * Math.max(0, -c), 0.08 + 0.22 * Math.max(0, s));
  } },
  RIDER: { seconds: 0, looping: true, pose(r, t) {
    // Rides an invisible horse; every second bar the lasso comes out.
    let p = t * 8.4, hop = Math.abs(sin(p)), foot = sin(p / 2), inn = ease(t / 0.3);
    let lasso = ease((t % 6 - 3) / 0.35) * (1 - ease((t % 6 - 5.5) / 0.35)), reins = 1 - lasso;
    r.up = 1.7 * hop;
    r.lean = 0.1 + 0.08 * hop;
    r.side = 0.9 * foot;
    r.headX = 0.08 - 0.16 * hop;
    r.headY = -0.2 * lasso;
    r.right((-1.35 - 0.2 * hop) * reins * inn - 2.9 * lasso + 0.35 * sin(t * 13) * lasso,
            -0.42 * reins, 0.35 * sin(t * 13 + PI / 2) * lasso + 0.1);
    r.left((-1.35 - 0.2 * hop) * inn, 0.42 * inn, 0.05);
    r.rightLeg(-0.75 * Math.max(0, foot), 0.3);
    r.leftLeg(-0.75 * Math.max(0, -foot), 0.3);
  } },
  SPRINKLER: { seconds: 0, looping: true, pose(r, t) {
    // Ticks round inn little jerks, then runs back inn one go.
    let part = t % 3.2, steps = Math.min(8, Math.floor(part * 4) + ease((part * 4 % 1) * 2.2));
    let back = ease((part - 2.2) / 0.9), turn = 0.95 - 0.24 * steps * (1 - back) - 1.92 * 0.99 * back * (part > 2.2 ? 1 : 0);
    let dip = Math.abs(sin(t * 12.6)), inn = ease(t / 0.3);
    r.turn = Math.max(-1, Math.min(1, turn));
    r.up = 0.7 * dip;
    r.headY = -0.35 * r.turn;
    r.lean = 0.06;
    r.right(-1.55 * inn, -0.1 * inn, (0.1 + 0.05 * dip) * inn);
    r.left(-2.6 * inn, 0.9 * inn, 0.45 * inn);
    r.legs(-0.18 * dip, 0, 0.16);
  } },
  SHUFFLE: { seconds: 0, looping: true, pose(r, t) {
    // The running man: one knee up while the other foot slides back, arms pumping.
    let p = t * 9.5, s = sin(p), c = sin(p + PI / 2), inn = ease(t / 0.25);
    let spin = ease((t % 5 - 4) / 0.8);
    r.spin = 2 * PI * spin % (2 * PI);
    r.up = 1.3 * Math.abs(c);
    r.lean = 0.16;
    r.headX = -0.08 + 0.08 * Math.abs(s);
    r.shoulders = 0.4 * Math.abs(s);
    r.right((-0.9 - 0.75 * s) * inn, -0.2 * inn, 0.18);
    r.left((-0.9 + 0.75 * s) * inn, 0.2 * inn, 0.18);
    r.rightLeg(s > 0 ? -1.05 * s : -0.55 * s, 0.04);
    r.leftLeg(s < 0 ? 1.05 * s : 0.55 * s, 0.04);
  } },
  LOSER: { seconds: 0, looping: true, pose(r, t) {
    // An L at the forehead, hopping from leg to leg and kicking out.
    let p = t * 7, s = sin(p), hop = Math.abs(s), inn = ease(t / 0.3);
    r.up = 2.2 * hop;
    r.side = 1.2 * sin(p / 2);
    r.tilt = 0.12 * sin(p / 2);
    r.turn = 0.2 * sin(p / 2 - 0.5);
    r.headZ = -0.14 * sin(p / 2);
    r.headX = -0.1;
    r.right(-2.3 * inn, -0.5 * inn, 0.08);
    r.left(-0.3 * s * inn, 0, (0.75 + 0.3 * hop) * inn);
    r.rightLeg(s > 0 ? -0.25 * s : 0, s > 0 ? 0.85 * s : 0.05);
    r.leftLeg(s < 0 ? 0.25 * s : 0, s < 0 ? -0.85 * s : 0.05);
  } },
  MACARENA: { seconds: 0, looping: true, pose(r, t) {
    // Out, out, shoulder, shoulder, head, head, hip, hip; then the hips circle and a quarter jump follows.
    let b = t * 2.5 % 12, end = 1 - ease(b - 11), hips = ease(b - 8) * end, s = sin(t * 7.8);
    let ra = lerp(lerp(lerp(-1.55 * ease(b), -1.7, ease(b - 2)), -2.65, ease(b - 4)), 0.2, ease(b - 6));
    let la = lerp(lerp(lerp(-1.55 * ease(b - 1), -1.7, ease(b - 3)), -2.65, ease(b - 5)), 0.2, ease(b - 7));
    let ry = lerp(lerp(-0.95 * ease(b - 2), -0.5, ease(b - 4)), 0, ease(b - 6));
    let ly = lerp(lerp(0.95 * ease(b - 3), 0.5, ease(b - 5)), 0, ease(b - 7));
    r.up = 0.5 * Math.abs(s) + 2.6 * jab(b - 11);
    r.side = 0.5 * s + 1.3 * s * hips;
    r.tilt = 0.12 * s * hips;
    r.turn = 0.2 * sin(t * 7.8 + 1.2) * hips;
    r.headZ = 0.08 * s;
    r.right(ra * end, ry * end, 0.05 + 0.55 * ease(b - 6) * end);
    r.left(la * end, ly * end, 0.05 + 0.55 * ease(b - 7) * end);
    r.legs(0, 0, 0.1);
  } },
  BREAKDANCE: { seconds: 0, looping: true, pose(r, t) {
    // Drops onto the back and spins there, legs scissoring inn the air.
    let inn = ease(t / 0.45), p = t * 9, s = sin(p), c = sin(p + PI / 2);
    r.air = true;
    r.up = -9.2 * inn;
    r.lean = -1.42 * inn;
    r.spin = 7.5 * Math.max(0, t - 0.25) % (2 * PI);
    r.headX = 0.35 * inn;
    r.right(-0.35 * inn, 0, 1.25 * inn);
    r.left(-0.35 * inn, 0, 1.25 * inn);
    r.rightLeg((-2 + 0.45 * s) * inn, (0.35 + 0.4 * c) * inn);
    r.leftLeg((-2 - 0.45 * s) * inn, (0.35 - 0.4 * c) * inn);
  } },
  TWIST: { seconds: 0, looping: true, pose(r, t) {
    // Hips one way, shoulders the other, slowly down to the knees and up again.
    let s = sin(t * 9), low = 0.5 - 0.5 * sin(t * 1.3 + PI / 2), inn = ease(t / 0.3);
    r.turn = 0.5 * s;
    r.side = 0.7 * s;
    r.headY = -0.35 * s;
    r.headX = -0.05;
    r.tilt = 0.08 * s;
    r.lean = 0.08 + 0.22 * low;
    r.right((-0.95 - 0.35 * s) * inn, -0.2 * inn, 0.35 * inn);
    r.left((-0.95 + 0.35 * s) * inn, 0.2 * inn, 0.35 * inn);
    r.rightLeg(-0.2 - 0.55 * low + 0.12 * s, 0.1 + 0.16 * low);
    r.leftLeg(-0.2 - 0.55 * low - 0.12 * s, 0.1 + 0.16 * low);
  } },
  JUMP_ROPE: { seconds: 0, looping: true, pose(r, t) {
    // Small hops while the hands turn the rope; every fourth time a high one with crossed arms.
    let p = t * 2.3, part = p % 1, big = p % 4 >= 3 ? 1 : 0, hop = jab(part), inn = ease(t / 0.25);
    let a = part * 2 * PI;
    r.up = (2.2 + 3.2 * big) * hop;
    r.lean = 0.05 - 0.06 * hop;
    r.headX = 0.08 - 0.1 * hop;
    r.right((-0.45 + 0.22 * sin(a)) * inn, -0.75 * big * hop, (0.55 - 0.2 * big + 0.16 * sin(a + PI / 2)) * inn);
    r.left((-0.45 + 0.22 * sin(a)) * inn, 0.75 * big * hop, (0.55 - 0.2 * big + 0.16 * sin(a + PI / 2)) * inn);
    r.legs(-0.25 * hop, -0.12 * hop, 0.03);
  } },
  SQUATS: { seconds: 0, looping: true, pose(r, t) {
    // Down with the arms out, up with a push; the fifth one shakes.
    let p = t * 0.62, low = 0.5 - 0.5 * sin(p * 2 * PI + PI / 2), hard = p % 5 >= 4 ? low : 0, shake = 0.05 * sin(t * 42) * hard;
    r.lean = 0.42 * low;
    r.headX = -0.3 * low;
    r.headZ = shake * 1.6;
    r.side = 3 * shake;
    r.right(-1.5 * low + shake, 0.05, 0.08);
    r.left(-1.5 * low - shake, -0.05, 0.08);
    r.legs(-1.12 * low, -1.12 * low, 0.14 + 0.12 * low);
  } },
  SPLITS: { seconds: 0, looping: true, pose(r, t) {
    // A jump, down into the splits, a bounce, arms up like a show star; then back onto the feet.
    let part = t % 4.4, up = jab(part / 0.6), down = ease((part - 0.35) / 0.3) * (1 - ease((part - 3.6) / 0.45));
    let show = snap((part - 0.8) / 0.35) * (1 - ease((part - 3.4) / 0.35)), sway = sin(t * 5) * show;
    r.air = true;
    r.up = 4.5 * up - 10.6 * down + 0.5 * Math.abs(sin((part - 0.65) * 14)) * down * (1 - ease((part - 0.65) / 0.6));
    r.tilt = 0.08 * sway;
    r.headX = -0.18 * show;
    r.headZ = 0.12 * sway;
    r.right(-0.2 * show, 0, 0.1 + (2.35 + 0.18 * sway) * show + 0.6 * up);
    r.left(-0.2 * show, 0, 0.1 + (2.35 - 0.18 * sway) * show + 0.6 * up);
    r.rightLeg(0, 0.04 + 1.44 * down);
    r.leftLeg(0, 0.04 + 1.44 * down);
  } },
  SELFIE: { seconds: 4, looping: false, pose(r, t) {
    // The phone goes up, three faces for three pictures, a small jolt at each click.
    let up = snap(t / 0.4) * (1 - ease((t - 3.5) / 0.4)), beat = Math.min(2.99, Math.max(0, (t - 0.5) / 1));
    let shot = Math.trunc(beat);
    let into = ease((beat - shot) / 0.3), click = jab((beat - shot - 0.6) / 0.25);
    let from = shot == 0 ? 0 : shot == 1 ? 1 : -1, to = shot == 0 ? 1 : shot == 1 ? -1 : 0.3, s = lerp(from, to, into) * up;
    r.tilt = 0.12 * s;
    r.side = -1.2 * s;
    r.turn = -0.25 * up;
    r.headZ = 0.24 * s;
    r.headX = -0.12 * up + 0.06 * click;
    r.right((-1.95 - 0.06 * click) * up, 0.25 * up, 0.15 * up);
    // The free hand: victory sign, hip, then up high.
    let hip = shot == 1 ? into : shot == 2 ? 1 - into : 0, high = shot == 2 ? into : 0, sign = 1 - Math.max(hip, high);
    r.left((-1.9 * sign + 0.25 * hip - 0.2 * high) * up, 0.5 * sign * up, (0.25 * sign + 0.75 * hip + 2.5 * high) * up);
    r.legs(0, -0.18 * Math.abs(s), 0.06);
  } },
  ENERGY: { seconds: 4.2, looping: false, pose(r, t) {
    // Both hands gather at the hip, shaking harder and harder, then everything goes forward.
    let charge = ease(t / 0.5), fire = snap((t - 2.1) / 0.16), end = 1 - ease((t - 3.7) / 0.45);
    let c = charge * (1 - Math.min(1, fire)), f = fire * end, shake = sin(t * 46) * (0.03 * c * ease(t / 2) + 0.035 * f);
    r.turn = 0.75 * c - 0.08 * f + shake;
    r.lean = 0.16 * c + 0.2 * f;
    r.side = 1.2 * c;
    r.headY = -0.65 * c;
    r.headX = -0.12 * f;
    r.right(-0.55 * c - 1.62 * f + shake, -0.75 * c - 0.32 * f, 0.05);
    r.left(-0.15 * c - 1.62 * f - shake, 0.25 * c + 0.32 * f, 0.12 * c);
    r.rightLeg(0.45 * Math.max(c, f), 0.14 * Math.max(c, f));
    r.leftLeg(-0.5 * Math.max(c, f), 0.14 * Math.max(c, f));
  } },
  MATRIX: { seconds: 3.8, looping: false, pose(r, t) {
    // Far back inn slow motion while the arms row, then up again with a jolt.
    let back = ease(t / 0.7) * (1 - snap((t - 2.9) / 0.45)), row = t * 6.5, sway = sin(t * 2.4) * back;
    r.lean = -1.25 * back;
    r.turn = 0.14 * sway;
    r.headX = 0.3 * back;
    r.right((0.5 + 0.7 * sin(row)) * back, 0, (0.95 + 0.45 * sin(row + PI / 2)) * back);
    r.left((0.5 - 0.7 * sin(row)) * back, 0, (0.95 - 0.45 * sin(row + PI / 2)) * back);
    r.legs(-0.55 * back, -0.4 * back, 0.2 * back);
  } },
  SAMURAI: { seconds: 4, looping: false, pose(r, t) {
    // Hand on the hilt, stillness, one cut; a second from above, then the blade goes home.
    let low = ease(t / 0.45), cut = snap((t - 1.25) / 0.14), raise = ease((t - 1.8) / 0.3), chop = snap((t - 2.2) / 0.14), home = ease((t - 2.9) / 0.6);
    let grip = low * (1 - Math.min(1, cut)) + home * (1 - ease((t - 3.6) / 0.35)), wide = cut * (1 - raise), high = raise * (1 - Math.min(1, chop)), down = chop * (1 - home);
    r.turn = 0.6 * grip - 0.75 * wide + 0.1 * high;
    r.lean = 0.3 * grip + 0.18 * wide - 0.12 * high + 0.45 * down;
    r.headY = -0.55 * grip + 0.6 * wide;
    r.headX = -0.2 * grip - 0.25 * down;
    r.right(-0.75 * grip - 1.45 * wide - 2.75 * high - 0.85 * down, -0.75 * grip + 0.35 * wide - 0.2 * high - 0.25 * down, 0.85 * wide);
    r.left(-0.35 * grip + 0.35 * wide - 2.75 * high - 0.85 * down, 0.35 * grip + 0.2 * high + 0.25 * down, 0.12 * grip + 0.45 * wide);
    let stance = low * (1 - ease((t - 3.5) / 0.4));
    r.rightLeg((-0.55 + 0.1 * down) * stance, 0.1 * stance);
    r.leftLeg(0.6 * stance, 0.12 * stance);
  } },
  BALLET: { seconds: 0, looping: true, pose(r, t) {
    // Bend, three turns on one leg with round arms, then a long line with one leg behind.
    let part = t % 5.4, plie = jab(part / 0.7), turn = ease((part - 0.5) / 2.1), on = ease((part - 0.45) / 0.3) * (1 - ease((part - 2.5) / 0.4));
    let line = ease((part - 2.8) / 0.5) * (1 - ease((part - 4.7) / 0.5)), breath = sin(t * 2);
    r.spin = 6 * PI * turn;
    r.up = 1.2 * on;
    r.lean = 0.5 * line;
    r.headX = -0.55 * line - 0.1 * on;
    r.headZ = 0.06 * breath;
    r.right((-1.2 * on - 1.35 * line) - 0.35 * plie, -0.55 * on, 0.45 + 0.35 * on + 0.35 * plie);
    r.left((-1.2 * on + 0.3 * line) - 0.35 * plie, 0.55 * on, 0.45 + 0.35 * on + 0.35 * plie + 0.7 * line);
    r.rightLeg(-0.75 * on + 1.05 * line - 0.3 * plie, 0.12 + 0.6 * on + 0.25 * plie);
    r.leftLeg(-0.3 * plie, 0.04 + 0.3 * plie * (1 - on));
  } },
  CRAB: { seconds: 0, looping: true, pose(r, t) {
    // Four quick steps to one side, a snap with both claws, four back.
    let part = t % 3.2, way = part < 1.6 ? 1 : -1, half = part % 1.6, go = ease(half / 1.1), step = half < 1.1 ? sin(t * 22) : 0, inn = ease(t / 0.3);
    let pinch = half > 1.1 ? Math.abs(sin((half - 1.1) * 4 * PI)) : 0.25 * Math.abs(step);
    r.side = way * (-5 + 10 * go) * inn;
    r.up = 0.6 * Math.abs(step);
    r.lean = 0.12;
    r.tilt = 0.08 * way * (half < 1.1 ? 1 : 0);
    r.headY = -0.4 * way * (1 - ease((half - 1.1) / 0.2));
    r.right(-0.35 * inn, -0.4 * pinch, (2.15 + 0.4 * pinch) * inn);
    r.left(-0.35 * inn, 0.4 * pinch, (2.15 + 0.4 * pinch) * inn);
    r.rightLeg(-0.35, (0.62 + 0.22 * step) * inn);
    r.leftLeg(-0.35, (0.62 - 0.22 * step) * inn);
  } },
  CANCAN: { seconds: 0, looping: true, pose(r, t) {
    // Knee, kick, knee, kick; the legs take turns.
    let p = t * 1.9, part = p % 1;
    let right = p % 4 < 2, high = p % 2 >= 1;
    let k = jab(part), kick = (high ? 1.75 : 0.8) * k, inn = ease(t / 0.3);
    r.up = 1.1 * jab(part * 1.2);
    r.lean = -0.14 * (high ? k : 0);
    r.side = (right ? 0.7 : -0.7) * k;
    r.turn = (right ? 0.12 : -0.12) * k;
    r.headZ = 0.12 * sin(p * PI / 2);
    r.headX = -0.1;
    r.right(0.3 * inn, 0, (0.85 + 0.12 * k) * inn);
    r.left(0.3 * inn, 0, (0.85 + 0.12 * k) * inn);
    r.rightLeg(right ? -kick : 0, 0.04);
    r.leftLeg(right ? 0 : -kick, 0.04);
  } },
  BOWLING: { seconds: 4.4, looping: false, pose(r, t) {
    // Aim, swing back, let go low, wait for it ... strike.
    let aim = ease(t / 0.4) * (1 - ease((t - 0.8) / 0.35)), back = ease((t - 0.8) / 0.45) * (1 - ease((t - 1.3) / 0.22)), go = ease((t - 1.35) / 0.25) * (1 - ease((t - 2.4) / 0.35));
    let strike = snap((t - 2.8) / 0.2) * (1 - ease((t - 4) / 0.35)), hop = strike * Math.abs(sin((t - 2.8) * 8));
    r.lean = 0.08 * aim + 0.35 * back + 0.62 * go - 0.12 * strike;
    r.headX = -0.3 * back - 0.5 * go - 0.25 * strike;
    r.turn = 0.3 * back - 0.1 * go;
    r.up = 3 * hop;
    r.right(-1.3 * aim + 1.1 * back - 2.1 * go - 0.3 * strike, -0.35 * aim, 2.4 * strike);
    r.left(-1.3 * aim + 0.3 * go - 0.3 * strike, 0.35 * aim, 0.5 * back + 0.8 * go + 2.4 * strike);
    r.rightLeg(0.3 * back + 0.75 * go + 0.3 * hop, 0.05);
    r.leftLeg(-0.35 * back - 0.75 * go + 0.15 * hop, 0.05);
  } },
  SKATE: { seconds: 0, looping: true, pose(r, t) {
    // Long pushes from side to side, hands behind the back now and then.
    let p = t * 2.6, s = sin(p), inn = ease(t / 0.4), calm = ease((sin(t * 0.7) - 0.1) / 0.5);
    let pushR = Math.max(0, -s), pushL = Math.max(0, s);
    r.side = -3.2 * s * inn;
    r.tilt = -0.13 * s * inn;
    r.lean = 0.42 * inn;
    r.turn = 0.16 * s * inn;
    r.headX = -0.32 * inn;
    r.headZ = 0.08 * s;
    r.right(lerp(0.75 * s, 0.75, calm) * inn, -0.6 * calm * inn, (0.35 * (1 - calm) + 0.06) * inn);
    r.left(lerp(-0.75 * s, 0.75, calm) * inn, 0.6 * calm * inn, (0.35 * (1 - calm) + 0.06) * inn);
    r.rightLeg((-0.25 + 0.95 * pushL) * inn, (0.05 + 0.35 * pushL) * inn);
    r.leftLeg((-0.25 + 0.95 * pushR) * inn, (0.05 + 0.35 * pushR) * inn);
  } },
  CATWALK: { seconds: 0, looping: true, pose(r, t) {
    // Six crossing steps with a lot of hip, a pose, one turn.
    let part = t % 5.6, walk = 1 - ease((part - 3) / 0.3) + ease((part - 5.3) / 0.3), s = sin(part * 2 * PI) * walk;
    let pose = snap((part - 3.1) / 0.3) * (1 - ease((part - 4.4) / 0.3));
    r.spin = 2 * PI * ease((part - 4.4) / 0.8);
    r.side = 1.5 * s - 1.4 * pose;
    r.tilt = -0.13 * s + 0.14 * pose;
    r.turn = 0.2 * s;
    r.headX = -0.1;
    r.headY = -0.15 * s + 0.4 * pose;
    r.headZ = -0.14 * pose;
    r.right(0.45 * s + 0.25 * pose, 0, 0.14 + 0.72 * pose);
    r.left(-0.45 * s - 0.3 * pose, 0, 0.14 + 2.35 * pose);
    r.rightLeg(-0.5 * s, 0.02 - 0.08 * Math.abs(s));
    r.leftLeg(0.5 * s - 0.12 * pose, 0.02 - 0.08 * Math.abs(s) + 0.22 * pose);
  } },
  TSUNDERE: { seconds: 5.8, looping: false, pose(r, t) {
    // Hmph! Arms crossed, a peek, "it's not like I like you!", and then rather embarrassed about it.
    let cross = snap(t / 0.35) * (1 - ease((t - 2.1) / 0.25)), hmph = jab((t - 0.35) / 0.4);
    let peek = ease((t - 1.2) / 0.2) * (1 - snap((t - 1.65) / 0.18));
    let burst = snap((t - 2.15) / 0.25) * (1 - ease((t - 3.45) / 0.3)), shake = burst * sin(t * 24);
    let shy = ease((t - 3.55) / 0.4), sway = shy * sin(t * 3.4), away = cross * (1 - 0.75 * peek);
    let tap = t > 0.8 && t < 2.1 ? Math.max(0, sin(t * 15)) : 0;
    r.up = 1.6 * hmph + 1.2 * burst * Math.abs(sin(t * 12));
    r.turn = 0.62 * away - 0.12 * burst + 0.5 * shy;
    r.lean = -0.09 * cross + 0.34 * burst + 0.1 * shy;
    r.side = 0.9 * cross + 0.8 * sway;
    r.tilt = 0.05 * cross + 0.05 * sway;
    r.shoulders = 0.8 * hmph + 1.5 * shy;
    r.headX = -0.3 * away - 0.1 * burst + 0.34 * shy;
    r.headY = 0.35 * away - 0.75 * peek - 0.25 * shy + 0.05 * shake;
    r.headZ = 0.06 * cross + 0.14 * sway;
    r.right(-1.02 * cross - 1.62 * burst - 0.85 * shy, -0.78 * cross - 0.5 * shy + 0.05 * shake, 0.04);
    r.left(-0.92 * cross + 0.45 * burst - 0.85 * shy, 0.82 * cross + 0.5 * shy, 0.04 + 0.4 * burst);
    r.rightLeg(-0.12 * cross - 0.28 * tap - 0.7 * jab((t - 2.2) / 0.3), 0.05 - 0.07 * shy);
    r.leftLeg(0.12 * burst + 0.2 * shy, 0.05 - 0.07 * shy);
  } },
  VAPE: { seconds: 6, looping: false, pose(r, t) {
    // A long pull, held for a moment, the head goes back and out comes the cloud; then a nod.
    let mouth = ease(t / 0.45) * (1 - ease((t - 1.75) / 0.35)), pull = ease((t - 0.45) / 1.1) * (1 - ease((t - 2.2) / 1.6));
    let blow = ease((t - 2.1) / 0.3) * (1 - ease((t - 4.4) / 0.4)), cool = ease((t - 4.5) / 0.35), nod = cool * Math.max(0, sin((t - 4.7) * 7));
    r.lean = 0.05 * mouth - 0.12 * pull - 0.1 * blow;
    r.shoulders = 0.9 * pull;
    r.turn = 0.12 * mouth;
    r.tilt = 0.04 * sin(t * 1.6);
    r.side = 0.7 * sin(t * 1.6);
    r.headX = 0.1 * mouth - 0.12 * pull - 0.42 * blow + 0.16 * nod;
    r.headZ = 0.08 * cool;
    r.right(-2.02 * mouth - 0.55 * (1 - mouth), -0.5 * mouth, 0.06 + 0.12 * (1 - mouth));
    r.left(0.3, 0.3, 0.08);
    r.rightLeg(0, 0.05);
    r.leftLeg(-0.18, 0.12);
  }, props(h, t) {
    // A pink stick with a light and a metal tip.
    h.right(0, 0.4, 2.6, 1.7, 1.7, 5.4, 0, 0xFFFF6FB5, false);
    h.right(0, 0.4, 5.8, 1, 1, 1.4, 0, 0xFFD5D9E2, false);
    h.right(0, 1.35, 3.4, 0.7, 0.3, 1.4, 0, 0xFFFFFFFF, true);
  } },
  PEACE: { seconds: 0, looping: true, pose(r, t) {
    // Two fingers beside the eye, hips to one side, then the other side.
    let beat = t % 3.2, side = ease(beat / 0.25) - 2 * ease((beat - 1.6) / 0.25) + ease((beat - 3.0) / 0.2), inn = ease(t / 0.3), bounce = Math.abs(sin(t * 5));
    let right = Math.max(0, side), left = Math.max(0, -side);
    r.up = 0.7 * bounce;
    r.side = -1.5 * side;
    r.tilt = 0.12 * side;
    r.headZ = 0.2 * side;
    r.headX = -0.05;
    r.turn = -0.14 * side;
    r.right(lerp(0.2, -2.35, right) * inn, -0.35 * right, lerp(0.75, 0.35, right) * inn);
    r.left(lerp(0.2, -2.35, left) * inn, 0.35 * left, lerp(0.75, 0.35, left) * inn);
    r.rightLeg(0.4 * left, 0.04);
    r.leftLeg(0.4 * right, 0.04);
  } },
  NEKO: { seconds: 0, looping: true, pose(r, t) {
    // Both paws up at the chin, one waves, the hips swing with it.
    let inn = ease(t / 0.3), s = sin(t * 4.2), pawR = Math.max(0, s), pawL = Math.max(0, -s);
    r.up = 0.8 * Math.abs(sin(t * 4.2));
    r.side = 1.1 * s;
    r.tilt = -0.08 * s;
    r.lean = 0.12 * inn;
    r.headZ = -0.2 * s;
    r.headX = -0.1;
    r.right((-1.75 - 0.35 * pawR) * inn, (-0.45 + 0.15 * pawR) * inn, 0.1);
    r.left((-1.75 - 0.35 * pawL) * inn, (0.45 - 0.15 * pawL) * inn, 0.1);
    r.rightLeg(0.1 * pawR, 0);
    r.leftLeg(0.55 * pawR, 0);
  } },
  TIPTOE: { seconds: 0, looping: true, pose(r, t) {
    // Bent over, knees high, paws inn front, a look to either side.
    let s = sin(t * 4.6), upR = Math.max(0, s), upL = Math.max(0, -s);
    r.lean = 0.46 + 0.05 * Math.abs(s);
    r.up = 0.9 * Math.abs(s);
    r.tilt = 0.05 * s;
    r.headX = -0.32;
    r.headY = 0.55 * sin(t * 1.35);
    r.right(-1.45 - 0.3 * upL, -0.2, 0.16);
    r.left(-1.45 - 0.3 * upR, 0.2, 0.16);
    r.rightLeg(0.18 - 1.05 * upR, 0.05);
    r.leftLeg(0.18 - 1.05 * upL, 0.05);
  } },
  SKIP: { seconds: 0, looping: true, pose(r, t) {
    // A hop on every step, arms swinging far.
    let p = t * 6.6, s = sin(p), hop = Math.abs(s);
    r.up = 3.6 * hop;
    r.lean = 0.1;
    r.turn = 0.2 * s;
    r.headX = -0.12 * hop;
    r.headZ = 0.13 * s;
    r.right(1.05 * s, 0, 0.28);
    r.left(-1.05 * s, 0, 0.28);
    r.rightLeg(-1.0 * Math.max(0, s) + 0.45 * Math.max(0, -s), 0.03);
    r.leftLeg(-1.0 * Math.max(0, -s) + 0.45 * Math.max(0, s), 0.03);
  } },
  SWAGGER: { seconds: 0, looping: true, pose(r, t) {
    // Leaning back, one shoulder after the other, the head nods along.
    let p = t * 5, s = sin(p), late = sin(p - 0.7);
    r.lean = -0.13;
    r.side = 1.7 * s;
    r.tilt = -0.11 * s;
    r.turn = 0.3 * late;
    r.shoulders = 0.5 * Math.abs(s);
    r.headX = 0.02 + 0.1 * sin(2 * p);
    r.headY = -0.2 * late;
    r.headZ = 0.12 * s;
    r.right(0.6 * late - 0.1, -0.25, 0.34);
    r.left(-0.6 * late - 0.1, 0.25, 0.34);
    r.legs(-0.5 * s, 0.5 * s, 0.09);
  } },
  STAGGER: { seconds: 0, looping: true, pose(r, t) {
    // The world turns: from one side to the other, feet looking for the ground.
    let sway = 0.75 * sin(t * 1.7) + 0.35 * sin(t * 3.1), s = sin(t * 4.2);
    r.side = 3.6 * sway;
    r.tilt = 0.24 * sway;
    r.lean = 0.2 + 0.18 * sin(t * 2.3);
    r.turn = 0.25 * sin(t * 1.3);
    r.headX = 0.22;
    r.headY = 0.3 * sin(t * 0.9);
    r.headZ = -0.3 * sway;
    r.right(-0.35 + 0.45 * sin(t * 2.1), 0, 0.65 + 0.45 * sway);
    r.left(-0.35 + 0.45 * sin(t * 2.6 + 1), 0, 0.65 - 0.45 * sway);
    r.legs(0.5 * s, -0.5 * s, 0.12 + 0.08 * Math.abs(sway));
  } },
  TREX: { seconds: 0, looping: true, pose(r, t) {
    // Heavy steps, tiny arms, and a roar every few seconds.
    let s = sin(t * 5.4), roar = jab((t % 5 - 3.6) / 1.3);
    r.lean = 0.62 - 0.3 * roar;
    r.up = 0.9 * Math.abs(s);
    r.tilt = 0.09 * s;
    r.headX = -0.38 + 0.07 * Math.abs(s) - 0.45 * roar;
    r.headY = 0.25 * sin(t * 1.1) + 0.18 * sin(t * 26) * roar;
    r.shoulders = -1.5;
    r.right(-1.9 + 0.12 * sin(t * 10) - 0.4 * roar, -0.3, 0);
    r.left(-1.9 + 0.12 * sin(t * 10 + 1.4) - 0.4 * roar, 0.3, 0);
    r.legs(-0.8 * s, 0.8 * s, 0.13);
  } },
  CONGA: { seconds: 0, looping: true, pose(r, t) {
    // Hands on the shoulders inn front: three steps and a kick, to one side and then the other.
    let beats = t * 2.2, part = beats % 4, s = sin(beats * PI), kick = jab(part - 3), way = beats % 8 < 4 ? 1 : -1;
    r.side = 1.9 * s;
    r.tilt = -0.1 * s - 0.12 * way * kick;
    r.turn = 0.12 * s;
    r.up = 1.1 * Math.abs(s);
    r.headZ = 0.12 * s;
    r.right(-1.5, 0.12, 0);
    r.left(-1.5, -0.12, 0);
    r.rightLeg(-0.38 * s * (1 - kick), 0.05 + 0.95 * kick * Math.max(0, way));
    r.leftLeg(0.38 * s * (1 - kick), 0.05 + 0.95 * kick * Math.max(0, -way));
  } },
  SLOWMO: { seconds: 0, looping: true, pose(r, t) {
    // The run to the finish line, five times slower.
    let p = t * 1.9, s = sin(p), air = Math.abs(Math.cos(p));
    r.lean = 0.3;
    r.up = 3.4 * (1 - air);
    r.turn = 0.3 * s;
    r.headX = -0.28;
    r.headY = -0.2 * s;
    r.headZ = 0.12 * sin(p * 0.5);
    r.right(1.5 * s - 0.2, -0.2, 0.1);
    r.left(-1.5 * s - 0.2, 0.2, 0.1);
    r.legs(-1.15 * s, 1.15 * s, 0.02);
  } },
  ROCKET: { seconds: 0, looping: true, pose(r, t) {
    // Off the ground on four small jets.
    let inn = ease(t / 0.8), s = sin(t * 2.4);
    r.air = true;
    r.up = (5.5 + 0.9 * s) * inn;
    r.lean = 0.28 * inn;
    r.tilt = 0.06 * sin(t * 1.7) * inn;
    r.headX = -0.3 * inn;
    r.right((0.32 + 0.05 * sin(t * 9)) * inn, 0, 0.42 * inn);
    r.left((0.32 + 0.05 * sin(t * 9 + 2)) * inn, 0, 0.42 * inn);
    r.legs((0.34 + 0.06 * s) * inn, (0.46 - 0.06 * s) * inn, 0.07 * inn);
  } },
  SPARKLER: { seconds: 0, looping: true, pose(r, t) {
    // One inn each hand, drawing loops of light into the air.
    let inn = ease(t / 0.4), a = t * 4.6, s = sin(a), c = sin(a + PI / 2), e = sin(2 * a);
    r.freeLegs = true;
    r.up = 0.7 * Math.abs(s);
    r.side = 1.2 * s * inn;
    r.tilt = -0.07 * s * inn;
    r.turn = 0.14 * s * inn;
    r.headX = -0.16 * inn;
    r.headZ = 0.12 * c * inn;
    r.right((-1.75 + 0.38 * e) * inn, 0.42 * s * inn, 0.22 * inn);
    r.left((-1.75 - 0.38 * e) * inn, 0.42 * s * inn, 0.22 * inn);
  }, props(h, t) {
    let f = 1 + 0.35 * sin(t * 47), g = 1 + 0.35 * sin(t * 39 + 2);
    h.right(0, 0.8, 4.5, 0.5, 0.5, 9, 0, 0xFF8C8F99, false);
    h.right(0, 0.8, 9, 1.5 * f, 1.5 * f, 1.5 * f, t * 9, 0xFFFFE79A, true);
    h.right(0, 0.8, 9, 0.5, 3.4 * g, 0.5, t * 13, 0xFFFFFFFF, true);
    h.left(0, 0.8, 4.5, 0.5, 0.5, 9, 0, 0xFF8C8F99, false);
    h.left(0, 0.8, 9, 1.5 * g, 1.5 * g, 1.5 * g, t * 11, 0xFFFF9BD2, true);
    h.left(0, 0.8, 9, 0.5, 3.4 * f, 0.5, t * -12, 0xFFFFFFFF, true);
  } },
  FIREWORK: { seconds: 7, looping: false, pose(r, t) {
    // Down to the fuse, a jump back with both hands on the ears, watch it climb, and cheer.
    let low = ease(t / 0.5) * (1 - ease((t - 1.45) / 0.3)), ears = ease((t - 1.55) / 0.3) * (1 - ease((t - 3.55) / 0.3));
    let look = ease((t - 2.65) / 0.6) * (1 - ease((t - 6.3) / 0.5)), joy = snap((t - 3.75) / 0.35) * (1 - ease((t - 6.4) / 0.4));
    let hop = joy * Math.abs(sin((t - 3.75) * 6.2)), start = jab((t - 1.5) / 0.35);
    r.up = 2.4 * start + 3.2 * hop * hop;
    r.lean = 0.85 * low + 0.16 * ears * (1 - look) - 0.12 * joy;
    r.shoulders = 1.3 * ears;
    r.headX = -0.2 * low + 0.3 * ears * (1 - look) - 0.62 * look;
    r.headZ = 0.05 * sin(t * 9) * low;
    r.right(-1.35 * low - 2.55 * ears - 0.1 * joy, -0.1 * low - 0.5 * ears, 0.3 * ears + (2.3 + 0.4 * hop) * joy + 0.06);
    r.left(0.55 * low - 2.55 * ears - 0.1 * joy, 0.5 * ears, 0.3 * ears + (2.3 + 0.4 * hop) * joy + 0.06);
    r.rightLeg(-0.55 * low + 0.3 * hop, 0.06 + 0.06 * joy);
    r.leftLeg(0.5 * low + 0.1 * hop, 0.06 + 0.06 * joy);
  }, props(h, t) {
    if (t > 3.7) return;
    let fly = Math.max(0, t - 2.6), y = 72 * fly * fly, wobble = t > 2.3 && t < 2.6 ? 0.25 * sin(t * 70) : 0;
    h.ground(wobble, 5 + y, 15, 0.6, 10, 0.6, 0, 0xFFB98A5A, false);
    h.ground(wobble, 9 + y, 14.2, 2.8, 6.5, 2.8, 0, 0xFFFF4FA3, false);
    h.ground(wobble, 9 + y, 14.2, 3, 1.1, 3, 0, 0xFFFFFFFF, false);
    h.ground(wobble, 12.8 + y, 14.2, 2, 1.2, 2, 0, 0xFFFFD34D, false);
    h.ground(wobble, 13.9 + y, 14.2, 1, 1.1, 1, 0, 0xFFFFD34D, false);
    if (t > 1) h.ground(wobble + 0.9, 5.4 + y - (t < 2.6 ? 1.4 * (2.6 - t) : 0), 14.2, 1, 1, 1, t * 20, 0xFFFFB03A, true);
    if (t > 0.35 && t < 1.35) h.right(0, -0.6, 0, 0.5, 3, 0.5, 0, 0xFFE8C48A, false);
    if (t > 0.35 && t < 1.35) h.right(0, -2.3, 0, 1, 1, 1, t * 15, 0xFFFF8A2A, true);
  } },
  COFFEE: { seconds: 0, looping: true, pose(r, t) {
    // The cup warms the hand, a long sip, and a sigh.
    let inn = ease(t / 0.4), p = t % 6.4, sip = ease((p - 1.4) / 0.55) * (1 - ease((p - 3.1) / 0.5)), ah = jab((p - 3.5) / 1.7), idle = sin(t * 1.5);
    r.freeLegs = true;
    r.side = 0.6 * idle * inn;
    r.tilt = 0.03 * idle * inn;
    r.lean = -0.1 * sip - 0.08 * ah;
    r.shoulders = 0.9 * ah;
    r.headX = 0.12 * (1 - sip) * inn - 0.3 * sip - 0.12 * ah;
    r.headY = 0.35 * sin(t * 0.55) * (1 - sip) * inn;
    r.headZ = 0.12 * ah;
    r.right((-1.2 - 0.68 * sip) * inn, (-0.3 - 0.28 * sip) * inn, 0.04);
    r.left(0.28 * inn, 0.35 * inn, 0.12 * inn);
  }, props(h, t) {
    h.right(0, 0.4, 3.6, 3, 3, 4.4, 0, 0xFFF6F1EA, false);
    h.right(0, 0.4, 3.4, 3.3, 3.3, 1.9, 0, 0xFFFF6FB5, false);
    h.right(0, 0.4, 6, 3.4, 3.4, 0.7, 0, 0xFF3A3138, false);
    h.right(0, 1.4, 6.5, 0.9, 0.7, 0.4, 0, 0xFF1D181C, false);
  } },
  POPCORN: { seconds: 0, looping: true, pose(r, t) {
    // Hand inn, hand to the mouth, chew, and don't miss a thing; now and then something shocking.
    let inn = ease(t / 0.35), p = t % 1.5, eat = ease((p - 0.35) / 0.3) * (1 - ease((p - 0.85) / 0.35)), chew = sin(t * 17) * (p > 0.8 || p < 0.3 ? 1 : 0);
    let wow = jab((t % 7.5 - 5.6) / 1.2);
    r.freeLegs = true;
    r.lean = 0.1 * inn - 0.2 * wow;
    r.up = 1.4 * wow;
    r.shoulders = 0.8 * wow;
    r.headX = 0.08 * inn + 0.05 * chew - 0.1 * eat - 0.12 * wow;
    r.headY = 0.16 * sin(t * 0.8) * inn;
    r.headZ = 0.06 * sin(t * 1.3);
    r.left(-1.12 * inn, 0.5 * inn, 0);
    r.right((-1.28 - 0.85 * eat) * inn, (-0.72 + 0.12 * eat) * inn, 0);
  }, props(h, t) {
    let p = t % 1.5;
    h.left(0, 1, 4.4, 5.4, 5.4, 5.6, 0, 0xFFF7F3EE, false);
    for (let i = -1; i < 2; i += 2) {
        h.left(i * 1.5, 1, 4.4, 1.1, 5.6, 5.6, 0, 0xFFE5344C, false);
        h.left(0, 1 + i * 1.5, 4.4, 5.6, 1.1, 5.6, 0, 0xFFE5344C, false);
    }
    h.left(-1.3, 0, 7.6, 2, 2, 1.6, 0.4, 0xFFFFF0B8, false);
    h.left(1.2, 0.2, 7.5, 2.1, 1.8, 1.5, 0.9, 0xFFFFE48A, false);
    h.left(0.2, 2.3, 7.7, 2.2, 1.9, 1.7, 0.2, 0xFFFFF6D6, false);
    h.left(0, 0.8, 8.3, 1.6, 1.6, 1.4, 0.6, 0xFFFFE48A, false);
    if (p > 0.3 && p < 0.9) h.right(0, 0.3, 2.4, 1.4, 1.4, 1.2, 0.5, 0xFFFFF0B8, false);
  } },
  PHONE: { seconds: 0, looping: true, pose(r, t) {
    // Scrolling, scrolling, a good one, and on.
    let inn = ease(t / 0.4), p = t % 1.3, swipe = jab(p / 0.45), lol = ease((t % 9 - 5.8) / 0.25) * (1 - ease((t % 9 - 7.6) / 0.35)), shake = lol * sin(t * 21);
    r.freeLegs = true;
    r.side = 0.9 * inn;
    r.tilt = -0.04 * inn;
    r.lean = 0.12 * inn - 0.2 * lol;
    r.up = 0.5 * Math.abs(shake);
    r.shoulders = 0.5 * lol + 0.4 * shake;
    r.headX = 0.36 * inn - 0.62 * lol + 0.05 * shake;
    r.headZ = -0.06 * inn + 0.12 * lol;
    r.right(-1.42 * inn, -0.45 * inn, 0);
    r.left((-1.36 - 0.16 * swipe) * inn * (1 - lol) - 0.8 * lol, (0.62 - 0.06 * swipe) * inn * (1 - lol) + 0.75 * lol, 0);
  }, props(h, t) {
    let p = t % 1.3, move = 2.6 * ease(p / 0.45);
    h.right(0, 0.4, 4.6, 3.8, 0.7, 6.8, 0, 0xFF1C1A22, false);
    h.right(0, 0.8, 4.6, 3.3, 0.12, 6.2, 0, 0xFFBFE3FF, true);
    for (let i = 0; i < 3; i++) {
        let z = 1.9 + i * 2.6 + move, inside = z < 7.1 ? 1 : 0;
        h.right(0, 0.9, Math.min(z, 7.1), 2.7 * inside, 0.1, 1.7 * inside, 0, i == 1 ? 0xFFFF6FB5 : 0xFFFFFFFF, true);
    }
    h.right(-1.1, 0, 7, 0.9, 0.3, 0.9, 0, 0xFF6C7DFF, true);
  } },
  KARAOKE: { seconds: 0, looping: true, pose(r, t) {
    // A quiet verse with closed fists, then the chorus with everything there is.
    let inn = ease(t / 0.35), part = t % 9, big = ease((part - 4.4) / 0.4) * (1 - ease((part - 8.5) / 0.4)), s = sin(t * 4.4), hold = ease((part - 6.4) / 0.5) * (1 - ease((part - 7.7) / 0.3));
    r.freeLegs = true;
    r.side = 1.5 * s * inn;
    r.tilt = -0.07 * s * inn;
    r.up = 1.1 * Math.abs(s) * big * (1 - hold);
    r.lean = 0.06 * inn - 0.2 * big - 0.16 * hold;
    r.turn = 0.12 * s;
    r.headX = 0.1 * inn - 0.28 * big - 0.14 * hold;
    r.headZ = 0.1 * s;
    r.headY = 0.08 * sin(t * 23) * hold;
    r.right((-1.52 - 0.08 * big) * inn, -0.56 * inn, 0.06 + 0.18 * big);
    r.left(-0.25 * inn - 0.35 * (1 - big) * Math.max(0, s), 0, 0.12 + (1.35 + 0.3 * s) * big + 0.75 * hold);
  }, props(h, t) {
    h.right(0, 0.9, 2.9, 1.2, 1.2, 4.2, 0, 0xFF2A2630, false);
    h.right(0, 0.9, 4.9, 1.5, 1.5, 0.5, 0, 0xFFFF4FA3, true);
    h.right(0, 0.9, 6.1, 2, 2, 2, 0, 0xFFC9CED8, false);
    h.right(0, 0.9, 6.1, 1.4, 1.4, 2.5, 0.78, 0xFFDDE1E8, false);
  } },
  JUGGLE: { seconds: 0, looping: true, pose(r, t) {
    // Three balls, the hands inn turns, the eyes on the highest one.
    let inn = ease(t / 0.3), p = t * 7.854, right = sin(p), left = sin(p + PI);
    r.headX = (-0.3 + 0.05 * sin(p * 2)) * inn;
    r.headY = 0.12 * sin(p * 0.5) * inn;
    r.lean = 0.04 * inn;
    r.right((-1.24 - 0.2 * right) * inn, (0.05 + 0.1 * right) * inn, 0);
    r.left((-1.24 - 0.2 * left) * inn, (-0.05 - 0.1 * left) * inn, 0);
    r.legs(0, 0, 0.08 * inn);
  }, props(h, t) {
    // Every ball crosses inn 1.2 s; the hands are 0.4 s apart.
    for (let i = 0; i < 3; i++) {
        let q = (t / 1.2 + i * 0.6667) % 2, half = q < 1 ? q : q - 1, way = q < 1 ? -1 : 1, k = Math.max(0, (half - 0.22) / 0.78);
        let dip = half < 0.22 ? sin(half / 0.22 * PI) : 0;
        h.ground(way * (5.2 - 10.4 * k), 21 - 1.6 * dip + 62 * k * (1 - k), 10, 2.6, 2.6, 2.6, q * 6, i == 0 ? 0xFFFF4FA3 : i == 1 ? 0xFFFFD34D : 0xFF58C7FF, false);
    }
  } },
  AURA: { seconds: 0, looping: true, pose(r, t) {
    // Calm on top, all inn the arms: one rolls ahead, the other rests behind, then they change.
    let inn = ease(t / 0.5), p = t * 3.7, part = t % 6.8, k = ease((part - 3.1) / 0.35) * (1 - ease((part - 6.45) / 0.35)), a = sin(p), b = sin(p + PI / 2);
    let frontX = -1.45 + 0.42 * a, frontY = 0.42 * b, backX = 0.4 + 0.2 * a, back = 0.42 + 0.1 * b;
    r.freeLegs = true;
    r.side = 1.6 * b * inn;
    r.tilt = -0.08 * b * inn;
    r.lean = -0.08 * inn;
    r.turn = (0.24 - 0.48 * k) * inn;
    r.up = 0.5 * Math.abs(a);
    r.headX = -0.1 * inn;
    r.headY = (-0.18 + 0.36 * k) * inn;
    r.headZ = 0.1 * b * inn;
    r.right(lerp(frontX, backX, k) * inn, lerp(-0.2 + frontY, 0, k) * inn, lerp(0.05, back, k) * inn);
    r.left(lerp(backX, frontX, k) * inn, lerp(0, 0.2 - frontY, k) * inn, lerp(back, 0.05, k) * inn);
  }, props(h, t) {
    // They come down onto the nose first.
    let y = 3.9 + 9 * (1 - ease(t / 0.5)), shine = t % 3 * 9 - 4;
    h.head(-2, y, 4.5, 3.2, 1.9, 0.7, 0, 0xFF101014, false);
    h.head(2, y, 4.5, 3.2, 1.9, 0.7, 0, 0xFF101014, false);
    h.head(0, y + 0.6, 4.5, 8.7, 0.7, 0.8, 0, 0xFF101014, false);
    h.head(-4.4, y + 0.6, 2.2, 0.5, 0.7, 5, 0, 0xFF101014, false);
    h.head(4.4, y + 0.6, 2.2, 0.5, 0.7, 5, 0, 0xFF101014, false);
    if (shine > -3 && shine < 3) h.head(shine, y, 4.9, 0.5, 1.7, 0.12, 0.4, 0xFFFFFFFF, true);
  } },
  KAZOTSKY: { seconds: 0, looping: true, pose(r, t) {
    // Arms crossed, deep inn the knees, a kick on every beat; after eight a jump with everything out.
    let inn = ease(t / 0.4), beats = t * 3.4, part = beats % 10, s = sin(beats * PI), jump = jab((part - 8) / 2), low = inn * (1 - jump), kr = Math.max(0, s), kl = Math.max(0, -s);
    r.up = 5.5 * jump + 0.9 * Math.abs(s) * low;
    r.lean = 0.2 * low - 0.15 * jump;
    r.turn = 0.12 * s * low;
    r.headX = -0.18 * inn;
    r.headZ = 0.1 * s * low;
    r.shoulders = 0.7 * Math.abs(s) * low;
    r.right(-1.3 * low - 0.2 * jump, -0.8 * low, 0.02 + 2.0 * jump);
    r.left(-1.18 * low - 0.2 * jump, 0.8 * low, 0.02 + 2.0 * jump);
    r.rightLeg((-0.92 - 0.62 * kr) * low - 0.35 * jump, 0.1 + 0.85 * jump);
    r.leftLeg((-0.92 - 0.62 * kl) * low - 0.35 * jump, 0.1 + 0.85 * jump);
  } },
  CHEF_KISS: { seconds: 3.4, looping: false, pose(r, t) {
    // Fingertips together, a kiss on them, and the hand opens to the sky.
    let up = ease(t / 0.45) * (1 - ease((t - 1.3) / 0.16)), kiss = jab((t - 0.95) / 0.4), out = snap((t - 1.3) / 0.35) * (1 - ease((t - 2.85) / 0.4)), nod = out * Math.max(0, sin((t - 1.8) * 8));
    r.lean = 0.08 * up + 0.06 * kiss - 0.14 * out;
    r.up = 0.9 * out;
    r.side = -0.8 * out;
    r.turn = 0.1 * up - 0.18 * out;
    r.headX = 0.12 * up + 0.14 * kiss - 0.22 * out + 0.1 * nod;
    r.headZ = 0.14 * out;
    r.right(-2.16 * up - 1.75 * out, -0.6 * up + 0.25 * out, 0.06 + 0.55 * out);
    r.left(0.3 * up + 0.2 * out, 0.3 * up, 0.1 + 0.22 * out);
    r.rightLeg(0, 0.05);
    r.leftLeg(-0.14 * out, 0.08);
  } },
  PROPOSE: { seconds: 0, looping: true, pose(r, t) {
    // Down on one knee, the box comes out, opens, and now the waiting.
    let inn = ease(t / 0.6), show = ease((t - 0.55) / 0.45), hope = show * sin(t * 2.2);
    r.lean = 0.12 * inn;
    r.headX = -0.32 * show;
    r.headZ = 0.09 * hope;
    r.shoulders = 0.5 * show;
    r.right((-0.5 * inn - 0.98 * show), -0.36 * show, 0.03);
    r.left((-0.5 * inn - 0.92 * show), 0.42 * show, 0.03);
    r.rightLeg(1.32 * inn, 0.05);
    r.leftLeg(-1.12 * inn, 0.05);
  }, props(h, t) {
    let open = ease((t - 1.05) / 0.3), f = 1 + 0.25 * sin(t * 5);
    if (t < 0.45) return;
    h.right(1.6, 0, 3.2, 4.2, 3.6, 2.4, 0, 0xFF8E1F3F, false);
    h.right(1.6, 0, 4.5, 3.4, 2.8, 0.3, 0, 0xFF2B0E18, false);
    h.right(1.6, lerp(0, 1.9, open), lerp(5.1, 6.4, open), 4.2, lerp(3.6, 0.9, open), lerp(1.2, 3.6, open), 0, 0xFFA5284B, false);
    if (open > 0.5) {
        h.right(1.6, -0.2, 5.2, 1.7, 0.5, 1.3, 0, 0xFFFFCB45, true);
        h.right(1.6, -0.2, 6.3, 1.2 * f, 1 * f, 1.2 * f, 0, 0xFFBDF4FF, true);
    }
  } },
  SNOWBALL: { seconds: 3.6, looping: false, pose(r, t) {
    // Scoop it up, press it round, wind up, throw, and laugh about it.
    let low = ease(t / 0.4) * (1 - ease((t - 0.7) / 0.35)), press = ease((t - 0.75) / 0.3) * (1 - ease((t - 1.6) / 0.2)), rub = press * sin(t * 19);
    let wind = ease((t - 1.6) / 0.35) * (1 - ease((t - 2.05) / 0.12)), off = snap((t - 2.05) / 0.25) * (1 - ease((t - 2.6) / 0.35)), joy = ease((t - 2.65) / 0.25), ha = joy * Math.abs(sin(t * 13));
    r.lean = 0.95 * low + 0.1 * press - 0.2 * wind + 0.38 * off - 0.08 * joy;
    r.turn = 0.55 * wind - 0.4 * off;
    r.up = 0.8 * ha;
    r.headX = -0.15 * low + 0.25 * press - 0.12 * joy;
    r.headY = -0.5 * wind + 0.35 * off;
    r.right(-1.2 * low - 1.3 * press - 2.75 * wind - 0.85 * off - 0.75 * joy, (-0.5 + 0.1 * rub) * press - 0.3 * off - 0.65 * joy, 0.35 * wind + 0.05);
    r.left(-1.2 * low - (1.3 + 0.06 * rub) * press - 1.4 * wind + 0.5 * off - 0.75 * joy, (0.5 + 0.1 * rub) * press + 0.65 * joy, 0.2 * off + 0.05);
    r.rightLeg(-0.35 * low + 0.42 * wind - 0.2 * off, 0.06);
    r.leftLeg(0.3 * low - 0.42 * wind + 0.35 * off, 0.06);
  }, props(h, t) {
    let size = 1.4 + 1.9 * ease((t - 0.6) / 0.8), fly = t - 2.17;
    if (t > 0.45 && fly < 0) {
        h.right(0.6, -0.9, 0.8, size, size, size, 0.3, 0xFFF4FAFF, false);
        h.right(0.6, -0.9, 0.8, size * 1.15, size * 0.7, size * 0.7, 0.9, 0xFFDCEBFA, false);
    }
    if (fly >= 0 && fly < 0.62) h.ground(-3 + 4 * fly, 27 + 18 * fly - 95 * fly * fly, 9 + 150 * fly, 3.3, 3.3, 3.3, fly * 14, 0xFFF4FAFF, false);
  } },
  UMBRELLA: { seconds: 0, looping: true, pose(r, t) {
    // Dry underneath; now and then a hand goes out to see if it still rains.
    let inn = ease(t / 0.4), s = sin(t * 2.1), p = t % 7, feel = ease((p - 3) / 0.4) * (1 - ease((p - 5.4) / 0.4));
    r.freeLegs = true;
    r.side = 0.8 * s * inn;
    r.tilt = 0.03 * s * inn;
    r.headX = -0.24 * feel;
    r.headY = 0.42 * feel + 0.12 * sin(t * 0.7) * (1 - feel);
    r.headZ = 0.06 * s;
    r.right((-1.5 + 0.03 * s) * inn, -0.22 * inn, 0);
    r.left(-1.35 * feel, -0.35 * feel, 0.1 + 0.05 * s);
  }, props(h, t) {
    let up = ease((t - 0.15) / 0.4), a = t * 0.9, z = 16.5, w = 0.25 + 0.75 * up;
    h.right(0, 0.8, 7, 0.8, 0.8, 20, 0, 0xFFE9DDE6, false);
    h.right(0, 0.8, -3.4, 1.3, 1.3, 2.4, 0, 0xFF7A4A35, false);
    for (let i = 0; i < 2; i++) {
        let b = a + i * 0.7854;
        let c = i == 0 ? 0xFFFF6FB5 : 0xFFFFD3E8;
        h.right(0, 0.8, z - 1.6 + 0.05 * i, 21 * w, 21 * w, 0.9, b, c, false);
        h.right(0, 0.8, z - 0.7 + 0.05 * i, 17 * w, 17 * w, 1, b, c, false);
        h.right(0, 0.8, z + 0.3 + 0.05 * i, 12 * w, 12 * w, 1, b, c, false);
    }
    h.right(0, 0.8, z + 1.2, 5 * w, 5 * w, 0.9, a, 0xFFFF6FB5, false);
    h.right(0, 0.8, z + 2.4, 0.9, 0.9, 1.8, 0, 0xFFE9DDE6, false);
  } },
  VIOLIN: { seconds: 0, looping: true, pose(r, t) {
    // The smallest violin of the world plays just for you.
    let inn = ease(t / 0.4), bow = sin(t * 3.4 + 0.7 * sin(t * 1.3)), s = sin(t * 1.7);
    r.side = 1.1 * s * inn;
    r.tilt = 0.06 * s * inn;
    r.lean = 0.1 * inn;
    r.shoulders = 0.6 * inn;
    r.headX = 0.16 * inn + 0.04 * bow;
    r.headY = 0.22 * inn;
    r.headZ = (0.24 + 0.05 * s) * inn;
    r.left(-1.55 * inn, 0.18 * inn, 0.05);
    r.right((-1.5 + 0.05 * bow) * inn, (-0.55 + 0.2 * bow) * inn, 0);
    r.rightLeg(0, 0.05);
    r.leftLeg(-0.14 * inn, 0.09);
  }, props(h, t) {
    h.left(0, 2, 2.7, 2.6, 1.7, 0.8, 0, 0xFFB5602B, false);
    h.left(0, 0.4, 2.7, 1.8, 1.6, 0.8, 0, 0xFF9C4F21, false);
    h.left(0, -0.9, 2.7, 2.4, 1.5, 0.8, 0, 0xFFB5602B, false);
    h.left(0, -3, 2.9, 0.6, 3.2, 0.5, 0, 0xFF3B2416, false);
    h.left(0, -0.6, 3.2, 0.4, 6, 0.12, 0, 0xFFF3E6C8, false);
    h.right(3.2, -0.4, 2.9, 9, 0.4, 0.4, 0, 0xFF5A3420, false);
    h.right(3.2, -0.4, 2.5, 8.2, 0.2, 0.2, 0, 0xFFF6F1EA, false);
  } },
  MIC_DROP: { seconds: 3.8, looping: false, pose(r, t) {
    // Arm out, fingers open, and there is nothing left to say.
    let out = snap(t / 0.4) * (1 - ease((t - 1.35) / 0.3)), drop = jab((t - 0.78) / 0.35), cool = ease((t - 1.45) / 0.35), nod = cool * Math.max(0, sin((t - 2) * 7));
    r.lean = -0.06 * out - 0.12 * cool;
    r.up = 0.6 * drop;
    r.turn = 0.55 * cool;
    r.side = 0.9 * cool;
    r.headX = 0.1 * out - 0.2 * cool + 0.14 * nod;
    r.headY = 0.12 * out + 0.2 * cool;
    r.right(-1.5 * out - 1.02 * cool, 0.1 * out - 0.78 * cool, 0.05 + 0.12 * drop);
    r.left(-0.92 * cool, 0.82 * cool, 0.08);
    r.rightLeg(-0.1 * cool, 0.05);
    r.leftLeg(0.12 * cool, 0.08);
  }, props(h, t) {
    let fall = t - 0.85;
    if (fall < 0) {
        h.right(0, -1.1, 0, 4.2, 1.2, 1.2, 0, 0xFF2A2630, false);
        h.right(-3, -1.1, 0, 2.1, 2.1, 2.1, 0, 0xFFC9CED8, false);
        return;
    }
    // Down, a small bounce, and there it lies.
    let y = fall < 0.38 ? 21 - 138 * fall * fall : Math.max(0, 5 * sin((fall - 0.38) / 0.3 * PI)) * (fall < 0.68 ? 1 : 0);
    let a = fall < 0.68 ? fall * 9.2 : 6.283;
    h.ground(-5, y + 1, 10.5, 4.2, 1.2, 1.2, a, 0xFF2A2630, false);
    h.ground(-5 - 3 * Math.cos(a), y + 1.1 - 3 * sin(a), 10.5, 2.1, 2.1, 2.1, a, 0xFFC9CED8, false);
  } },
}
