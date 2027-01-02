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
  BLOOM: { seconds: 6.2, looping: false, pose(r, t) {
    // Curled up like a bud, then everything opens at once; a slow turn of the arms while the flowers stand.
    let bud = ease(t / 0.6) * (1 - ease((t - 1.05) / 0.35)), open = snap((t - 1.1) / 0.55) * (1 - ease((t - 5.5) / 0.6));
    let sway = open * sin((t - 1.1) * 1.9), breath = open * sin(t * 3.1);
    r.lean = 0.75 * bud - 0.13 * open;
    r.up = 1.4 * open + 0.4 * breath;
    r.side = 0.9 * sway;
    r.tilt = 0.06 * sway;
    r.shoulders = 0.9 * bud;
    r.headX = 0.5 * bud - 0.28 * open;
    r.headZ = 0.1 * sway;
    r.right(-1.45 * bud - 0.25 * open, -0.75 * bud, 0.05 + (1.95 + 0.16 * breath) * open);
    r.left(-1.45 * bud - 0.25 * open, 0.75 * bud, 0.05 + (1.95 - 0.16 * breath) * open);
    r.rightLeg(-0.1 * open, 0.05 + 0.06 * open);
    r.leftLeg(0.12 * open, 0.05 + 0.06 * open);
  }, props(h, t) {
    // Eight blossoms around the player, one after the other: the stalk grows, then five petals fold out.
    for (let i = 0; i < 8; i++) {
        let at = 1.15 + i * 0.09, away = 1 - ease((t - 5.5) / 0.5), grow = ease((t - at) / 0.45) * away, open = snap((t - at - 0.3) / 0.45) * away;
        if (grow > 0.02) {
            let angle = i * PI / 4 + 0.35, far = 15 + 3.5 * (i % 2), x = sin(angle) * far, z = sin(angle + PI / 2) * far, tall = (6 + 3 * (i % 3)) * grow, lean = 0.12 * sin(t * 2 + i);
            let color = i % 3 == 0 ? 0xFFFFB3D4 : i % 3 == 1 ? 0xFFFF7DB6 : 0xFFFFE3EF;
            h.ground(x, tall / 2, z, 0.6, tall, 0.6, 0, 0xFF5FA052, false);
            h.ground(x + 0.9, tall * 0.45, z, 1.8 * grow, 0.8, 0.5, 0.6, 0xFF6FB55E, false);
            for (let k = 0; k < 5; k++) {
                let turn = k * PI * 0.4 + lean, out = 0.6 + 1.5 * open;
                h.ground(x + sin(turn) * out, tall + sin(turn + PI / 2) * out, z, 0.5 + 1.7 * open, 1 + 1.9 * open, 0.5, -turn, color, true);
            }
            h.ground(x, tall, z, 1.2, 1.2, 0.9, 0.78, 0xFFFFD75E, true);
        }
    }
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
  TOAST: { seconds: 0, looping: true, pose(r, t) {
    // The glass goes up to everyone around, then a sip.
    let inn = ease(t / 0.4), p = t % 5.2, up = snap((p - 0.5) / 0.45) * (1 - ease((p - 1.9) / 0.4)), sip = ease((p - 2.4) / 0.45) * (1 - ease((p - 3.8) / 0.4)), s = sin(t * 1.6);
    r.freeLegs = true;
    r.up = 0.9 * up;
    r.side = 0.7 * s * inn;
    r.lean = -0.08 * up - 0.12 * sip;
    r.turn = 0.35 * sin(p * 2.2) * up;
    r.headX = -0.18 * up - 0.32 * sip;
    r.headY = 0.25 * sin(t * 0.7) * (1 - sip) * inn;
    r.headZ = 0.08 * s * inn;
    r.right((-1.25 - 0.95 * up - 0.62 * sip) * inn, (-0.22 + 0.1 * up - 0.34 * sip) * inn, 0.05);
    r.left((0.2 - 0.5 * up) * inn, 0.3 * inn, 0.12 + 0.35 * up);
  }, props(h, t) {
    let f = 1 + 0.3 * sin(t * 31);
    h.right(0, 0.5, 0.6, 2, 2, 0.4, 0, 0xFFE6F2FF, false);
    h.right(0, 0.5, 2.6, 0.5, 0.5, 3.8, 0, 0xFFE6F2FF, false);
    h.right(0, 0.5, 6, 2, 2, 3.2, 0, 0xFFFFD267, true);
    h.right(0, 0.5, 7.8, 2.2, 2.2, 0.7, 0, 0xFFFFF6DC, true);
    h.right(0.5 * f, 0.5, 8.8 + 0.5 * f, 0.45, 0.45, 0.45, t * 3, 0xFFFFFFFF, true);
  } },
  THRONE: { seconds: 0, looping: true, pose(r, t) {
    // One leg over the other, a cheek on the fist, and a tired wave for the crowd.
    let inn = ease(t / 0.5), p = t % 6, wave = ease((p - 3) / 0.4) * (1 - ease((p - 5.2) / 0.4));
    r.up = -3.6 * inn;
    r.lean = -0.12 * inn;
    r.tilt = -0.07 * inn;
    r.headX = 0.08 * inn;
    r.headY = (0.12 + 0.35 * wave) * inn;
    r.headZ = (0.2 - 0.12 * wave) * inn;
    r.left(-2.15 * inn, 0.62 * inn, 0.05);
    r.right((-0.55 - 2.1 * wave) * inn, -0.1 * (1 - wave) * inn, (0.18 - 0.5 * wave + 0.16 * wave * sin(t * 9)) * inn);
    r.rightLeg(-1.32 * inn, 0.06);
    r.leftLeg((-1.62 - 0.05 * sin(t * 2.4)) * inn, -0.16 * inn);
  }, props(h, t) {
    let y = -9 * (1 - ease(t / 0.45));
    h.ground(0, 3.4 + y, -0.6, 11, 6.4, 8, 0, 0xFFD9A32C, false);
    h.ground(0, 6.6 + y, -0.4, 9, 0.9, 7.6, 0, 0xFFB3203C, false);
    h.ground(0, 14 + y, -4.4, 11, 22, 1.6, 0, 0xFFD9A32C, false);
    h.ground(0, 15 + y, -3.5, 8.4, 16, 0.6, 0, 0xFFB3203C, false);
    for (let i = -1; i < 2; i += 2) {
        h.ground(6.2 * i, 10.4 + y, -0.4, 1.6, 1.4, 7.6, 0, 0xFFF2C24E, false);
        h.ground(6.2 * i, 7.4 + y, 2.6, 1.4, 5, 1.4, 0, 0xFFD9A32C, false);
        h.ground(5.2 * i, 26.4 + y, -4.4, 1.8, 3.4, 1.8, 0, 0xFFF2C24E, false);
    }
    h.ground(0, 26.6 + y, -4.4, 3.6, 3.6, 1.5, 0.785, 0xFFF2C24E, false);
    h.ground(0, 26.6 + y, -4, 1.7, 1.7, 1.4, 0.785, 0xFFFF5FA8, true);
    h.head(0, 9, 0, 8.6, 1.4, 8.6, 0, 0xFFF2C24E, false);
    for (let i = 0; i < 4; i++) h.head(i % 2 == 0 ? -3.4 : 3.4, 10.4, i < 2 ? 3.4 : -3.4, 1.6, 1.8, 1.6, 0, 0xFFF2C24E, false);
  } },
  FISHING: { seconds: 0, looping: true, pose(r, t) {
    // Nothing bites, nothing bites, and then a big one.
    let inn = ease(t / 0.4), p = t % 7, bite = ease((p - 3.6) / 0.15) * (1 - ease((p - 4.7) / 0.2)), out = snap((p - 4.7) / 0.35) * (1 - ease((p - 6.4) / 0.5)), shake = bite * sin(t * 38), s = sin(t * 1.3);
    r.side = 0.5 * s * (1 - bite) * inn;
    r.lean = 0.1 * bite - 0.12 * out;
    r.up = 1.6 * jab((p - 4.75) / 0.4);
    r.headX = 0.1 * inn - 0.4 * out;
    r.headZ = 0.09 * s * (1 - bite - out) * inn;
    r.right((-1.75 + 0.2 * bite - 0.45 * out + 0.04 * shake) * inn, -0.12 * inn, 0);
    r.left((-1.5 + 0.2 * bite - 0.45 * out + 0.04 * shake) * inn, 0.62 * inn, 0);
    r.rightLeg((0.22 * bite + 0.2 * out) * inn, 0.08);
    r.leftLeg((-0.3 * bite - 0.12 * out) * inn, 0.08);
  }, props(h, t) {
    let p = t % 7, bite = ease((p - 3.6) / 0.15) * (1 - ease((p - 4.7) / 0.2)), out = ease((p - 4.72) / 0.35) * (1 - ease((p - 6.6) / 0.3));
    h.right(0, -1, 0.4, 1.1, 4.6, 1.1, 0, 0xFF3A2A24, false);
    h.right(0.9, -1.2, 0.4, 0.9, 1.3, 1.3, 0, 0xFFC9CED8, false);
    h.right(0, -7.5, 0.6, 0.7, 9, 0.7, 0, 0xFFB4783C, false);
    h.right(0, -15.5, 0.8, 0.45, 8, 0.45, 0, 0xFFD9A35A, false);
    let dip = bite * (0.8 + 0.7 * sin(t * 24)), y = 0.8 + 0.3 * sin(t * 2.2) - dip + 17 * out, a = 1.75 - 0.3 * bite + 0.57 * snap((p - 4.7) / 0.35) * (1 - ease((p - 6.4) / 0.5)), x = -2.6, z = 29.5 * sin(a);
    h.ground(x, y + 0.5, z, 1.5, 0.9, 1.5, 0, 0xFFFFFFFF, false);
    h.ground(x, y + 1.3, z, 1.5, 0.9, 1.5, 0, 0xFFE8344A, false);
    let top = 22 - 29.5 * sin(a + PI / 2), len = Math.max(1, top - y - 1.5);
    h.ground(x, y + 1.6 + len / 2, z, 0.16, len, 0.16, 0, 0xFFF2F6FF, false);
    if (out > 0.02) {
        let w = 0.35 * sin(t * 26);
        h.ground(x, y - 2.6, z, 2.6, 5.4, 1.6, w, 0xFFFF8A3A, false);
        h.ground(x + 3 * sin(w), y - 5.6, z, 4, 1.4, 0.9, w, 0xFFFFC04A, false);
        h.ground(x - 0.6, y - 0.9, z + 0.9, 0.7, 0.7, 0.3, 0, 0xFF1D181C, false);
    }
  } },
  PAINT: { seconds: 0, looping: true, pose(r, t) {
    // A few strokes, a step back with one eye shut, and on it goes.
    let inn = ease(t / 0.4), p = t % 5, look = ease((p - 3.3) / 0.4) * (1 - ease((p - 4.6) / 0.35)), a = t * 4.4, s = sin(a) * (1 - look), c = sin(a * 0.62) * (1 - look);
    r.lean = (0.1 - 0.2 * look) * inn;
    r.side = 0.8 * c * inn;
    r.turn = 0.12 * c * inn;
    r.headX = 0.06 * inn;
    r.headY = -0.12 * c * inn;
    r.headZ = (0.05 * s + 0.34 * look) * inn;
    r.right((-1.55 - 0.22 * s + 0.3 * look) * inn, (-0.2 + 0.3 * c) * inn, 0);
    r.left(-1.0 * inn, 0.32 * inn, 0.12 * inn);
    r.rightLeg(0.12 * look, 0.06);
    r.leftLeg(-0.12 * look, 0.06);
  }, props(h, t) {
    let g = t % 20;
    h.right(0, -1.6, 0, 0.6, 5, 0.6, 0, 0xFFB4783C, false);
    h.right(0, -4.5, 0, 0.9, 1.2, 0.9, 0, 0xFFFF4FA3, false);
    h.left(0, 0, 1.6, 5.4, 4.4, 0.6, 0, 0xFFC98F55, false);
    h.left(-1.6, 0.9, 2.1, 1.1, 1.1, 0.5, 0, 0xFFFF4FA3, false);
    h.left(0, 1.3, 2.1, 1.1, 1.1, 0.5, 0, 0xFFFFD34D, false);
    h.left(1.6, 0.8, 2.1, 1.1, 1.1, 0.5, 0, 0xFF4FA8FF, false);
    for (let i = -1; i < 2; i += 2) h.ground(4.6 * i, 11, 18, 0.8, 22, 0.8, 0.09 * i, 0xFF8A5A34, false);
    h.ground(0, 11.6, 17.6, 12, 0.8, 1.6, 0, 0xFF8A5A34, false);
    h.ground(0, 18, 17.4, 14, 12, 0.6, 0, 0xFFFDFBF5, false);
    // What appears on it: sky, a hill, a trunk and a pink tree.
    if (g > 2) h.ground(0, 21.4, 17.4, 13 * ease((g - 2) / 1.5), 4.4, 0.9, 0, 0xFF9FD8FF, false);
    if (g > 5) h.ground(0, 13.8, 17.4, 13 * ease((g - 5) / 1.5), 2.8, 0.9, 0, 0xFF7FCB6A, false);
    if (g > 8) h.ground(1.4, 16.6, 17.4, 0.9, 3.6 * ease((g - 8) / 1), 1.1, 0, 0xFF7A4A35, false);
    if (g > 10) h.ground(1.4, 19.6, 17.4, 6 * ease((g - 10) / 1.4), 3.6, 1.3, 0, 0xFFFF9FCB, false);
    if (g > 12.5) h.ground(-4, 21.8, 17.4, 2, 2, 1.3, 0.785, 0xFFFFD34D, false);
  } },
  LASER: { seconds: 0, looping: true, pose(r, t) {
    // Four cuts and a guard, always from the hips.
    let inn = ease(t / 0.3), p = t % 3.2, a = ease(p / 0.35) - ease((p - 0.8) / 0.3) + ease((p - 1.5) / 0.3) - ease((p - 2.2) / 0.3), b = jab((p - 0.6) / 0.5) + jab((p - 2) / 0.5), w = 2 * a - 1;
    r.turn = 0.5 * w * inn;
    r.side = -1.1 * w * inn;
    r.lean = (0.12 + 0.22 * b) * inn;
    r.tilt = 0.08 * w * inn;
    r.headY = -0.42 * w * inn;
    r.right((-1.35 - 0.75 * (1 - b)) * inn, (-0.35 + 0.55 * w) * inn, 0.05);
    r.left((-1.3 - 0.7 * (1 - b)) * inn, (0.5 + 0.4 * w) * inn, 0);
    r.rightLeg((0.35 - 0.3 * a) * inn, 0.16 * inn);
    r.leftLeg((-0.35 + 0.3 * a) * inn, 0.16 * inn);
  }, props(h, t) {
    let on = snap((t - 0.15) / 0.3), f = 1 + 0.06 * sin(t * 61);
    h.right(0, 0, 0, 1.3, 1.3, 5, 0, 0xFF3A3D48, false);
    h.right(0, 0, 2.5, 1.7, 1.7, 0.8, 0, 0xFFC9CED8, false);
    h.right(0, -0.7, 0.6, 0.5, 0.4, 0.8, 0, 0xFFFF4FA3, true);
    if (on <= 0.02) return;
    h.right(0, 0, 2.9 + 10 * on, 0.8, 0.8, 20 * on, 0, 0xFFFFFFFF, true);
    h.right(0, 0, 2.9 + 9.8 * on, 1.5 * f, 1.5 * f, 19.6 * on, 0.785, 0x90FF6FC0, true);
  } },
  HOMERUN: { seconds: 4.6, looping: false, pose(r, t) {
    // Wait for it, a full swing, a hand over the eyes: it is still flying.
    let wind = ease(t / 0.4) * (1 - ease((t - 1.3) / 0.14)), hit = snap((t - 1.3) / 0.28) * (1 - ease((t - 2) / 0.4)), see = ease((t - 2.1) / 0.4);
    r.turn = 0.95 * wind - 1.15 * hit;
    r.lean = 0.14 * wind + 0.1 * hit - 0.14 * see;
    r.up = 0.5 * wind * sin(t * 9) * (t < 1.2 ? 1 : 0);
    r.headY = -0.9 * wind + 0.9 * hit;
    r.headX = -0.3 * see;
    r.right(-1.75 * wind - 1.45 * hit - 0.1 * see, 0.2 * wind - 0.55 * hit, 0.1 + 0.3 * wind);
    r.left(-1.55 * wind - 1.45 * hit - 2.35 * see, 0.85 * wind + 0.25 * hit + 0.62 * see, 0);
    r.rightLeg(0.28 * wind + 0.35 * hit, 0.12);
    r.leftLeg(-0.28 * wind - 0.35 * hit, 0.12);
  }, props(h, t) {
    let see = ease((t - 2.1) / 0.4);
    h.right(0, 0, 2, 0.9, 0.9, 7, 0, 0xFF3A2A24, false);
    h.right(0, 0, 8, 1.5, 1.5, 6, 0, 0xFFD9A35A, false);
    h.right(0, 0, 13, 2.2, 2.2, 5.4, 0, 0xFFE2B06A, false);
    if (t > 0.9 && t < 1.36) { let k = (t - 0.9) / 0.46; h.ground(-2, 20 - 2.5 * k, 60 - 46 * k, 2, 2, 2, t * 20, 0xFFFFFFFF, false); }
    if (t >= 1.36 && t < 3) { let k = t - 1.36; h.ground(-2 + 10 * k, 17.5 + 62 * k - 9 * k * k, 14 + 130 * k, 2, 2, 2, t * 24, 0xFFFFFFFF, true); }
  } },
  PIZZA: { seconds: 0, looping: true, pose(r, t) {
    // A bite, the cheese pulls, chew with closed eyes.
    let inn = ease(t / 0.35), p = t % 3.4, bite = ease((p - 0.4) / 0.3) * (1 - ease((p - 0.95) / 0.6)), chew = p > 1.3 ? sin(t * 15) : 0, joy = ease((p - 1.4) / 0.4) * (1 - ease((p - 3) / 0.35));
    r.freeLegs = true;
    r.up = 0.4 * joy * Math.abs(sin(t * 5));
    r.lean = 0.1 * bite;
    r.tilt = 0.06 * sin(t * 2.6) * joy;
    r.headX = 0.14 * bite - 0.14 * joy + 0.05 * chew;
    r.headZ = 0.14 * sin(t * 2.6) * joy;
    r.right((-1.25 - 0.6 * bite) * inn, (-0.35 - 0.15 * bite) * inn, 0);
    r.left((-0.95 - 0.25 * bite) * inn, 0.5 * inn, 0);
  }, props(h, t) {
    let p = t % 13.6, left = 1 - 0.26 * Math.floor(p / 3.4), pull = jab((t % 3.4 - 0.95) / 0.6);
    for (let i = 0; i < 4; i++) {
        let w = 6.4 - i * 1.6, z = 1.4 + i * 1.7;
        if (i / 4 >= left) continue;
        h.right(0.6, 0.3, z, w, 0.6, 1.7, 0, i == 0 ? 0xFFC98A45 : 0xFFFFCB4A, false);
        if (i > 0 && i < 3) h.right(0.6 + (i == 1 ? 1.2 : -0.5), -0.1, z, 1.4, 0.4, 1.3, 0, 0xFFD8382E, false);
    }
    if (pull > 0.05) h.right(0.6, 0.9, 7 + 1.5 * pull, 0.5, 0.3, 4 * pull, 0, 0xFFFFE08A, false);
  } },
  BOOMBOX: { seconds: 0, looping: true, pose(r, t) {
    // On the shoulder, and every step on the beat.
    let inn = ease(t / 0.4), b = t * 5.6, s = sin(b), d = Math.abs(sin(b));
    r.freeLegs = true;
    r.up = -0.9 * d * inn;
    r.side = 1.3 * s * inn;
    r.tilt = 0.09 * s * inn;
    r.turn = 0.16 * s * inn;
    r.headX = 0.22 * d * inn;
    r.headZ = (-0.12 + 0.08 * s) * inn;
    r.right(-3 * inn, 0, -0.12 * inn);
    r.left((-0.5 - 0.5 * d) * inn, 0.3 * s * inn, (0.3 + 0.2 * s) * inn);
  }, props(h, t) {
    let b = 1 + 0.16 * Math.abs(sin(t * 5.6));
    h.right(-0.8, 4.4, 0.4, 4.6, 6.4, 12, 0, 0xFF2B2B34, false);
    h.right(-0.8, 0.8, 0.4, 1.2, 0.7, 9, 0, 0xFFC9CED8, false);
    for (let i = -1; i < 2; i += 2) {
        h.right(-3.3, 4.6, 0.4 + 3.6 * i, 0.5, 3.9 * b, 3.9 * b, 0, 0xFFFF6FB5, false);
        h.right(-3.6, 4.6, 0.4 + 3.6 * i, 0.5, 2 * b, 2 * b, 0, 0xFF1D181C, false);
    }
    h.right(-3.4, 3.4, 0.4, 0.5, 1.4, 2.4, 0, 0xFF7FF0FF, true);
  } },
  CARPET: { seconds: 0, looping: true, pose(r, t) {
    // Cross-legged above the ground, arms folded, leaning into the bends.
    let inn = ease(t / 0.6), s = sin(t * 1.5), c = sin(t * 2.3);
    r.air = true;
    r.up = (1.2 + 1.1 * c) * inn;
    r.tilt = 0.12 * s * inn;
    r.lean = 0.08 * inn;
    r.turn = 0.16 * s * inn;
    r.headX = -0.1 * inn;
    r.headY = 0.2 * s * inn;
    r.right(-1.05 * inn, -0.85 * inn, 0);
    r.left(-1.2 * inn, 0.85 * inn, 0);
    r.rightLeg(-1.45 * inn, -0.42 * inn);
    r.leftLeg(-1.45 * inn, -0.42 * inn);
  }, props(h, t) {
    let inn = ease(t / 0.6), y = 10.2 * inn + 1.1 * sin(t * 2.3) * inn, a = -0.12 * sin(t * 1.5) * inn;
    for (let i = 0; i < 6; i++) {
        let w = y + 0.7 * sin(t * 5 - i * 1.1) * inn, z = 13 - i * 4;
        h.ground(0, w, z, 17, 0.8, 4.1, a, i % 5 == 0 ? 0xFFE8B94A : 0xFF8E2A6E, false);
        if (i > 0 && i < 5) h.ground(0, w + 0.12, z, 12, 0.8, 4.1, a, i % 2 == 0 ? 0xFFD94F8F : 0xFFB93A7E, false);
    }
    for (let i = 0; i < 4; i++) h.ground(i % 2 == 0 ? -8 : 8, y - 1, i < 2 ? 15.6 : -9.6, 0.9, 1, 2, a, 0xFFFFD98A, false);
  } },
  READ: { seconds: 0, looping: true, pose(r, t) {
    // Eyes along the lines, a page turns, and one part is really good.
    let inn = ease(t / 0.4), p = t % 5, page = jab((p - 3.6) / 0.7), wow = jab((t % 10 - 6.4) / 1.5);
    r.freeLegs = true;
    r.lean = 0.1 * inn - 0.12 * wow;
    r.headX = 0.36 * inn - 0.2 * wow;
    r.headY = 0.13 * sin(t * 2.6) * inn * (1 - page);
    r.headZ = 0.08 * sin(t * 0.8) * inn;
    r.left((-1.12 - 0.22 * wow) * inn, 0.36 * inn, 0);
    r.right((-1.12 - 0.22 * wow - 0.12 * page) * inn, (-0.36 - 0.4 * page) * inn, 0.1 * page);
  }, props(h, t) {
    h.left(-2.6, -1, 1.2, 5.8, 6.8, 0.7, 0.05, 0xFF7A3AC0, false);
    h.left(-2.5, -1, 1.9, 5.2, 6.2, 0.9, 0.05, 0xFFFFF8E8, false);
    for (let i = 0; i < 4; i++) h.left(-2.5, 1 - i * 1.3, 2.4, i == 3 ? 2.4 : 4, 0.35, 0.1, 0.05, 0xFF8A8290, false);
    h.left(-6.4, -1, 1.6, 1.4, 6.8, 0.7, 0.05, 0xFFFFD34D, false);
  } },
  GRILL: { seconds: 0, looping: true, pose(r, t) {
    // Turn it, turn it, and one goes high into the air.
    let inn = ease(t / 0.4), p = t % 4.8, flip = jab((p - 2.6) / 0.5), look = jab((p - 2.7) / 1.5), s = sin(t * 3.4);
    r.lean = (0.2 - 0.25 * look) * inn;
    r.side = 0.8 * sin(t * 1.7) * inn;
    r.tilt = 0.04 * sin(t * 1.7) * inn;
    r.headX = 0.22 * inn - 0.75 * look;
    r.right((-1.32 + 0.07 * s * (1 - look) - 0.6 * flip) * inn, (-0.2 + 0.16 * s * (1 - look)) * inn, 0);
    r.left(0.45 * inn, -0.35 * inn, 0.38 * inn);
    r.legs(0, 0, 0.07);
  }, props(h, t) {
    let p = t % 4.8, f = p - 2.75, up = f > 0 && f < 1.2 ? 33 * f - 27.5 * f * f : 0, k = 0.5 + 0.5 * sin(t * 17);
    h.right(0, -2.6, 0.2, 0.7, 6, 0.7, 0, 0xFF3A2A24, false);
    h.right(0, -7, 0, 2.8, 3.2, 0.4, 0, 0xFFC9CED8, false);
    h.ground(0, 11.4, 15, 14, 3.6, 8, 0, 0xFF2B2B34, false);
    h.ground(0, 13.2, 15, 13, 0.5, 7, 0, 0xFFFF6A2A, true);
    for (let i = 0; i < 6; i++) h.ground(-5.5 + i * 2.2, 13.7, 15, 0.5, 0.4, 7.6, 0, 0xFF8C8F99, false);
    for (let i = 0; i < 4; i++) h.ground(i % 2 == 0 ? -5.6 : 5.6, 4.8, i < 2 ? 12.4 : 17.6, 0.9, 9.6, 0.9, 0, 0xFF4A4A55, false);
    h.ground(-3, 14.5 + up, 14, 3.4, 1.2, 3.4, up > 0 ? f * 10.47 : 0, 0xFF7A4226, false);
    h.ground(2, 14.5, 16, 3.4, 1.2, 3.4, 0, 0xFF8E5030, false);
    h.ground(4.8, 14.4, 12.8, 1.1, 1.1, 4.4, 0, 0xFFD8582E, false);
    h.ground(1.5 * k, 14 + k, 15, 1, 1.6 * k, 1, 0, 0xFFFFC23A, true);
  } },
  YOYO: { seconds: 0, looping: true, pose(r, t) {
    // Down and up, down and up, and once around the world.
    let inn = ease(t / 0.3), p = t % 5, spin = ease((p - 3.2) / 0.2) * (1 - ease((p - 4.7) / 0.2)), y = Math.abs(sin(t * 2.51)) * (1 - spin);
    r.freeLegs = true;
    r.up = 0.6 * (1 - y) * inn;
    r.side = 0.6 * sin(t * 2.5) * inn;
    r.headX = (0.34 * y - 0.1 * spin) * inn;
    r.headY = -0.2 * inn;
    r.right((-1.3 + 0.3 * y) * inn, -0.05 * inn, 0.05);
    r.left(0.3 * inn, 0, 0.3 * inn);
  }, props(h, t) {
    let p = t % 5, spin = ease((p - 3.2) / 0.2) * (1 - ease((p - 4.7) / 0.2)), down = 1.5 + 13 * Math.abs(sin(t * 2.51)) * (1 - spin), a = (p - 3.2) * 8.4;
    // While it circles, the string is short beads along the radius.
    let hy = 19, hz = 11, x = -6.2, r = 10 * spin, oy = spin > 0.02 ? -r * Math.cos(a) : -down, oz = spin > 0.02 ? r * sin(a) : 0;
    for (let i = 1; i < 9; i++) h.ground(x, hy + oy * i / 9, hz + oz * i / 9, 0.22, spin > 0.02 ? 0.7 : down / 8, spin > 0.02 ? 0.7 : 0.22, 0, 0xFFF6F1EA, false);
    h.ground(x - 0.7, hy + oy, hz + oz, 0.9, 3.4, 3.4, 0, 0xFFFF4FA3, false);
    h.ground(x + 0.7, hy + oy, hz + oz, 0.9, 3.4, 3.4, 0, 0xFFFF4FA3, false);
    h.ground(x - 1.2, hy + oy, hz + oz, 0.4, 1.6, 1.6, 0, 0xFFFFD34D, true);
    h.ground(x + 1.2, hy + oy, hz + oz, 0.4, 1.6, 1.6, 0, 0xFFFFD34D, true);
  } },
  MAGIC: { seconds: 5.6, looping: false, pose(r, t) {
    // Show the empty hat, tap it twice, and out comes a rabbit.
    let inn = ease(t / 0.4), tap = jab((t - 1.1) / 0.4) + jab((t - 1.6) / 0.4), up = snap((t - 2.3) / 0.4), bow = ease((t - 4.1) / 0.4) * (1 - ease((t - 5) / 0.4));
    r.lean = 0.08 * inn + 0.5 * bow - 0.1 * up;
    r.up = 0.9 * jab((t - 2.3) / 0.5);
    r.headX = 0.3 * inn - 0.25 * up + 0.2 * bow;
    r.headZ = 0.08 * sin(t * 2);
    r.left(-1.0 * inn, 0.42 * inn, 0);
    r.right((-1.25 + 0.3 * tap - 0.1 * up) * inn, -0.32 * inn + 0.35 * up, 0.05 + 1.15 * up);
    r.leftLeg(-0.25 * bow, 0.06);
  }, props(h, t) {
    let out = snap((t - 2.25) / 0.45), w = 0.14 * sin(t * 8);
    h.left(0, -2.4, 1.6, 4.8, 4.8, 5.4, 0, 0xFF1D1A26, false);
    h.left(0, -2.4, 4.4, 7.4, 7.4, 0.6, 0, 0xFF1D1A26, false);
    h.left(0, -2.4, 3.2, 5, 5, 1.1, 0, 0xFFE8344A, false);
    h.right(0, -2.4, 0, 0.6, 6.4, 0.6, 0, 0xFF1D1A26, false);
    h.right(0, -5.8, 0, 0.7, 1, 0.7, 0, 0xFFFFFFFF, true);
    if (out <= 0.02) return;
    let z = 2 + 5 * out;
    h.left(0, -2.4, z, 3.6, 3.4, 3.4, 0, 0xFFFDFBFF, false);
    for (let i = -1; i < 2; i += 2) {
        h.left(1 * i, -2.2, z + 3.4, 0.9, 0.8, 3.8 + w * i, 0, 0xFFFDFBFF, false);
        h.left(0.9 * i, -4.2, z + 0.5, 0.7, 0.3, 0.8, 0, 0xFF1D181C, false);
    }
    h.left(0, -4.3, z - 0.4, 0.7, 0.4, 0.5, 0, 0xFFFF93AB, false);
  } },
  WEIGHTS: { seconds: 5.4, looping: false, pose(r, t) {
    // Off the floor, to the chest, shaking up over the head, and down with a bang.
    let low = ease(t / 0.4) * (1 - ease((t - 0.8) / 0.5)), chest = ease((t - 0.9) / 0.45) * (1 - ease((t - 2) / 0.45)), top = ease((t - 2) / 0.45) * (1 - ease((t - 4.1) / 0.22)), end = ease((t - 4.15) / 0.25), shake = (chest * 0.5 + top) * sin(t * 43);
    r.up = -4.5 * low - 1.6 * jab((t - 1.7) / 0.45);
    r.lean = 0.75 * low - 0.08 * chest - 0.06 * top - 0.12 * end;
    r.headX = -0.5 * low - 0.15 * top;
    r.shoulders = 1.6 * top;
    r.right(-0.95 * low - 1.45 * chest - (3.02 - 0.02 * shake) * top - 2.8 * end, 0, 0.1 - 0.2 * top - 0.65 * end);
    r.left(-0.95 * low - 1.45 * chest - (3.02 + 0.02 * shake) * top - 2.8 * end, 0, 0.1 - 0.2 * top - 0.65 * end);
    r.rightLeg(-0.75 * low + 0.32 * top, 0.16 + 0.06 * top);
    r.leftLeg(-0.75 * low - 0.38 * top, 0.16 + 0.06 * top);
  }, props(h, t) {
    let chest = ease((t - 0.8) / 0.5), top = ease((t - 2) / 0.45), fall = t - 4.1, y = 3.6 + 16 * chest + 14.5 * top, z = 9.5 + 1 * chest - 9 * top, a = 0.012 * sin(t * 43) * (chest + top);
    if (fall > 0) { y = Math.max(3.6, 34 - 190 * fall * fall); z = 1.5 + 9 * Math.min(1, fall / 0.4); if (fall > 0.4 && fall < 0.7) y += 2 * sin((fall - 0.4) / 0.3 * PI); }
    h.ground(0, y, z, 32, 0.9, 0.9, a, 0xFFC9CED8, false);
    for (let i = -1; i < 2; i += 2) {
        h.ground(12 * i, y + 12 * i * a, z, 1.6, 7.2, 7.2, a, 0xFFE8344A, false);
        h.ground(13.8 * i, y + 13.8 * i * a, z, 1.4, 5.6, 5.6, a, 0xFF3F86F0, false);
        h.ground(15.1 * i, y + 15 * i * a, z, 1, 3.8, 3.8, a, 0xFFFFD34D, false);
    }
  } },
  YANDERE: { seconds: 7, looping: false, pose(r, t) {
    // So inn love, hands on the cheeks. Then the head tips over and nobody moves. Then as if nothing had been.
    let dark = snap((t - 2.5) / 0.22) * (1 - ease((t - 5.1) / 0.35)), sweet = ease(t / 0.4) * (1 - dark), sway = sweet * sin(t * 3.6);
    let creep = dark * ease((t - 3.4) / 1.2);
    r.up = 0.5 * Math.abs(sway);
    r.side = 1.1 * sway;
    r.tilt = 0.08 * sway;
    r.shoulders = 1.2 * sweet;
    r.lean = 0.06 * sweet + (0.1 + 0.2 * creep) * dark;
    r.headX = -0.12 * sweet + (0.18 - 0.24 * creep) * dark;
    r.headZ = 0.14 * sway + 0.55 * dark + 0.03 * creep * sin(t * 40);
    r.right(-2.2 * sweet - 0.12 * dark, -0.5 * sweet, 0.1);
    r.left(-2.2 * sweet - 0.12 * dark, 0.5 * sweet, 0.1);
    r.rightLeg(0, 0.03 - 0.06 * sweet);
    r.leftLeg(0.22 * Math.max(0, sway), 0.03 - 0.06 * sweet);
  }, props(h, t) {
    // Hearts that go round the head: pink, and for a while very dark.
    let inn = ease(t / 0.6) * (1 - ease((t - 6.5) / 0.4));
    let dark = t > 2.5 && t < 5.2;
    for (let i = 0; i < 5; i++) {
        let a = i * PI * 0.4 + t * (dark ? 0.5 : 1.7), x = 9 * sin(a), z = 9 * sin(a + PI / 2), y = 5 + 1.6 * sin(t * 2 + i * 2), k = inn * (dark ? 1.35 : 1);
        let c = dark ? 0xFF8E0A2A : 0xFFFF6FAE;
        h.head(x - 0.45 * k, y, z, 1.2 * k, 2.1 * k, 0.8 * k, 0.785, c, !dark);
        h.head(x + 0.45 * k, y, z, 1.2 * k, 2.1 * k, 0.8 * k, -0.785, c, !dark);
    }
    for (let i = -1; i < 2; i += 2) h.head(2.6 * i, 2, 4.15, 1.7, 0.8, 0.2, 0, 0xFFFF7E9C, false);
  } },
  KUUDERE: { seconds: 6.2, looping: false, pose(r, t) {
    // Pushes the glasses up, crosses the arms, one cold look, and turns away with a flick of the hair.
    let push = ease((t - 0.3) / 0.4) * (1 - ease((t - 1.6) / 0.4)), cross = ease((t - 1.8) / 0.45) * (1 - ease((t - 3.8) / 0.35));
    let flick = ease((t - 3.9) / 0.35) * (1 - snap((t - 4.5) / 0.3)), away = ease((t - 4.4) / 0.45), look = ease((t - 2.5) / 0.3) * (1 - ease((t - 3.5) / 0.3));
    r.side = 0.8 * cross;
    r.lean = -0.05 * push - 0.05 * cross;
    r.turn = -0.35 * push * 0.5 + 0.3 * cross + 0.75 * away;
    r.headX = 0.24 * push - 0.16 * cross - 0.16 * away;
    r.headY = 0.12 * push + 0.3 * cross - 0.7 * look + 0.3 * away;
    r.headZ = 0.08 * look - 0.16 * flick;
    r.right(-2.12 * push - 1.02 * cross - 2.3 * flick - 0.1 * away, -0.6 * push - 0.78 * cross + 0.25 * flick, 0.05 + 0.4 * flick + 0.25 * away * (1 - ease((t - 5) / 0.5)));
    r.left(-0.95 * push - 0.92 * cross, 0.85 * push + 0.82 * cross, 0.04);
    r.rightLeg(-0.1 * cross, 0.05);
    r.leftLeg(0.14 * away, 0.05);
  }, props(h, t) {
    let y = 3.9 + 0.45 * jab((t - 0.7) / 0.5), shine = -5 + 14 * ease((t - 1) / 0.55);
    for (let i = -1; i < 2; i += 2) {
        h.head(2.05 * i, y + 1, 4.6, 3.3, 0.4, 0.4, 0, 0xFF27304A, false);
        h.head(2.05 * i, y - 1, 4.6, 3.3, 0.4, 0.4, 0, 0xFF27304A, false);
        h.head(3.6 * i, y, 4.6, 0.4, 2, 0.4, 0, 0xFF27304A, false);
        h.head(0.6 * i, y, 4.6, 0.4, 2, 0.4, 0, 0xFF27304A, false);
        h.head(4.35 * i, y + 0.8, 2.4, 0.35, 0.4, 4.6, 0, 0xFF27304A, false);
    }
    if (shine > -3.6 && shine < 3.6) h.head(shine, y, 4.75, 0.8, 2.3, 0.25, 0.35, 0xFFEAF8FF, true);
  } },
  DANDERE: { seconds: 0, looping: true, pose(r, t) {
    // Far too shy: the fingertips meet, the eyes stay on the floor, and now and then both hands go over the face.
    let inn = ease(t / 0.4), p = t % 6.5, hide = snap((p - 3.6) / 0.25) * (1 - ease((p - 5.4) / 0.45)), look = ease((p - 2.6) / 0.3) * (1 - ease((p - 3.4) / 0.15));
    let poke = (1 - hide) * Math.max(0, sin(t * 7)), s = sin(t * 1.9), shake = hide * sin(t * 22);
    r.side = 0.6 * s * inn;
    r.turn = 0.12 * s * inn;
    r.lean = (0.1 + 0.14 * hide) * inn;
    r.shoulders = (1 + 0.5 * hide) * inn;
    r.headX = (0.34 + 0.1 * hide - 0.42 * look) * inn;
    r.headY = (0.22 * s * (1 - hide) + 0.05 * shake) * inn;
    r.headZ = (0.1 * s + 0.06 * look) * inn;
    r.right((-1.12 - 1.12 * hide) * inn, (-0.62 + 0.1 * poke + 0.05 * hide) * inn, 0);
    r.left((-1.12 - 1.12 * hide) * inn, (0.62 - 0.1 * poke - 0.05 * hide) * inn, 0);
    r.rightLeg(0, -0.06 * inn);
    r.leftLeg(0.12 * inn, -0.06 * inn);
  }, props(h, t) {
    let p = t % 6.5, hot = p > 3.5 && p < 5.6 ? 1 : 0.75;
    for (let i = -1; i < 2; i += 2) {
        h.head(2.6 * i, 2, 4.15, 2 * hot, 0.9, 0.2, 0, 0xFFFF7E9C, false);
        h.head(2.3 * i, 2, 4.28, 0.25, 0.7, 0.1, 0.4, 0xFFFFC2D0, false);
        h.head(3 * i, 2, 4.28, 0.25, 0.7, 0.1, 0.4, 0xFFFFC2D0, false);
    }
    // A drop of sweat runs down beside the forehead.
    let run = (t * 0.55) % 1;
    h.head(-4.3, 7 - 4 * run, 3, 0.5, 1.5, 1, 0, 0xFF9FE0FF, true);
    h.head(-4.3, 8 - 4 * run, 3, 0.45, 0.8, 0.5, 0, 0xFF9FE0FF, true);
  } },
  DEREDERE: { seconds: 5.4, looping: false, pose(r, t) {
    // You're here! Waves with both arms, hops, and then hugs somebody made of air, round and round.
    let wave = ease(t / 0.25) * (1 - ease((t - 1.9) / 0.3)), hug = snap((t - 2.2) / 0.35) * (1 - ease((t - 4.7) / 0.35)), hop = wave * Math.abs(sin(t * 7.5)), s = sin(t * 15), sway = hug * sin(t * 5);
    r.air = hop > 0.05;
    r.up = 3.2 * hop + 0.4 * hug;
    r.spin = 2 * PI * ease((t - 2.5) / 1.9);
    r.lean = -0.06 * wave + 0.06 * hug;
    r.side = 0.8 * sway;
    r.tilt = 0.07 * sway;
    r.shoulders = 1 * hug;
    r.headX = -0.2 * wave - 0.05 * hug;
    r.headZ = 0.06 * wave * s + 0.24 * hug;
    r.right(-0.1 * wave - 1.3 * hug, -0.72 * hug, (2.5 + 0.32 * s) * wave);
    r.left(-0.1 * wave - 1.42 * hug, 0.72 * hug, (2.5 - 0.32 * s) * wave);
    r.rightLeg(0.5 * hop, 0.04);
    r.leftLeg(0.9 * hop + 0.55 * hug * Math.max(0, sin(t * 2.6)), 0.04);
  }, props(h, t) {
    // Between the arms grows one big heart.
    let inn = snap((t - 2.3) / 0.4) * (1 - ease((t - 4.7) / 0.3)), k = inn * (1 + 0.1 * sin(t * 11)), a = 2 * PI * ease((t - 2.5) / 1.9);
    if (inn < 0.05) return;
    let x = -11 * sin(a), z = 11 * sin(a + PI / 2);
    h.ground(x - 1.35 * k, 20, z, 3.6 * k, 6.2 * k, 2.4 * k, 0.785, 0xFFFF5C9E, true);
    h.ground(x + 1.35 * k, 20, z, 3.6 * k, 6.2 * k, 2.4 * k, -0.785, 0xFFFF5C9E, true);
  } },
  LOVE_LETTER: { seconds: 6, looping: false, pose(r, t) {
    // Hidden behind the back, a deep breath, and out with it: head down, both arms forward. Please take it!
    let hold = ease(t / 0.4) * (1 - ease((t - 1.9) / 0.3)), breath = jab((t - 1.2) / 0.9), give = snap((t - 2.05) / 0.3) * (1 - ease((t - 5.3) / 0.5)), peek = ease((t - 3.7) / 0.3) * (1 - ease((t - 4.6) / 0.3)), s = hold * sin(t * 4), shake = give * sin(t * 34);
    r.side = 0.8 * s;
    r.turn = 0.16 * s;
    r.lean = -0.07 * breath + (0.85 - 0.12 * peek) * give;
    r.shoulders = 1.3 * breath + 0.6 * give;
    r.headX = 0.2 * hold - 0.42 * breath + (0.42 - 0.95 * peek) * give;
    r.headY = -0.2 * s;
    r.headZ = 0.12 * peek;
    r.right(0.62 * hold - (2.3 + 0.02 * shake) * give, 0.45 * hold - 0.3 * give, 0.06 * hold);
    r.left(0.62 * hold - (2.3 - 0.02 * shake) * give, -0.45 * hold + 0.3 * give, 0.06 * hold);
    r.rightLeg(0, 0.03);
    r.leftLeg(0.2 * Math.max(0, s), 0.03);
  }, props(h, t) {
    let k = 1 + 0.12 * sin(t * 9);
    h.right(1.9, -1.8, 0.4, 7.2, 5, 0.6, 0, 0xFFFFF4F8, false);
    h.right(0.55, -1, 0.85, 4.6, 0.4, 0.2, -0.55, 0xFFF2BFD2, false);
    h.right(3.25, -1, 0.85, 4.6, 0.4, 0.2, 0.55, 0xFFF2BFD2, false);
    h.right(1.5, -2.2, 1, 1.1 * k, 1.9 * k, 0.4, 0.785, 0xFFFF3D78, true);
    h.right(2.3, -2.2, 1, 1.1 * k, 1.9 * k, 0.4, -0.785, 0xFFFF3D78, true);
  } },
  CHUUNI: { seconds: 6.6, looping: false, pose(r, t) {
    // One hand over the eye. The sealed arm wakes up, is held down, breaks free: behold!
    let eye = ease(t / 0.45) * (1 - ease((t - 1.9) / 0.3)), hold = ease((t - 2) / 0.3) * (1 - snap((t - 3.7) / 0.2)), free = snap((t - 3.75) / 0.3) * (1 - ease((t - 6) / 0.5)), shake = (hold + 0.25 * free) * sin(t * 46);
    r.turn = 0.4 * eye - 0.3 * free;
    r.lean = -0.1 * eye + 0.42 * hold - 0.16 * free;
    r.side = 0.9 * eye + 0.15 * shake;
    r.up = -1.2 * hold + 1 * free;
    r.shoulders = 1.2 * hold;
    r.headX = 0.12 * eye + 0.3 * hold - 0.22 * free;
    r.headY = -0.35 * eye + 0.3 * free;
    r.headZ = 0.12 * eye;
    r.right(-2.15 * eye - (1.1 + 0.06 * shake) * hold - 2.75 * free, -0.62 * eye - 0.3 * hold, 0.05 + 0.3 * free);
    r.left(-0.2 * eye - 1.12 * hold - 2.15 * free, 0.95 * hold + 0.62 * free, 0.45 * eye);
    r.rightLeg(-0.25 * eye - 0.3 * hold - 0.35 * free, 0.1);
    r.leftLeg(0.25 * eye + 0.3 * hold + 0.35 * free, 0.1);
  }, props(h, t) {
    // A circle of signs opens on the ground; the arm carries its fire.
    let inn = ease((t - 2.1) / 0.8) * (1 - ease((t - 6) / 0.5)), big = 0.6 + 0.4 * snap((t - 3.75) / 0.35), free = snap((t - 3.75) / 0.3) * (1 - ease((t - 6) / 0.4));
    if (t > 1.95) for (let i = 0; i < 3; i++) h.right(0, 2 + 2.6 * i, 0, 4.7, 0.9, 4.7, 0, i == 1 ? 0xFFB44DFF : 0xFFF1ECF5, i == 1);
    if (inn > 0.03) for (let i = 0; i < 24; i++) {
        let a = i * PI / 12 + t * 0.8, far = 17 * inn * big;
        h.ground(sin(a) * far, 0.35, sin(a + PI / 2) * far, 2.6, 0.4, 2.6, 0, i % 2 == 0 ? 0xFF9A35F0 : 0xFF5A1AA8, true);
        if (i % 3 == 0) h.ground(sin(-a) * far * 0.62, 0.35 + 1.4 * free * (1 + sin(t * 6 + i)), sin(-a + PI / 2) * far * 0.62, 1.5, 1.5, 1.5, a, 0xFFE08BFF, true);
    }
    if (free > 0.05) for (let i = 0; i < 6; i++) {
        let a = i * PI / 3 - t * 7, w = (3.4 - 0.3 * i) * free;
        h.right(sin(a) * 1.6, -2 - 2.2 * i, sin(a + PI / 2) * 1.6, w, 2.6, w, a, i % 2 == 0 ? 0xFFB44DFF : 0xFF3B1066, true);
    }
  } },
  OJOU: { seconds: 0, looping: true, pose(r, t) {
    // The noble lady laughs at everybody, then hides behind her fan and looks down on them.
    let inn = ease(t / 0.4), p = t % 6, fan = ease((p - 3.2) / 0.35) * (1 - ease((p - 5.6) / 0.35)), ha = (1 - fan) * inn, bob = ha * Math.abs(sin(t * 9));
    r.up = 0.5 * bob;
    r.side = 1 * inn;
    r.turn = 0.3 * ha - 0.25 * fan * inn;
    r.lean = (-0.22 + 0.05 * bob) * ha - 0.04 * fan;
    r.shoulders = 0.9 * bob;
    r.headX = (-0.3 - 0.07 * bob) * ha - 0.1 * fan * inn;
    r.headY = 0.35 * fan * inn;
    r.headZ = 0.12 * ha + 0.07 * fan * sin(t * 2);
    r.left(-2.12 * ha - 0.5 * fan * inn, 0.42 * ha + 0.95 * fan * inn, 0.16 * ha);
    r.right((-0.55 - 0.8 * fan + 0.05 * fan * sin(t * 12)) * inn, (-0.95 + 0.45 * fan) * inn, 0);
    r.rightLeg(-0.14 * inn, 0.03);
    r.leftLeg(0.1 * inn, 0.05);
  }, props(h, t) {
    let p = t % 6, open = 0.12 + 0.88 * ease((p - 3) / 0.3) * (1 - ease((p - 5.7) / 0.3));
    for (let i = -3; i <= 3; i++) {
        let a = i * 0.4 * open, x = 0 - sin(a) * 4.8, z = 0.6 + sin(a + PI / 2) * 4.8;
        h.right(x, -0.6 + 0.1 * i, z, 2.6, 0.3, 6, 0, i % 2 == 0 ? 0xFFE8447E : 0xFFFFD3E4, false);
        h.right(0 - sin(a) * 7.6, -0.6 + 0.1 * i, 0.6 + sin(a + PI / 2) * 7.4, 2.3, 0.4, 0.9, 0, 0xFFFFD34D, true);
    }
    h.right(0, 0, 0.4, 1, 0.9, 2, 0, 0xFF6B2440, false);
  } },
  MAGICAL: { seconds: 7, looping: false, pose(r, t) {
    // Up goes the wand, three turns inn ribbons of light, and down into the pose everybody knows.
    let call = ease(t / 0.35) * (1 - ease((t - 1.1) / 0.3)), fly = ease((t - 1.1) / 0.6) * (1 - ease((t - 3.9) / 0.4)), pose = snap((t - 4.2) / 0.35), s = sin(t * 2.4);
    r.air = fly > 0.02;
    r.up = 7 * fly + 0.4 * s * fly + 0.8 * jab((t - 4.2) / 0.5);
    r.spin = 6 * PI * ease((t - 1.1) / 3);
    r.lean = -0.1 * call - 0.12 * fly - 0.04 * pose;
    r.side = 1.2 * pose;
    r.tilt = 0.09 * pose;
    r.headX = -0.35 * call - 0.3 * fly;
    r.headZ = 0.2 * pose;
    r.right(-3 * call - 0.3 * fly - 1.62 * pose, -0.1 * pose, 0.05 + 1.5 * fly + 0.3 * pose);
    r.left(-0.15 * call - 0.3 * fly + 0.1 * pose, 0.6 * pose, 0.3 * call + 1.5 * fly + 0.75 * pose);
    r.rightLeg(0.15 * fly, 0.04);
    r.leftLeg(-0.55 * fly + 0.75 * pose, 0.05);
  }, props(h, t) {
    let f = 1 + 0.18 * sin(t * 8), fly = ease((t - 1.1) / 0.5) * (1 - ease((t - 4.1) / 0.4)), star = snap((t - 4.35) / 0.4) * (1 - ease((t - 6.4) / 0.4));
    // The wand, a star on top with little wings.
    h.right(0, -4, 0, 0.9, 9, 0.9, 0, 0xFFFFE3F0, false);
    h.right(0, -9.4, 0, 3.4 * f, 3.4 * f, 1.4, 0, 0xFFFFD84D, true);
    h.right(0, -9.4, 0, 3.4 * f, 3.4 * f, 1.3, 0.785, 0xFFFFF0A8, true);
    for (let i = -1; i < 2; i += 2) h.right(2.6 * i, -8, 0, 2.6, 1.2, 0.5, -0.5 * i, 0xFFFFFFFF, true);
    if (fly > 0.03) for (let i = 0; i < 26; i++) {
        // Two ribbons that climb round the body.
        let a = i * 0.5 - t * 6 + (i % 2) * PI, far = (9 + 1.5 * sin(i * 0.7)) * fly;
        h.ground(sin(a) * far, 6 + i * 1.25, sin(a + PI / 2) * far, 2, 1, 2, 0, i % 2 == 0 ? 0xFFFF8AC4 : 0xFFA9E4FF, true);
    }
    if (star > 0.03) for (let i = 0; i < 40; i++) {
        // Behind the pose a big star of light.
        let k = i / 4 * PI / 5 + 0.15 * t, n = k + PI / 5, u = (i % 4) / 4, one = (i / 4 % 2 == 0 ? 19 : 9) * star * (1 - u), two = (i / 4 % 2 == 0 ? 9 : 19) * star * u;
        h.ground(sin(k) * one + sin(n) * two, 18 + sin(k + PI / 2) * one + sin(n + PI / 2) * two, -9, 2.7 * star, 2.7 * star, 0.8, 0.785 - k, i % 4 == 0 ? 0xFFFFF0A8 : i / 4 % 2 == 0 ? 0xFFFFD84D : 0xFFFF9CCB, true);
    }
  } },
  MOE: { seconds: 5.2, looping: false, pose(r, t) {
    // Heart of hands to the left, to the right, wind up, and kyun!
    let inn = ease(t / 0.3), swing = ease((t - 0.3) / 0.3) * (1 - 2 * ease((t - 1.1) / 0.35) + ease((t - 1.95) / 0.3)), wind = ease((t - 2) / 0.3) * (1 - snap((t - 2.55) / 0.2)), kyun = snap((t - 2.6) / 0.25);
    r.side = 1.5 * swing;
    r.tilt = 0.12 * swing;
    r.turn = 0.3 * swing;
    r.up = 0.8 * Math.abs(swing) - 0.8 * wind + 1.4 * jab((t - 2.6) / 0.45);
    r.lean = -0.12 * wind + 0.14 * kyun;
    r.headX = 0.05 * inn - 0.12 * kyun;
    r.headZ = 0.2 * swing + 0.2 * kyun;
    r.right((-1.35 + 0.25 * wind - 0.2 * kyun) * inn, (-0.55 - 0.12 * wind + 0.06 * kyun) * inn, 0);
    r.left((-1.35 + 0.25 * wind - 0.2 * kyun) * inn, (0.55 + 0.12 * wind - 0.06 * kyun) * inn, 0);
    r.rightLeg(0, 0.02);
    r.leftLeg(0.25 * Math.max(0, -swing) + 0.8 * kyun, 0.02);
  }, props(h, t) {
    // The heart grows inn front of the hands and flies off.
    let grow = ease((t - 0.3) / 1.9), go = Math.max(0, t - 2.6), k = (0.45 + 0.75 * grow + 0.35 * go) * (1 - ease((t - 4.1) / 0.5)), swing = ease((t - 0.3) / 0.3) * (1 - 2 * ease((t - 1.1) / 0.35) + ease((t - 1.95) / 0.3)), z = 13 + 26 * go, x = 4.2 * swing;
    if (t < 0.3 || k < 0.03) return;
    h.ground(x - 1 * k, 19.5, z, 2.7 * k, 4.7 * k, 1.6 * k, 0.785, 0xFFFF5C9E, true);
    h.ground(x + 1 * k, 19.5, z, 2.7 * k, 4.7 * k, 1.6 * k, -0.785, 0xFFFF5C9E, true);
    h.ground(x + 1.4 * k, 20.6 + 0.3 * k, z + 0.9 * k, 0.8 * k, 0.8 * k, 0.3, 0.785, 0xFFFFD9E8, true);
  } },
  SULK: { seconds: 0, looping: true, pose(r, t) {
    // Squats inn the corner under a private rain cloud and draws circles on the floor.
    let inn = ease(t / 0.5), a = t * 3.4, sigh = jab((t % 6 - 4.4) / 1.3);
    r.up = -7.6 * inn;
    r.lean = (0.5 - 0.1 * sigh) * inn;
    r.shoulders = (0.4 + 1.2 * sigh) * inn;
    r.headX = (0.3 - 0.2 * sigh) * inn;
    r.headZ = 0.12 * inn;
    r.right((-1.05 + 0.09 * sin(a)) * inn, (-0.15 + 0.14 * sin(a + PI / 2)) * inn, 0);
    r.left(-1.2 * inn, 0.75 * inn, 0);
    r.rightLeg(-1.35 * inn, 0.12);
    r.leftLeg(-1.35 * inn, 0.12);
  }, props(h, t) {
    let inn = ease((t - 0.4) / 0.7), s = 0.6 * sin(t * 1.3);
    if (inn < 0.03) return;
    h.ground(s, 29, 5, 12 * inn, 3.4 * inn, 7 * inn, 0, 0xFF6C7386, false);
    h.ground(s - 2, 31, 5, 6.5 * inn, 3 * inn, 5.4 * inn, 0, 0xFF7E869B, false);
    h.ground(s + 2.8, 30.6, 4.6, 4.4 * inn, 2.4 * inn, 4.6 * inn, 0, 0xFF737B90, false);
    for (let i = 0; i < 12; i++) {
        let fall = (t * 1.5 + i * 0.37) % 1;
        h.ground(s - 4.6 + (i * 3.7) % 9.4, 27 - 26 * fall, 2.6 + (i * 2.3) % 5, 0.35, 1.7, 0.35, 0, 0xFF7FC4FF, true);
    }
  } },
  IDOL_FAN: { seconds: 0, looping: true, pose(r, t) {
    // First row, a light stick inn each hand: over the head, round the sides, and forward on the beat.
    let inn = ease(t / 0.3), p = t % 5.6, a = t * 9, s = sin(a), up = 1 - ease((p - 2.6) / 0.25) + ease((p - 5.35) / 0.25), wheel = 1 - up, bounce = Math.abs(sin(a / 2));
    r.up = 1 * bounce * inn;
    r.lean = (-0.05 * up + 0.2 * wheel) * inn;
    r.turn = 0.35 * wheel * s * inn;
    r.side = 0.9 * up * s * inn;
    r.tilt = 0.07 * up * s * inn;
    r.headX = -0.16 * inn;
    r.headZ = 0.1 * up * s * inn;
    r.right((-0.1 * up - (1.5 + 0.95 * s) * wheel) * inn, -0.3 * wheel * inn, (2.72 + 0.34 * s) * up * inn + 0.1);
    r.left((-0.1 * up - (1.5 - 0.95 * s) * wheel) * inn, 0.3 * wheel * inn, (2.72 - 0.34 * s) * up * inn + 0.1);
    r.legs(-0.14 * bounce * wheel, 0.14 * bounce * wheel, 0.12);
  }, props(h, t) {
    let pink = t % 2.8 < 1.4;
    let a = pink ? 0xFFFF5CA8 : 0xFF59D8FF, b = pink ? 0xFF59D8FF : 0xFFFF5CA8;
    h.right(0, 0.2, 0, 1.3, 3.4, 1.3, 0, 0xFFF4F1F6, false);
    h.right(0, -5.4, 0, 1.5, 8, 1.5, 0, a, true);
    h.right(0, -5.4, 0, 0.8, 8.4, 0.8, 0, 0xFFFFFFFF, true);
    h.left(0, 0.2, 0, 1.3, 3.4, 1.3, 0, 0xFFF4F1F6, false);
    h.left(0, -5.4, 0, 1.5, 8, 1.5, 0, b, true);
    h.left(0, -5.4, 0, 0.8, 8.4, 0.8, 0, 0xFFFFFFFF, true);
  } },
  SENPAI: { seconds: 0, looping: true, pose(r, t) {
    // Behind the cherry tree. A look round the trunk, seen? Back again, heart beating.
    let inn = ease(t / 0.4), p = t % 5.4, peek = ease((p - 0.7) / 0.5) * (1 - snap((p - 3.3) / 0.18)), wow = peek * ease((p - 1.7) / 0.3), beat = jab((t * 2.2) % 1) * (1 - peek);
    r.side = (-1.5 + 7.5 * peek) * inn;
    r.tilt = 0.26 * peek * inn;
    r.lean = 0.1 * inn;
    r.shoulders = (0.6 + 0.6 * beat) * inn;
    r.headX = (0.12 * (1 - peek) - 0.05 * wow) * inn;
    r.headZ = (0.14 * peek + 0.05 * wow * sin(t * 6)) * inn;
    r.right((-1.45 - 0.1 * peek) * inn, (0.1 - 0.1 * peek) * inn, 0);
    r.left((-1.5 - 0.62 * wow + 0.1 * beat) * inn, (0.15 + 0.4 * wow + 0.35 * (1 - peek)) * inn, 0);
    r.rightLeg(0, 0.04);
    r.leftLeg(0.1 * peek, 0.04);
  }, props(h, t) {
    let inn = snap(t / 0.45);
    h.ground(1.5, 17 * inn, 9, 4.6, 34 * inn, 3.6, 0, 0xFF6B3C50, false);
    for (let i = 0; i < 4; i++) h.ground(0.3 + 0.8 * i, (6 + 6.5 * i) * inn, 10.85, 1.5, 0.6, 0.2, 0, 0xFF3F2230, false);
    h.ground(2, 37.5 * inn, 9, 15 * inn, 5 * inn, 10 * inn, 0, 0xFFFFB3D4, false);
    h.ground(0, 41 * inn, 8.5, 8.5 * inn, 3.4 * inn, 7 * inn, 0, 0xFFFFC7DF, false);
    h.ground(7, 36.4 * inn, 10.5, 6.5 * inn, 3.6 * inn, 6.5 * inn, 0, 0xFFFF9CC6, false);
    for (let i = -1; i < 2; i += 2) h.head(2.6 * i, 2, 4.15, 1.7, 0.8, 0.2, 0, 0xFFFF7E9C, false);
  } },
  MINE: { seconds: 6, looping: false, pose(r, t) {
    // Four swings at the ore, the block gives way, and the find goes up into the air.
    let inn = ease(t / 0.3), work = inn * (1 - ease((t - 2.5) / 0.25)), p = t % 0.62, hit = ease(p / 0.36) - snap((p - 0.38) / 0.14), low = ease((t - 2.7) / 0.35) * (1 - ease((t - 3.3) / 0.3)), win = snap((t - 3.3) / 0.4), hop = win * Math.abs(sin(t * 6.5));
    r.lean = (0.34 - 0.3 * hit) * work + 0.95 * low - 0.12 * win;
    r.turn = -0.3 * hit * work;
    r.up = 2.2 * hop;
    r.headX = -0.1 * work - 0.3 * low - 0.35 * win;
    r.right((-1.05 - 1.5 * hit) * work - 1.1 * low - 2.95 * win, -0.22 * work, 0.05 + 0.1 * win);
    r.left((-1 - 1.35 * hit) * work - 1.1 * low - 2.95 * win, 0.45 * work, 0.05 + 0.1 * win);
    r.rightLeg(0.3 * work + 0.3 * hop, 0.06);
    r.leftLeg(-0.3 * work, 0.06);
  }, props(h, t) {
    let k = 1 - ease((t - 2.52) / 0.16), s = t < 2.5 ? Math.max(0, sin((t % 0.62 - 0.5) * 26)) * (t % 0.62 > 0.5 ? 0.5 : 0) : 0;
    if (k > 0.02) {
        h.ground(0, 5 * k, 16 + s, 10 * k, 10 * k, 10 * k, 0, 0xFF7D7F86, false);
        for (let i = 0; i < 12; i++) h.ground((-3.2 + 3.2 * (i % 3)) * k, (i % 6 < 3 ? 7.4 : 2.8) * k + (i % 2 == 0 ? 0.6 : 0), 16 + s + (i < 6 ? -5.1 : 5.1) * k, 1.9 * k, 1.6 * k, 0.4, 0, i % 2 == 0 ? 0xFF58E6E0 : 0xFF9BFAF4, true);
        for (let i = 0; i < 3; i++) h.ground((-2 + 3 * i) * k, 10.1 * k, (14 + 1.8 * i) + s, 1.8 * k, 0.3, 1.7 * k, 0, 0xFF58E6E0, true);
    }
    if (t < 2.75) {
        h.right(0, 0, 3, 1, 1, 12, 0, 0xFF6B4A2A, false);
        h.right(0, 0, 9.2, 1.3, 5, 1.4, 0, 0xFF4FE0DA, false);
        h.right(0, -3.3, 8.5, 1.2, 2.2, 1.3, 0, 0xFF9BFAF4, false);
        h.right(0, 3.3, 8.5, 1.2, 2.2, 1.3, 0, 0xFF35B9B5, false);
    }
    let up = ease((t - 3.1) / 0.45), y = lerp(1.6, 36.5, up) + (t > 3.5 ? 2.2 * Math.abs(sin(t * 6.5)) : 0);
    if (t > 2.6) {
        h.ground(0, y, lerp(15, 1, up), 3.6, 3.6, 1.6, 0.785, 0xFF58E6E0, true);
        h.ground(0, y + 0.5, lerp(15, 1, up) + 0.5, 1.9, 1.9, 1.2, 0.785, 0xFFD6FFFC, true);
    }
  } },
  GAMER: { seconds: 0, looping: true, pose(r, t) {
    // Deep inn the match, closer and closer to the screen, lost, and the keyboard pays for it.
    let inn = ease(t / 0.45), p = t % 7.5, near = ease((p - 1.5) / 1.6) * (1 - ease((p - 4) / 0.2)), mad = ease((p - 4) / 0.2) * (1 - ease((p - 6.1) / 0.3)), slam = Math.abs(sin((p - 4) * 9)) * mad, sad = ease((p - 6.1) / 0.3) * (1 - ease((p - 7.1) / 0.35)), type = (1 - mad - sad) * inn;
    r.up = (-3.6 + 1.4 * slam) * inn;
    r.lean = (0.08 + 0.24 * near + 0.3 * mad * (1 - slam) - 0.15 * slam + 0.5 * sad) * inn;
    r.headX = (-0.06 - 0.12 * near - 0.25 * slam + 0.5 * sad) * inn;
    r.headY = 0.09 * sin(t * 3.3) * type;
    r.headZ = 0.08 * sin(t * 1.9) * type;
    r.right((-1.1 + 0.05 * sin(t * 23) * (1 - mad)) * inn - 1.45 * slam - 0.5 * sad, (-0.12 + 0.08 * sin(t * 5) * (1 - mad) - 0.25 * sad) * inn, 0.05);
    r.left((-1.1 + 0.06 * sin(t * 27 + 1) * (1 - mad)) * inn - 1.45 * slam - 0.5 * sad, (0.15 + 0.25 * sad) * inn, 0.05);
    r.rightLeg((-1.45 - 0.1 * slam) * inn, 0.12);
    r.leftLeg((-1.45 + 0.07 * Math.abs(sin(t * 11)) * type) * inn, 0.12);
  }, props(h, t) {
    let p = t % 7.5, y = -14 * (1 - ease(t / 0.4)), mad = ease((p - 4) / 0.1) * (1 - ease((p - 6.1) / 0.3)), jump = Math.abs(sin((p - 4) * 9 + 1.2)) * mad;
    let lost = p > 3.9 && p < 7;
    h.ground(0, 11.6 + y, 15, 22, 1, 9, 0, 0xFF2A2433, false);
    for (let i = 0; i < 4; i++) h.ground(i % 2 == 0 ? -10 : 10, 5.5 + y, i < 2 ? 11.5 : 18.5, 1, 11, 1, 0, 0xFFFF5CA8, false);
    h.ground(0, 12.6 + y, 17.5, 2, 1.6, 1.4, 0, 0xFF17141D, false);
    h.ground(0, 16 + y + 0.5 * jump, 17.5, 11.4, 6, 1, 0, 0xFF17141D, false);
    h.ground(0, 16 + y + 0.5 * jump, 16.9, 10.4, 5, 0.3, 0, lost ? 0xFFE23A4E : 0xFF6FC8FF, true);
    h.ground(0, 16 + y + 0.5 * jump, 18.1, 2, 2, 0.3, 0.785, 0xFFFF8CC6, true);
    if (!lost) {
        h.ground(3 * sin(t * 2.3), 16 + y, 16.7, 1.3, 2, 0.3, 0, 0xFFFFE27A, true);
        h.ground(-3.4 * sin(t * 1.7), 14.4 + y, 16.7, 2, 0.8, 0.3, 0, 0xFF3FB56A, true);
    }
    h.ground(0, 12.5 + y + 2.4 * jump, 12.4, 9, 0.8, 3, 0.18 * jump, 0xFF3A3346, false);
    for (let i = 0; i < 4; i++) h.ground(-3 + 2 * i, 13 + y + 2.4 * jump, 12.4, 1.5, 0.4, 2.2, 0.18 * jump, i % 2 == 0 ? 0xFFFF8CC6 : 0xFF8CE0FF, true);
    h.ground(0, 5.6 + y, 0, 8, 1.4, 7.6, 0, 0xFF2A2433, false);
    h.ground(0, 13 + y, -4.4, 8, 15, 1.4, 0, 0xFF2A2433, false);
    h.ground(0, 13 + y, -5.2, 3, 15.2, 0.5, 0, 0xFFFF5CA8, false);
    h.ground(0, 2.6 + y, 0, 1.6, 5, 1.6, 0, 0xFF8C8F99, false);
    for (let i = -1; i < 2; i += 2) h.head(4.5 * i, 4, 0, 1.4, 3.6, 3.2, 0, 0xFFFF5CA8, false);
    h.head(0, 8.6, 0, 9.6, 0.9, 1.6, 0, 0xFF17141D, false);
    h.head(3.4, 1, 3.6, 0.7, 0.7, 3, 0, 0xFF17141D, false);
  } },
  CAMPFIRE: { seconds: 0, looping: true, pose(r, t) {
    // On a log by the fire, turning a marshmallow; it catches fire and gets blown out.
    let inn = ease(t / 0.5), p = t % 9, burn = ease((p - 5) / 0.25) * (1 - ease((p - 7.2) / 0.4)), s = sin(t * 1.6);
    r.up = -6 * inn;
    r.lean = (0.16 - 0.1 * burn) * inn;
    r.side = 0.4 * s * inn;
    r.headX = (0.12 - 0.05 * burn) * inn;
    r.headY = (-0.1 * burn + 0.22 * sin(t * 0.7) * (1 - burn)) * inn;
    r.headZ = 0.07 * s * inn;
    r.right((-1.15 + 0.05 * s - 0.55 * burn) * inn, (-0.1 - 0.28 * burn) * inn, 0.03);
    r.left((-0.85 - 0.12 * sin(t * 1.1)) * inn, 0.3 * inn, 0.05);
    r.rightLeg(-1.25 * inn, 0.14);
    r.leftLeg(-1.05 * inn, 0.14);
  }, props(h, t) {
    let p = t % 9, inn = ease(t / 0.4), a = 0.5 + 0.5 * sin(t * 13), b = 0.5 + 0.5 * sin(t * 17 + 2);
    let fire = p > 4.9 && p < 6.6;
    h.ground(0, 2.6 * inn, -1, 15, 5.2 * inn, 5.2, 0, 0xFF6B4A2E, false);
    for (let i = -1; i < 2; i += 2) h.ground(7.6 * i, 2.6 * inn, -1, 0.5, 3.8 * inn, 3.8, 0, 0xFFD2A56A, false);
    for (let i = 0; i < 4; i++) h.ground(i < 2 ? (i == 0 ? -2 : 2) : 0, i < 2 ? 1 : 2.4, 21 + (i < 2 ? 0 : i == 2 ? -2 : 2), i < 2 ? 1.8 : 9, 1.8, i < 2 ? 9 : 1.8, 0, 0xFF4A3020, false);
    h.ground(0, (4.2 + 0.6 * a) * inn, 21, 4.6, (3 + 1.2 * a) * inn, 4.6, 0, 0xFFFF6A1E, true);
    for (let i = -1; i < 2; i += 2) h.ground(1.7 * i, (5.4 + (i < 0 ? a : b)) * inn, 21 - i, 1.7, (3 + 2 * (i < 0 ? a : b)) * inn, 1.7, 0, 0xFFFF8A2A, true);
    h.ground(0.6 * a, (6.4 + b) * inn, 21, 2.5, (5 + 2 * b) * inn, 2.5, 0, 0xFFFFA52A, true);
    h.ground(-0.6 * b, (7.4 + 1.5 * a) * inn, 21, 1.5, (5 + 2 * a) * inn, 1.5, 0, 0xFFFFE27A, true);
    h.right(0, -4, 0.3, 0.5, 11, 0.5, 0, 0xFF8A5F38, false);
    h.right(0, -10, 0.3, 2, 2.4, 2, t * (fire ? 0 : 1.5), p > 4.6 ? 0xFF8A5A3A : p > 2.6 ? 0xFFE8BE86 : 0xFFFFF8F0, false);
    if (fire) h.right(0, -10.2, 1.4, 2.6, 2.6, 2 + 1.6 * a, 0, 0xFFFF8A2A, true);
  } },
  DJ: { seconds: 0, looping: true, pose(r, t) {
    // One ear on the headphones, a hand on the record, and then the drop.
    let inn = ease(t / 0.35), p = t % 7, a = t * 8, beat = Math.abs(sin(a / 2)), drop = ease((p - 3.5) / 0.2) * (1 - ease((p - 6.6) / 0.35)), mix = 1 - drop;
    r.up = 1.8 * beat * drop * inn;
    r.side = 0.9 * sin(a / 2) * inn;
    r.lean = (0.14 * mix + 0.08 * beat) * inn;
    r.turn = 0.12 * sin(a / 2) * inn;
    r.headX = (0.2 * mix + 0.2 * beat - 0.2 * drop) * inn;
    r.headZ = (0.2 * mix) * inn;
    r.right((-1.05 * mix + 0.06 * sin(t * 16) * mix - (2.6 + 0.45 * beat) * drop) * inn, (-0.2 * mix + 0.3 * sin(t * 16) * mix) * inn, 0.45 * drop);
    r.left((-2.5 * mix - 1.05 * drop) * inn, (0.3 * mix + 0.15 * drop) * inn, 0.3 * mix * inn);
    r.legs(0.2 * beat * drop, -0.1 * beat * drop, 0.1);
  }, props(h, t) {
    let y = -16 * (1 - ease(t / 0.4)), beat = Math.abs(sin(t * 4));
    h.ground(0, 7 + y, 13, 24, 14, 8, 0, 0xFF221B2B, false);
    h.ground(0, 7 + y, 17.1, 5 + beat, 5 + beat, 0.4, 0.785, 0xFFFF5CA8, true);
    for (let i = 0; i < 8; i++) h.ground(-10.5 + 3 * i, 1.6 + y + 1.4 * Math.abs(sin(t * 7 + i * 1.3)), 17.1, 1.8, 1 + 2.8 * Math.abs(sin(t * 7 + i * 1.3)), 0.4, 0, i % 2 == 0 ? 0xFF8CE0FF : 0xFFFF9CD0, true);
    for (let i = -1; i < 2; i += 2) {
        h.ground(6.6 * i, 14.4 + y, 13, 7, 0.8, 7, 0, 0xFF0E0B13, false);
        h.ground(6.6 * i, 14.9 + y, 13, 2.2, 0.4, 2.2, 0, i < 0 ? 0xFFFF5CA8 : 0xFF59D8FF, true);
        h.ground(6.6 * i + 2.3 * sin(t * 5), 14.9 + y, 13 + 2.3 * sin(t * 5 + PI / 2), 0.9, 0.3, 0.9, 0, 0xFFFFFFFF, true);
        h.head(4.6 * i, 4, 0, 1.5, 4, 3.6, 0, 0xFF59D8FF, false);
    }
    for (let i = 0; i < 3; i++) h.ground(-1.4 + 1.4 * i, 14.5 + y, 11.6 + 1.4 * (1 + sin(t * 2 + i * 2)), 0.8, 0.9, 0.8, 0, 0xFFFFE27A, true);
    h.head(0, 8.6, 0, 9.8, 0.9, 1.6, 0, 0xFF17141D, false);
  } },
  RAMEN: { seconds: 0, looping: true, pose(r, t) {
    // Dip, lift, slurp; and now and then the whole soup from the bowl.
    let inn = ease(t / 0.35), q = t % 8, drink = ease((q - 5.8) / 0.35) * (1 - ease((q - 7.3) / 0.4)), p = q % 1.9, eat = ease((p - 0.45) / 0.35) * (1 - ease((p - 1.45) / 0.35)) * (1 - drink), slurp = eat * sin(t * 24);
    r.freeLegs = true;
    r.lean = (0.14 + 0.07 * eat - 0.28 * drink) * inn;
    r.headX = (0.22 - 0.06 * eat - 0.5 * drink + 0.015 * slurp) * inn;
    r.headZ = 0.05 * sin(t * 1.3) * inn;
    r.left((-1.2 - 0.72 * drink) * inn, (0.5 + 0.06 * drink) * inn, 0);
    r.right((-1.3 - 0.62 * eat - 0.5 * drink) * inn, (-0.5 + 0.04 * eat) * inn, 0);
  }, props(h, t) {
    let q = t % 8, p = q % 1.9, eat = ease((p - 0.45) / 0.35) * (1 - ease((p - 1.45) / 0.3)), full = q > 5.7 && q < 7.9 ? 0 : 1, long1 = 3.4 * (1 - ease((p - 0.9) / 0.55));
    h.left(0, 0.6, 2, 4, 4, 1, 0, 0xFFB3203C, false);
    h.left(0, 0.6, 3.4, 6.4, 6.4, 2.4, 0, 0xFFE8344A, false);
    h.left(0, 0.6, 4.7, 6.8, 6.8, 0.5, 0, 0xFFFFF3E4, false);
    h.left(0, 0.6, 4.9, 5.6, 5.6, 0.5, 0, 0xFFD98A3A, false);
    if (full > 0.5) {
        for (let i = 0; i < 4; i++) h.left(-1.8 + 1.2 * i, 0.3, 5.2 + 0.2 * (i % 2), 0.7, 4.2, 0.5, 0.25 * (i - 1.5), 0xFFFFE08A, false);
        h.left(1.4, 1.8, 5.5, 2, 1.6, 0.6, 0, 0xFFFFFFFF, false);
        h.left(1.4, 1.8, 5.8, 0.9, 0.8, 0.3, 0, 0xFFFFA52A, false);
        h.left(-2, 2.4, 6, 1.8, 0.4, 2.6, 0, 0xFF24452E, false);
    }
    h.right(0.4, -2.6, 1.2, 0.45, 8.4, 0.45, 0.04, 0xFF7A3A20, false);
    h.right(-0.5, -2.6, 1.2, 0.45, 8.4, 0.45, -0.04, 0xFF7A3A20, false);
    if (full > 0.5 && eat > 0.15 && long1 > 0.2) for (let i = 0; i < 3; i++) h.right(-0.7 + 0.7 * i, -6.2, 0.8 - long1 / 2, 0.5, 0.6, long1, 0, 0xFFFFE08A, false);
  } },
  BUBBLE_TEA: { seconds: 0, looping: true, pose(r, t) {
    // A shake, a long sip through the thick straw, and pure happiness.
    let inn = ease(t / 0.35), p = t % 5.6, shake = ease((p - 0.1) / 0.2) * (1 - ease((p - 1) / 0.2)), sip = ease((p - 1.4) / 0.4) * (1 - ease((p - 3.3) / 0.35)), joy = ease((p - 3.6) / 0.3) * (1 - ease((p - 5.1) / 0.4));
    r.freeLegs = true;
    r.up = 0.8 * joy * Math.abs(sin(t * 7));
    r.side = 0.6 * joy * sin(t * 7);
    r.lean = (0.05 + 0.06 * sip - 0.07 * joy) * inn;
    r.shoulders = (0.6 * sip + 0.9 * joy) * inn;
    r.headX = (0.16 * sip - 0.12 * joy) * inn;
    r.headZ = (0.16 * joy * sin(t * 3.5)) * inn;
    r.right((-1.25 - 0.42 * sip + 0.16 * shake * sin(t * 30)) * inn, (-0.42 - 0.14 * sip) * inn, 0.02);
    r.left((-1.2 * Math.max(shake, sip) - 2.05 * joy) * inn, (0.5 * Math.max(shake, sip) + 0.72 * joy) * inn, 0.06 + 0.12 * joy);
  }, props(h, t) {
    let p = t % 5.6, sip = ease((p - 1.4) / 0.4) * (1 - ease((p - 3.3) / 0.35));
    h.right(0, 0.4, 2.6, 3.9, 3.9, 5.6, 0, 0xFFD9A878, false);
    h.right(0, 0.4, 4.6, 4.1, 4.1, 2, 0, 0xFFF0CFA6, false);
    h.right(0, 0.4, 5.7, 4.5, 4.5, 0.5, 0, 0xFFFF9CCB, false);
    for (let i = 0; i < 8; i++) h.right(i < 4 ? -1.4 + 0.95 * i : (i % 2 == 0 ? -2 : 2), i < 4 ? (i % 2 == 0 ? 2.45 : 2.45) : (i < 6 ? -0.8 : 1.2), 0.5 + 0.9 * (i % 2) + 0.3 * sin(t * 4 + i), 0.9, 0.5, 0.9, 0, 0xFF2A1620, false);
    h.right(0.3, 0.6, 8, 1, 1, 5, 0, 0xFFFF5CA8, false);
    if (sip > 0.5) h.right(0.3, 0.1, 6.6 + 3 * (t * 2.2 % 1), 0.8, 0.2, 0.8, 0, 0xFF2A1620, false);
    h.right(0, -1.7, 3, 2.2, 0.3, 2.2, 0.785, 0xFFFFFFFF, false);
  } },
  BALLOONS: { seconds: 7, looping: false, pose(r, t) {
    // The balloons carry it away; one pops, then the next, and it lands on its bottom.
    let hold = ease(t / 0.4), rise = ease((t - 0.5) / 1.9), k = Math.max(0, t - 4.3), fall = Math.min(1, k * k * 5.2), down = ease((t - 4.66) / 0.12) * (1 - ease((t - 5.8) / 0.6)), fly = rise * (1 - fall), bump = t > 4.74 && t < 5.3 ? Math.abs(sin((t - 4.74) * 11.2)) * (5.3 - t) : 0, s = sin(t * 2.6), kick = fly * sin(t * 9) * (t > 3.3 ? 1 : 0.35);
    r.air = true;
    r.up = (8 + 1.1 * s) * fly - 10 * down + 3 * bump;
    r.side = 1.6 * s * fly;
    r.tilt = 0.1 * s * fly;
    r.lean = -0.25 * down;
    r.headX = -0.4 * hold * (1 - fall) - 0.1 * down;
    r.headY = 0.5 * sin(t * 9) * down * (1 - ease((t - 5.4) / 0.3));
    r.right((-2.98 * (1 - fall) + 0.8 * down) * hold, 0, 0.05 + 0.2 * down);
    r.left(0.8 * down - 0.3 * fly, 0, (0.5 + 0.55 * (t > 3.3 ? Math.abs(sin(t * 9)) : 0.1 * s)) * fly + 0.2 * down);
    r.rightLeg(0.45 * kick - 1.5 * down, 0.08 + 0.1 * down);
    r.leftLeg(-0.45 * kick - 1.5 * down, 0.08 + 0.1 * down);
  }, props(h, t) {
    if (t > 4.3) return;
    let w = 0.5 * sin(t * 2.2), inn = ease(t / 0.4);
    for (let i = 0; i < 3; i++) {
        if (i == 1 && t > 3.3 || i == 2 && t > 3.9) continue;
        let x = (i == 0 ? 0 : i == 1 ? -5 : 5) + w, y = (i == 0 ? -15.5 : -11) * inn, z = i == 0 ? 0 : i == 1 ? 1.5 : -1.5;
        let c = i == 0 ? 0xFFFF5CA8 : i == 1 ? 0xFF59D8FF : 0xFFFFD34D;
        h.right(x / 2, y / 2, z / 2, 0.25, 0 - y, 0.25, i == 0 ? 0 : i == 1 ? -0.3 : 0.3, 0xFFF4F1F6, false);
        h.right(x, y, z, 5.4 * inn, 6.4 * inn, 5.4 * inn, 0, c, false);
        h.right(x, y, z, 6.2 * inn, 4.6 * inn, 4.6 * inn, 0, c, false);
        h.right(x, y, z, 4.6 * inn, 4.6 * inn, 6.2 * inn, 0, c, false);
        h.right(x, y + 3.7 * inn, z, 1.3, 1, 1.3, 0, c, false);
        h.right(x + 1.5, y - 1.6, z + 3, 1.2, 1.5, 0.4, 0, 0xFFFFFFFF, false);
    }
  } },
  TNT: { seconds: 6.4, looping: false, pose(r, t) {
    // What a nice red box. Why is it blinking? Too late.
    let inn = ease(t / 0.35), panic = ease((t - 1.7) / 0.2) * (1 - ease((t - 3) / 0.05)), bang = ease((t - 3) / 0.06), blow = bang * (1 - ease((t - 3.25) / 0.5)), cough = jab((t - 4.3) / 0.35) + jab((t - 4.75) / 0.35), hold = inn * (1 - bang), s = sin(t * 30);
    r.up = 2.6 * jab((t - 3) / 0.45);
    r.lean = 0.06 * hold - 0.42 * blow + 0.35 * cough;
    r.turn = 0.2 * panic * sin(t * 11);
    r.shoulders = 1.2 * panic;
    r.headX = 0.3 * hold * (1 - panic) + 0.1 * panic - 0.4 * blow + 0.2 * cough;
    r.headY = 0.75 * panic * sin(t * 13);
    r.headZ = 0.14 * hold * (1 - panic) * sin(t * 2);
    r.right((-1.28 + 0.07 * panic * s) * hold - 1 * blow - 1.95 * cough, -0.32 * hold - 0.5 * cough, 0.1 * hold + 1.15 * bang * (1 - ease((t - 4.1) / 0.25)));
    r.left((-1.28 - 0.07 * panic * s) * hold - 1 * blow, 0.32 * hold, 0.1 * hold + 1.15 * bang * (1 - ease((t - 4.1) / 0.25)));
    r.legs(0.4 * panic * sin(t * 22) - 0.3 * blow, -0.4 * panic * sin(t * 22) + 0.2 * blow, 0.05 + 0.12 * bang);
  }, props(h, t) {
    if (t < 3.02) {
        let fast = t < 1.5 ? 0 : t < 2.4 ? 6 : 14, puff = t > 2.7 ? 1 + 0.9 * (t - 2.7) : 1;
        let white = fast > 0 && sin(t * fast * 2) > 0;
        let x = 3.6;
        h.right(x, 0, 1, 7.4 * puff, 7.4 * puff, 7.4 * puff, 0, white ? 0xFFFFFFFF : 0xFFE0402E, white);
        h.right(x, 0, 1, 7.6 * puff, 7.6 * puff, 2.4 * puff, 0, 0xFFF4F1F6, white);
        if (!white) for (let i = 0; i < 3; i++) h.right(x - 2.1 + 2.1 * i, -3.9 * puff, 1, i == 1 ? 1.5 : 1.3, 0.2, 1.4, 0, 0xFF1D181C, false);
        h.right(x, 0, 5.4 * puff, 0.5, 0.5, 1.6, 0, 0xFF3A2A24, false);
        if (t > 1.5) h.right(x, 0, 6.5 * puff, 1.2, 1.2, 1.2, t * 9, 0xFFFFD34D, true);
        return;
    }
    // Black from top to bottom, only the eyes look out.
    let gone = 1 - ease((t - 5.2) / 0.5);
    if (gone < 0.05) return;
    h.head(0, 4, 0, 8.9 * gone, 8.9 * gone, 8.9 * gone, 0, 0xFF201C22, false);
    let shut = t > 3.9 && t < 4 || t > 4.15 && t < 4.25;
    for (let i = -1; i < 2; i += 2) {
        h.head(2 * i * gone, 3.6, 4.5 * gone, 1.9 * gone, shut ? 0.3 : 1.7 * gone, 0.3, 0, 0xFFFFFFFF, true);
        if (!shut) h.head(1.6 * i * gone, 3.6, 4.7 * gone, 0.8 * gone, 1 * gone, 0.2, 0, 0xFF1D181C, false);
        h.head(3 * i * gone, 9.4 * gone, 0, 1, 2.6 * gone, 1, -0.4 * i, 0xFF201C22, false);
    }
    h.head(0, 9.8 * gone, 1, 1, 3 * gone, 1, 0.2, 0xFF201C22, false);
  } },
  FROZEN: { seconds: 6.4, looping: false, pose(r, t) {
    // Cold, colder, a block of ice. Only the head still moves, until it breaks.
    let inn = ease(t / 0.3), ice = ease((t - 1.3) / 0.5), free = snap((t - 4.5) / 0.3) * (1 - ease((t - 5.1) / 0.3)), cold = inn * (1 - ease((t - 1.5) / 0.3)) + ease((t - 5.1) / 0.3) * 0.6, still = ice * (1 - ease((t - 4.45) / 0.1)), push = still * ease((t - 3.3) / 0.5), s = sin(t * 42);
    r.side = 0.16 * s * cold + 0.5 * push * sin(t * 24);
    r.up = 2.4 * free;
    r.lean = 0.16 * cold - 0.16 * free;
    r.shoulders = 1.2 * cold + 0.8 * still;
    r.headX = 0.12 * cold - 0.2 * push - 0.3 * free;
    r.headY = 0.06 * s * cold + 0.6 * sin((t - 1.8) * 3.2) * still * (1 - push);
    r.headZ = 0.14 * push * sin(t * 24);
    r.right(-1.2 * cold - 0.42 * still, (-0.75 + 0.05 * s) * cold - 0.5 * still, 0.05 + 2.2 * free);
    r.left(-1.2 * cold - 0.42 * still, (0.75 + 0.05 * s) * cold + 0.5 * still, 0.05 + 2.2 * free);
    r.legs(0.05 * s * cold, -0.05 * s * cold, 0.02 + 0.25 * free);
  }, props(h, t) {
    let k = snap((t - 1.3) / 0.5);
    if (t > 1.3 && t < 4.5) {
        let x = t > 3.3 ? 0.5 * sin(t * 24) : 0;
        h.ground(x, 10.6 * k, 0, 18, 21.2 * k, 13, 0, 0xFF9FD8F7, false);
        h.ground(x, 9 * k, 0, 18.4, 12 * k, 13.4, 0, 0xFF86C8EF, false);
        h.ground(x - 5, 14 * k, 6.7, 1.2, 9 * k, 0.3, 0.5, 0xFFE2F6FF, true);
        h.ground(x - 2.6, 13 * k, 6.7, 0.7, 5 * k, 0.3, 0.5, 0xFFE2F6FF, true);
        for (let i = 0; i < 4; i++) h.ground(x + (i % 2 == 0 ? -7 : 7), 21.6 * k, i < 2 ? 4.4 : -4.4, 2.6, 1.4 + 0.8 * (i % 3), 2.6, 0, 0xFFF4FBFF, false);
        if (t > 3.6) { h.ground(x + 2.6, 15, 6.8, 0.5, 7, 0.3, -0.6, 0xFF3F7FA8, false); h.ground(x + 4, 10.6, 6.8, 0.5, 5, 0.3, 0.7, 0xFF3F7FA8, false); }
        if (t > 4) { h.ground(x - 1, 8, 6.8, 0.5, 7, 0.3, -0.8, 0xFF3F7FA8, false); h.ground(x - 3, 5, 6.8, 0.5, 6, 0.3, 0.5, 0xFF3F7FA8, false); }
    }
    if (t > 1.3 && t < 5.3) {
        h.head(0, 8.3, 0, 8.8, 1, 8.8, 0, 0xFFF4FBFF, false);
        h.head(0.1, 2.2, 4.5, 0.8, 1.9, 0.7, 0, 0xFFBFE8FF, false);
    }
    let f = t - 4.5;
    if (f > 0 && f < 0.75) for (let i = 0; i < 10; i++) {
        let a = i * 0.63, far = 7 + 34 * f;
        h.ground(far * sin(a), Math.max(1, 5 + (i % 4) * 4 + 26 * f - 75 * f * f), far * sin(a + PI / 2), 3.4 - i % 3, 3.4 - i % 3, 3, a + f * 8, i % 2 == 0 ? 0xFF9FD8F7 : 0xFFE2F6FF, false);
    }
  } },
  GRAVE: { seconds: 0, looping: true, pose(r, t) {
    // Hand on the heart, down it goes, a stone comes up, and a last flower.
    let inn = ease(t / 0.3), k = Math.max(0, Math.min(1, (t - 1) / 0.55)), fall = k * k, wilt = ease((t - 2.5) / 0.5), twitch = jab((t % 5 - 3.9) / 0.5) * wilt;
    r.air = true;
    r.up = -8.2 * fall;
    r.side = 0.9 * sin(t * 6) * inn * (1 - fall);
    r.lean = -0.14 * inn * (1 - fall) - 1.5 * fall;
    r.headX = -0.35 * inn * (1 - fall) - 0.1 * fall;
    r.headZ = 0.14 * sin(t * 6) * inn * (1 - fall);
    r.right((-1.15 * (1 - fall) - 0.95 * fall) * inn, (-0.75 * (1 - fall) - 0.55 * fall) * inn, 0);
    r.left((-1.6 * (1 - fall) - (0.95 - 0.25 * twitch) * fall) * inn, 0.55 * fall, 0.25 * (1 - fall));
    r.leftLeg(-1.5 * fall - 0.3 * twitch, 0.05);
    r.rightLeg(-1.5 * fall, 0.05);
  }, props(h, t) {
    let up = snap((t - 1.9) / 0.4);
    if (t < 1.9) return;
    h.ground(0, 8 * up, -29, 13, 16 * up, 3, 0, 0xFF8C8F99, false);
    h.ground(0, 16.8 * up, -29, 9.6, 2 * up, 3, 0, 0xFF8C8F99, false);
    h.ground(0, 0.8, -29, 17, 1.6, 6, 0, 0xFF6E717B, false);
    h.ground(0, 11.4 * up, -27.3, 1.3, 7 * up, 0.5, 0, 0xFF4A4C55, false);
    h.ground(0, 12.6 * up, -27.3, 4.6, 1.3, 0.5, 0, 0xFF4A4C55, false);
    h.ground(-5, 3 * up, -27.2, 3.2, 3.2 * up, 0.6, 0, 0xFF5E8F48, false);
    h.ground(4.6, 14 * up, -27.3, 2.4, 3 * up, 0.5, 0, 0xFF5E8F48, false);
    let inn = ease((t - 2.5) / 0.3);
    if (inn < 0.05) return;
    h.left(-1.6, -0.6, 3.4 * inn, 0.5, 0.5, 7 * inn, 0, 0xFF4F9A48, false);
    h.left(-1.6, -0.6, 7.6 * inn, 3.6 * inn, 1.3 * inn, 1.3, 0, 0xFFFF5C7A, false);
    h.left(-1.6, -0.6, 7.6 * inn, 1.3 * inn, 3.6 * inn, 1.3, 0, 0xFFFF5C7A, false);
    h.left(-1.6, -0.6, 8.1 * inn, 1.3, 1.3, 1.2, 0, 0xFFFFE27A, false);
    // And the soul on its way up.
    let s = (t - 2.6) % 5;
    if (s < 3.6) for (let i = 0; i < 3; i++) h.ground((i == 1 ? 0 : 2.8 * (i - 1)) + 1.4 * sin(s * 2.4), 7 + 9 * s + (i == 1 ? 1.2 : 0.3 + 0.5 * sin(s * 9 + i)), -13, i == 1 ? 4 : 2.2, i == 1 ? 5.4 : 1.8, 1.6, 0, 0xFFF2F8FF, true);
    if (s < 3.6) for (let i = -1; i < 2; i += 2) h.ground(0.9 * i + 1.4 * sin(s * 2.4), 9.2 + 9 * s, -12, 0.7, 1.1, 0.4, 0, 0xFF39414F, false);
  } },
  PANDA: { seconds: 0, looping: true, pose(r, t) {
    // Sits, chews bamboo, chews more bamboo, and rolls over backwards for joy.
    let inn = ease(t / 0.45), p = t % 8, roll = ease((p - 5) / 0.45) * (1 - ease((p - 7) / 0.5)), eat = 1 - roll, chew = sin(t * 15) * eat, kick = roll * sin(t * 10);
    r.air = true;
    r.up = (-10 + 0.9 * roll) * inn;
    r.lean = (0.1 * eat - 1.05 * roll) * inn;
    r.side = (0.4 * sin(t * 1.9) * eat + 1.2 * sin(t * 5) * roll) * inn;
    r.tilt = 0.05 * sin(t * 1.9) * inn;
    r.headX = (0.12 + 0.05 * chew - 0.1 * roll) * inn;
    r.headZ = (0.1 * sin(t * 1.9) + 0.1 * kick) * inn;
    r.right((-1.72 + 0.05 * chew) * inn, (-0.5 + 0.15 * roll) * inn, 0);
    r.left((-1.5 + 0.05 * chew) * inn, (0.52 - 0.15 * roll) * inn, 0);
    r.rightLeg((-1.42 - 1 * roll + 0.4 * kick) * inn, 0.3);
    r.leftLeg((-1.42 - 1 * roll - 0.4 * kick) * inn, 0.3);
  }, props(h, t) {
    for (let i = -1; i < 2; i += 2) {
        h.head(3.4 * i, 8.9, 0, 3, 2.6, 1.8, 0, 0xFF231F26, false);
        h.head(2.1 * i, 3.9, 4.15, 2.4, 2, 0.3, 0.3 * i, 0xFF231F26, false);
        h.head(1.9 * i, 4, 4.4, 0.8, 0.9, 0.2, 0, 0xFFFFFFFF, false);
    }
    h.head(0, 2.4, 4.3, 1.6, 0.9, 0.6, 0, 0xFF231F26, false);
    h.head(0, 7.9, 0, 8.7, 1, 8.7, 0, 0xFFF7F4F1, false);
    h.right(-0.4, 0.2, -1.6, 1.5, 1.5, 12, 0, 0xFF7BB53E, false);
    for (let i = 0; i < 3; i++) h.right(-0.4, 0.2, -5.6 + 3.8 * i, 1.9, 1.9, 0.5, 0, 0xFF5A8F2B, false);
    h.right(-2.2, 0.2, 3.4, 3, 0.4, 1.3, 0, 0xFF8FD14F, false);
    h.right(1.6, 0.2, 2, 2.8, 0.4, 1.2, 0, 0xFF8FD14F, false);
  } },
  PIANO: { seconds: 0, looping: true, pose(r, t) {
    // Softly, with closed eyes; then both hands come down like thunder.
    let inn = ease(t / 0.45), p = t % 8, big = ease((p - 4.6) / 0.3) * (1 - ease((p - 7.5) / 0.4)), soft = 1 - big, beat = Math.abs(sin(t * 5)), s = sin(t * 1.7);
    r.up = (-3.6 + 0.6 * big * beat) * inn;
    r.side = 0.9 * s * inn;
    r.tilt = 0.06 * s * inn;
    r.lean = (0.1 + 0.1 * soft * sin(t * 1.1) + 0.22 * big * (1 - beat) - 0.1 * big * beat) * inn;
    r.headX = (0.12 * soft + 0.3 * big * (1 - beat) - 0.3 * big * beat) * inn;
    r.headZ = (0.13 * s * soft + 0.1 * big * sin(t * 10)) * inn;
    r.right((-1.12 + 0.05 * sin(t * 15) * soft - 0.95 * big * beat) * inn, (-0.1 + 0.3 * sin(t * 1.3)) * inn, 0.08 * inn);
    r.left((-1.12 + 0.05 * sin(t * 13 + 1) * soft - 0.95 * big * beat) * inn, (0.1 + 0.3 * sin(t * 0.9 + 1)) * inn, 0.08 * inn);
    r.rightLeg((-1.25 + 0.1 * beat) * inn, 0.05);
    r.leftLeg(-1.4 * inn, 0.05);
  }, props(h, t) {
    let y = -15 * (1 - ease(t / 0.4));
    h.ground(0, 11.4 + y, 15.4, 24, 1.6, 9, 0, 0xFF1E1A24, false);
    h.ground(1.6, 11.8 + y, 24, 20.8, 3, 9, 0, 0xFF1E1A24, false);
    h.ground(4.6, 11.8 + y, 31, 14, 3, 6, 0, 0xFF1E1A24, false);
    h.ground(1.6, 13.4 + y, 24, 19, 0.3, 8, 0, 0xFFB98A4A, false);
    for (let i = 0; i < 6; i++) h.ground(-6 + 3 * i, 13.7 + y, 24, 0.3, 0.2, 8, 0, 0xFFF2D58A, true);
    h.ground(5, 5.3 + y, 32, 1.6, 10.6, 1.6, 0, 0xFF1E1A24, false);
    h.ground(0, 13.6 + y, 18.6, 24, 1.2, 1, 0, 0xFF2F2838, false);
    for (let i = -1; i < 2; i += 2) h.ground(11 * i, 5.3 + y, 11.8, 1.6, 10.6, 1.6, 0, 0xFF1E1A24, false);
    for (let i = 0; i < 14; i++) h.ground(-10.1 + 1.56 * i, 12.5 + y - 0.3 * Math.max(0, sin(t * 9 + i * 2.1)), 13.2, 1.4, 0.7, 4.4, 0, 0xFFFFFDF8, false);
    for (let i = 0; i < 13; i++) if (i % 7 != 2 && i % 7 != 6) h.ground(-9.35 + 1.56 * i, 13.1 + y, 14.3, 0.8, 0.6, 2.4, 0, 0xFF17141D, false);
    h.ground(0, 15.6 + y, 18.2, 6, 3.4, 0.3, 0, 0xFFFFF8E8, false);
    for (let i = 0; i < 3; i++) h.ground(0, 14.7 + 0.9 * i + y, 18, 4.6, 0.25, 0.2, 0, 0xFF6B6472, false);
    h.ground(0, 5.4 + y, 0, 11, 1.8, 7, 0, 0xFF8E1F3F, false);
    for (let i = 0; i < 4; i++) h.ground(i % 2 == 0 ? -4.4 : 4.4, 2.3 + y, i < 2 ? -2.4 : 2.4, 1, 4.6, 1, 0, 0xFF1E1A24, false);
  } },
  MONEY: { seconds: 0, looping: true, pose(r, t) {
    // A thick stack inn one hand, and the other flicks the notes over the crowd.
    let inn = ease(t / 0.35), p = t % 0.5, flick = 1 - ease(p / 0.3), s = sin(t * 2 * PI);
    r.freeLegs = true;
    r.side = 0.5 * s * inn;
    r.lean = -0.1 * inn;
    r.tilt = 0.06 * s * inn;
    r.headX = (-0.16 + 0.06 * flick) * inn;
    r.headY = 0.35 * sin(t * 1.1) * inn;
    r.headZ = 0.1 * s * inn;
    r.left(-1.45 * inn, 0.25 * inn, 0);
    r.right((-1.75 - 0.12 * flick) * inn, (-0.45 + 0.75 * (1 - flick) * (p < 0.3 ? 1 : 1 - ease((p - 0.3) / 0.2))) * inn, 0);
  }, props(h, t) {
    h.left(-1.4, -1.4, 1.4, 4, 7, 2, 0.1, 0xFF6FBF73, false);
    h.left(-1.4, -1.4, 1.4, 4.3, 1.8, 2.3, 0.1, 0xFFFFF3C4, false);
    h.left(-1.4, -1.4, 2.5, 2, 3.6, 0.2, 0.1, 0xFFB8EBB4, false);
    for (let i = 0; i < 9; i++) {
        let a = (t / 2.25 + i / 9) % 1;
        if (t < a * 2.25) continue;
        let side = sin(i * 2.4) * 11 * a, y = 24 + 24 * a - 47 * a * a, sway = sin(a * 14 + i);
        h.ground(side + 1.5 * sway, Math.max(0.3, y), 9 + 15 * a + 2 * sin(i * 1.7), 4.4, 0.35, 2.4, 0.55 * sway, 0xFF7ED082, false);
        h.ground(side + 1.5 * sway, Math.max(0.5, y + 0.15), 9 + 15 * a + 2 * sin(i * 1.7), 1.5, 0.35, 1.5, 0.55 * sway, 0xFFD9F7D2, false);
    }
    h.head(0, 4.4, 4.4, 8.6, 0.7, 0.5, 0, 0xFF17141D, false);
    for (let i = -1; i < 2; i += 2) h.head(2 * i, 3.7, 4.5, 3.3, 1.9, 0.5, 0, 0xFF17141D, false);
    h.head(-2.6, 4.2, 4.8, 1, 0.5, 0.1, 0.5, 0xFFFFFFFF, true);
  } },
  DETECTIVE: { seconds: 0, looping: true, pose(r, t) {
    // Bent over the trail, left, right; then the finger goes up: of course!
    let inn = ease(t / 0.4), p = t % 7, got = snap((p - 4.9) / 0.25) * (1 - ease((p - 6.5) / 0.4)), look = (1 - got) * inn, s = sin(t * 1.5);
    r.freeLegs = true;
    r.lean = (0.52 * look) - 0.06 * got;
    r.turn = 0.3 * s * look;
    r.up = 1.2 * jab((p - 4.9) / 0.35);
    r.headX = 0.1 * look - 0.14 * got;
    r.headY = 0.25 * s * look;
    r.headZ = 0.12 * sin(t * 2.3) * look;
    r.right(-2.02 * look - 0.5 * got, (-0.42 + 0.1 * s) * look - 0.5 * got, 0);
    r.left(0.75 * look - 2.55 * got, -0.3 * look, 0.15 * look + 0.1 * got);
  }, props(h, t) {
    h.right(0, 0, 1, 1.1, 1.1, 4.6, 0, 0xFF6B3A20, false);
    for (let i = 0; i < 8; i++) { let a = i * PI / 4; h.right(2.7 * sin(a), 0, 6 + 2.7 * sin(a + PI / 2), i % 2 == 0 ? 1.1 : 1.5, 0.9, i % 2 == 0 ? 1.1 : 1.5, 0, 0xFFD9A32C, false); }
    h.right(0, 0, 6, 4.4, 0.3, 4.4, 0, 0xFFCDEFFF, false);
    h.head(0, 8.5, 0, 9.2, 1.6, 9.2, 0, 0xFF8A6A48, false);
    h.head(0, 10, 0, 7, 2, 7, 0, 0xFF9C7A55, false);
    for (let i = -1; i < 2; i += 2) {
        h.head(0, 8.1, 5.6 * i, 6.4, 0.7, 3, 0, 0xFF6F5337, false);
        h.head(4.7 * i, 8.8, 0, 0.6, 2.8, 5, 0, 0xFF6F5337, false);
    }
    h.head(0, 11.3, 0, 2, 0.8, 2, 0, 0xFF6F5337, false);
    h.head(1.6, 0.9, 5.4, 0.8, 0.8, 2.6, 0, 0xFF4A2A18, false);
    h.head(1.6, 1.4, 7, 1.6, 2, 1.6, 0, 0xFF4A2A18, false);
  } },
  TOTEM: { seconds: 3.8, looping: false, pose(r, t) {
    // Hit, half a heart left, down on one knee, and back to life.
    let hit = snap(t / 0.16) * (1 - ease((t - 0.35) / 0.3)), low = ease((t - 0.3) / 0.35) * (1 - ease((t - 1.15) / 0.2)), up = snap((t - 1.15) / 0.3), shake = up * (1 - ease((t - 1.9) / 0.5)) * sin(t * 45);
    r.side = 0.18 * shake;
    r.up = 3.4 * jab((t - 1.15) / 0.7);
    r.lean = -0.35 * hit + 0.5 * low - 0.14 * up;
    r.turn = 0.35 * hit;
    r.headX = -0.3 * hit + 0.45 * low - 0.3 * up;
    r.right(-0.4 * hit - 0.9 * low + 0.15 * up, -0.4 * low, 0.5 * hit + 0.95 * up);
    r.left(-0.4 * hit - 0.3 * low - 2.95 * up, 0, 0.3 * hit + 0.1);
    r.rightLeg(1.25 * low - 0.2 * hit, 0.05 + 0.12 * up);
    r.leftLeg(-1.15 * low + 0.25 * hit, 0.05 + 0.12 * up);
  }, props(h, t) {
    let k = t > 1.15 ? 1 + 0.35 * jab((t - 1.15) / 0.6) : 0.8;
    // With the arm down its front looks ahead, with the arm up it stands on its head: so turned over there.
    let s = t > 1.25 ? -1 : 1, y = t > 1.25 ? -3.4 : -1.4;
    h.left(0, y, 1, 3.4 * k, 3 * k, 2 * k, 0, 0xFFF2C24E, true);
    h.left(0, y + 2.9 * s * k, 1, 4.2 * k, 3 * k, 2.4 * k, 0, 0xFFFFDD7A, true);
    h.left(0, y - 2.2 * s * k, 1, 2 * k, 1.8 * k, 1.8 * k, 0, 0xFFD9A32C, true);
    for (let i = -1; i < 2; i += 2) {
        h.left(2.6 * i * k, y + 0.6 * s * k, 1, 2 * k, 1.3 * k, 1.4 * k, 0, 0xFFD9A32C, true);
        h.left(1 * i * k, y + 3.1 * s * k, 1 - 1.25 * s * k, 0.9 * k, 0.9 * k, 0.3, 0, 0xFF2FA35A, true);
        h.left(1 * i * k, y + 3.1 * s * k, 1 + 1.25 * s * k, 0.9 * k, 0.9 * k, 0.3, 0, 0xFF2FA35A, true);
    }
  } },
  BONES: { seconds: 6.4, looping: false, pose(r, t) {
    // A look up, then it rains bones: arms wide open, hopping for joy, and at the end an armful is hugged.
    let look = ease(t / 0.4) * (1 - ease((t - 1) / 0.3)), joy = snap((t - 1) / 0.3) * (1 - ease((t - 4.3) / 0.35)), hug = ease((t - 4.5) / 0.35);
    let hop = joy * Math.abs(sin(t * 7)), sway = hug * sin(t * 5);
    r.up = 2.4 * hop;
    r.side = 1 * joy * sin(t * 3.5) + 0.9 * sway;
    r.tilt = 0.07 * sway;
    r.turn = 0.25 * joy * sin(t * 3.5);
    r.lean = -0.14 * look - 0.1 * joy + 0.08 * hug;
    r.headX = -0.55 * look - 0.4 * joy + 0.22 * hug;
    r.headZ = 0.12 * joy * sin(t * 7) + 0.16 * sway;
    r.shoulders = 1 * hug;
    r.right(-2.1 * look - 2.75 * joy - 1.25 * hug, 0.25 * look - 0.55 * hug, 0.1 + (-0.45 + 0.2 * sin(t * 14)) * joy);
    r.left(-0.1 * look - 2.75 * joy - 1.25 * hug, 0.55 * hug, 0.1 + (-0.45 - 0.2 * sin(t * 14)) * joy);
    r.rightLeg(0.3 * hop, 0.05 + 0.06 * joy);
    r.leftLeg(-0.3 * hop, 0.05 + 0.06 * joy);
  }, props(h, t) {
    // Eighteen bones come down around the player, bounce once and stay as a heap; the last three are inn the arms.
    let away = 1 - ease((t - 5.9) / 0.4);
    for (let i = 0; i < 21; i++) {
        let at = 0.75 + i * 0.17, fall = (t - at) / 0.5, a = i * 2.4, far = 9 + 2.2 * (i % 5), k = i < 18 ? away : ease((t - 4.7) / 0.25) * away;
        if (k < 0.03 || i < 18 && fall <= 0) continue;
        let x = sin(a) * far, z = sin(a + PI / 2) * far, y = 1 + 0.5 * (i % 2) + (fall < 1 ? 46 * (1 - fall * fall) : 4 * jab((t - at - 0.5) / 0.3)), turn = fall < 1 ? i + t * 9 : 0.25 * (i % 3 - 1);
        if (i > 17) { x = 1.2 * (i - 19); y = 16.5 + 1.4 * (i - 19); z = 7.2; turn = 0.5 * (i - 19) + 0.2; }
        h.ground(x, y, z, 6 * k, 1.2 * k, 1.2 * k, turn, 0xFFEDE8D2, false);
        for (let e = -1; e < 2; e += 2) h.ground(x + 3.1 * e * k * sin(turn + PI / 2), y + 3.1 * e * k * sin(turn), z, 1.3 * k, 2.5 * k, 1.6 * k, turn, 0xFFFAF7E8, false);
    }
  } },
  CRYSTAL: { seconds: 6, looping: false, pose(r, t) {
    // The crystal wakes between the hands, floats up over the head and lights everything up.
    let hold = ease(t / 0.5) * (1 - ease((t - 2.5) / 0.45)), lift = ease((t - 2.5) / 0.6) * (1 - ease((t - 5.4) / 0.5)), shine = ease((t - 3.4) / 0.3) * (1 - ease((t - 5) / 0.4));
    let breath = sin(t * 2.6);
    r.up = 0.5 * hold * breath + (2.5 + 0.8 * breath) * lift;
    r.air = lift > 0.05;
    r.lean = 0.08 * hold - 0.16 * lift;
    r.headX = 0.28 * hold - 0.5 * lift;
    r.headZ = 0.06 * breath * hold;
    r.right(-1.25 * hold - 2.75 * lift, -0.3 * hold + 0.1 * breath * hold, 0.02 - 0.34 * lift - 0.2 * shine);
    r.left(-1.25 * hold - 2.75 * lift, 0.3 * hold - 0.1 * breath * hold, 0.02 - 0.34 * lift - 0.2 * shine);
    r.rightLeg(0.12 * lift, 0.04);
    r.leftLeg(-0.3 * lift, 0.04);
  }, props(h, t) {
    let grow = snap((t - 0.35) / 0.6) * (1 - ease((t - 5.3) / 0.35)), up = ease((t - 2.5) / 0.7), shine = ease((t - 3.4) / 0.3) * (1 - ease((t - 5) / 0.4));
    if (grow < 0.03) return;
    let y = 17 + 25 * up + 0.9 * sin(t * 2.6), z = 11 * (1 - up), k = grow * (1 + 0.5 * up + 0.12 * shine * sin(t * 20));
    // Glass round a pink heart, the glass turning against it.
    h.ground(0, y, z, 2.6 * k, 2.6 * k, 2.6 * k, t * 2.4, 0xFFFF5FC4, true);
    let out = 2.9 * k;
    for (let i = 0; i < 4; i++) {
        let a = -t * 1.5 + i * PI / 2, x1 = out * sin(a), y1 = out * sin(a + PI / 2);
        h.ground(x1, y + y1, z, 6 * k, 0.7 * k, 0.7 * k, -a, 0xFFD9C8FF, true);
    }
    for (let i = 0; i < 6; i++) {
        let a = i * PI / 3 + t * 2, far = (5 + 6 * up) * grow;
        h.ground(far * sin(a), y + 1.5 * sin(t * 3 + i), z + far * sin(a + PI / 2), 0.9, 1.6, 0.9, 0.785, i % 2 == 0 ? 0xFFFFA6E0 : 0xFFB59CFF, true);
    }
    if (shine > 0.03) for (let i = 0; i < 8; i++) {
        let a = i * PI / 4 + t * 0.6, far = 11 + 2 * sin(t * 6 + i);
        h.ground(far * sin(a), y + far * sin(a + PI / 2), z, 0.6, 9 * shine, 0.6, -a, 0xFFFFD0F0, true);
    }
  } },
  HIMEDERE: { seconds: 6.6, looping: false, pose(r, t) {
    // Chin up behind the fan, a laugh, then the finger: down on your knees. And a turn of the back.
    let fan = ease(t / 0.35) * (1 - ease((t - 2.9) / 0.3)), laugh = t > 1 && t < 2.6 ? Math.abs(sin(t * 13)) : 0;
    let order = snap((t - 3.1) / 0.25) * (1 - ease((t - 4.9) / 0.35)), tap = order * jab((t - 3.7) / 0.3) + order * jab((t - 4.15) / 0.3), off = ease((t - 5.1) / 0.4);
    r.up = 0.7 * laugh;
    r.side = 0.9 * fan + 0.7 * off;
    r.lean = -0.13 * fan + 0.12 * order - 0.08 * off;
    r.turn = -0.3 * fan + 0.15 * order + 0.85 * off;
    r.shoulders = 0.6 * laugh;
    r.headX = -0.24 * fan + 0.2 * order - 0.24 * off - 0.1 * laugh;
    r.headY = 0.3 * fan - 0.15 * order - 0.25 * off;
    r.headZ = 0.09 * fan + 0.07 * off;
    // The fan hand comes up to the mouth, then points at the ground; the other one rests on the hip.
    r.right(-1.95 * fan - 0.85 * order - 0.3 * tap - 0.95 * off, -0.62 * fan - 0.6 * off, 0.05);
    r.left(0.35 * (fan + order), 0, 0.05 + 0.62 * (fan + order) + 0.1 * off);
    r.rightLeg(-0.14 * fan, 0.04);
    r.leftLeg(0.14 * fan - 0.16 * order, 0.04);
  }, props(h, t) {
    let inn = ease(t / 0.3) * (1 - ease((t - 6.2) / 0.3)), open = snap((t - 0.15) / 0.3) * (1 - ease((t - 2.8) / 0.2));
    // The crown, a little to one side.
    h.head(1, 8.7 * inn, 0, 6 * inn, 1.3 * inn, 6 * inn, 0.09, 0xFFF5C842, true);
    for (let i = -1; i < 2; i++) {
        h.head(1 + 2.2 * i, 10.1 * inn, 2.6, 1 * inn, 1.8 * inn, 0.7 * inn, 0.09, 0xFFFFDA66, true);
        h.head(1 + 2.2 * i, 11.2 * inn, 2.6, 0.9 * inn, 0.9 * inn, 0.9 * inn, 0.785, i == 0 ? 0xFFFF4F9A : 0xFF7CE0FF, true);
    }
    // Held before the mouth; gone once the finger is needed.
    if (open > 0.03) {
        for (let i = 0; i < 9; i++) {
            let a = (i - 4) * 0.29 * open;
            h.head(3.6 * sin(a), -2.8 + 3.6 * sin(a + PI / 2), 6 + 0.06 * i, 1.7, 5 * open, 0.25, -a, i % 2 == 0 ? 0xFFFF7FB6 : 0xFFFFE3EF, false);
            h.head(6.1 * sin(a), -2.8 + 6.1 * sin(a + PI / 2), 6.1 + 0.06 * i, 1.9, 0.8, 0.3, -a, 0xFFF5C842, false);
        }
        h.head(0, -2.9, 6.3, 1.5, 1.5, 1, 0.785, 0xFF7A2648, false);
    }
  } },
  MAID: { seconds: 6, looping: false, pose(r, t) {
    // The curtsy, then the tray with the cake comes round: one for you.
    let skirt = ease(t / 0.4) * (1 - ease((t - 1.9) / 0.35)), dip = ease((t - 0.45) / 0.45) * (1 - ease((t - 1.45) / 0.4));
    let tray = ease((t - 2.2) / 0.4) * (1 - ease((t - 5.6) / 0.35)), give = ease((t - 3.3) / 0.4) * (1 - ease((t - 4.9) / 0.4)), sway = tray * sin(t * 3);
    r.up = -1 * dip + 0.4 * Math.abs(sway);
    r.lean = 0.35 * dip + 0.22 * give;
    r.side = 0.6 * sway;
    r.turn = 0.2 * sway * (1 - give);
    r.headX = 0.3 * dip - 0.1 * give;
    r.headZ = 0.2 * give + 0.08 * sway;
    r.right(-0.15 * skirt - 1.35 * tray, -0.12 * tray, 0.05 + 0.55 * skirt);
    r.left(-0.15 * skirt - 1.1 * tray * give, 0.35 * give, 0.05 + 0.55 * skirt + 0.1 * tray);
    r.rightLeg(-0.35 * dip, 0.03);
    r.leftLeg(0.65 * dip, 0.03 + 0.05 * dip);
  }, props(h, t) {
    let inn = ease(t / 0.3) * (1 - ease((t - 5.7) / 0.25));
    // The frilled headband.
    h.head(0, 8.4, 1.2, 8.8 * inn, 0.8 * inn, 1.4 * inn, 0, 0xFF2B2630, false);
    for (let i = -2; i < 3; i++) h.head(1.8 * i, 9.3 - 0.18 * i * i, 1.2, 1.7 * inn, 1.5 * inn, 1 * inn, 0, 0xFFFFFFFF, false);
    let k = snap((t - 2.1) / 0.3) * inn;
    if (k < 0.03) return;
    // With the arm straight ahead the hand's front looks up: the tray lies on it, the cake stands on the tray.
    h.right(0, -2, 1.8, 8 * k, 8 * k, 0.5 * k, 0, 0xFFD5D9E2, false);
    h.right(0, -2, 3.2, 4.6 * k, 4.6 * k, 2.2 * k, 0, 0xFFF6DDB4, false);
    h.right(0, -2, 4.6, 4.8 * k, 4.8 * k, 0.8 * k, 0, 0xFFFF9CC4, false);
    h.right(0, -2, 5.5, 1.2 * k, 1.2 * k, 1.2 * k, 0, 0xFFE0263C, false);
  } },
  BATH: { seconds: 8, looping: true, pose(r, t) {
    // Leaning back inn the tub, one foot out, and now and then the arm gets a scrub.
    let beat = t % 8, scrub = ease((beat - 2.5) / 0.4) * (1 - ease((beat - 5) / 0.4)), rub = scrub * sin(t * 9), calm = sin(t * 1.5);
    r.up = -9.5 + 0.25 * calm;
    r.lean = -0.3 + 0.28 * scrub;
    r.headX = -0.18 + 0.3 * scrub;
    r.headZ = 0.1 * calm * (1 - scrub);
    r.headY = 0.3 * scrub;
    r.right(-0.5 - 0.85 * scrub + 0.22 * rub, -0.75 * scrub, 1.15 * (1 - scrub));
    r.left(-0.5 - 0.95 * scrub, 0.25 * scrub, 1.15 * (1 - scrub) + 0.1);
    r.rightLeg(-1.5, 0.06);
    r.leftLeg(-1.85 - 0.07 * sin(t * 4) * (1 - scrub), 0.1);
  }, props(h, t) {
    let inn = ease(t / 0.35);
    // The tub on golden feet, water, foam, and the duck that goes round.
    for (let i = -1; i < 2; i += 2) {
        h.ground(9.2 * i, 6 * inn, 4, 1.2, 9 * inn, 27, 0, 0xFFF7F7FA, false);
        h.ground(9.4 * i, 10.8 * inn, 4, 1.9, 1, 28.5, 0, 0xFFFFFFFF, false);
        h.ground(0, 6 * inn, 4 + 13.5 * i, 18, 9 * inn, 1.2, 0, 0xFFF0F0F5, false);
        h.ground(0, 10.8 * inn, 4 + 13.8 * i, 20, 1, 1.9, 0, 0xFFFFFFFF, false);
        for (let j = -1; j < 2; j += 2) h.ground(7.5 * i, 0.9, 4 + 11 * j, 1.8, 1.8, 1.8, 0, 0xFFE2B33C, false);
    }
    h.ground(0, 8.4 * inn, 4, 17.4, 0.6, 26, 0, 0xFF7CCBF2, false);
    for (let i = 0; i < 16; i++) {
        let x = 7 * sin(i * 2.4), z = 4 + 11 * sin(i * 1.7 + 1), s = 2.6 + 0.9 * (i % 3) + 0.3 * sin(t * 2 + i);
        if (z > -5) h.ground(x, (9 + 0.4 * (i % 2)) * inn, z, s, s * 0.6, s, 0, i % 4 == 0 ? 0xFFFFE6F3 : 0xFFFFFFFF, false);
    }
    let a = t * 0.785, x = 4.6 * sin(a), z = 11 + 3 * sin(a + PI / 2), y = (10.4 + 0.3 * sin(t * 3)) * inn;
    h.ground(x, y, z, 2.8, 1.8, 3.4, 0, 0xFFFFD83A, false);
    h.ground(x, y + 1.9, z + 0.8, 1.9, 1.9, 1.9, 0, 0xFFFFE05A, false);
    h.ground(x, y + 1.6, z + 2, 1.1, 0.5, 0.9, 0, 0xFFFF8A2A, false);
    // A cap of foam.
    h.head(0, 8.6, 0, 6 * inn, 1.6 * inn, 6 * inn, 0, 0xFFFFFFFF, false);
    h.head(0.6, 10, -0.4, 3.6 * inn, 1.8 * inn, 3.6 * inn, 0, 0xFFFFF2F9, false);
  } },
  BOX: { seconds: 8, looping: true, pose(r, t) {
    // Nobody here. Slowly the eyes come over the edge, look left, look right, and down again.
    let beat = t % 8, peek = ease((beat - 1.6) / 0.7) * (1 - snap((beat - 5.4) / 0.22)), look = sin((beat - 2.6) * 2.2) * ease((beat - 2.5) / 0.3) * (1 - ease((beat - 5.1) / 0.3));
    r.up = -9.7 + 7.4 * peek;
    r.headY = 0.8 * look;
    r.headX = 0.3 * (1 - peek);
    r.right(-1.85 * peek - 0.9 * (1 - peek), 0.3 * peek - 0.35 * (1 - peek), 0.02);
    r.left(-1.85 * peek - 0.9 * (1 - peek), 0.35 * (1 - peek) - 0.3 * peek, 0.02);
    r.legs(-1.5, -1.5, 0.02);
  }, props(h, t) {
    let beat = t % 8, inn = snap(t / 0.35), peek = ease((beat - 1.6) / 0.7) * (1 - snap((beat - 5.4) / 0.22));
    // It trembles a little once the coast was not clear after all.
    let shake = beat > 5.7 && beat < 6.7 ? 0.35 * sin(t * 45) : 0, tall = 23.5 * inn;
    for (let i = -1; i < 2; i += 2) {
        h.ground(9 * i + shake, tall / 2, 4.5, 0.9, tall, 21, 0, 0xFFB98A55, false);
        h.ground(shake, tall / 2, 4.5 + 10.5 * i, 18.8, tall, 0.9, 0, 0xFFC79862, false);
        // The flaps lie almost flat while nobody looks out.
        h.ground((9 + 3.6 * peek - 4 * (1 - peek)) * i + shake, tall + 0.4 - 1.5 * peek, 4.5, 8, 0.6, 20.6, -0.5 * peek * i, 0xFFD3A772, false);
    }
    h.ground(shake, tall * 0.62, 15.6, 2.6, 3.2, 0.4, 0, 0xFF7A5630, false);
    h.ground(shake, tall * 0.62 + 2.4, 15.6, 4.6, 1, 0.4, 0, 0xFF7A5630, false);
    h.ground(-5.5 + shake, tall * 0.2, 15.6, 4.5, 3, 0.4, 0, 0xFFF4EBDC, false);
    h.ground(-5.5 + shake, tall * 0.2, 15.9, 3, 0.5, 0.3, 0, 0xFFFF4F9A, false);
    // A sign when it is found out.
    let k = snap((beat - 5.75) / 0.2) * (1 - ease((beat - 6.9) / 0.25));
    if (k > 0.03) {
        h.ground(0, 34, 3, 1.8 * k, 5 * k, 1.8 * k, 0, 0xFFFF3B4E, true);
        h.ground(0, 29.6, 3, 1.8 * k, 1.8 * k, 1.8 * k, 0, 0xFFFF3B4E, true);
    }
  } },
  TROMBONE: { seconds: 4.6, looping: false, pose(r, t) {
    // Three steps down and a long, shaking last note; the whole figure sinks with it.
    let inn = ease(t / 0.35), slide = (ease((t - 1.05) / 0.12) + ease((t - 1.5) / 0.12) + ease((t - 1.95) / 0.12)) / 3, sad = ease((t - 1.95) / 1.2), wob = sad * (1 - ease((t - 3.5) / 0.3)) * sin(t * 24);
    r.lean = -0.14 * inn + 0.42 * sad;
    r.headX = -0.16 * inn + 0.2 * sad;
    r.headZ = 0.05 * wob;
    r.side = 0.3 * wob;
    r.shoulders = -0.9 * sad;
    r.right((-1.5 + 0.12 * slide) * inn, (-0.52 + 0.3 * slide) * inn, 0.04);
    r.left(-1.75 * inn, 0.5 * inn, 0.04);
    r.legs(0.05 * inn, -0.05 * inn, 0.07);
  }, props(h, t) {
    let k = snap(t / 0.3), slide = (ease((t - 1.05) / 0.12) + ease((t - 1.5) / 0.12) + ease((t - 1.95) / 0.12)) / 3 + 0.03 * sin(t * 24) * ease((t - 2) / 0.3);
    let gold = 0xFFF2BE3A;
    h.head(0, 1.6, 4.9, 1.5 * k, 1.5 * k, 1.2 * k, 0, 0xFFD9DEE8, false);
    for (let i = -1; i < 2; i += 2) h.head(0.9 * i, 1.6, 8.5 + 3.5 * slide, 0.7 * k, 0.7 * k, (7 + 7 * slide) * k, 0, gold, false);
    h.head(0, 1.6, 12 + 7 * slide, 2.5 * k, 0.8 * k, 0.8 * k, 0, 0xFFD89E26, false);
    h.head(3, 2.4, 6, 0.9 * k, 0.9 * k, 9 * k, 0, gold, false);
    for (let i = 0; i < 4; i++) h.head(3, 2.4, 10.5 + i, (1.8 + 1.3 * i) * k, (1.8 + 1.3 * i) * k, 1.1 * k, 0, i == 3 ? 0xFFFFDA70 : gold, false);
  } },
  AIRHORN: { seconds: 3.4, looping: true, pose(r, t) {
    // Arm up, three short ones and a long one.
    let beat = t % 3.4, inn = ease(t / 0.3), blow = jab((beat - 0.5) / 0.2) + jab((beat - 0.75) / 0.2) + jab((beat - 1) / 0.2) + ease((beat - 1.25) / 0.05) * (1 - ease((beat - 2.2) / 0.15)), s = sin(t * 50) * blow;
    r.up = 1.3 * blow;
    r.side = 0.25 * s;
    r.lean = -0.12 * blow;
    r.headX = -0.3 * blow;
    r.headZ = -0.14 * inn + 0.05 * s;
    r.right(-2.85 * inn, 0, -0.22 * inn + 0.05 * s);
    r.left(-2.3 * inn * (0.55 + 0.45 * blow), 0.75 * inn, 0.1);
    r.legs(0, 0, 0.16 * inn);
  }, props(h, t) {
    let beat = t % 3.4, inn = snap(t / 0.25), blow = jab((beat - 0.5) / 0.2) + jab((beat - 0.75) / 0.2) + jab((beat - 1) / 0.2) + ease((beat - 1.25) / 0.05) * (1 - ease((beat - 2.2) / 0.15)), k = inn * (1 + 0.1 * blow * sin(t * 50));
    h.right(0, -1, 0.5, 3 * inn, 6 * inn, 3 * inn, 0, 0xFFE5283C, false);
    h.right(0, -1, 0.5, 3.2 * inn, 1.6 * inn, 3.2 * inn, 0, 0xFFFFFFFF, false);
    h.right(0, -4.6, 0.5, 1.6 * inn, 1.4 * inn, 1.6 * inn, 0, 0xFFB9BEC9, false);
    // The horn looks at the viewer: an upright arm has its back inn front.
    for (let i = 0; i < 4; i++) h.right(0, -5.6, -1 - 1.3 * i, (1.6 + 1.1 * i) * k, (1.6 + 1.1 * i) * k, 1.4 * k, 0, i == 3 ? 0xFFFFFFFF : 0xFFF3F4F8, false);
    if (blow > 0.1) for (let i = 0; i < 6; i++) {
        let a = i * PI / 3 + 0.3, far = 5.5 + 2.2 * (t * 9 % 1);
        h.right(far * sin(a), -5.6 + far * sin(a + PI / 2), -6, 0.8, 2.6 * blow, 0.6, -a, i % 2 == 0 ? 0xFFFFD84A : 0xFFFF5FA8, true);
    }
  } },
  FART: { seconds: 4, looping: false, pose(r, t) {
    // A look round, one leg up, and then a face of pure innocence.
    let look = ease(t / 0.25) * (1 - ease((t - 1) / 0.2)), push = ease((t - 1) / 0.3) * (1 - ease((t - 2.35) / 0.3)), out = ease((t - 1.45) / 0.08) * (1 - ease((t - 2.2) / 0.1)), fan = ease((t - 2.7) / 0.3);
    r.lean = 0.48 * push;
    r.turn = 0.25 * push;
    r.side = 0.9 * push + 0.25 * out * sin(t * 60);
    r.headX = -0.35 * push - 0.2 * fan;
    r.headY = 0.7 * look * sin(t * 6.3) - 0.55 * fan;
    r.right((0.55 * push - 1.95 * fan) * 1, -0.45 * fan + 0.25 * fan * sin(t * 17), 0.25 * push + 0.05);
    r.left(-0.7 * push + 0.35 * fan, 0.2 * push + 0.4 * fan, 0.06);
    r.rightLeg(-0.2 * push, 0.1 + 0.5 * push);
    r.leftLeg(0.1 * push, 0.05);
  }, props(h, t) {
    let age = t - 1.45, gone = 1 - ease((t - 3.3) / 0.6);
    if (age <= 0 || gone < 0.04) return;
    for (let i = 0; i < 9; i++) {
        let a = i * 2.4, k = snap((age - i * 0.07) / 0.35) * gone, far = (2 + 0.7 * i) * ease(age / 1.4);
        if (k > 0.03) h.ground(-3 + far * sin(a), 11 + 1.2 * age + far * 0.7 * sin(a + PI / 2), -7 - 3.5 * ease(age) - i * 0.5, (3 + i % 3) * k, (2.6 + i % 2) * k, 3 * k, 0.2 * i, i % 3 == 0 ? 0xFFB9D65A : i % 3 == 1 ? 0xFF93B83C : 0xFFD3E88A, false);
    }
  } },
  BURP: { seconds: 4.2, looping: false, pose(r, t) {
    // The whole can inn one go, a hand on the belly, and out it comes.
    let drink = ease(t / 0.35) * (1 - ease((t - 1.5) / 0.25)), swell = ease((t - 1.6) / 0.5) * (1 - ease((t - 2.2) / 0.1)), out = ease((t - 2.2) / 0.08) * (1 - ease((t - 3) / 0.15)), ok = ease((t - 3.2) / 0.2) * (1 - ease((t - 3.9) / 0.25));
    r.lean = -0.16 * drink - 0.2 * swell + 0.3 * out;
    r.headX = -0.5 * drink - 0.25 * swell + 0.1 * out;
    r.headZ = 0.06 * out * sin(t * 45);
    r.shoulders = 1.1 * swell;
    r.right(-2.15 * drink - 1.6 * ok - 0.2 * out, -0.5 * drink, 0.1 + 0.3 * swell);
    r.left(-0.85 * (swell + out + ok + 0.6 * drink), 0.85 * (swell + out + ok + 0.6 * drink), 0);
    r.legs(-0.05 * out, 0.05 * out, 0.1);
  }, props(h, t) {
    let k = snap(t / 0.2) * (1 - ease((t - 1.75) / 0.15)), age = t - 2.2;
    h.right(0, -1, 2.6, 3 * k, 3 * k, 5 * k, 0, 0xFF35B8F0, false);
    h.right(0, -1, 2.6, 3.2 * k, 3.2 * k, 1.4 * k, 0, 0xFFFFE14F, false);
    h.right(0, -1, 5.2, 2.6 * k, 2.6 * k, 0.4 * k, 0, 0xFFD5DAE4, false);
    if (age > 0 && age < 1.3) for (let i = 0; i < 6; i++) {
        let go = age * 1.6 - i * 0.13, s = (1 + 2 * go) * (1 - ease((age - 0.8) / 0.45));
        if (go > 0 && s > 0.05) h.head(1.6 * go * sin(i * 2.1), 1.5 + go * sin(i * 1.7), 5 + 9 * go, s, s, s, go * 2, i % 2 == 0 ? 0xFFC9E86A : 0xFFE6F5B0, false);
    }
  } },
  GOAT: { seconds: 4, looping: true, pose(r, t) {
    // Chews peacefully. Then it screams, for no reason at all.
    let beat = t % 4, inn = ease(t / 0.3), cry = ease((beat - 1.5) / 0.1) * (1 - ease((beat - 2.6) / 0.25)), chew = (1 - cry) * sin(t * 8);
    r.lean = (0.42 - 0.3 * cry) * inn;
    r.up = 0.5 * cry;
    r.headX = (-0.3 - 0.5 * cry) * inn + 0.05 * chew;
    r.headZ = 0.06 * chew + 0.05 * cry * sin(t * 47);
    r.side = 0.25 * cry * sin(t * 47);
    r.right((-0.55 - 0.35 * cry) * inn, 0, 0.04 + 0.3 * cry);
    r.left((-0.55 - 0.35 * cry) * inn, 0, 0.04 + 0.3 * cry);
    r.legs(0.12 * inn, -0.12 * inn, 0.05 + 0.06 * cry);
  }, props(h, t) {
    let beat = t % 4, k = snap(t / 0.3), cry = ease((beat - 1.5) / 0.1) * (1 - ease((beat - 2.6) / 0.25));
    for (let i = -1; i < 2; i += 2) {
        h.head(2.3 * i, 9.4 * k, 0.5, 1.5 * k, 3.2 * k, 1.5 * k, 0, 0xFF9C8F7C, false);
        h.head(2.5 * i, 11.4 * k, -0.9, 1.1 * k, 1.6 * k, 2.4 * k, 0, 0xFF7D725F, false);
        h.head(5.3 * i, 5.6, 0, 3.2 * k, 1.4 * k, 1 * k, -0.35 * i, 0xFFF1EBDD, false);
    }
    // Snout, an open mouth with a tongue, and the beard.
    h.head(0, 2.6, 5.4, 4.6 * k, 2.4 * k, 3 * k, 0, 0xFFF5F0E4, false);
    h.head(0, 0.6 - 1.3 * cry, 5, 4 * k, 1.2 * k, 2.4 * k, 0, 0xFFE2DAC8, false);
    if (cry > 0.1) h.head(0, 0.9 - 0.6 * cry, 5.6, 2.2, 0.7, 2.8 * cry, 0, 0xFFF0697E, false);
    h.head(0, -1.6 - 1.3 * cry, 5, 1.6 * k, 3 * k, 1.2 * k, 0, 0xFFFFFFFF, false);
  } },
  VILLAGER: { seconds: 4, looping: true, pose(r, t) {
    // Arms inn the sleeves. Hmm. A bad price. Hmm!
    let beat = t % 4, inn = ease(t / 0.3), hm = jab((beat - 0.6) / 0.7), no = ease((beat - 2) / 0.1) * (1 - ease((beat - 3) / 0.3));
    r.lean = 0.05 * inn + 0.07 * hm;
    r.up = 0.3 * hm;
    r.headX = 0.1 - 0.34 * hm;
    r.headZ = 0.12 * hm;
    r.headY = 0.36 * no * sin((beat - 2) * 11);
    r.shoulders = 0.6 * hm;
    r.right(-1.02 * inn, -0.95 * inn, 0);
    r.left(-1.02 * inn, 0.95 * inn, 0);
  }, props(h, t) {
    let k = snap(t / 0.3), beat = t % 4, no = ease((beat - 2) / 0.1) * (1 - ease((beat - 3) / 0.3));
    h.head(0, 1.9, 5.2, 2.2 * k, 4.4 * k, 2.4 * k, 0, 0xFFB98668, false);
    h.head(0, 5.5 - 0.5 * no, 4.4, 6.4 * k, 1 * k, 0.7 * k, 0, 0xFF3B2A20, false);
    h.ground(0, 19, 6.2, 9.4 * k, 4.2 * k, 4.2 * k, 0, 0xFF6B4A33, false);
    // What it is thinking of: an emerald, but not for that price.
    let s = jab((beat - 0.5) / 1.5);
    if (s > 0.05) {
        h.head(0, 13.5, 0, 2.6 * s, 4.4 * s, 1.4, 0, 0xFF25D46A, true);
        h.head(0, 13.5, 0, 4 * s, 2.4 * s, 1.3, 0, 0xFF56F08F, true);
    }
    if (no > 0.05) for (let i = -1; i < 2; i += 2) h.head(0, 13.5, 0, 1.3 * no, 6 * no, 1.3, 0.785 * i, 0xFFF23E4C, true);
  } },
  CREEPER: { seconds: 5, looping: false, pose(r, t) {
    // Comes closer without any arms, hisses, swells ... and stands there, a little surprised.
    let walk = ease(t / 0.3) * (1 - ease((t - 1.5) / 0.2)), hiss = ease((t - 1.6) / 1.6) * (1 - ease((t - 3.2) / 0.05)), bang = ease((t - 3.2) / 0.06) * (1 - ease((t - 3.5) / 0.5)), s = sin(t * 9);
    r.up = 0.5 * walk * Math.abs(s) + 3 * jab((t - 3.2) / 0.45);
    r.side = 0.35 * hiss * sin(t * 48);
    r.tilt = 0.05 * walk * s;
    r.lean = 0.05 * walk - 0.35 * bang;
    r.headX = -0.14 * hiss - 0.3 * bang;
    r.headY = ease((t - 3.9) / 0.2) * 0.5 * sin((t - 3.9) * 5);
    r.right(0.25 * walk + 0.25 * hiss - 0.9 * bang, 0, 0.02 + 1.1 * bang);
    r.left(0.25 * walk + 0.25 * hiss - 0.9 * bang, 0, 0.02 + 1.1 * bang);
    r.legs(-0.5 * walk * s - 0.2 * bang, 0.5 * walk * s + 0.15 * bang, 0.03 + 0.1 * bang);
  }, props(h, t) {
    if (t > 3.22) return;
    let inn = snap(t / 0.25), swell = ease((t - 1.6) / 1.6), k = inn * (1 + 0.34 * swell);
    let white = t > 1.6 && sin(t * (10 + 8 * swell)) > 0.2;
    let green = white ? 0xFFF4FFF2 : 0xFF57B946;
    h.head(0, 4, 0, 9.7 * k, 9.7 * k, 9.7 * k, 0, green, white);
    h.ground(0, 18, 0, 9.4 * k, 12.6 * k, 6.2 * k, 0, white ? 0xFFF4FFF2 : 0xFF4AA53B, white);
    for (let i = -1; i < 2; i += 2) {
        h.head(2 * i * k, 4 + 1.5 * k, 4.95 * k, 2.2 * k, 2.2 * k, 0.3, 0, 0xFF0E140D, false);
        h.head(1.6 * i * k, 4 - 2.5 * k, 4.95 * k, 1.1 * k, 2.8 * k, 0.3, 0, 0xFF0E140D, false);
        h.head(2.6 * i * k, 4 + 3.4 * k, 4.95 * k, 1.6 * k, 1 * k, 0.3, 0, white ? 0xFFFFFFFF : 0xFF86D977, white);
    }
    h.head(0, 4 - 1.2 * k, 4.95 * k, 2.2 * k, 2.6 * k, 0.3, 0, 0xFF0E140D, false);
  } },
  BRUH: { seconds: 4, looping: false, pose(r, t) {
    // Hears it, stares straight ahead, and everything hangs.
    let hear = ease(t / 0.2) * (1 - ease((t - 0.6) / 0.5)), dead = ease((t - 0.6) / 0.5), sag = ease((t - 1.5) / 0.35);
    r.turn = 0.35 * hear;
    r.headY = 0.5 * hear;
    r.lean = 0.16 * sag;
    r.headX = -0.1 * hear + 0.05 * dead + 0.14 * sag;
    r.headZ = 0.1 * sag;
    r.shoulders = 0.4 * dead * (1 - sag) - 1.7 * sag;
    r.right(-0.28 * sag, 0, 0.02);
    r.left(-0.28 * sag, 0, 0.02);
  }, props(h, t) {
    // Half-closed eyes, and three dots that say it all.
    let lid = ease((t - 0.8) / 0.3) * (1 - ease((t - 3.6) / 0.25));
    if (lid > 0.05) for (let i = -1; i < 2; i += 2) {
        h.head(2 * i, 3.7, 4.3, 2.6 * lid, 2.2 * lid, 0.5, 0, 0xFFFFFFFF, false);
        h.head(2 * i, 3.2, 4.5, 1 * lid, 1.1 * lid, 0.4, 0, 0xFF1C191F, false);
        h.head(2 * i, 4.4, 4.6, 2.8 * lid, 1.2 * lid, 0.5, 0, 0xFF8F6A5A, false);
    }
    for (let i = 0; i < 3; i++) {
        let k = snap((t - 1.6 - 0.4 * i) / 0.18) * lid;
        if (k > 0.03) h.head(3.4 * (i - 1), 12.5, 0, 1.9 * k, 1.9 * k, 1.2 * k, 0, 0xFFFFFFFF, true);
    }
  } },
  CRICKETS: { seconds: 8, looping: true, pose(r, t) {
    // Nobody laughed. Rocking on the heels, a look left, a look right, a little cough.
    let beat = t % 8, inn = ease(t / 0.4), rock = sin(t * 2.2), look = sin(beat * PI / 2) * (1 - ease((beat - 5.8) / 0.3)), cough = jab((beat - 6.3) / 0.35) + jab((beat - 6.75) / 0.35);
    r.lean = (0.06 * rock + 0.18 * cough) * inn;
    r.headY = 0.65 * look * inn;
    r.headX = 0.1 * inn + 0.16 * cough;
    r.shoulders = 0.5 * inn;
    r.right(0.42 * inn - 2.3 * cough, 0.5 * inn * (1 - cough) - 0.5 * cough, 0.08);
    r.left(0.42 * inn, -0.5 * inn, 0.08);
    r.legs(-0.05 * rock * inn, -0.05 * rock * inn, 0.04);
  }, props(h, t) {
    // A tumbleweed comes by.
    let beat = t % 8, go = (beat - 1) / 4.6;
    if (go < 0 || go > 1) return;
    let k = ease(go * 8) * ease((1 - go) * 8), x = 34 - 68 * go, y = 4.6 + 4 * Math.abs(sin(go * 13)), turn = go * 15;
    for (let i = 0; i < 4; i++) {
        let a = turn + i * PI / 4;
        h.ground(x, y, 12, 8.4 * k, 1.1 * k, (7 - i) * k, a, i % 2 == 0 ? 0xFFB08A4E : 0xFF8E6B38, false);
        h.ground(x + 2.2 * sin(a * 2), y + 2.2 * sin(a * 2 + PI / 2), 12, 4.6 * k, 1 * k, 6 * k, a + 0.8, 0xFFC7A262, false);
    }
  } },
  RIMSHOT: { seconds: 3.8, looping: false, pose(r, t) {
    // Two on the drums, one on the cymbal, and both hands to the audience.
    let inn = ease(t / 0.25) * (1 - ease((t - 1.75) / 0.25)), one = jab((t - 0.4) / 0.26), two = jab((t - 0.62) / 0.26), three = jab((t - 1) / 0.34), show = snap((t - 1.9) / 0.3);
    r.up = -2.6 * inn + 0.4 * show;
    r.lean = 0.16 * inn + 0.08 * (one + two) - 0.14 * show;
    r.turn = 0.3 * three - 0.1 * one;
    r.headX = 0.12 * (one + two + three) - 0.12 * show;
    r.headZ = 0.22 * show;
    r.right((-1.5 + 0.55 * one) * inn - 1.15 * show, -0.25 * inn + 0.3 * show, 0.1 + 0.4 * show);
    r.left((-1.5 + 0.55 * two) * inn - 0.75 * three - 1.15 * show, 0.25 * inn - 0.4 * three - 0.3 * show, 0.1 + 0.4 * show);
    r.legs(-0.75 * inn, -0.75 * inn, 0.2 * inn + 0.05);
  }, props(h, t) {
    let k = snap(t / 0.3) * (1 - ease((t - 3.4) / 0.3)), one = jab((t - 0.48) / 0.14), two = jab((t - 0.7) / 0.14), ring = ease((t - 1.1) / 0.05) * (1 - ease((t - 1.1) / 1.3));
    for (let i = -1; i < 2; i += 2) {
        let hit = i < 0 ? one : two;
        h.ground(4.6 * i, 11.5 - 0.5 * hit, 12, 7.4 * k, 4.4 * k, 7.4 * k, 0, i < 0 ? 0xFFE8375C : 0xFF3E7BE8, false);
        h.ground(4.6 * i, 14 - 0.8 * hit, 12, 7.8 * k, 0.7 * k, 7.8 * k, 0, 0xFFF6F2EA, false);
        h.ground(4.6 * i, 5, 12, 0.9 * k, 9 * k, 0.9 * k, 0, 0xFFB9BEC9, false);
    }
    h.ground(13, 9, 9, 0.8 * k, 19 * k, 0.8 * k, 0, 0xFFB9BEC9, false);
    h.ground(13, 19, 9, 9.6 * k, 0.5 * k, 9.6 * k, 0.14 + 0.35 * ring * sin(t * 38), 0xFFF6CF4C, ring > 0.3);
    if (t < 2) for (let i = -1; i < 2; i += 2) {
        if (i < 0) h.right(0, -4, 0.6, 0.7 * k, 9 * k, 0.7 * k, 0, 0xFFE3BE86, false);
        else h.left(0, -4, 0.6, 0.7 * k, 9 * k, 0.7 * k, 0, 0xFFE3BE86, false);
    }
  } },
  JUMPSCARE: { seconds: 4.2, looping: false, pose(r, t) {
    // Stands there with a hanging head. Twitches. Then it is right inn your face.
    let still = ease(t / 0.5) * (1 - ease((t - 1.9) / 0.06)), twitch = still * (jab((t - 0.9) / 0.14) - jab((t - 1.35) / 0.12)), go = ease((t - 1.9) / 0.08) * (1 - ease((t - 3.3) / 0.4)), s = sin(t * 55) * go, giggle = ease((t - 3.6) / 0.2) * Math.abs(sin(t * 15));
    r.lean = 0.24 * still + 0.5 * go;
    r.up = 2.5 * jab((t - 1.88) / 0.4) + 0.5 * giggle;
    r.side = 0.5 * s;
    r.headX = 0.55 * still - 0.5 * go;
    r.headZ = 0.5 * twitch + 0.12 * s;
    r.headY = -0.3 * twitch;
    r.right(-0.1 * still - 2 * go, -0.1 * go, 0.03 + 0.28 * go + 0.1 * s);
    r.left(-0.1 * still - 2 * go, 0.1 * go, 0.03 + 0.28 * go - 0.1 * s);
    r.legs(0.3 * go, -0.4 * go, 0.03 + 0.1 * go);
  }, props(h, t) {
    let go = snap((t - 1.9) / 0.1) * (1 - ease((t - 3.2) / 0.3));
    if (go < 0.05) return;
    let k = go * (1.15 + 0.05 * sin(t * 55));
    h.head(0, 4, 0, 9 * k, 9 * k, 9 * k, 0, 0xFF17131C, false);
    for (let i = -1; i < 2; i += 2) {
        h.head(2.3 * i * k, 6, 4.7 * k, 2.8 * k, 2.4 * k, 0.4, 0.25 * i, 0xFFFFFFFF, true);
        h.head(2.2 * i * k, 5.9, 5 * k, 1 * k, 1 * k, 0.4, 0, 0xFFFF2038, true);
    }
    h.head(0, 1.6, 4.7 * k, 6.8 * k, 3.8 * k, 0.3, 0, 0xFF5E0E1E, false);
    for (let i = 0; i < 6; i++) for (let j = 0; j < 2; j++) h.head((i - 2.5) * 1.15 * k, (j == 0 ? 3 : 0.3), 5 * k, 0.8 * k, 1.3 * k, 0.3, 0.785, 0xFFFFF6E0, false);
  } },
  SUS: { seconds: 6, looping: true, pose(r, t) {
    // Leans inn, squints, points at you. Very suspicious.
    let beat = t % 6, inn = ease(t / 0.3), lean = ease((beat - 1) / 0.3) * (1 - ease((beat - 5) / 0.4)), side = sin(beat * 2.4), you = snap((beat - 3.3) / 0.2) * (1 - ease((beat - 4.8) / 0.3));
    r.lean = 0.08 * inn + 0.28 * lean;
    r.turn = 0.3 * inn * (1 - lean) * side + 0.25 * lean * (1 - you);
    r.headY = -0.3 * lean * (1 - you) + 0.3 * (1 - lean) * side;
    r.headZ = 0.24 * lean;
    r.headX = -0.14 * lean;
    r.side = 1 * lean;
    r.right(-1 * inn * (1 - you) - 1.45 * you, -0.85 * inn * (1 - you), 0.02);
    r.left(-1.9 * lean * inn - 0.9 * (1 - lean) * inn, 0.5 * inn, 0);
    r.rightLeg(-0.25 * lean, 0.06);
    r.leftLeg(0.2 * lean, 0.06);
  }, props(h, t) {
    let beat = t % 6, k = snap(t / 0.25), lean = ease((beat - 1) / 0.3) * (1 - ease((beat - 5) / 0.4)), look = sin(beat * 5) * (1 - lean);
    for (let i = -1; i < 2; i += 2) {
        let high = (3.2 - 1.9 * lean) * k;
        h.head(2.1 * i, 4, 4.4, 3.2 * k, high, 0.6, 0, 0xFFFFFFFF, false);
        h.head(2.1 * i + 0.8 * look, 4, 4.7, 1.2 * k, Math.min(1.4, high), 0.4, 0, 0xFF17141B, false);
        h.head(2.1 * i, 4.4 + high * 0.62, 4.7, 3.5 * k, 0.9 * k, 0.6, (i < 0 ? 0.3 : -0.05) * lean, 0xFF2A2026, false);
    }
    let q = snap((beat - 3.4) / 0.2) * (1 - ease((beat - 4.8) / 0.25));
    if (q > 0.03) {
        h.head(0, 16, 0, 1.8 * q, 4.6 * q, 1.4 * q, 0, 0xFFFF3347, true);
        h.head(0, 12, 0, 1.8 * q, 1.8 * q, 1.4 * q, 0, 0xFFFF3347, true);
    }
  } },
  GRASS: { seconds: 7, looping: false, pose(r, t) {
    // Shades the eyes from the strange bright thing inn the sky, kneels, and touches it. Wow.
    let sun = ease(t / 0.35) * (1 - ease((t - 1.2) / 0.3)), knee = ease((t - 1.3) / 0.5) * (1 - ease((t - 6.3) / 0.4)), pat = knee * ease((t - 2) / 0.3) * (1 - ease((t - 4.8) / 0.3)), s = sin(t * 5.5), wow = ease((t - 4.9) / 0.3) * (1 - ease((t - 6.3) / 0.3));
    r.lean = -0.1 * sun + 0.55 * knee - 0.5 * wow;
    r.headX = -0.2 * sun + 0.15 * knee - 0.45 * wow;
    r.headZ = 0.12 * pat * s;
    r.right(-2.15 * sun - (1.35 + 0.12 * s) * pat - 2.4 * wow, -0.55 * sun - 0.2 * pat + 0.16 * pat * sin(t * 2.7), 0.05 - 0.35 * wow);
    r.left(-0.7 * knee * (1 - wow) - 2.4 * wow, 0.2 * knee, 0.05 - 0.35 * wow);
    r.rightLeg(1.25 * knee, 0.05);
    r.leftLeg(-1.15 * knee, 0.08);
  }, props(h, t) {
    let k = snap((t - 0.7) / 0.35) * (1 - ease((t - 6.5) / 0.3));
    if (k < 0.03) return;
    h.ground(-3, 2.6 * k, 14, 9 * k, 5.2 * k, 9 * k, 0, 0xFF8A5C3A, false);
    h.ground(-3, 5.6 * k, 14, 9.3 * k, 1.8 * k, 9.3 * k, 0, 0xFF62B33E, false);
    for (let i = 0; i < 12; i++) {
        let sway = 0.22 * sin(t * 3 + i * 1.3);
        h.ground(-6.2 + 2.1 * (i % 4), 7.4 * k, 11 + 3 * (i % 3), 0.6 * k, (2.4 + i % 3 * 0.7) * k, 0.6 * k, sway, i % 2 == 0 ? 0xFF7FD04E : 0xFF4E9A30, false);
    }
    h.ground(-0.4, 8.6 * k, 17, 1.8 * k, 1.8 * k, 1.8 * k, 0.785, 0xFFFFE25A, false);
  } },
  CLOWN: { seconds: 4, looping: true, pose(r, t) {
    // Honk honk. And a silly little dance.
    let beat = t % 4, inn = ease(t / 0.3), nose = ease((beat - 0.5) / 0.25) * (1 - ease((beat - 1.7) / 0.25)), honk = jab((beat - 0.85) / 0.25) + jab((beat - 1.25) / 0.25), play = ease((beat - 1.9) / 0.25) * (1 - ease((beat - 3.8) / 0.2)), s = sin(t * 9);
    r.side = 1.5 * play * s;
    r.up = 0.9 * play * Math.abs(s) + 0.6 * honk;
    r.tilt = 0.12 * play * s;
    r.lean = 0.1 * honk;
    r.headX = 0.14 * honk - 0.1 * play;
    r.headZ = -0.2 * play * s + 0.08 * nose;
    r.right(-1.98 * nose * inn - 0.2 * play, -0.52 * nose, 0.08 + (1.7 + 0.5 * s) * play);
    r.left(-0.2 * play + 0.35 * nose, 0, 0.08 + (1.7 - 0.5 * s) * play + 0.6 * nose);
    r.rightLeg(-0.5 * play * Math.max(0, s), 0.1 + 0.25 * play);
    r.leftLeg(-0.5 * play * Math.max(0, -s), 0.1 + 0.25 * play);
  }, props(h, t) {
    let beat = t % 4, k = snap(t / 0.3), honk = jab((beat - 0.85) / 0.25) + jab((beat - 1.25) / 0.25);
    h.head(0, 3, 5.2, (2.5 + 0.9 * honk) * k, (2.5 - 0.9 * honk) * k, 2.3 * k, 0, 0xFFF52438, honk > 0.3);
    for (let i = -1; i < 2; i += 2) for (let j = 0; j < 3; j++) h.head((4.9 + 0.8 * (j % 2)) * i, 3.6 + 2.5 * j, -0.5, 3.4 * k, 3 * k, 5.4 * k, 0.15 * i * j, j == 0 ? 0xFFFF4B5C : j == 1 ? 0xFFFFC93A : 0xFF3FA7F5, false);
    h.head(1.4, 9.4, 0.4, 3.8 * k, 1.2 * k, 3.8 * k, -0.16, 0xFF7A3FE0, false);
    h.head(1.9, 11.2, 0.4, 2.4 * k, 3 * k, 2.4 * k, -0.16, 0xFF8F55F2, false);
    h.head(2.3, 13.2, 0.4, 1.5 * k, 1.5 * k, 1.5 * k, 0.785, 0xFFFFE04A, false);
    for (let i = -1; i < 2; i += 2) h.head(1.7 * i, 1, 4.3, 1.6 * k, 0.8 * k, 0.4, 0.35 * i, 0xFFFF6A7A, false);
    for (let i = -2; i < 3; i++) h.head(1.9 * i, -0.6, 1.2, 1.8 * k, 1.3 * k, (i % 2 == 0 ? 8 : 7) * k, 0, i % 2 == 0 ? 0xFFFFFFFF : 0xFFFF7FB0, false);
  } },
  LAG: { seconds: 4, looping: true, pose(r, t) {
    // Runs with three pictures a second, freezes, and catches up all at once.
    let beat = t % 4, f = (beat < 2.2 ? beat : beat < 3.3 ? 2.2 : 2.2 + (beat - 3.3) * 9) * 4, q = Math.trunc(f) / 4, s = sin(q * 8), warp = beat > 3.3 ? 1 : 0;
    r.lean = 0.16 + 0.12 * warp;
    r.up = 1.4 * Math.abs(s);
    r.side = (beat < 2.2 ? 1.6 * sin(q * 41) : 0) + 3 * warp * sin(q * 17);
    r.turn = 0.12 * s;
    r.headY = beat > 2.2 && beat < 3.3 ? 0 : 0.25 * sin(q * 23);
    r.right(0.95 * s, 0, 0.07);
    r.left(-0.95 * s, 0, 0.07);
    r.legs(-0.95 * s, 0.95 * s, 0.04);
  }, props(h, t) {
    // The waiting ring over the head, and one red bar of four.
    let beat = t % 4, k = ease(t / 0.2), f = t * 10;
    let now = Math.trunc(f);
    for (let i = 0; i < 8; i++) {
        let a = i * PI / 4;
        let on = (now - i) % 8 == 0 || (now - i) % 8 == 1;
        h.ground(3.2 * sin(a), 41 + 3.2 * sin(a + PI / 2), 0, 1.5 * k, 1.5 * k, 0.8, 0, on ? 0xFFFFFFFF : 0xFF77808F, on);
    }
    for (let i = 0; i < 4; i++) h.ground(8 + 1.9 * i, 38.5 + 0.8 * i, 0, 1.4 * k, (1.6 + 1.6 * i) * k, 0.8, 0, i == 0 ? sin(t * 12) > 0 ? 0xFFFF3B4C : 0xFF8A2732 : 0xFF4B5160, i == 0);
    if (beat > 2.2 && beat < 3.3) for (let i = 0; i < 5; i++) h.ground(7 * sin(i * 2.3), 8 + 5 * i, 4, 5, 1, 0.6, 0, i % 2 == 0 ? 0xFFFF4FD8 : 0xFF4FF0FF, true);
  } },
  NPC: { seconds: 6, looping: true, pose(r, t) {
    // The same three moves for ever, each of them a bit too exact.
    let beat = t % 6, inn = ease(t / 0.25), wave = ease((beat - 0.4) / 0.12) * (1 - ease((beat - 2.2) / 0.12)), talk = ease((beat - 2.6) / 0.12) * (1 - ease((beat - 4.4) / 0.12)), turn = ease((beat - 4.7) / 0.1) * (1 - ease((beat - 5.5) / 0.1));
    let f = beat * 4, step = Math.trunc(f) % 2 == 0 ? 1 : -1, idle = sin(t * 2);
    r.up = 0.25 * idle * inn;
    r.turn = 0.1 * talk * step;
    r.headY = 0.8 * turn;
    r.headZ = 0.12 * talk * step;
    r.headX = 0.1 * talk * step;
    r.right(-0.9 * talk * (step > 0 ? 1 : 0.55), -0.3 * talk, 0.1 * inn + (2.35 + 0.3 * step) * wave);
    r.left(-0.9 * talk * (step > 0 ? 0.55 : 1), 0.3 * talk, 0.1 * inn);
    r.legs(0, 0, 0.06 * inn);
  }, props(h, t) {
    let beat = t % 6, k = snap(t / 0.25), y = 41 + 0.8 * sin(t * 3), talk = ease((beat - 2.6) / 0.12) * (1 - ease((beat - 4.4) / 0.12));
    // The quest mark. While it talks, its box of text writes itself.
    if (talk < 0.5) {
        h.ground(0, y + 3, 0, 2.8 * k, 2 * k, 1.8 * k, 0, 0xFFFFC928, true);
        h.ground(0, y + 0.6, 0, 2.2 * k, 4 * k, 1.6 * k, 0, 0xFFFFD84F, true);
        h.ground(0, y - 3.2, 0, 2 * k, 2 * k, 1.6 * k, 0, 0xFFFFC928, true);
        return;
    }
    h.ground(0, 41, -0.6, 25 * talk, 9 * talk, 0.6, 0, 0xFFF7F2E4, false);
    h.ground(0, 41, -0.9, 26.4 * talk, 10.4 * talk, 0.5, 0, 0xFF5D4A3A, false);
    for (let i = 0; i < 3; i++) {
        let w = (i == 2 ? 11 : 20) * ease((beat - 2.8 - 0.45 * i) / 0.42);
        if (w > 0.3) h.ground(-10 + w / 2, 43.4 - 2.5 * i, 0, w, 1.1, 0.5, 0, 0xFF4A4250, false);
    }
  } },
  BRAIN: { seconds: 6.4, looping: false, pose(r, t) {
    // Every thought makes it bigger, until it carries you off.
    let inn = ease(t / 0.3), think = inn * (1 - ease((t - 3.5) / 0.3)), grow = jab((t - 0.8) / 0.3) + jab((t - 1.7) / 0.3) + jab((t - 2.6) / 0.3), sky = ease((t - 3.5) / 0.7) * (1 - ease((t - 5.8) / 0.4)), s = sin(t * 2.6);
    r.air = sky > 0.05;
    r.up = 0.7 * grow + (7 + 0.9 * s) * sky;
    r.lean = 0.1 * think - 0.14 * sky;
    r.headX = 0.16 * think - 0.22 * grow - 0.16 * sky;
    r.headZ = 0.08 * think * s;
    r.right(-2.2 * think - 0.35 * sky, -0.35 * think, 0.05 + 1.25 * sky);
    r.left(-2.2 * think - 0.35 * sky, 0.35 * think, 0.05 + 1.25 * sky);
    r.rightLeg(0.2 * sky, 0.05);
    r.leftLeg(-0.5 * sky, 0.05);
  }, props(h, t) {
    let big = 0.45 * snap((t - 0.2) / 0.3) + 0.3 * snap((t - 0.8) / 0.3) + 0.35 * snap((t - 1.7) / 0.3) + 0.45 * snap((t - 2.6) / 0.3), end = 1 - ease((t - 5.9) / 0.35), k = big * end * (1 + 0.03 * sin(t * 12)), sky = ease((t - 3.5) / 0.5) * end;
    if (k < 0.03) return;
    let glow = t > 2.6;
    for (let i = -1; i < 2; i += 2) {
        h.head(2.5 * i * k, 8 + 2.6 * k, 0, 4.7 * k, 5 * k, 8.6 * k, 0, 0xFFFF9EBB, glow);
        h.head(2.3 * i * k, 8 + 5.4 * k, 0, 3.4 * k, 1.2 * k, 6.4 * k, 0, 0xFFFFB6CC, glow);
        h.head(5 * i * k, 8 + 2.2 * k, -0.4 * k, 0.9 * k, 3.2 * k, 6 * k, 0, 0xFFF587A8, glow);
        for (let j = 0; j < 3; j++) h.head(2.5 * i * k, 8 + (1.3 + 1.5 * j) * k, 4.4 * k, (j == 1 ? 3.8 : 3) * k, 0.5 * k, 0.4 * k, 0.2 * i * (j - 1), 0xFFD9668B, false);
    }
    if (sky > 0.05) for (let i = 0; i < 10; i++) {
        let a = i * PI / 5 + t * 0.5, far = (14 + 1.5 * sin(t * 7 + i)) * sky;
        h.head(far * sin(a), 12 + far * sin(a + PI / 2), -3, 0.9, 5 * sky, 0.7, -a, i % 2 == 0 ? 0xFF8FE4FF : 0xFFFFC7F0, true);
    }
  } },
  STONKS: { seconds: 6, looping: false, pose(r, t) {
    // Arms folded inn front of the chart. It only goes one way. Nods, thumb up.
    let inn = ease(t / 0.35), up = ease((t - 3.4) / 0.25), nod = up * jab((t - 3.9) / 0.3) + up * jab((t - 4.4) / 0.3);
    r.turn = -0.22 * inn;
    r.lean = -0.09 * inn;
    r.headX = -0.1 * inn + 0.2 * nod;
    r.headY = 0.15 * inn;
    r.headZ = 0.05 * inn;
    r.right((-1.05 * (1 - up) - 1.5 * up) * inn, (-0.9 * (1 - up) + 0.1 * up) * inn, 0);
    r.left(-1.1 * inn, 0.95 * inn, 0);
    r.legs(0.05 * inn, -0.05 * inn, 0.1 * inn);
  }, props(h, t) {
    let k = snap((t - 0.1) / 0.35) * (1 - ease((t - 5.6) / 0.3));
    if (k < 0.03) return;
    h.ground(0, 26, -11, 40 * k, 30 * k, 0.8, 0, 0xFF16264A, false);
    for (let i = 0; i < 4; i++) h.ground(0, 16 + 6.5 * i, -10.5, 38 * k, 0.3, 0.3, 0, 0xFF35508A, false);
    // Down a bit, up a bit, then through the roof.
    let x = -17, y = 16;
    for (let i = 0; i < 6; i++) {
        let a = i % 2 == 0 ? 0.75 : -0.35, long1 = i == 5 ? 0 : i == 4 ? 15 : 8, part = ease((t - 0.7 - 0.45 * i) / 0.45) * long1;
        if (i == 4) a = 0.95;
        let ex = x + part * sin(a + PI / 2), ey = y + part * sin(a);
        if (part > 0.1) h.ground((x + ex) / 2, (y + ey) / 2, -9.9, part + 1.4, 1.9, 1, a, 0xFFFF8A2B, true);
        if (part > 0.1 && part < long1 || i == 4 && part > 0.1) for (let j = -1; j < 2; j += 2) h.ground(ex - 1.8 * sin(a + 0.8 * j + PI / 2), ey - 1.8 * sin(a + 0.8 * j), -9.8, 5.4, 1.9, 1, a + 0.8 * j, 0xFFFFA24D, true);
        x = x + long1 * sin(a + PI / 2);
        y = y + long1 * sin(a);
    }
    let up = ease((t - 3.4) / 0.25) * k;
    if (up > 0.03) h.right(0, 0, 2.6, 1.3 * up, 1.3 * up, 2.8 * up, 0, 0xFFE8B48E, false);
    // The tie.
    h.ground(0, 19, 2.7, 1.6 * k, 7 * k, 0.5, 0, 0xFFD83A4A, false);
  } },
  DUCK: { seconds: 4, looping: true, pose(r, t) {
    // Squeak. Squeak. Happy.
    let beat = t % 4, inn = ease(t / 0.3), press = jab((beat - 0.6) / 0.3) + jab((beat - 1.1) / 0.3) + jab((beat - 2.4) / 0.2) + jab((beat - 2.65) / 0.2) + jab((beat - 2.9) / 0.3), s = sin(t * 3.2);
    r.lean = 0.07 * inn + 0.05 * press;
    r.up = 0.6 * press;
    r.side = 0.5 * s * inn;
    r.tilt = 0.04 * s;
    r.headX = 0.26 * inn - 0.12 * press;
    r.headZ = 0.16 * s * inn;
    r.right(-1.22 * inn, (-0.1 - 0.24 * press) * inn, 0.03);
    r.left(-1.22 * inn, (0.1 + 0.24 * press) * inn, 0.03);
    r.legs(0, 0, 0.06);
  }, props(h, t) {
    let beat = t % 4, k = snap(t / 0.3), press = jab((beat - 0.6) / 0.3) + jab((beat - 1.1) / 0.3) + jab((beat - 2.4) / 0.2) + jab((beat - 2.65) / 0.2) + jab((beat - 2.9) / 0.3), w = k * (1 - 0.3 * press), g = k * (1 + 0.25 * press), y = 18, x = 0.5 * sin(t * 3.2);
    h.ground(x, y, 11.5, 7.4 * w, 5.2 * g, 8.4 * k, 0, 0xFFFFD630, false);
    h.ground(x, y + 4.8 * g, 13.4, 5.4 * w, 5 * g, 5.2 * k, 0, 0xFFFFE052, false);
    h.ground(x, y + 4.2 * g, 16.6, 3.4 * w, 1.3 + 1.2 * press, 2.2 * k, 0, 0xFFFF8524, false);
    h.ground(x, y + 1.6 * g, 6.8, 3.4 * w, 2.4 * g, 2 * k, 0, 0xFFF5C51E, false);
    for (let i = -1; i < 2; i += 2) {
        h.ground(x + 1.6 * i * w, y + 5.8 * g, 16.1, 1, press > 0.4 ? 0.3 : 1.3, 0.4, 0, 0xFF1B1820, false);
        h.ground(x + 3.9 * i * w, y + 0.4, 11, 0.9, 2.8 * g, 4.6 * k, 0.25 * i * press, 0xFFF5C51E, false);
    }
  } },
  BANANA: { seconds: 5.4, looping: false, pose(r, t) {
    // Strolls along, whistles, and then there is that peel.
    let walk = ease(t / 0.2) * (1 - ease((t - 1.4) / 0.1)), s = sin(t * 7), k = Math.max(0, Math.min(1, (t - 1.45) / 0.6)), fall = k * k, over = ease(k * 1.25), hop = jab((t - 1.45) / 0.62), flail = ease((t - 1.45) / 0.1) * (1 - ease((t - 2.1) / 0.15)), bump = t > 2.05 ? Math.abs(sin((t - 2.05) * 12)) * Math.max(0, 1 - (t - 2.05) * 2.4) : 0, daze = ease((t - 2.5) / 0.4);
    r.air = k > 0;
    r.up = 0.5 * walk * Math.abs(s) + 9 * hop - 8.2 * fall + 1.3 * bump;
    r.lean = -0.04 * walk - 1.5 * over;
    r.tilt = 0.04 * walk * s;
    r.headX = -0.14 * walk - 0.1 * fall;
    r.headY = 0.4 * daze * sin(t * 4);
    r.right(0.5 * walk * s - 2.2 * flail - 0.1 * fall, 0, 0.06 + 0.9 * flail + 0.75 * fall);
    r.left(-0.5 * walk * s - 2.2 * flail - 0.1 * fall, 0, 0.06 + 0.9 * flail + 0.75 * fall);
    r.rightLeg(-0.5 * walk * s - 1.5 * over - 0.5 * hop, 0.05 + 0.15 * fall);
    r.leftLeg(0.5 * walk * s - 1.5 * over - 0.2 * hop, 0.05 + 0.15 * fall);
  }, props(h, t) {
    // The peel waits, then flies off over the head.
    let fly = Math.max(0, t - 1.45), x = -1.9 - 10 * fly, y = Math.max(0.8, 0.8 + 46 * fly - 42 * fly * fly), turn = y > 0.9 ? fly * 11 : 0, inn = ease(t / 0.2);
    h.ground(x, y + 0.9, 4, 1.6 * inn, 1.8 * inn, 1.6 * inn, turn, 0xFF9A7A2C, false);
    for (let i = -1; i < 2; i += 2) h.ground(x + 2 * i * sin(turn + PI / 2), y + 2 * i * sin(turn), 4, 4.6 * inn, 0.8 * inn, 1.8 * inn, turn - 0.3 * i, 0xFFFFDE3C, false);
    h.ground(x, y, 4, 1.8 * inn, 0.8 * inn, 6 * inn, turn, 0xFFFFE968, false);
    let star = ease((t - 2.3) / 0.3) * (1 - ease((t - 5) / 0.3));
    if (star > 0.03) for (let i = 0; i < 5; i++) {
        let a = t * 4.5 + i * 2 * PI / 5;
        h.ground(7 * sin(a), 9 + 1.2 * sin(t * 6 + i), -17 + 6 * sin(a + PI / 2), 2 * star, 2 * star, 1, a, i % 2 == 0 ? 0xFFFFE24A : 0xFFFFFFFF, true);
    }
  } },
  TOILET: { seconds: 9, looping: true, pose(r, t) {
    // Reads the paper. Effort. Relief. Flush.
    let beat = t % 9, inn = ease(t / 0.4), push = ease((beat - 3) / 0.4) * (1 - ease((beat - 5) / 0.15)), ah = ease((beat - 5.1) / 0.3) * (1 - ease((beat - 6.6) / 0.3)), pull = jab((beat - 6.7) / 0.8), read = inn * (1 - pull);
    r.up = -3.6 * inn;
    r.lean = (0.14 + 0.34 * push - 0.24 * ah) * inn;
    r.side = 0.16 * push * sin(t * 50);
    r.shoulders = 0.9 * push;
    r.headX = 0.2 * read - 0.1 * push - 0.5 * ah;
    r.headY = 0.16 * read * (1 - push - ah) * sin(t * 1.9);
    r.right(-1.2 * read - 2.6 * pull, -0.2 * read, 0.06 + 0.15 * pull);
    r.left(-1.2 * inn, 0.2 * inn, 0.06);
    r.legs(-1.45 * inn, -1.45 * inn, 0.14 * inn);
  }, props(h, t) {
    let beat = t % 9, k = snap(t / 0.35), pull = jab((beat - 6.7) / 0.8);
    h.ground(0, 2.4 * k, -1, 5 * k, 4.8 * k, 6 * k, 0, 0xFFE6EAF1, false);
    h.ground(0, 5.4 * k, 0, 8.6 * k, 2.4 * k, 10 * k, 0, 0xFFF9FBFE, false);
    h.ground(0, 6.9 * k, 0, 9.4 * k, 0.8 * k, 10.8 * k, 0, 0xFFD8A46A, false);
    h.ground(0, 14 * k, -7.4, 11 * k, 10 * k, 4 * k, 0, 0xFFF1F4F9, false);
    h.ground(0, 19.4 * k, -7.4, 12 * k, 1 * k, 4.8 * k, 0, 0xFFFFFFFF, false);
    h.ground(-7.4, 24 - 4 * pull, -6.6, 0.4, 11 * k, 0.4, 0, 0xFFB7BCC8, false);
    h.ground(-7.4, 18 - 4 * pull, -6.6, 1.5 * k, 2 * k, 1.5 * k, 0, 0xFF8C5A34, false);
    // The roll beside it.
    h.ground(10, 11, 2, 1.6 * k, 3.4 * k, 3.4 * k, 0, 0xFFFFFFFF, false);
    h.ground(10, 7.6, 3.6, 1.4 * k, 5 * k, 0.3, 0, 0xFFF3F3F6, false);
    // The paper hides most of the face.
    let fold = 1 - ease((beat - 6.4) / 0.2) + ease((beat - 7.6) / 0.3);
    if (fold > 0.05) {
        for (let i = -1; i < 2; i += 2) h.ground(3.6 * i * fold, 15.5, 13 - 0.5, 7 * k * fold, 9.5 * k, 0.5, 0, 0xFFF1EDE0, false);
        h.ground(0, 18.8, 13.1, 11 * k * fold, 1.4 * k, 0.3, 0, 0xFF38343C, false);
        h.ground(-3.5 * fold, 14.6, 13.1, 4.6 * k * fold, 4.4 * k, 0.3, 0, 0xFF9AA0AC, false);
        for (let i = 0; i < 4; i++) h.ground(3.5 * fold, 16.4 - 1.4 * i, 13.1, 5 * k * fold, 0.5, 0.3, 0, 0xFF8B8790, false);
    }
  } },
  MEWING: { seconds: 5.6, looping: false, pose(r, t) {
    // Shh. Can't talk. One finger along the jaw, and the profile for everyone.
    let shh = ease(t / 0.3) * (1 - ease((t - 1.5) / 0.25)), jaw = ease((t - 1.6) / 0.3) * (1 - ease((t - 3.5) / 0.3)), run = ease((t - 2) / 1.1), show = ease((t - 3.4) / 0.4), nod = show * jab((t - 4) / 0.35);
    r.turn = -0.18 * shh + 0.5 * show;
    r.lean = 0.06 * shh - 0.12 * show;
    r.headX = 0.08 * shh - 0.24 * jaw - 0.16 * show - 0.12 * nod;
    r.headY = 0.18 * shh + 0.45 * jaw * run + 0.35 * show;
    r.headZ = 0.1 * jaw;
    r.right(-1.98 * shh - (2 + 0.1 * run) * jaw - 1 * show, -0.52 * shh - (0.5 - 0.5 * run) * jaw - 0.9 * show, 0.03);
    r.left(-1 * show, 0.95 * show, 0.06);
    r.legs(0.06 * show, -0.06 * show, 0.06 + 0.05 * show);
  }, props(h, t) {
    let run = ease((t - 2) / 1.1), gone = 1 - ease((t - 5.1) / 0.3);
    if (run < 0.03 || gone < 0.03) return;
    // The line of light the finger draws, and the chin it leaves behind.
    h.head(-4.3 + 4.3 * run, 0.2, 4.4, 8.6 * run * gone, 1 * gone, 0.6, 0, 0xFFFFE9A8, true);
    for (let i = -1; i < 2; i += 2) h.head(4.3 * i, 1.1, 2.4, 0.6, 1 * gone, 4 * run * gone, 0, 0xFFFFE9A8, true);
    let shine = jab((t - 3.3) / 0.8) + jab((t - 4.3) / 0.6);
    if (shine > 0.05) for (let i = 0; i < 2; i++) h.head(-4.8, 0.9, 4.8, 0.9 * shine, 8 * shine, 0.6, 0.785 + i * PI / 2, 0xFFFFFFFF, true);
  } },
  CAT_VIBE: { seconds: 0, looping: true, pose(r, t) {
    // Two beats a second, all of it inn the neck.
    let inn = ease(t / 0.3), p = t * 2 * PI, s = sin(p), b = Math.abs(sin(p)), paw = sin(p / 2);
    r.up = -0.5 * b * inn;
    r.side = 0.7 * s * inn;
    r.tilt = 0.05 * s * inn;
    r.turn = 0.14 * paw * inn;
    r.headZ = 0.3 * s * inn;
    r.headX = (0.2 * b - 0.08) * inn;
    r.right((-1.55 - 0.28 * s) * inn, -0.16 * inn, 0.03);
    r.left((-1.55 + 0.28 * s) * inn, 0.16 * inn, 0.03);
    r.legs(-0.1 * b * inn, -0.1 * b * inn, 0.08);
  }, props(h, t) {
    let k = snap(t / 0.3), s = sin(t * 2 * PI);
    for (let i = -1; i < 2; i += 2) {
        for (let j = 0; j < 3; j++) h.head((2.7 + 0.3 * j) * i, 8.7 + 1.1 * j, 0.6, (3.2 - j) * k, 1.2 * k, 1.4 * k, 0, 0xFFF4F2F5, false);
        h.head(2.8 * i, 9.1, 1.4, 1.3 * k, 1.6 * k, 0.3, 0, 0xFFFFA9C2, false);
        for (let j = 0; j < 2; j++) h.head(5.2 * i, 2.6 - 1.1 * j, 4.4, 4 * k, 0.35, 0.35, 0.12 * i * (j == 0 ? 1 : -1), 0xFFFFFFFF, false);
        // Headphones between the ears.
        h.head(4.9 * i, 4, 0, 1.8 * k, 4.2 * k, 4.2 * k, 0, 0xFF2C2732, false);
        h.head(5.9 * i, 4, 0, 0.5 * k, 2.4 * k, 2.4 * k, 0, 0xFFFF5FA8, true);
    }
    h.head(0, 2.8, 4.5, 1.3 * k, 0.9 * k, 0.6, 0, 0xFFFF8FB0, false);
    h.head(0, 8.7, -0.8, 9.6 * k, 1 * k, 1.6 * k, 0, 0xFF2C2732, false);
    // The tail keeps time too.
    for (let i = 0; i < 6; i++) h.ground(s * 0.32 * i * i * 0.5, 11 + 1.9 * i, -3.5 - 2.2 * sin(i * 0.55), 1.9 * k, 2.4 * k, 1.9 * k, -0.14 * s * i, i == 5 ? 0xFFFFA9C2 : 0xFFF4F2F5, false);
  } },
  BONK: { seconds: 4, looping: false, pose(r, t) {
    // That head over there is asking for it.
    let inn = ease(t / 0.25), wind = ease((t - 0.3) / 0.5) * (1 - ease((t - 1.15) / 0.1)), hit = ease((t - 1.15) / 0.12) * (1 - ease((t - 2.1) / 0.4)), proud = ease((t - 2.4) / 0.35);
    r.lean = -0.18 * wind + 0.34 * hit - 0.08 * proud;
    r.turn = -0.15 * wind + 0.1 * hit + 0.2 * proud;
    r.up = 1 * wind;
    r.headX = 0.12 * inn * (1 - proud) - 0.16 * proud;
    r.headZ = 0.14 * proud;
    r.right((-0.4 * inn * (1 - wind) * (1 - hit) - 2.9 * wind - 0.95 * hit) * (1 - proud) - 0.25 * proud, -0.18 * hit, 0.12);
    r.left(-0.5 * wind - 0.2 * hit + 0.35 * proud, 0, 0.12 + 0.3 * wind + 0.6 * proud);
    r.rightLeg(-0.28 * hit, 0.06);
    r.leftLeg(0.25 * hit, 0.06);
  }, props(h, t) {
    let k = snap(t / 0.25), hit = ease((t - 1.24) / 0.06), flat = hit * (0.5 + 0.5 * (1 - ease((t - 1.35) / 0.5))), gone = 1 - ease((t - 3.6) / 0.3), b = k * gone;
    for (let i = 0; i < 4; i++) h.right(0, -2 - 3.4 * i, 0.5, (1.4 + 0.55 * i) * b, 3.6 * b, (1.4 + 0.55 * i) * b, 0, i == 0 ? 0xFF5A3A28 : 0xFFD59B5C, false);
    // A melon with a face on a post.
    let w = 8 * b * (1 + 0.22 * flat), g = 8 * b * (1 - 0.42 * flat), y = 7 + g / 2;
    h.ground(-3.5, 3.5, 15, 2.4 * b, 7 * b, 2.4 * b, 0, 0xFF7E5A38, false);
    h.ground(-3.5, y, 15, w, g, w, 0, 0xFF74A838, false);
    for (let i = -1; i < 2; i++) h.ground(-3.5 + 2.6 * i, y, 15, 0.9 * b, g + 0.2, w + 0.3, 0, 0xFF4C7A25, false);
    for (let i = -1; i < 2; i += 2) {
        h.ground(-3.5 + 1.8 * i, y + 0.8, 15 + w / 2, 1.8 * b, (hit > 0.5 ? 0.5 : 1.8) * b, 0.5, hit * 0.5 * i, 0xFF17141B, false);
    }
    h.ground(-3.5, y - 1.8, 15 + w / 2, 2 * b, (hit > 0.5 ? 1.4 : 0.5) * b, 0.5, 0, 0xFF17141B, false);
    let lump = snap((t - 1.5) / 0.5) * b;
    if (t > 1.5) h.ground(-3.5, y + g / 2 + 1.3 * lump, 15, 2.6 * lump, 2.8 * lump, 2.6 * lump, 0, 0xFFFF6F86, false);
    let star = ease((t - 1.24) / 0.1) * (1 - ease((t - 1.6) / 0.3));
    if (star > 0.04) for (let i = 0; i < 8; i++) {
        let a = i * PI / 4, far = 5 + 16 * (t - 1.24);
        h.ground(-3.5 + far * sin(a), y + 3 + far * sin(a + PI / 2), 16, 1 * star, 4 * star, 0.8, -a, i % 2 == 0 ? 0xFFFFE04A : 0xFFFFFFFF, true);
    }
  } },
  TABLE_FLIP: { seconds: 4.8, looping: false, pose(r, t) {
    // Breathe inn. Breathe out. No.
    let inn = ease(t / 0.3) * (1 - ease((t - 1.5) / 0.1)), boil = inn * ease((t - 0.5) / 0.9), flip = ease((t - 1.5) / 0.16) * (1 - ease((t - 2.2) / 0.35)), huff = ease((t - 2.5) / 0.35), s = sin(t * 46), pant = huff * sin(t * 7);
    r.lean = 0.34 * inn - 0.28 * flip + 0.2 * huff + 0.05 * pant;
    r.side = 0.3 * boil * s;
    r.up = 1.8 * jab((t - 1.5) / 0.4);
    r.shoulders = 0.9 * boil + 0.6 * pant;
    r.headX = 0.16 * inn - 0.3 * flip + 0.05 * huff;
    r.headZ = 0.06 * boil * s;
    r.right(-0.98 * inn - 2.75 * flip - 0.1 * huff, -0.08 * inn, 0.08 - 0.35 * flip + 0.3 * huff);
    r.left(-0.98 * inn - 2.75 * flip - 0.1 * huff, 0.08 * inn, 0.08 - 0.35 * flip + 0.3 * huff);
    r.rightLeg(-0.2 * flip, 0.1 + 0.06 * huff);
    r.leftLeg(0.25 * flip, 0.1 + 0.06 * huff);
  }, props(h, t) {
    let k = snap(t / 0.3) * (1 - ease((t - 4.3) / 0.3)), go = Math.max(0, Math.min(1.05, t - 1.53)), x = 26 * go, y = 11 + 62 * go - 66 * go * go, turn = -go * 6.1, z = 12 + 5 * go, c = sin(turn + PI / 2), s = sin(turn);
    if (k < 0.03) return;
    h.ground(x, y, z, 22 * k, 1.4 * k, 11 * k, turn, 0xFFA8713F, false);
    for (let i = -1; i < 2; i += 2) for (let j = -1; j < 2; j += 2) h.ground(x + 9.3 * i * c + 5.3 * s, y + 9.3 * i * s - 5.3 * c, z + 4.2 * j, 1.5 * k, 9.6 * k, 1.5 * k, turn, 0xFF7D5230, false);
    // Cup and plates take their own way.
    for (let i = 0; i < 3; i++) {
        let px = 6 * (i - 1) + (10 * i + 4) * go, py = Math.max(0.8, 13 + (70 + 14 * i) * go - (82 + 6 * i) * go * go);
        h.ground(px, py, z + 2 * i, (i == 1 ? 2.6 : 5) * k, (i == 1 ? 3.2 : 0.7) * k, (i == 1 ? 2.6 : 5) * k, go * (7 + 3 * i), i == 1 ? 0xFFFF6FA5 : 0xFFF7F8FB, false);
    }
    let rage = ease((t - 0.6) / 0.3) * (1 - ease((t - 2.2) / 0.2));
    if (rage > 0.04) for (let i = 0; i < 4; i++) h.head(5 + (i % 2 == 0 ? -1.3 : 1.3), 9.5 + (i < 2 ? 1.3 : -1.3), 2, 1.8 * rage, 0.8 * rage, 0.7, i == 0 || i == 3 ? 0.785 : -0.785, 0xFFFF2F3F, true);
  } },
  DRAMA: { seconds: 5.4, looping: false, pose(r, t) {
    // Left. Right. Front! And down onto one knee.
    let a = snap((t - 0.4) / 0.12) * (1 - ease((t - 1.05) / 0.05)), b = snap((t - 1.05) / 0.12) * (1 - ease((t - 1.7) / 0.05)), c = snap((t - 1.7) / 0.14), low = ease((t - 2.7) / 0.5), s = sin(t * 30) * c * (1 - ease((t - 2.2) / 0.4));
    r.lean = -0.1 * (a + b) + 0.24 * c * (1 - low) - 0.16 * low;
    r.turn = 0.55 * a - 0.55 * b;
    r.side = 0.3 * s;
    r.headY = 0.5 * a - 0.5 * b + 0.3 * low;
    r.headX = -0.1 * (a + b + c) - 0.25 * low;
    r.headZ = 0.14 * low;
    r.right(-1 * a - 0.3 * b - 1.75 * c * (1 - low) - 2.2 * low, -0.6 * a - 0.3 * c * (1 - low) - 0.5 * low, 0.05 + 0.5 * b + 0.2 * c * (1 - low));
    r.left(-0.3 * a - 1 * b - 1.75 * c * (1 - low) - 0.35 * low, 0.6 * b + 0.3 * c * (1 - low), 0.05 + 0.5 * a + 0.2 * c * (1 - low) + 0.9 * low);
    r.rightLeg(1.25 * low - 0.2 * c * (1 - low), 0.08);
    r.leftLeg(-1.15 * low + 0.2 * c * (1 - low), 0.08);
  }, props(h, t) {
    let k = ease((t - 1.65) / 0.1) * (1 - ease((t - 5) / 0.3));
    if (k < 0.03) return;
    // The spot finds its star; rays burst behind on the last note.
    h.ground(0, 0.3, 0, 24 * k, 0.5, 24 * k, 0, 0xFFFFE9A0, true);
    h.ground(0, 0.25, 0, 30 * k, 0.4, 17 * k, 0, 0xFFFFDC7A, true);
    h.ground(0, 0.25, 0, 17 * k, 0.4, 30 * k, 0, 0xFFFFDC7A, true);
    let burst = k * (1 - ease((t - 2.5) / 0.6));
    if (burst > 0.03) for (let i = 0; i < 14; i++) {
        let a = i * PI / 7, far = 21 + 3 * (i % 2) + 2 * sin(t * 24 + i);
        h.ground(far * sin(a), 20 + far * sin(a + PI / 2), -7, 2 * burst, 13 * burst, 0.6, -a, i % 2 == 0 ? 0xFFE8263C : 0xFFFFFFFF, true);
    }
  } },
  GHOST: { seconds: 0, looping: true, pose(r, t) {
    // Hovers. And every few seconds: boo!
    let beat = t % 5, inn = ease(t / 0.4), boo = ease((beat - 2.6) / 0.1) * (1 - ease((beat - 3.6) / 0.4)), s = sin(t * 2.1);
    r.air = true;
    r.up = (3 + 1.1 * s) * inn + 2 * boo;
    r.side = 1.4 * sin(t * 1.3) * inn;
    r.tilt = 0.05 * sin(t * 1.3) * inn;
    r.lean = 0.08 * inn + 0.16 * boo;
    r.headZ = 0.1 * sin(t * 1.7) * inn;
    r.headX = -0.15 * boo;
    r.right((-1.15 - 0.16 * s) * inn - 1.1 * boo, 0.1 * inn, 0.1 - 0.2 * boo + 0.06 * boo * sin(t * 30));
    r.left((-1.15 + 0.16 * s) * inn - 1.1 * boo, -0.1 * inn, 0.1 - 0.2 * boo - 0.06 * boo * sin(t * 30));
    r.legs(0.25 * inn, 0.15 * inn, 0.02);
  }, props(h, t) {
    let beat = t % 5, k = snap(t / 0.3), inn = ease(t / 0.4), boo = ease((beat - 2.6) / 0.1) * (1 - ease((beat - 3.6) / 0.4)), up = (3 + 1.1 * sin(t * 2.1)) * inn + 2 * boo, x = 1.4 * sin(t * 1.3) * inn;
    h.head(0, 3.6, 0, 9.8 * k, 10.6 * k, 9.8 * k, 0, 0xFFF6F7FC, false);
    h.head(0, 9.2, 0, 7.4 * k, 1.2 * k, 7.4 * k, 0, 0xFFFFFFFF, false);
    for (let i = -1; i < 2; i += 2) h.head(2 * i, 4.3, 5, 1.9 * k, (2.8 + 0.9 * boo) * k, 0.4, 0, 0xFF211D29, false);
    if (boo > 0.05) h.head(0, 1, 5, 2.4 * boo, 2.6 * boo, 0.4, 0, 0xFF211D29, false);
    h.right(0, 4.6, 0, 5.2 * k, 13.4 * k, 5.2 * k, 0, 0xFFF1F3F9, false);
    h.left(0, 4.6, 0, 5.2 * k, 13.4 * k, 5.2 * k, 0, 0xFFF1F3F9, false);
    h.ground(x, 18 + up, 0.4, 9.6 * k, 13 * k, 7 * k, 0, 0xFFF6F7FC, false);
    h.ground(x, 9 + up, 0, 11 * k, 8 * k, 8.6 * k, 0, 0xFFF1F3F9, false);
    // The hem swings behind.
    for (let i = 0; i < 5; i++) h.ground(x * 0.7 + 2.5 * (i - 2), 3.4 + up + 0.7 * sin(t * 4 + i * 1.9), 0.3 * sin(t * 3 + i), 2.5 * k, (4.6 + i % 2 * 1.6) * k, 9 * k, 0, i % 2 == 0 ? 0xFFF6F7FC : 0xFFE6E9F4, false);
  } },
  ASCEND: { seconds: 0, looping: true, pose(r, t) {
    // Arms out, eyes up, and slowly off the ground.
    let inn = ease(t / 0.6), rise = ease((t - 0.5) / 2.5), s = sin(t * 1.6);
    r.air = true;
    r.up = (11 + 1.2 * s) * rise;
    r.lean = -0.08 * inn;
    r.headX = -0.3 * inn + 0.04 * s;
    r.right(0, 0, (1.5 + 0.05 * s) * inn);
    r.left(0, 0, (1.5 + 0.05 * s) * inn);
    r.rightLeg(0.1 * rise, 0.02);
    r.leftLeg(0.2 * rise, 0.02);
  }, props(h, t) {
    let k = snap((t - 0.4) / 0.5), rise = ease((t - 0.5) / 2.5), up = (11 + 1.2 * sin(t * 1.6)) * rise;
    if (t < 0.4) return;
    for (let i = 0; i < 10; i++) {
        let a = i * PI / 5;
        h.head(4.6 * sin(a) * k, 11.6, 4.6 * sin(a + PI / 2) * k, 2.9, 0.9, 2.9, 0, 0xFFFFE27A, true);
    }
    // Rays turn slowly behind it, a soft light lies below.
    for (let i = 0; i < 12; i++) {
        let a = i * PI / 6 + t * 0.35, far = 24 + 2 * sin(t * 2 + i * 2);
        h.ground(far * sin(a), 22 + up + far * sin(a + PI / 2), -7, (i % 2 == 0 ? 2.2 : 1.1) * rise, (i % 2 == 0 ? 17 : 11) * rise, 0.5, -a, i % 2 == 0 ? 0xFFFFF0B0 : 0xFFFFD86A, true);
    }
    h.ground(0, 0.3, 0, 15 * rise, 0.4, 15 * rise, 0, 0xFFFFEEB4, true);
    for (let i = 0; i < 6; i++) {
        let go = (t * 0.35 + i / 6) % 1, a = i * 1.9 + t * 0.8;
        h.ground(9 * sin(a), 42 * go, 9 * sin(a + PI / 2), 0.9 * rise, 0.9 * rise, 0.9, 0.785, 0xFFFFFFFF, true);
    }
  } },
  POTATO: { seconds: 7, looping: false, pose(r, t) {
    // Digs inn the pocket, lifts it to the sky, and then it gets a cuddle.
    let dig = ease(t / 0.3) * (1 - ease((t - 0.9) / 0.25)), lift = ease((t - 1) / 0.45) * (1 - ease((t - 4.4) / 0.4)), love = ease((t - 4.5) / 0.4), s = sin(t * 5);
    r.lean = 0.24 * dig - 0.14 * lift + 0.08 * love;
    r.turn = -0.35 * dig;
    r.up = 0.5 * lift;
    r.side = 0.9 * love * s;
    r.tilt = 0.08 * love * s;
    r.headX = 0.25 * dig - 0.45 * lift + 0.3 * love;
    r.headZ = 0.2 * love;
    r.right(0.5 * dig - 2.7 * lift - 1.2 * love, 0.3 * dig - 0.5 * love, 0.1 - 0.34 * lift);
    r.left(-0.1 * dig - 2.7 * lift - 1.2 * love, 0.5 * love, 0.1 - 0.34 * lift);
    r.rightLeg(0.1 * lift, 0.07);
    r.leftLeg(-0.1 * lift, 0.07);
  }, props(h, t) {
    let k = snap((t - 1.1) / 0.3) * (1 - ease((t - 6.6) / 0.3)), lift = ease((t - 1) / 0.45) * (1 - ease((t - 4.4) / 0.4)), love = ease((t - 4.5) / 0.4), shine = ease((t - 1.5) / 0.3) * (1 - ease((t - 4.2) / 0.3));
    if (t < 1.1 || k < 0.03) return;
    let y = 18 + 20 * lift, x = 0.9 * love * sin(t * 5), z = 8 - 4 * lift, a = 0.25 * sin(t * 1.8);
    h.ground(x, y, z, 6.6 * k, 4.6 * k, 4.4 * k, a, 0xFFC98F4C, false);
    h.ground(x, y, z, 7.8 * k, 3.2 * k, 3.4 * k, a, 0xFFD8A05C, false);
    h.ground(x, y, z, 5 * k, 5.4 * k, 3.6 * k, a, 0xFFD8A05C, false);
    for (let i = 0; i < 4; i++) h.ground(x - 2.4 + 1.9 * i, y + 1.1 - 1.5 * (i % 2), z + 2.1 * k, 0.7 * k, 0.5 * k, 0.4, 0, 0xFF8C5E2C, false);
    // Two blinking eyes. It likes you as well.
    let shut = t % 1.7 < 0.12;
    for (let i = -1; i < 2; i += 2) h.ground(x + 1.2 * i * k, y + 0.6, z + 2.4 * k, 0.9 * k, (shut ? 0.2 : 1.2) * k, 0.4, 0, 0xFF1C181E, false);
    if (shine > 0.04) for (let i = 0; i < 12; i++) {
        let b = i * PI / 6 + t * 0.7, far = 11 + 1.5 * sin(t * 5 + i);
        h.ground(far * sin(b), y + far * sin(b + PI / 2), z - 2, (i % 2 == 0 ? 1.7 : 0.9) * shine, 8 * shine, 0.5, -b, i % 2 == 0 ? 0xFFFFE27A : 0xFFFFFFFF, true);
    }
  } },
  WORM: { seconds: 0, looping: true, pose(r, t) {
    // Flat on the floor; the wave runs from the chest to the toes.
    let inn = ease(t / 0.45), p = t * 7.5, s = sin(p) * ease((t - 0.3) / 0.4), late = sin(p - 1.5) * ease((t - 0.3) / 0.4);
    r.air = true;
    r.up = (-8.6 + 1.9 * late) * inn;
    r.lean = (1.42 - 0.34 * s) * inn;
    r.headX = (-0.75 + 0.25 * s) * inn;
    r.right((-2.5 + 0.9 * s) * inn, 0, 0.3 * inn);
    r.left((-2.5 + 0.9 * s) * inn, 0, 0.3 * inn);
    r.legs((1.5 + 0.34 * late) * inn, (1.5 + 0.34 * late) * inn, 0.04);
  } },
  SPEEN: { seconds: 9, looping: true, pose(r, t) {
    // Slowly at first. Then not.
    let beat = t % 9, fast = Math.min(beat, 5), way = fast * fast * 1.6 + Math.max(0, Math.min(beat, 7) - 5) * 16, slow = ease((beat - 7) / 0.8), power = ease(beat / 5) * (1 - slow), dizzy = ease((beat - 7.3) / 0.3) * (1 - ease((beat - 8.7) / 0.3));
    r.air = power > 0.3;
    r.spin = way * (1 - slow * 0) % (2 * PI) * (1 - slow);
    r.up = 5 * power;
    r.side = 1.8 * dizzy * sin(t * 4);
    r.tilt = 0.14 * dizzy * sin(t * 4);
    r.headZ = 0.3 * dizzy * sin(t * 4 + 0.7);
    r.headX = -0.2 * power + 0.1 * dizzy;
    r.right(0, 0, 0.1 + 1.45 * power + 0.5 * dizzy);
    r.left(0, 0, 0.1 + 1.45 * power + 0.5 * dizzy);
    r.legs(0, 0, 0.05 + 0.12 * dizzy);
  }, props(h, t) {
    let beat = t % 9, wind = ease((beat - 2.2) / 2) * (1 - ease((beat - 7) / 0.5)), star = ease((beat - 7.3) / 0.3) * (1 - ease((beat - 8.6) / 0.3));
    if (wind > 0.04) for (let i = 0; i < 16; i++) {
        let a = t * 15 + i * 0.9, y = 1 + 2.1 * i, far = (7 + 0.55 * i) * (0.6 + 0.4 * wind);
        h.ground(far * sin(a), y, far * sin(a + PI / 2), 3.4 * wind, 0.7 * wind, 1.6 * wind, 0, i % 3 == 0 ? 0xFFFFC2E0 : i % 3 == 1 ? 0xFFFFFFFF : 0xFFC3E6FF, true);
    }
    if (star > 0.04) for (let i = 0; i < 5; i++) {
        let a = t * 5 + i * 2 * PI / 5;
        h.head(6.5 * sin(a), 9.6, 6.5 * sin(a + PI / 2), 1.8 * star, 1.8 * star, 1, 0.785, i % 2 == 0 ? 0xFFFFE24A : 0xFFFFFFFF, true);
    }
  } },
  RAINCLOUD: { seconds: 7, looping: true, pose(r, t) {
    // It only rains here. Of course it does.
    let beat = t % 7, inn = ease(t / 0.5), zap = ease((beat - 4.6) / 0.04) * (1 - ease((beat - 5) / 0.15)), look = ease((beat - 1.5) / 0.4) * (1 - ease((beat - 2.9) / 0.4)), s = sin(t * 1.4);
    r.lean = 0.2 * inn - 0.15 * look - 0.2 * zap;
    r.side = 0.5 * s * inn + 0.5 * zap * sin(t * 60);
    r.up = 1.6 * zap;
    r.shoulders = -1.3 * inn + 2.2 * zap;
    r.headX = 0.42 * inn - 0.95 * look - 0.4 * zap;
    r.headZ = 0.1 * s * inn;
    r.right(-0.15 * inn, 0, 0.03 + 1.2 * zap);
    r.left(-0.15 * inn, 0, 0.03 + 1.2 * zap);
    r.legs(0, 0, 0.02 + 0.3 * zap);
  }, props(h, t) {
    let beat = t % 7, k = snap(t / 0.4), x = 0.9 * sin(t * 0.9), zap = beat > 4.6 && beat < 5 ? 1 : 0, glow = zap > 0 && sin(t * 50) > -0.3 ? 1 : 0;
    let light = glow > 0 ? 0xFFF4F6FF : 0xFF8C93A6, dark = glow > 0 ? 0xFFDDE4FF : 0xFF6B7184;
    h.ground(x, 46, 0, 19 * k, 5 * k, 11 * k, 0, dark, glow > 0);
    h.ground(x - 4, 49, 0, 8.5 * k, 5.4 * k, 8 * k, 0, light, glow > 0);
    h.ground(x + 3.4, 50, -0.6, 10 * k, 7.4 * k, 8.6 * k, 0, light, glow > 0);
    h.ground(x + 8, 47, 0.4, 7 * k, 4.6 * k, 7.4 * k, 0, light, glow > 0);
    for (let i = 0; i < 18; i++) {
        let go = (t * 1.9 + i * 0.377) % 1;
        h.ground(x - 8 + 16 * ((i * 0.618) % 1), 43 - 42 * go, -4.5 + 9 * ((i * 0.377 + 0.2) % 1), 0.45 * k, 2.6 * k, 0.45 * k, 0, 0xFF7CC0F5, false);
    }
    h.ground(0, 0.3, 0, 13 * ease(t / 3), 0.4, 10 * ease(t / 3), 0, 0xFF5B9FDB, false);
    if (zap > 0) for (let i = 0; i < 4; i++) h.ground(x + (i % 2 == 0 ? -1.1 : 1.1), 42.5 - 2.9 * i, 1, 1.1, 4.2, 1, i % 2 == 0 ? 0.7 : -0.7, 0xFFFFF36A, true);
  } },
  COPIUM: { seconds: 6, looping: true, pose(r, t) {
    // It was the lag. Deep breath. Definitely the lag.
    let beat = t % 3, inn = ease(t / 0.35), air = ease(beat / 1.1) * (1 - ease((beat - 1.4) / 1.1));
    r.lean = (0.14 - 0.24 * air) * inn;
    r.up = 0.7 * air;
    r.shoulders = (1.5 * air - 0.5) * inn;
    r.headX = (0.2 - 0.44 * air) * inn;
    r.headZ = 0.06 * sin(t * 1.1) * inn;
    r.right((-1.95 - 0.06 * air) * inn, -0.52 * inn, 0.05);
    r.left(-0.45 * inn, 0.1 * inn, 0.3 * inn);
    r.legs(0, 0, 0.08);
  }, props(h, t) {
    let beat = t % 3, k = snap(t / 0.3), air = ease(beat / 1.1) * (1 - ease((beat - 1.4) / 1.1));
    h.head(0, 1.9, 5, 4.8 * k, 4.2 * k, 2 * k, 0, 0xFF49C97E, false);
    h.head(0, 1.6, 6.4, 2.6 * k, 2.4 * k, 1.4 * k, 0, 0xFF2C3038, false);
    for (let i = -1; i < 2; i += 2) h.head(4.3 * i, 2.2, 1.4, 0.5, 0.9 * k, 6.4 * k, 0, 0xFF2C3038, false);
    // The tank at the side, its gauge, and bubbles inn the hose.
    h.ground(11, 7 * k, 3, 6 * k, 14 * k, 6 * k, 0, 0xFF35B56A, false);
    h.ground(11, 15 * k, 3, 4.4 * k, 2.4 * k, 4.4 * k, 0, 0xFF2A9555, false);
    h.ground(11, 17 * k, 3, 1.8 * k, 2.4 * k, 1.8 * k, 0, 0xFFB9BEC9, false);
    h.ground(11, 8 * k, 6.2, 4.2 * k, 4.2 * k, 0.4, 0, 0xFFF4FFF6, false);
    h.ground(11, 8 * k, 6.5, 0.5 * k, 3.2 * k, 0.3, 1.1 - 2.2 * air, 0xFFE83A4A, false);
    for (let i = 0; i < 9; i++) {
        let g = i / 8, dip = sin(PI * g), flow = (t * 2 + 8 - i) % 3 < 1 && air > 0.2 ? 1 : 0;
        h.ground(11 - 10.6 * g, 18 + 7.6 * g - 2.4 * dip, 3.4 + 4.4 * g + 2.6 * dip, (1.5 + 0.5 * flow) * k, (1.5 + 0.5 * flow) * k, 1.9 * k, 0.3, flow > 0 ? 0xFF8CFFBE : 0xFF3A404B, flow > 0);
    }
  } },
  SALT: { seconds: 5.4, looping: false, pose(r, t) {
    // Dark glasses, the arm up high, and grain by grain with a lot of style.
    let inn = ease(t / 0.35) * (1 - ease((t - 4.3) / 0.3)), salt = ease((t - 0.9) / 0.2) * (1 - ease((t - 3.9) / 0.2)), s = sin(t * 11) * salt, end = ease((t - 4.4) / 0.3);
    r.turn = -0.3 * inn;
    r.lean = 0.12 * inn - 0.08 * end;
    r.headX = 0.2 * inn - 0.14 * end;
    r.headY = 0.12 * inn;
    r.headZ = -0.12 * inn;
    r.shoulders = 0.4 * inn;
    r.right(-2.15 * inn - 1.05 * end + 0.05 * s, 0.12 * inn - 0.9 * end, 0.05 + 0.1 * s);
    r.left(0.3 * inn - 1.1 * end, 0.95 * end, 0.12 + 0.35 * inn);
    r.rightLeg(-0.15 * inn, 0.07);
    r.leftLeg(0.15 * inn, 0.07);
  }, props(h, t) {
    let k = snap(t / 0.3), gone = k * (1 - ease((t - 4.9) / 0.3)), salt = ease((t - 0.9) / 0.2) * (1 - ease((t - 3.9) / 0.2));
    for (let i = -1; i < 2; i += 2) h.head(2.1 * i, 4, 4.5, 3.2 * k, 2.3 * k, 0.6, 0, 0xFF15131A, false);
    h.head(0, 4.7, 4.5, 8.6 * k, 0.6 * k, 0.5, 0, 0xFF15131A, false);
    // Board, steak, bone.
    h.ground(-3, 8, 15, 15 * gone, 1.2 * gone, 9 * gone, 0, 0xFF9C6A3C, false);
    for (let i = -1; i < 2; i += 2) h.ground(-3 + 6 * i, 3.8, 15, 1.3 * gone, 7.6 * gone, 1.3 * gone, 0, 0xFF74502E, false);
    h.ground(-4, 9.6, 15, 8 * gone, 2 * gone, 5.4 * gone, 0, 0xFF8E3A2E, false);
    h.ground(-4, 10, 15, 6.2 * gone, 1.7 * gone, 3.8 * gone, 0, 0xFFB5503F, false);
    h.ground(2.4, 9.6, 15, 5.4 * gone, 1.1 * gone, 1.3 * gone, 0, 0xFFF4EEDC, false);
    if (salt > 0.05) for (let i = 0; i < 20; i++) {
        let go = (t * 1.25 + i * 0.618) % 1, drift = (i * 0.377) % 1 - 0.5;
        h.ground(-5 + 2 * go + 6 * drift * go, 32 - 21 * go * (0.4 + 0.6 * go), 8 + 7 * go + 3 * drift * go, 0.55 * salt, 0.55 * salt, 0.55, go * 6, 0xFFFFFFFF, true);
    }
  } },
  CART: { seconds: 0, looping: true, pose(r, t) {
    // No brakes.
    let inn = ease(t / 0.3), s = sin(t * 3), rattle = sin(t * 31);
    r.air = true;
    r.up = (-1.6 + 0.22 * rattle) * inn;
    r.side = 0.6 * s * inn;
    r.tilt = 0.1 * s * inn;
    r.lean = -0.16 * inn;
    r.headX = -0.14 * inn + 0.05 * rattle;
    r.headZ = 0.12 * s;
    r.right((-2.75 + 0.25 * sin(t * 9)) * inn, 0, -0.35 * inn);
    r.left((-2.75 - 0.25 * sin(t * 9)) * inn, 0, -0.35 * inn);
    r.legs(-1.42 * inn, -1.3 * inn, 0.12 * inn);
  }, props(h, t) {
    let k = snap(t / 0.3), y = 0.25 * sin(t * 31);
    let wire = 0xFFC6CCD8;
    h.ground(0, 6 + y, 4, 14 * k, 0.8 * k, 20 * k, 0, 0xFF9AA1B0, false);
    for (let i = -1; i < 2; i += 2) {
        for (let j = 0; j < 3; j++) {
            h.ground(7 * i, 8 + 2.7 * j + y, 4, 0.5 * k, 0.5 * k, 20 * k, 0, wire, false);
            h.ground(0, 8 + 2.7 * j + y, 4 + 10 * i, 14 * k, 0.5 * k, 0.5 * k, 0, wire, false);
        }
        for (let j = 0; j < 5; j++) {
            h.ground(7 * i, 10 + y, -5 + 4.5 * j, 0.5 * k, 8.4 * k, 0.5 * k, 0, wire, false);
            h.ground(-5.6 + 2.8 * j, 10 + y, 4 + 10 * i, 0.5 * k, 8.4 * k, 0.5 * k, 0, wire, false);
        }
        h.ground(7 * i, 14.3 + y, 4, 1 * k, 1 * k, 21 * k, 0, 0xFFFF4F9A, false);
        for (let j = -1; j < 2; j += 2) {
            h.ground(5.6 * i, 3.9, 4 + 8 * j, 0.8 * k, 3.4 * k, 0.8 * k, 0, 0xFF9AA1B0, false);
            h.ground(5.6 * i, 1.4, 4 + 8 * j, 1.3 * k, 2.8 * k, 2.8 * k, 0, 0xFF25222B, false);
        }
    }
    h.ground(0, 15.6 + y, -8, 15 * k, 1.5 * k, 1.5 * k, 0, 0xFFFF4F9A, false);
    // Something from the special offers.
    h.ground(4, 9 + y, 11.4, 3.6 * k, 4.6 * k, 3 * k, 0.1, 0xFFFFD24A, false);
    h.ground(-4, 8.6 + y, 11.4, 3.6 * k, 3.6 * k, 3.6 * k, 0, 0xFF4FB8F5, false);
  } },
  ROOMBA: { seconds: 0, looping: true, pose(r, t) {
    // Sits there like a king while it cleans. Bump. Turn. Go on.
    let beat = t % 4, inn = ease(t / 0.4), turn = ease((beat - 2.4) / 1.2), bump = jab((beat - 2) / 0.3);
    r.air = true;
    r.up = -7.4 * inn + 0.6 * bump;
    r.spin = ((t - beat) * PI / 4 + PI * turn) % (2 * PI) * inn;
    r.side = 2.2 * sin(t * PI / 4) * inn;
    r.lean = (-0.04 + 0.18 * bump) * inn;
    r.headX = -0.06 * inn + 0.2 * bump;
    r.right(-1.02 * inn, -0.95 * inn, 0);
    r.left(-1.02 * inn, 0.95 * inn, 0);
    r.rightLeg(-1.45 * inn, -0.3 * inn);
    r.leftLeg(-1.45 * inn, -0.3 * inn);
  }, props(h, t) {
    let beat = t % 4, k = snap(t / 0.3), x = 2.2 * sin(t * PI / 4), spin = (t - beat) * PI / 4 + PI * ease((beat - 2.4) / 1.2), c = sin(spin + PI / 2), s = sin(spin);
    h.ground(x, 1.7, 0, 20 * k, 2.4 * k, 13 * k, 0, 0xFF2B2833, false);
    h.ground(x, 1.7, 0, 13 * k, 2.4 * k, 20 * k, 0, 0xFF2B2833, false);
    h.ground(x, 1.7, 0, 17.4 * k, 2.5 * k, 17.4 * k, 0, 0xFF35313F, false);
    h.ground(x, 3, 0, 11 * k, 0.5 * k, 11 * k, 0, 0xFF4A4557, false);
    // Its light looks the way it drives, and the dust is not safe.
    h.ground(x + 9 * s, 3.2, 9 * c, 2 * k, 0.8 * k, 2 * k, 0, sin(t * 5) > 0 ? 0xFF58FF9A : 0xFF2FA867, true);
    for (let i = 0; i < 6; i++) {
        let go = (t * 0.9 + i / 6) % 1, a = spin + (i - 2.5) * 0.3, far = 22 - 12 * go, z = 1.5 * (1 - go) * k;
        h.ground(x + far * sin(a), 0.7, far * sin(a + PI / 2), z, z, z, go * 5, 0xFFB5AC9C, false);
    }
  } },
  CACTUS: { seconds: 6, looping: false, pose(r, t) {
    // Everybody needs a hug. Everybody else.
    let open = ease(t / 0.4) * (1 - ease((t - 1) / 0.25)), hug = ease((t - 1) / 0.25) * (1 - ease((t - 2) / 0.06)), ouch = ease((t - 2) / 0.08) * (1 - ease((t - 3.5) / 0.3)), sad = ease((t - 3.6) / 0.4), s = sin(t * 34);
    r.up = 5.5 * jab((t - 2) / 0.5);
    r.lean = 0.1 * open + 0.26 * hug - 0.25 * ouch + 0.18 * sad;
    r.headX = -0.1 * open - 0.45 * ouch + 0.3 * sad;
    r.headZ = 0.28 * hug;
    r.headY = 0.2 * ouch * s + 0.2 * sad * sin(t * 3);
    r.right(-1.35 * open - 1.5 * hug - 1.3 * ouch - 1.1 * sad, 0.75 * open - 0.1 * hug - 0.28 * sad, 0.05 + 0.35 * ouch * s);
    r.left(-1.35 * open - 1.5 * hug - 1.3 * ouch - 1.1 * sad, -0.75 * open + 0.1 * hug + 0.28 * sad, 0.05 - 0.35 * ouch * s);
    r.legs(-0.2 * ouch + 0.25 * ouch * s, -0.2 * ouch - 0.25 * ouch * s, 0.06);
  }, props(h, t) {
    let k = snap(t / 0.35) * (1 - ease((t - 5.5) / 0.3)), jig = 0.1 * jab((t - 1.1) / 0.3);
    if (k < 0.03) return;
    h.ground(0, 3 * k, 13, 9 * k, 6 * k, 9 * k, 0, 0xFFC76B45, false);
    h.ground(0, 6.2 * k, 13, 10.4 * k, 1.8 * k, 10.4 * k, 0, 0xFFDB7F55, false);
    h.ground(0, 13 * k, 13, 6.4 * k, 13 * k, 6.4 * k, jig, 0xFF4FA24B, false);
    for (let i = -1; i < 2; i += 2) {
        h.ground(5 * i, (11 + 1.5 * i) * k, 13, 5 * k, 2.8 * k, 3 * k, jig, 0xFF459343, false);
        h.ground(6.6 * i, (13.6 + 1.5 * i) * k, 13, 2.8 * k, 5.6 * k, 3 * k, jig, 0xFF4FA24B, false);
    }
    h.ground(0, 20.2 * k, 13, 3.6 * k, 1.8 * k, 3.6 * k, 0.3, 0xFFFF6FB0, false);
    for (let i = 0; i < 12; i++) h.ground(2.4 * (i % 3 - 1), (8 + 0.95 * i) * k, 16.6, 0.35, 0.35, 1.5 * k, 0, 0xFFF7F3D8, false);
    // What stays inn the arms afterwards.
    if (t > 2) for (let i = 0; i < 5; i++) {
        let pain = 1 - ease((t - 4 - 0.2 * i) / 0.15);
        if (pain > 0.05) { h.right(0.9 * (i % 2) - 0.4, 1.6 * i, 2.8, 0.45, 0.45, 2.6 * pain, 0, 0xFFF7F3D8, false); h.left(0.9 * (i % 2) - 0.4, 1.6 * i, 2.8, 0.45, 0.45, 2.6 * pain, 0, 0xFFF7F3D8, false); }
    }
  } },
  MICROWAVE: { seconds: 9, looping: true, pose(r, t) {
    // Round and round at 800 watts. Ding.
    let beat = t % 9, inn = ease(t / 0.35), on = ease((beat - 0.6) / 0.3) * (1 - ease((beat - 7) / 0.1)), turn = Math.max(0, Math.min(6.4, beat - 0.6)) * 4 * PI / 6.4, hot = ease((beat - 3.5) / 2) * (1 - ease((beat - 7.6) / 0.5));
    r.spin = turn % (2 * PI) * inn;
    r.up = 1.2 * inn + 1.4 * jab((beat - 7.1) / 0.35);
    r.side = 0.14 * on * sin(t * 50);
    r.headX = 0.1 * inn + 0.25 * hot;
    r.shoulders = -0.8 * hot;
    r.lean = 0.16 * hot;
    r.air = true;
    r.right((-0.9 - 0.2 * hot) * inn, -0.75 * inn, 0);
    r.left((-0.9 - 0.2 * hot) * inn, 0.75 * inn, 0);
    r.legs(0, 0, 0.02);
  }, props(h, t) {
    let beat = t % 9, k = snap(t / 0.35);
    let on = beat > 0.6 && beat < 7, ding = beat > 7 && beat < 8.4 && sin(t * 18) > 0;
    h.ground(4, 20 * k, -11, 40 * k, 40 * k, 1.2, 0, on ? 0xFFFFE9A6 : 0xFF57535F, on);
    h.ground(0, 0.6, 0, 14 * k, 1, 14 * k, 0, 0xFFCFE7F2, false);
    for (let i = -1; i < 2; i += 2) h.ground(4, 20 + 20 * i * k, 0, 41 * k, 1.6, 22 * k, 0, 0xFFD9DCE4, false);
    h.ground(-16, 20 * k, 0, 1.6, 40 * k, 22 * k, 0, 0xFFD9DCE4, false);
    h.ground(20, 20 * k, 0, 8 * k, 40 * k, 22 * k, 0, 0xFFC6CAD5, false);
    // Clock, buttons, and the light on its way round.
    h.ground(20, 34 * k, 11.3, 6.4 * k, 3.6 * k, 0.4, 0, 0xFF16202A, false);
    for (let i = 0; i < 4; i++) if (on || ding) h.ground(17.9 + 1.4 * i, 34 * k, 11.6, 0.9, (t * 2 + i) % 2 < 1 ? 2.2 : 1.3, 0.3, 0, ding ? 0xFFFF5C5C : 0xFF55FFA0, true);
    for (let i = 0; i < 9; i++) h.ground(18 + 2 * (i % 3), (27 - 2.4 * (i / 3)) * k, 11.3, 1.3 * k, 1.5 * k, 0.5, 0, 0xFFF6F7FA, false);
    h.ground(20, 8 * k, 11.4, 5.6 * k, 3.4 * k, 0.8, 0, ding ? 0xFF6CFF9C : 0xFFFF4F9A, ding);
    let steam = ease((beat - 4) / 1.5) * (1 - ease((beat - 8.4) / 0.5));
    if (steam > 0.05) for (let i = 0; i < 6; i++) {
        let go = (t * 0.7 + i / 6) % 1, z = 2.6 * sin(PI * go) * steam;
        h.ground(7 * sin(i * 2.2) + 1.2 * sin(t * 3 + i), 20 + 17 * go, 5 * sin(i * 1.3), z, z, z, go * 2, 0xFFFFFFFF, false);
    }
  } },
  ALARM: { seconds: 7, looping: true, pose(r, t) {
    // Sleeps so well. It rings. Whack. Sleeps on.
    let beat = t % 7, inn = ease(t / 0.5), breath = sin(t * 1.7), ring = ease((beat - 2.6) / 0.05) * (1 - ease((beat - 4.2) / 0.05)), lift = ease((beat - 3.5) / 0.35) * (1 - ease((beat - 4.1) / 0.1)), whack = ease((beat - 4.1) / 0.1) * (1 - ease((beat - 4.9) / 0.5)), s = sin(t * 48) * ring * (1 - lift);
    r.air = true;
    r.up = (-9.4 + 0.25 * breath) * inn + 1.6 * jab((beat - 2.6) / 0.35);
    r.lean = (-1.38 + 0.1 * ring) * inn;
    r.side = 0.25 * s;
    r.headX = (-0.2 + 0.3 * ring) * inn;
    r.headZ = 0.12 * s - 0.3 * inn * (1 - ring);
    r.right((-0.35 * (1 - lift - whack) - 1.5 * lift - 0.2 * whack) * inn, 0, 0.15 + (0.3 * lift + 1.5 * whack));
    r.left(-0.35 * inn, 0, 0.2 + 0.1 * s);
    r.legs(-1.5 * inn, -1.5 * inn, 0.06);
  }, props(h, t) {
    let beat = t % 7, k = snap(t / 0.35), ring = ease((beat - 2.6) / 0.05) * (1 - ease((beat - 4.2) / 0.02)), flat = ease((beat - 4.17) / 0.05) * (1 - ease((beat - 6) / 0.5)), s = ring * sin(t * 60), y = (4.6 + 0.7 * Math.abs(s)) * (1 - 0.55 * flat);
    // Pillow and blanket, the clock within reach.
    h.ground(0, 0.9, -16, 13 * k, 2 * k, 9 * k, 0, 0xFFFFFFFF, false);
    h.ground(0, 2.4, 3, 12 * k, 4.6 * k, 17 * k, 0, 0xFFFF9CC4, false);
    h.ground(0, 3, -5, 12.4 * k, 4 * k, 2.6 * k, 0, 0xFFFFE6F1, false);
    let x = -16 + 0.4 * s, w = 1 + 0.35 * flat, g = 1 - 0.55 * flat;
    h.ground(x, y, -9, 6.6 * k * w, 6.6 * k * g, 3 * k, 0.12 * s, 0xFFE8374E, ring > 0.5);
    h.ground(x, y, -7.3, 5 * k * w, 5 * k * g, 0.4, 0.12 * s, 0xFFFFFFFF, false);
    h.ground(x, y + 0.9 * g, -7, 0.5, 2.2 * g, 0.3, 0, 0xFF1C181E, false);
    h.ground(x + 0.7, y, -7, 1.8, 0.5, 0.3, 0, 0xFF1C181E, false);
    for (let i = -1; i < 2; i += 2) h.ground(x + 2.3 * i, y + 4.2 * g, -9, 2.6 * k, 1.9 * k * g, 2.6 * k, -0.4 * i, 0xFFFFC93A, false);
    if (ring > 0.3) for (let i = -1; i < 2; i += 2) for (let j = 0; j < 2; j++) h.ground(x + (6 + 2 * j) * i, y + 4 + j, -9, 0.8, 3.4 + 1.4 * j, 0.6, -0.5 * i, 0xFFFFE04A, true);
    if (ring < 0.1) for (let i = 0; i < 3; i++) {
        let go = (t * 0.4 + i / 3) % 1, z = (1.2 + 2.6 * go) * sin(PI * go), px = 5 + 6 * go, py = 10 + 15 * go;
        if (z > 0.2) { h.ground(px, py + z * 0.55, -13, z, 0.5, 0.5, 0, 0xFFBFD8FF, true); h.ground(px, py, -13, z * 1.2, 0.5, 0.5, 0.8, 0xFFBFD8FF, true); h.ground(px, py - z * 0.55, -13, z, 0.5, 0.5, 0, 0xFFBFD8FF, true); }
    }
  } },
  GOOSE: { seconds: 0, looping: true, pose(r, t) {
    // Waddles towards you with a plan. Honk.
    let beat = t % 4, inn = ease(t / 0.3), s = sin(t * 8), honk = jab((beat - 1.4) / 0.35) + jab((beat - 1.85) / 0.35) + jab((beat - 3.2) / 0.3);
    r.lean = (0.5 - 0.2 * honk) * inn;
    r.tilt = 0.13 * s * inn;
    r.side = 0.9 * s * inn;
    r.up = 0.5 * Math.abs(s);
    r.headX = (-0.45 - 0.25 * honk) * inn;
    r.headZ = -0.12 * s * inn;
    r.right((0.75 + 0.3 * honk) * inn, 0, (0.25 + 0.85 * honk + 0.1 * s * honk) * inn);
    r.left((0.75 + 0.3 * honk) * inn, 0, (0.25 + 0.85 * honk - 0.1 * s * honk) * inn);
    r.legs(-0.45 * s * inn, 0.45 * s * inn, 0.1);
  }, props(h, t) {
    let beat = t % 4, k = snap(t / 0.3), honk = jab((beat - 1.4) / 0.35) + jab((beat - 1.85) / 0.35) + jab((beat - 3.2) / 0.3);
    h.head(0, 4.3, -0.1, 9.8 * k, 9.6 * k, 9.8 * k, 0, 0xFFF9F9FB, false);
    h.head(0, 3.4 + 0.5 * honk, 6.6, 4.4 * k, 1.5 * k, 5 * k, 0, 0xFFFF9A2E, false);
    h.head(0, 2 - 1.1 * honk, 6, 3.8 * k, 1.1 * k, 4 * k, 0, 0xFFF08218, false);
    if (honk > 0.15) h.head(0, 2.7 - 0.3 * honk, 6.2, 2.2, 0.5, 3.4 * honk, 0, 0xFFF0566C, false);
    // Small eyes under brows that mean it.
    for (let i = -1; i < 2; i += 2) {
        h.head(2.7 * i, 5.4, 4.95, 1.3 * k, 1.5 * k, 0.4, 0, 0xFF17141B, false);
        h.head(2.6 * i, 6.7, 5, 2.6 * k, 0.7 * k, 0.5, 0.4 * i, 0xFF4A4450, false);
        h.ground(1.9 * i, 0.5, 3.4, 3.4 * k, 0.9 * k, 4.6 * k, 0, 0xFFFF9A2E, false);
    }
    for (let i = 0; i < 3; i++) {
        h.right(-0.4, 1.5 + 3 * i, -0.4, 5 * k, 3.4 * k, 5 * k, 0, i == 0 ? 0xFFE2E4EC : 0xFFF9F9FB, false);
        h.left(0.4, 1.5 + 3 * i, -0.4, 5 * k, 3.4 * k, 5 * k, 0, i == 0 ? 0xFFE2E4EC : 0xFFF9F9FB, false);
    }
    if (honk > 0.15) for (let i = -1; i < 2; i++) h.head(3.2 * i, 3 + 2.2 * (1 - i * i), 12 + 2 * honk, 0.8, 2.6 * honk, 0.6, -0.5 * i, 0xFFFFE04A, true);
  } },
  GG: { seconds: 5, looping: false, pose(r, t) {
    // Pulls up the sign, then jumps with it from foot to foot.
    let inn = ease(t / 0.35), s = sin(t * 7), hop = Math.abs(s);
    r.up = 1.8 * hop * inn;
    r.side = 1 * s * inn;
    r.tilt = 0.07 * s * inn;
    r.headX = -0.12 * inn;
    r.headZ = -0.1 * s * inn;
    r.right((-2.95 + 0.08 * s) * inn, 0, 0.28 * inn);
    r.left((-2.95 - 0.08 * s) * inn, 0, 0.28 * inn);
    r.legs(0.3 * Math.max(0, s) * inn, 0.3 * Math.max(0, -s) * inn, 0.09);
  }, props(h, t) {
    let k = snap(t / 0.4) * (1 - ease((t - 4.6) / 0.4)), s = sin(t * 7), x = 1.6 * s, y = 42 + 1.8 * Math.abs(s);
    if (k < 0.05) return;
    h.ground(x, y, 0, 27 * k, 14 * k, 1.2, 0, 0xFFFF4F9A, false);
    h.ground(x, y, 0.5, 25 * k, 12 * k, 1.2, 0, 0xFF1D1620, false);
    // Two letters of five by five dots.
    let rows = [14, 1, 13, 9, 14];
    for (let letter = 0; letter < 2; letter++) for (let row = 0; row < 5; row++) for (let col = 0; col < 5; col++) {
        if ((rows[row] >> col & 1) == 0) continue;
        h.ground(x + (-10 + 11 * letter + 2 * col) * k, y + (4 - 2 * row) * k, 1.3, 2 * k, 2 * k, 0.6, 0, (t * 3 + letter) % 2 < 1 ? 0xFFFFFFFF : 0xFFFF9CC8, true);
    }
    let paper = [0xFFFF5C8A, 0xFFFFD84A, 0xFF5CC8FF, 0xFF7CF08A, 0xFFB98CFF];
    for (let i = 0; i < 16; i++) {
        let go = (t * 0.45 + i * 0.37) % 1, size = 1.5 * k * (1 - ease((go - 0.85) / 0.15));
        h.ground(17 * sin(i * 2.4) + 2 * sin(t * 4 + i), 52 * (1 - go), 12 * sin(i * 1.7), size, size * (0.4 + 0.6 * Math.abs(sin(t * 6 + i))), 0.4, t * 3 + i, paper[i % 5], false);
    }
  } },
  UFO: { seconds: 8, looping: false, pose(r, t) {
    // Looks up, loses the ground, kicks a little, and gets dropped again.
    let look = ease((t - 0.6) / 0.4), lift = ease((t - 1.8) / 2.2) * (1 - ease((t - 6.1) / 0.35)), fall = ease((t - 6.1) / 0.3) * (1 - ease((t - 7.1) / 0.6)), kick = sin(t * 9) * lift;
    r.air = lift > 0.02;
    r.up = 11 * lift - 3.5 * fall * (1 - lift);
    r.spin = lift * (t - 1.8) * 1.1 * (1 - ease((t - 5.2) / 0.9));
    r.lean = -0.2 * lift + 0.45 * fall;
    r.tilt = 0.12 * sin(t * 2) * lift;
    r.headX = -0.55 * look * (1 - fall) + 0.3 * fall;
    r.right(-0.3 * lift + 0.35 * kick - 0.5 * fall, 0, 0.1 + 1.3 * lift + 0.5 * fall);
    r.left(-0.3 * lift - 0.35 * kick - 0.5 * fall, 0, 0.1 + 1.3 * lift + 0.5 * fall);
    r.legs(0.5 * kick - 0.9 * fall, -0.5 * kick + 0.5 * fall, 0.08 + 0.12 * lift);
  }, props(h, t) {
    let come = ease(t / 1.1), go = ease((t - 6.6) / 0.9), y = 54 + 50 * (1 - come) + 60 * go, x = 26 * (1 - come) - 34 * go + 1.2 * sin(t * 2), k = come * (1 - ease((t - 7.4) / 0.4));
    if (k < 0.05) return;
    h.ground(x, y, 0, 30 * k, 2.4 * k, 30 * k, 0, 0xFFB8BECC, false);
    h.ground(x, y - 1.8 * k, 0, 21 * k, 2 * k, 21 * k, 0, 0xFF8D94A6, false);
    h.ground(x, y + 1.8 * k, 0, 20 * k, 1.8 * k, 20 * k, 0, 0xFFD5DAE4, false);
    h.ground(x, y + 5 * k, 0, 10 * k, 6 * k, 10 * k, 0, 0xFF7CF0B4, true);
    for (let i = 0; i < 8; i++) {
        let a = i * PI / 4 + t * 1.5;
        h.ground(x + 14 * k * sin(a), y - 0.4, 14 * k * sin(a + PI / 2), 2.2 * k, 1.6 * k, 2.2 * k, 0, (i + Math.trunc(t * 6)) % 2 == 0 ? 0xFFFFE04A : 0xFFFF5C8A, true);
    }
    // The beam: rings that run upwards, so the one inside stays visible.
    let beam = ease((t - 1.4) / 0.3) * (1 - ease((t - 6) / 0.15));
    if (beam > 0.05) for (let i = 0; i < 6; i++) {
        let up = (t * 0.7 + i / 6) % 1, w = (22 - 9 * up) * beam, at = 1 + 50 * up;
        for (let side = -1; side < 2; side += 2) {
            h.ground(w / 2 * side, at, 0, 0.7, 0.7, w, 0, 0xFF9CFFD0, true);
            h.ground(0, at, w / 2 * side, w, 0.7, 0.7, 0, 0xFF9CFFD0, true);
        }
    }
  } },
  MIME: { seconds: 6, looping: true, pose(r, t) {
    // Feels along a wall that isn't there, leans on it, and pushes.
    let beat = t % 6, inn = ease(t / 0.35), push = ease((beat - 3.6) / 0.4) * (1 - ease((beat - 5.3) / 0.5)), feel = 1 - push, a = Math.floor(beat / 0.6) % 2 == 0 ? 1 : -1, k = jab(beat % 0.6 / 0.6), slip = push * 0.12 * sin(t * 14);
    r.side = 1.6 * sin(beat * PI / 1.8) * feel * inn;
    r.lean = (0.06 + 0.5 * push + slip * 0.4) * inn;
    r.headX = 0.12 * push * inn;
    r.headY = 0.35 * sin(beat * PI / 1.8) * feel * inn;
    r.right((-1.5 - (a > 0 ? 0.5 * k : -0.3 * k) * feel - 0.35 * push) * inn, (-0.1 - 0.25 * sin(beat * 2) * feel) * inn, 0);
    r.left((-1.5 - (a < 0 ? 0.5 * k : -0.3 * k) * feel - 0.35 * push) * inn, (0.1 - 0.25 * sin(beat * 2) * feel) * inn, 0);
    r.legs((0.55 * push + slip) * inn, (-0.3 * push - slip) * inn, 0.06);
  }, props(h, t) {
    let beat = t % 6, k = snap(t / 0.3), push = ease((beat - 3.6) / 0.4) * (1 - ease((beat - 5.3) / 0.5));
    h.head(0.8, 8.6, -0.3, 10 * k, 1.8 * k, 10 * k, 0.1, 0xFF1E1B22, false);
    h.head(0.8, 9.9, -0.3, 1.2 * k, 1 * k, 1.2 * k, 0, 0xFF1E1B22, false);
    for (let i = -1; i < 2; i += 2) {
        h.head(2 * i, 2, 4.2, 0.6 * k, 1.4 * k, 0.3, 0, 0xFF1E1B22, false);
        h.head(2.8 * i, 1.7, 4.15, 1.4 * k, 1 * k, 0.25, 0, 0xFFFF7C9C, false);
    }
    // The wall shows for a moment where it is touched.
    let glow = Math.max(push, jab(beat % 0.6 / 0.6) * (1 - push));
    if (glow > 0.15) for (let side = -1; side < 2; side += 2) {
        let w = (push > 0.5 ? 8 : 5) * glow;
        let px = 5 * side, py = 23 + 2 * sin(beat * 3 + side), pz = 12.5 + 3 * push;
        for (let e = -1; e < 2; e += 2) {
            h.ground(px, py + w / 2 * e, pz, w, 0.45, 0.3, 0, 0xFFD6F4FF, true);
            h.ground(px + w / 2 * e, py, pz, 0.45, w, 0.3, 0, 0xFFD6F4FF, true);
        }
    }
  } },
  STAIRS: { seconds: 7, looping: true, pose(r, t) {
    // Gets smaller behind the counter step by step, a breather, and up again by lift.
    let beat = t % 7, inn = ease(t / 0.3), steps = Math.max(0, Math.min(6, (beat - 0.5) / 0.45)), down = (Math.floor(steps) + ease(steps % 1)) / 6, lift = ease((beat - 4.4) / 1.9), walk = steps > 0 && steps < 6 ? sin(steps * PI) : 0, low = down * (1 - lift) * inn, knee = 1.45 * Math.sqrt(low);
    r.lean = 0.7 * low;
    r.turn = 0.5 * ease((beat - 0.2) / 0.3) * (1 - ease((beat - 4.2) / 0.3)) * inn;
    r.headY = -0.25 * r.turn;
    r.headX = 0.05 + 0.1 * Math.abs(walk) - 0.35 * low;
    r.up = 0.3 * Math.abs(walk);
    r.right(0.55 * walk * inn, 0, 0.1);
    r.left(-0.55 * walk * inn, 0, 0.1);
    r.legs(knee - 0.3 * walk * (1 - low), knee + 0.3 * walk * (1 - low), 0.03);
  }, props(h, t) {
    let beat = t % 7, k = snap(t / 0.3);
    h.ground(0, 10 * k, 14, 34 * k, 20 * k, 5 * k, 0, 0xFF8A5A3C, false);
    h.ground(0, 20.6 * k, 14, 37 * k, 1.6 * k, 7.5 * k, 0, 0xFFB98258, false);
    for (let i = -1; i < 2; i++) h.ground(11 * i, 10 * k, 16.7, 8.6 * k, 14 * k, 0.5, 0, 0xFF74492F, false);
    h.ground(-12, 22.6 * k, 14, 3.4 * k, 2 * k, 3.4 * k, 0, 0xFFF2C94C, false);
    if (beat > 4.2 && beat < 6.6) {
        // The sign of the lift.
        h.ground(13, 25, 14, 5, 6, 1, 0, 0xFF1D1620, false);
        let up = (t * 3) % 1;
        h.ground(12.2, 24.6 + up, 14.7, 2.2, 0.7, 0.4, 0.7, 0xFF7CFF9C, true);
        h.ground(13.8, 24.6 + up, 14.7, 2.2, 0.7, 0.4, -0.7, 0xFF7CFF9C, true);
    }
  } },
  CANNON: { seconds: 6.4, looping: false, pose(r, t) {
    // Climbs inn, ducks, boom, somersaults and a landing with arms up.
    let inn = ease(t / 0.5), fly = Math.max(0, Math.min(1, (t - 2.6) / 1.7)), air = t > 2.6 && t < 4.3 ? 1 : 0, duck = ease((t - 1.5) / 0.4), land = ease((t - 4.3) / 0.1) * (1 - ease((t - 4.7) / 0.35)), pride = ease((t - 4.8) / 0.3);
    r.air = t < 4.3;
    r.up = t < 2.6 ? (8 - 8 * duck) * inn : air * (100 * fly * (1 - fly) + 8 * (1 - fly)) - 3 * land;
    r.lean = air * 2 * PI * ease(fly) * 2 + 0.5 * land;
    r.headX = (t < 2.6 ? 0.2 * duck : 0) - 0.2 * pride;
    let arms = air > 0 ? 2.9 : t < 2.6 ? 0.1 : 2.3 * pride + 0.7 * land;
    r.right(air > 0 ? 0 : -0.4 * land, 0, arms);
    r.left(air > 0 ? 0 : -0.4 * land, 0, arms);
    let fold = r.lean * air;
    r.legs(air > 0 ? fold : -0.8 * land, air > 0 ? fold : 0.4 * land, 0.05);
  }, props(h, t) {
    let k = snap(t / 0.35) * (1 - ease((t - 3.4) / 0.5)), kick = jab((t - 2.6) / 0.4), burn = Math.max(0, Math.min(1, (t - 0.9) / 1.7));
    if (k > 0.05) {
        // An upright barrel, open at the top: four walls.
        for (let i = -1; i < 2; i += 2) {
            h.ground(7 * i * k, 11 * k - 2 * kick, 0, 2.4 * k, 22 * k, 16 * k, 0, 0xFF2D2A33, false);
            h.ground(0, 11 * k - 2 * kick, 7 * i * k, 11.6 * k, 22 * k, 2.4 * k, 0, 0xFF35313D, false);
            h.ground(8 * i * k, 21 * k - 2 * kick, 0, 2.6 * k, 2.4 * k, 18.6 * k, 0, 0xFFF2C94C, false);
            h.ground(0, 21 * k - 2 * kick, 8 * i * k, 13.4 * k, 2.4 * k, 2.6 * k, 0, 0xFFF2C94C, false);
            h.ground(10 * i * k, 4.6 * k, 0, 2 * k, 9 * k, 9 * k, 0, 0xFF7A4A2C, false);
            h.ground(11.1 * i * k, 4.6 * k, 0, 0.8 * k, 3 * k, 3 * k, 0, 0xFFF2C94C, false);
        }
        h.ground(0, 12 * k - 2 * kick, 8.4 * k, 5 * k, 5 * k, 0.6, 0.785, 0xFFFF4F9A, false);
        if (t < 2.6) {
            let left = 8 * (1 - burn);
            h.ground(0, 4, 8.6 + left / 2, 0.9, 0.9, left + 0.5, 0, 0xFFD9C7A0, false);
            let z = 2 + 0.8 * sin(t * 40);
            if (t > 0.8) h.ground(0, 4, 8.8 + left, z, z, z, t * 9, 0xFFFFC23A, true);
        }
    }
    if (kick > 0.05 && t < 2.95) {
        h.ground(0, 26 + 8 * kick, 0, 15 * kick, 13 * kick, 15 * kick, 0.4, 0xFFFF9A2E, true);
        h.ground(0, 27 + 10 * kick, 0, 9 * kick, 17 * kick, 9 * kick, 0.9, 0xFFFFF0A0, true);
    }
  } },
  TRAIN: { seconds: 0, looping: true, pose(r, t) {
    // Arms as coupling rods; now and then one goes up for the whistle.
    let inn = ease(t / 0.3), p = t * 9, pull = jab((t % 4 - 2.6) / 0.9);
    r.lean = 0.12 * inn;
    r.up = 0.5 * Math.abs(sin(p)) * inn;
    r.side = 0.25 * sin(p * 0.5);
    r.headX = -0.1 * inn - 0.15 * pull;
    r.right((-0.75 + 0.5 * sin(p)) * inn * (1 - pull) - 2.8 * pull, 0, 0.12);
    r.left((-0.75 - 0.5 * sin(p)) * inn, 0, 0.12);
    r.legs(0.4 * sin(p) * inn, -0.4 * sin(p) * inn, 0.02);
  }, props(h, t) {
    let k = snap(t / 0.35), p = t * 9, shake = 0.3 * Math.abs(sin(p));
    for (let i = -1; i < 2; i += 2) {
        h.ground(8.6 * i * k, 11 + shake, 0, 1.6 * k, 9 * k, 16 * k, 0, 0xFFE0365A, false);
        h.ground(9.5 * i * k, 14 + shake, 0, 0.6 * k, 1.2 * k, 16 * k, 0, 0xFFF2C94C, false);
        for (let w = -1; w < 3; w++) {
            h.ground(9.2 * i * k, 3.6, 7 * w, 1.6 * k, 6.6 * k, 6.6 * k, 0, 0xFF26222B, false);
            h.ground(10.2 * i * k, 3.6 + 1.6 * sin(p), 7 * w + 1.6 * sin(p + PI / 2), 0.6 * k, 1.4 * k, 1.4 * k, 0, 0xFFF2C94C, false);
        }
        h.ground(10.5 * i * k, 3.6 + 1.6 * sin(p), 3.5 + 1.6 * sin(p + PI / 2), 0.5, 1.1 * k, 22 * k, 0, 0xFFD5DAE4, false);
    }
    h.ground(0, 11 + shake, -8.6, 18 * k, 9 * k, 1.6 * k, 0, 0xFFE0365A, false);
    h.ground(0, 11.5 + shake, 14, 12 * k, 11 * k, 13 * k, 0, 0xFF35313D, false);
    h.ground(0, 11.5 + shake, 20.8, 9 * k, 9 * k, 1, 0, 0xFFF2C94C, false);
    h.ground(0, 11.5 + shake, 21.4, 4 * k, 4 * k, 1, 0, 0xFFFFF6C8, true);
    h.ground(0, 20 + shake, 16, 4 * k, 7 * k, 4 * k, 0, 0xFF26222B, false);
    h.ground(0, 24 + shake, 16, 6 * k, 2 * k, 6 * k, 0, 0xFFE0365A, false);
    for (let i = -2; i < 3; i++) h.ground(2.8 * i, 2.6 - 0.3 * Math.abs(i), 21 - 1.3 * Math.abs(i), 1.6 * k, 4 * k, 2 * k, 0.25 * i, 0xFFF2C94C, false);
    for (let i = 0; i < 6; i++) {
        let go = (t * 0.9 + i / 6) % 1, z = (2 + 5 * go) * (1 - ease((go - 0.7) / 0.3)) * k;
        h.ground(1.5 * sin(i * 2 + t), 26 + 15 * go, 16 - 20 * go, z, z, z, go * 2 + i, 0xFFF1F2F6, false);
    }
  } },
  JETPACK: { seconds: 0, looping: true, pose(r, t) {
    // Hangs inn the air, never quite still.
    let inn = ease(t / 0.6), drift = sin(t * 1.7), bob = sin(t * 3.1);
    r.air = true;
    r.up = (9 + 1.6 * bob + 0.4 * sin(t * 23)) * inn;
    r.side = 2.4 * drift * inn;
    r.tilt = 0.14 * sin(t * 1.7 + 0.8) * inn;
    r.lean = (0.22 + 0.05 * bob) * inn;
    r.headX = -0.3 * inn;
    r.right((-0.65 + 0.06 * bob) * inn, 0.15 * inn, 0.32 * inn);
    r.left((-0.65 - 0.06 * bob) * inn, -0.15 * inn, 0.32 * inn);
    r.legs((0.35 + 0.15 * sin(t * 2.3)) * inn, (0.2 - 0.15 * sin(t * 2.3)) * inn, 0.1);
  }, props(h, t) {
    let inn = ease(t / 0.6), k = snap(t / 0.3), x = 2.4 * sin(t * 1.7) * inn, up = (9 + 1.6 * sin(t * 3.1) + 0.4 * sin(t * 23)) * inn, tilt = 0.14 * sin(t * 1.7 + 0.8) * inn;
    for (let i = -1; i < 2; i += 2) {
        let px = x + 3.5 * i - 6 * tilt, y = 18 + up;
        h.ground(px, y, -4.6, 5.4 * k, 11 * k, 4.4 * k, -tilt, 0xFFD5DAE4, false);
        h.ground(px, y + 5.8 * k, -4.4, 3 * k, 2.2 * k, 3 * k, -tilt, 0xFFFF4F9A, false);
        h.ground(px, y + 1, -6.9, 4.5 * k, 1.4 * k, 0.4, -tilt, 0xFFFF4F9A, false);
        h.ground(px, y - 5.8 * k, -4.8, 3 * k, 2 * k, 3 * k, -tilt, 0xFF4A4654, false);
        let fire = (6.5 + 2 * sin(t * 31 + i) + 1.2 * sin(t * 47)) * inn * k;
        if (fire > 0.3) {
            h.ground(px, y - 6.6 - fire / 2, -4.8, 3.2, fire, 3.2, -tilt, 0xFFFF7A1E, true);
            h.ground(px, y - 6.6 - fire * 0.32, -4.8, 2, fire * 0.62, 3.6, -tilt, 0xFFFFE36A, true);
        }
    }
    h.ground(x - 6 * tilt, 19 + up, -5, 2 * k, 3 * k, 2 * k, -tilt, 0xFF4A4654, false);
  } },
  LOOTBOX: { seconds: 7, looping: false, pose(r, t) {
    // Bends over it, can't wait, is thrown back by the light, and holds up the prize.
    let inn = ease(t / 0.4), wait = inn * (1 - ease((t - 2.8) / 0.2)), flash = ease((t - 2.8) / 0.15) * (1 - ease((t - 3.7) / 0.5)), win = ease((t - 4.3) / 0.4) * (1 - ease((t - 6.7) / 0.3)), s = sin(t * 16) * ease((t - 1) / 1.5) * wait;
    r.lean = 0.5 * wait - 0.3 * flash - 0.06 * win;
    r.up = 0.8 * Math.abs(s) + 2.6 * jab((t - 4.3) / 0.4);
    r.headX = 0.25 * wait - 0.1 * flash - 0.3 * win;
    r.right(-0.9 * wait - 1.9 * flash + 0.25 * s - 3 * win, -0.25 * wait - 0.5 * flash, 0.1 * win);
    r.left(-0.9 * wait - 1.9 * flash - 0.25 * s, 0.25 * wait + 0.5 * flash, 1 * win);
    r.legs(-0.3 * flash, 0.25 * flash, 0.07 + 0.08 * win);
  }, props(h, t) {
    let k = snap(t / 0.35) * (1 - ease((t - 6.6) / 0.35)), open = ease((t - 2.8) / 0.18), shake = ease((t - 1) / 1.7) * (1 - open), s = shake * sin(t * 45), z = 15;
    if (k < 0.05) return;
    // Runs through the colours of luck before it stops at gold.
    let luck = [0xFF9AA2B2, 0xFF5CC8FF, 0xFFB06CFF, 0xFFFF5C8A, 0xFFFFC93A];
    let color = luck[t > 2.3 ? 4 : Math.trunc(t * (4 + 3 * t)) % 5];
    h.ground(0.6 * s, 4.5 * k, z, 15 * k, 9 * k, 10 * k, 0.04 * s, 0xFF3A2F4A, false);
    for (let i = -1; i < 2; i += 2) h.ground(5.6 * i + 0.6 * s, 4.5 * k, z, 1.6 * k, 9.3 * k, 10.5 * k, 0.04 * s, color, true);
    h.ground(0.6 * s, 10.6 * k + 2.5 * open + Math.abs(s), z - 5.5 * open, 15.6 * k, (3.4 + 6 * open) * k, (10.6 - 8 * open) * k, 0.04 * s, 0xFF4B3D60, false);
    if (open < 0.1) h.ground(0.6 * s, 8.6 * k, z + 5.4, 3 * k, 3.6 * k, 0.9, 0, color, true);
    let light = open * (1 - ease((t - 5.9) / 0.6));
    if (light > 0.05) {
        for (let i = 0; i < 6; i++) {
            let a = i * PI / 3 + t * 0.8, y = 24 + 2 * sin(t * 5 + i);
            h.ground(5 * sin(a), y, z + 3.4 * sin(a + PI / 2), 0.8 * light, 30 * light, 0.8 * light, 0.25 * sin(a), 0xFFFFE680, true);
        }
        h.ground(0, 9, z, 12, 0.8, 7.6, 0, 0xFFFFF3B8, true);
    }
    // The prize: a star, first above the box, then inn the hand.
    let rise = ease((t - 3) / 0.9), take = ease((t - 4.1) / 0.35);
    if (rise > 0.05) for (let i = 0; i < 4; i++) h.ground(-5 * sin(PI / 2 * take), 12 + 15 * rise + 12 * take, z * (1 - take), 8 * rise * k, 2.2 * rise * k, 2.2 * rise * k, i * PI / 4 + t * 2, i % 2 == 0 ? 0xFFFFD84A : 0xFFFFF0A0, true);
  } },
  PUPPET: { seconds: 0, looping: true, pose(r, t) {
    // Every limb hangs on a thread and comes up a moment too late.
    let inn = ease(t / 0.4), a = snap((t * 0.9) % 1 / 0.25) * (1 - ease(((t * 0.9) % 1 - 0.45) / 0.2)), b = snap((t * 0.9 + 0.5) % 1 / 0.25) * (1 - ease(((t * 0.9 + 0.5) % 1 - 0.45) / 0.2));
    r.up = (1.2 * Math.max(a, b) - 0.8) * inn;
    r.tilt = 0.16 * (a - b) * inn;
    r.side = 1.4 * (b - a) * inn;
    r.lean = 0.12 * inn;
    r.headX = 0.3 * inn - 0.25 * Math.max(a, b);
    r.headZ = (0.3 * (b - a) + 0.06 * sin(t * 11)) * inn;
    r.right((-0.2 - 1.5 * a) * inn, 0, (0.15 + 0.9 * a + 0.06 * sin(t * 13)) * inn);
    r.left((-0.2 - 1.5 * b) * inn, 0, (0.15 + 0.9 * b - 0.06 * sin(t * 13)) * inn);
    r.legs(-1.05 * b * inn, -1.05 * a * inn, 0.06);
  }, props(h, t) {
    let k = snap(t / 0.4), a = snap((t * 0.9) % 1 / 0.25) * (1 - ease(((t * 0.9) % 1 - 0.45) / 0.2)), b = snap((t * 0.9 + 0.5) % 1 / 0.25) * (1 - ease(((t * 0.9 + 0.5) % 1 - 0.45) / 0.2)), y = 52, tip = 0.16 * (b - a);
    h.ground(0, y, 0, 26 * k, 1.6 * k, 2.4 * k, tip, 0xFF9A6238, false);
    h.ground(0, y, 0, 2.4 * k, 1.8 * k, 18 * k, 0, 0xFF7E4D2A, false);
    for (let i = -1; i < 2; i += 2) {
        // Where the hand of that arm is, from the pose above.
        let lift = i < 0 ? a : b, ax = 0.2 + 1.5 * lift, az = 0.15 + 0.9 * lift, down = 10 * sin(ax + PI / 2);
        let hx = 1.4 * (b - a) + 1.6 * (a - b) + i * (5 + down * sin(az)), hy = 21.2 + 1.2 * Math.max(a, b) - down * sin(az + PI / 2), hz = 1.2 + 10 * sin(ax), top = y + 12 * i * sin(tip);
        // A box only tips to the side, so a thread runs inn short pieces from hand to cross.
        for (let s = 0; s < 8; s++) {
            let m = (s + 0.5) / 8, x0 = i * 12;
            h.ground(lerp(hx, x0, m), lerp(hy, top, m), hz * (1 - m), 0.35, (top - hy) / 8 + 0.2, 0.35, 0, 0xFFF4F4F8, false);
        }
        h.head(3 * i, 1.2, 4.1, 1.2 * k, 1.2 * k, 0.3, 0, 0xFFFF7C9C, false);
    }
    h.ground(0, (33 + y) / 2, 0, 0.35, y - 33, 0.35, 0, 0xFFF4F4F8, false);
  } },
  PEARL: { seconds: 5, looping: false, pose(r, t) {
    // Throws one, is over there, throws the next, is back.
    let beat = t % 2.5, back = t < 2.5 ? 1 : -1, wind = ease(beat / 0.45) * (1 - ease((beat - 0.5) / 0.15)), hurl = ease((beat - 0.5) / 0.15) * (1 - ease((beat - 0.95) / 0.35)), land = beat > 1.35 ? 1 - ease((beat - 1.35) / 0.5) : 0, there = t < 1.35 || t >= 3.85 ? 0 : 1;
    r.side = 22 * there;
    r.turn = 0.75 * back * Math.max(wind, hurl);
    r.headY = 0.35 * back * Math.max(wind, hurl);
    r.up = -2.4 * land;
    r.lean = -0.12 * wind + 0.25 * hurl + 0.45 * land;
    r.headX = 0.2 * land;
    r.right(-2.6 * wind - 1.1 * hurl - 0.5 * land, 0, 0.1 + 0.5 * wind + 0.6 * land);
    r.left(0.3 * wind - 0.4 * hurl - 0.5 * land, 0, 0.1 + 0.3 * wind + 0.6 * land);
    r.legs(0.25 * hurl - 0.8 * land, -0.25 * hurl + 0.4 * land, 0.06);
  }, props(h, t) {
    let beat = t % 2.5, back = t < 2.5 ? 1 : -1, from = t < 2.5 ? 0 : 22;
    if (beat < 0.58) {
        let k = snap(beat / 0.25);
        h.right(0, -2, 0, 3.4 * k, 3.4 * k, 3.4 * k, 0, 0xFF12564A, false);
        h.right(0, -2, 0, 2.2 * k, 2.2 * k, 3.9 * k, 0, 0xFF3CE0B4, true);
    }
    let go = (beat - 0.58) / 0.77;
    if (go > 0 && go < 1) {
        let x = from + back * (4 + 18 * go), y = 30 + 34 * go * (1 - go) - 28 * go * go;
        h.ground(x, y, 2, 3.4, 3.4, 3.4, t * 12, 0xFF12564A, false);
        h.ground(x, y, 2, 2.2, 2.2, 4, t * 12, 0xFF3CE0B4, true);
        for (let i = 1; i < 5; i++) h.ground(x - back * 2.2 * i, y + 0.8 * i * (go - 0.3), 2, 1.5 - 0.25 * i, 1.5 - 0.25 * i, 1, i, 0xFFB45CFF, true);
    }
    // A ring where it arrives.
    let ring = (beat - 1.35) / 0.5, at = t < 2.5 ? 22 : 0;
    if (ring > 0 && ring < 1) for (let i = 0; i < 12; i++) {
        let a = i * PI / 6, z = 2 * (1 - ring);
        h.ground(at + (5 + 11 * ring) * sin(a), 1 + 5 * ring * (1 - ring), (5 + 11 * ring) * sin(a + PI / 2), z, z, z, a, i % 2 == 0 ? 0xFFB45CFF : 0xFF3CE0B4, true);
    }
  } },
  SLIME: { seconds: 6, looping: true, pose(r, t) {
    // Four jumps, the last with a somersault.
    let p = t % 1.2 / 1.2, inn = ease(t / 0.3), hop = 4 * p * (1 - p), squash = p < 0.12 ? 1 - p / 0.12 : p > 0.9 ? (p - 0.9) / 0.1 : 0;
    let big = t % 6 >= 4.8;
    r.air = true;
    r.up = (11 + (big ? 20 : 13) * hop - 3 * squash) * inn;
    let flip = big ? 2 * PI * ease((p - 0.15) / 0.7) : 0;
    r.lean = flip + 0.25 * squash;
    r.headX = -0.15 * hop;
    r.right(-0.3 * squash, 0, (0.3 + 2 * hop) * inn);
    r.left(-0.3 * squash, 0, (0.3 + 2 * hop) * inn);
    r.legs(flip - 0.5 * squash + (big ? -1 : 0.35) * hop, flip - 0.5 * squash + (big ? -1 : -0.35) * hop, 0.1 + 0.15 * hop);
  }, props(h, t) {
    let k = snap(t / 0.3), p = t % 1.2 / 1.2, squash = p < 0.3 ? (1 - p / 0.3) * Math.cos(p * 32) : p > 0.92 ? (p - 0.92) / 0.08 : 0, high = (11 - 3 * squash) * k, wide = (16 + 2.4 * squash) * k;
    // See-through like the block: an edge frame around a core.
    h.ground(0, high / 2, 0, wide * 0.55, high * 0.55, wide * 0.55, 0, 0xFF5FB04A, false);
    for (let i = -1; i < 2; i += 2) for (let j = -1; j < 2; j += 2) {
        h.ground(wide / 2 * i, high / 2, wide / 2 * j, 1.4, high, 1.4, 0, 0xFF8FE07A, false);
        h.ground(wide / 2 * i, high / 2 + high / 2 * j, 0, 1.4, 1.4, wide, 0, 0xFF8FE07A, false);
        h.ground(0, high / 2 + high / 2 * j, wide / 2 * i, wide, 1.4, 1.4, 0, 0xFF8FE07A, false);
        h.ground(2.6 * i, high * 0.58, wide * 0.28, 1.8 * k, 2.2 * k, 0.5, 0, 0xFF1F3A1A, false);
    }
    h.ground(0.6, high * 0.36, wide * 0.28, 2.4 * k, 1 * k, 0.5, 0, 0xFF1F3A1A, false);
  } },
  PHOENIX: { seconds: 7.4, looping: false, pose(r, t) {
    // Burns, curls up inn an egg of ashes, and breaks out of it with wings.
    let burn = ease((t - 0.3) / 1.2) * (1 - ease((t - 3.2) / 0.25)), rise = ease((t - 3.2) / 0.8) * (1 - ease((t - 6.6) / 0.6)), flap = sin(t * 5);
    r.air = rise > 0.02;
    r.up = (11 + 1.5 * flap) * rise;
    r.lean = 0.35 * burn - 0.18 * rise;
    r.headX = 0.35 * burn - 0.35 * rise;
    r.right(-0.7 * burn, -0.5 * burn, 0.1 + (1.5 + 0.2 * flap) * rise);
    r.left(-0.7 * burn, 0.5 * burn, 0.1 + (1.5 + 0.2 * flap) * rise);
    r.legs(1.45 * burn + 0.3 * rise, 1.45 * burn + 0.15 * rise, 0.05);
  }, props(h, t) {
    let fire = ease((t - 0.2) / 0.6) * (1 - ease((t - 1.9) / 0.5)), ash = snap((t - 1.3) / 0.5) * (1 - ease((t - 3.2) / 0.08)), rise = ease((t - 3.2) / 0.5) * (1 - ease((t - 6.6) / 0.6)), flap = sin(t * 5);
    let hot = [0xFFFF5A1E, 0xFFFF9A2E, 0xFFFFD84A];
    if (fire > 0.05) for (let i = 0; i < 12; i++) {
        let a = i * PI / 6, high = (10 + 5 * sin(t * 13 + i * 2)) * fire;
        h.ground(7 * sin(a), high / 2, 7 * sin(a + PI / 2), 3 * fire, high, 3 * fire, 0.15 * sin(t * 9 + i), hot[i % 3], true);
    }
    if (ash > 0.05) {
        let glow = ease((t - 2.1) / 0.9) * (0.75 + 0.25 * sin(t * 18)), shake = 0.5 * ease((t - 2.1) / 0.9) * sin(t * 50);
        h.ground(shake, 7 * ash, 1, 24 * ash, 14 * ash, 31 * ash, 0, 0xFF4B4652, false);
        h.ground(shake, 12 * ash, 2, 21 * ash, 24 * ash, 27 * ash, 0, 0xFF5B5662, false);
        h.ground(shake, 14 * ash, 2, 15 * ash, 28 * ash, 21 * ash, 0, 0xFF6C6674, false);
        // Cracks that the fire shines through.
        if (glow > 0.05) for (let i = 0; i < 6; i++) h.ground(shake + 2.6 * (i - 2.5), 7 + 2.4 * i, 16.6, 1 * glow, 5 * glow, 0.5, i % 2 == 0 ? 0.7 : -0.5, hot[1 + i % 2], true);
    }
    let pop = (t - 3.2) / 0.6;
    if (pop > 0 && pop < 1) for (let i = 0; i < 10; i++) {
        let a = i * PI / 5, z = 5 * (1 - pop);
        h.ground((9 + 16 * pop) * sin(a), 10 + 5 * sin(i * 2) + 26 * pop * (1 - pop), (9 + 16 * pop) * sin(a + PI / 2), z, z, z, a + 4 * pop, 0xFF5B5662, false);
    }
    if (rise > 0.05) {
        let y = 25 + (11 + 1.5 * flap) * rise;
        for (let i = -1; i < 2; i += 2) for (let f = 0; f < 7; f++) {
            // Feathers, each further out, longer, and hanging lower.
            let out = (4 + 3.6 * f) * rise, arch = (7 * sin(f * 0.45) + flap * f * 0.9) * rise, high = (8 + 2.2 * f - 0.28 * f * f) * rise;
            h.ground(out * i, y + arch - high * 0.35, -4.5 - 0.3 * f, 3.4 * rise, high, 1.2, 0.16 * f * i, hot[f % 3], true);
        }
        for (let i = -1; i < 2; i++) h.ground(2.4 * i, y - 17, -5, 2 * rise, 13 * rise, 1, 0.22 * i + 0.06 * flap, hot[1 + i * i], true);
        for (let i = -1; i < 2; i++) h.head(1.6 * i, 9.6 - 0.8 * i * i, 0, 1.3 * rise, 4 * rise, 1.3 * rise, -0.3 * i, hot[2 - i * i], true);
    }
  } },
  ANGEL: { seconds: 8, looping: true, pose(r, t) {
    // Listens to one shoulder, then to the other, and cannot decide.
    let b = t % 8, devil = ease((b - 0.4) / 0.4) * (1 - ease((b - 2.4) / 0.4)), angel = ease((b - 2.8) / 0.4) * (1 - ease((b - 4.8) / 0.4)), torn = ease((b - 5.2) / 0.35) * (1 - ease((b - 7.4) / 0.4)), grin = devil * sin(t * 7) * 0.05;
    r.headY = 0.6 * (devil - angel) + 0.5 * torn * sin(t * 8);
    r.headZ = 0.22 * (angel - devil);
    r.headX = 0.12 * (angel + devil) + 0.1 * torn + grin;
    r.tilt = 0.06 * (angel - devil);
    r.shoulders = 0.8 * torn;
    r.right(-2.2 * torn - 1.7 * angel, 0.5 * torn - 0.6 * angel, 0.08 + 0.45 * torn);
    r.left(-2.2 * torn - 1.7 * devil, -0.5 * torn + 0.6 * devil, 0.08 + 0.45 * torn);
    r.legs(0.04, -0.04, 0.06);
  }, props(h, t) {
    let b = t % 8, k = snap(t / 0.35), devil = ease((b - 0.4) / 0.4) * (1 - ease((b - 2.4) / 0.4)), angel = ease((b - 2.8) / 0.4) * (1 - ease((b - 4.8) / 0.4)), both = ease((b - 5.2) / 0.35) * (1 - ease((b - 7.4) / 0.4));
    for (let i = -1; i < 2; i += 2) {
        // The devil at the right ear, the angel at the left one.
        let talk = i < 0 ? Math.max(devil, both) : Math.max(angel, both), x = (13.5 - 1.5 * talk) * i, y = 27 + 0.7 * sin(t * 2.6 + i) + 1.2 * talk * Math.abs(sin(t * 9)), flap = 0.35 * sin(t * (i < 0 ? 9 : 7));
        let robe = i < 0 ? 0xFFC9182B : 0xFFF6F4FF, skin = i < 0 ? 0xFFE8434A : 0xFFFFD9BE, wing = i < 0 ? 0xFF3A0D14 : 0xFFFFFFFF;
        h.ground(x, y, 0, 3.4 * k, 4.4 * k, 2.6 * k, 0, robe, false);
        h.ground(x, y - 2.4 * k, 0, 4.4 * k, 1.4 * k, 3.4 * k, 0, robe, false);
        h.ground(x, y + 4.1 * k, 0, 4.2 * k, 4 * k, 4 * k, 0.12 * talk * sin(t * 9), skin, false);
        for (let j = -1; j < 2; j += 2) {
            h.ground(x + 1 * j * k, y + 4.3 * k, 2.1 * k, 0.7 * k, 1 * k, 0.3, 0, 0xFF20161C, false);
            h.ground(x + (3.2 + flap) * j * k, y + 1 * k, -1.6, 3.6 * k, 3 * k, 0.6, (0.5 + flap) * j, wing, false);
            h.ground(x + 5 * j * k, y + 2.4 * k, -1.7, 2 * k, 2.2 * k, 0.6, (0.9 + flap) * j, wing, false);
            if (i < 0) h.ground(x + 1.5 * j * k, y + 6.9 * k, 0, 0.8 * k, 1.8 * k, 0.8 * k, -0.3 * j, 0xFF2A0A10, false);
            else for (let s = 0; s < 2; s++) h.ground(x + (s == 0 ? 1.9 * j : 0) * k, y + 7.6 * k, (s == 0 ? 0 : 1.9 * j) * k, (s == 0 ? 0.7 : 3.4) * k, 0.6 * k, (s == 0 ? 3.4 : 0.7) * k, 0, 0xFFFFE066, true);
        }
        h.ground(x, y + (2.9 - 0.3 * talk) * k, 2.1 * k, 1.4 * k, (0.3 + 0.7 * talk * Math.abs(sin(t * 9))) * k, 0.3, 0, 0xFF4A1018, false);
        if (i < 0) {
            // His fork.
            let fx = x - 3.3, fy = y + 1.5 + 1.5 * talk * Math.abs(sin(t * 9));
            h.ground(fx, fy, 1.4, 0.6 * k, 9 * k, 0.6 * k, 0, 0xFF5A1A20, false);
            h.ground(fx, fy + 4.4 * k, 1.4, 3 * k, 0.6 * k, 0.6 * k, 0, 0xFFFF7A2E, true);
            for (let j = -1; j < 2; j++) h.ground(fx + 1.2 * j * k, fy + 5.4 * k, 1.4, 0.6 * k, 1.8 * k, 0.6 * k, 0, 0xFFFF7A2E, true);
        }
    }
  } },
  VENDING: { seconds: 9.5, looping: false, pose(r, t) {
    // Chooses, waits, loses patience, gets the can and drinks it.
    let at = ease((t - 0.2) / 0.4) * (1 - ease((t - 5.6) / 0.5)), press = jab((t - 0.7) / 0.45) + jab((t - 1.2) / 0.45), wait = ease((t - 1.9) / 0.3) * (1 - ease((t - 3.1) / 0.25)), kick = jab((t - 3.3) / 0.5) + jab((t - 4) / 0.5), grab = ease((t - 4.9) / 0.35) * (1 - ease((t - 5.6) / 0.4)), drink = ease((t - 6.5) / 0.4) * (1 - ease((t - 8.3) / 0.4)), have = ease((t - 5.5) / 0.4);
    r.side = 5 * at;
    r.turn = 0.95 * at;
    r.spin = 0.35 * at;
    r.headY = 0.15 * at;
    r.headX = 0.25 * wait + 0.45 * grab - 0.45 * drink;
    r.lean = 0.9 * grab - 0.16 * kick - 0.12 * drink;
    r.tilt = 0.08 * wait;
    r.right(-1.45 * Math.min(1, press) - 1.1 * grab - 0.7 * have * (1 - drink) * (1 - grab) - 2.25 * drink, -0.35 * drink, 0.06);
    r.left(-0.5 * wait, 0.7 * wait, 0.08 + 0.5 * wait + 0.7 * kick);
    r.rightLeg(-1.25 * kick + 0.12 * wait * Math.abs(sin(t * 9)) - 0.3 * grab, 0.05);
    r.leftLeg(0.15 * kick + 0.35 * grab, 0.05);
  }, props(h, t) {
    let k = snap(t / 0.4) * (1 - ease((t - 8.9) / 0.5)), hit = t > 3.5 && t < 3.9 || t > 4.2 && t < 4.7 ? sin(t * 60) * 0.8 : 0, x = -21 + hit, lean = hit * 0.03;
    if (k > 0.02) {
        h.ground(x, 17 * k, 1, 19 * k, 34 * k, 13 * k, lean, 0xFFD8365E, false);
        h.ground(x, 33 * k, 1.2, 19.6 * k, 3 * k, 13.4 * k, lean, 0xFFFFF3F7, false);
        h.ground(x + 2.6 * k, 20.5 * k, 7.6 * k, 11.6 * k, 20 * k, 0.5, lean, 0xFF1B2B45, false);
        h.ground(x - 6.6 * k, 22 * k, 7.7 * k, 3.2 * k, 6 * k, 0.5, lean, 0xFF39324A, false);
        h.ground(x - 6.6 * k, 24 * k, 8 * k, 2.4 * k, 1.2 * k, 0.4, lean, t > 0.9 && t < 4.6 ? 0xFFFFB02E : 0xFF6CFF9A, true);
        h.ground(x + 1 * k, 5.5 * k, 7.7 * k, 12 * k, 4.5 * k, 0.5, lean, 0xFF20141C, false);
        let can = [0xFF4FC3FF, 0xFFFFC93C, 0xFF8BE05A, 0xFFFF7AB6];
        for (let i = 0; i < 3; i++) for (let j = 0; j < 4; j++) {
            // The one inn the middle sticks, comes loose and falls.
            let it = i == 1 && j == 2;
            let stuck = it ? ease((t - 1.5) / 0.3) : 0, drop = it ? ease((t - 4.35) / 0.25) : 0;
            if (it && t > 5.3) continue;
            h.ground(x + (-1.5 + 2.8 * j) * k, (27 - 6 * i - 1.3 * stuck - 13.5 * drop) * k, 8 * k, 1.9 * k, 3.6 * k, 0.9 * k, lean + 0.6 * stuck + 1 * drop, can[(i + j) % 4], false);
        }
        for (let i = 0; i < 3; i++) h.ground(x + 2.6 * k, (24.6 - 6 * i) * k, 8 * k, 11.6 * k, 0.5 * k, 0.9 * k, lean, 0xFFB9C4DA, false);
    }
    let have = snap((t - 5.3) / 0.2) * (1 - ease((t - 8.7) / 0.3));
    if (have > 0.02) {
        h.right(0, -0.6, 1.6, 2.8 * have, 2.8 * have, 4.6 * have, 0, 0xFFFF7AB6, false);
        h.right(0, -0.6, 1.6, 2.9 * have, 2.9 * have, 1.2 * have, 0, 0xFFFFF3F7, false);
        h.right(0, -0.6, 4, 2.2 * have, 2.2 * have, 0.4 * have, 0, 0xFFC9CFDB, false);
    }
  } },
  TREASURE: { seconds: 8, looping: false, pose(r, t) {
    let kneel = ease((t - 0.2) / 0.5) * (1 - ease((t - 2.9) / 0.4)), heave = ease((t - 1.3) / 0.9) * (1 - ease((t - 2.5) / 0.3)), dazzle = ease((t - 2.5) / 0.25) * (1 - ease((t - 3.9) / 0.4)), joy = ease((t - 4.1) / 0.35) * (1 - ease((t - 7.5) / 0.4)), hop = Math.abs(sin((t - 4.1) * 5.2)) * joy, shake = heave * sin(t * 34) * 0.03;
    r.up = -5 * kneel + 3.4 * hop;
    r.air = hop > 0.02;
    r.lean = 0.5 * kneel - 0.3 * heave - 0.25 * dazzle;
    r.headX = 0.2 * kneel - 0.1 * dazzle;
    r.tilt = shake;
    r.right(-1.1 * kneel - 0.55 * heave - 2 * dazzle - 2.8 * joy, -0.5 * dazzle, 0.06 + 0.35 * joy + 0.15 * joy * sin(t * 10.4));
    r.left(-1.1 * kneel - 0.55 * heave - 1.2 * dazzle - 2.8 * joy, 0.3 * dazzle, 0.06 + 0.35 * joy - 0.15 * joy * sin(t * 10.4));
    r.legs(-1 * kneel - 0.5 * hop, 0.9 * kneel + 0.25 * hop, 0.06);
  }, props(h, t) {
    let k = snap(t / 0.4) * (1 - ease((t - 7.5) / 0.45)), open = snap((t - 2.4) / 0.35), rattle = t > 1.3 && t < 2.4 ? 0.35 * sin(t * 40) : 0, z = 17;
    if (k < 0.02) return;
    let wood = 0xFF8A5526, dark = 0xFF5E3715, gold = 0xFFFFC93C;
    h.ground(rattle, 4 * k, z, 17 * k, 8 * k, 11 * k, 0, wood, false);
    h.ground(rattle, 0.8 * k, z, 17.6 * k, 1.6 * k, 11.6 * k, 0, dark, false);
    for (let i = -1; i < 2; i += 2) h.ground(rattle + 7 * i * k, 4.1 * k, z, 2 * k, 8.3 * k, 11.8 * k, 0, gold, false);
    // The lid: on top while it is shut, upright at the back once it is open.
    let lift = Math.max(0, open);
    h.ground(rattle, (9.6 + 1.9 * lift) * k, z - 6 * lift, 17.4 * k, (3.4 + 4 * lift) * k, (11.4 - 8.4 * lift) * k, 0, wood, false);
    for (let i = -1; i < 2; i += 2) h.ground(rattle + 7 * i * k, (9.7 + 1.9 * lift) * k, z - 6 * lift, 2 * k, (3.8 + 4.2 * lift) * k, (11.8 - 8.4 * lift) * k, 0, gold, false);
    if (lift < 0.5) h.ground(rattle, 8 * k, z + 5.9 * k, 3 * k, 3.4 * k, 1 * k, 0, gold, false);
    if (lift > 0.05) {
        h.ground(0, 8.2 * k, z + 0.4, 14.6 * k, 1.4 * k, 8.6 * k, 0, 0xFFFFE27A, true);
        let gem = [0xFF4DE0FF, 0xFFFF4D6A, 0xFF5CF08A, 0xFFFFD23C, 0xFFB46CFF];
        for (let i = 0; i < 6; i++) h.ground((-5.5 + 2.2 * i) * k, (9.4 + (i % 3) * 0.5) * k, z - 2 + (i % 2) * 2.6, 2 * k, 2 * k, 2 * k, 0.5 * i, gem[i % 5], i % 2 == 0);
        // Rays of light, and what leaps out with them.
        for (let i = -2; i < 3; i++) h.ground(5.4 * i * lift, (14 + 3 * lift - 1.6 * Math.abs(i)) * k, z - 1, 0.7 * k, (11 + 3 * sin(t * 5 + i)) * lift * k, 1, -0.28 * i, i % 2 == 0 ? 0xFFFFE98A : 0xFFFFC93C, true);
        for (let i = 0; i < 12; i++) {
            let p = (t - 2.5 - 0.09 * i) / 1.5;
            if (p <= 0 || p >= 1) continue;
            let a = i * 2.4, out = (5 + (i % 4) * 4) * p;
            h.ground(out * sin(a), 9 + 62 * p * (1 - p) + (i % 3) * 5 * p - 8 * p * p, z + 0.6 * out * sin(a + PI / 2), 2, 2, 2, t * 7 + i, i % 2 == 0 ? 0xFFFFD23C : gem[i % 5], true);
        }
    }
    // A crown for the finder.
    let crown = snap((t - 4) / 0.4) * (1 - ease((t - 7.5) / 0.4));
    if (crown > 0.05) {
        h.head(0, 8.9, 0, 9 * crown, 1.8 * crown, 9 * crown, 0, gold, false);
        for (let i = -1; i < 2; i++) for (let j = -1; j < 2; j += 2) h.head(3.4 * i * crown, 10.8, 4 * j * crown, 1.7 * crown, 2.6 * crown, 1 * crown, 0, gold, false);
        for (let i = -1; i < 2; i++) h.head(3.4 * i * crown, 9, 4.7 * crown, 1.2 * crown, 1.2 * crown, 0.5, 0, i == 0 ? 0xFFFF4D6A : 0xFF4DE0FF, true);
    }
  } },
  SNOWMAN: { seconds: 9, looping: false, pose(r, t) {
    // Rolls the big ball over, lifts the other two on top, gives it a hat and a nose, and waves with it.
    let roll = ease((t - 0.1) / 0.3) * (1 - ease((t - 1.9) / 0.3)), lift = jab((t - 2.2) / 1) + jab((t - 3.3) / 1), hat = jab((t - 4.5) / 0.8), nose = jab((t - 5.4) / 0.7), wave = ease((t - 6.4) / 0.35) * (1 - ease((t - 8.5) / 0.4)), step = sin(t * 11) * roll;
    let to = ease((t - 0.2) / 0.3) * (1 - ease((t - 6.1) / 0.3));
    r.side = -7 * ease((t - 0.1) / 1.8) * (1 - ease((t - 8.5) / 0.45));
    r.turn = -0.85 * to;
    r.spin = -0.35 * to;
    r.lean = 0.75 * roll + 0.15 * lift;
    r.headX = -0.25 * roll - 0.3 * hat;
    r.headZ = 0.15 * wave * sin(t * 6);
    r.right(-1.4 * roll - 1.9 * lift - 2.5 * hat - 1.5 * nose - 0.1 * wave, 0, 0.08);
    r.left(-1.4 * roll - 1.9 * lift, 0, 0.08 + wave * (2.5 + 0.35 * sin(t * 9)));
    r.legs(0.7 * step, -0.7 * step, 0.05);
  }, props(h, t) {
    let gone = 1 - ease((t - 8.5) / 0.45), go = ease((t - 0.2) / 1.7), x = 9 + 7 * go, z = 6 - 4 * go, big = (4 + 9 * go) * gone;
    let snow = 0xFFF7FBFF, shade = 0xFFDDE9F6;
    h.ball(x, big / 2, z, big, t < 2 ? -t * 5 : 0, snow, shade);
    let a = ease((t - 2.3) / 0.7), b = ease((t - 3.4) / 0.7), bob = gone * 0.5 * sin(t * 9) * ease((t - 6.5) / 0.3);
    if (t > 2.2) h.ball(x - 8 * (1 - a), (3 + 13.5 * a + 9 * a * (1 - a)) * gone, z, 9.6 * gone, 0, snow, shade);
    if (t > 3.3) h.ball(x - 8 * (1 - b) + 0.4 * bob, (3 + 21.4 * b + 9 * b * (1 - b)) * gone, z, 7.4 * gone, 0.08 * bob, snow, shade);
    let face = snap((t - 4.1) / 0.25) * gone;
    if (t > 4.1) {
        for (let i = -1; i < 2; i += 2) h.ground(x + 1.6 * i, 25.6 * gone, z + 4 * gone, 1.1 * face, 1.3 * face, 0.6, 0, 0xFF1D1A22, false);
        for (let i = -2; i < 3; i++) h.ground(x + 0.9 * i, (22.3 + 0.35 * i * i) * gone, z + 4 * gone, 0.7 * face, 0.7 * face, 0.5, 0, 0xFF1D1A22, false);
        for (let i = 0; i < 2; i++) h.ground(x, (18.4 - 3.4 * i) * gone, z + 5.1 * gone, 1.2 * face, 1.2 * face, 0.6, 0, 0xFF1D1A22, false);
        // Arms of wood; the near one waves later.
        let wave = ease((t - 6.5) / 0.3) * sin(t * 9) * 0.3;
        h.ground(x + 7.6 * gone, 19.4 * gone, z, 7 * face, 0.9 * face, 0.9 * face, 0.55 + wave, 0xFF6A4526, false);
        h.ground(x - 7.2 * gone, 18 * gone, z, 6 * face, 0.9 * face, 0.9 * face, 0.35, 0xFF6A4526, false);
        h.ground(x, 20.7 * gone, z, 8.4 * face, 1.7 * face, 8.4 * face, 0, 0xFFE0366B, false);
        h.ground(x + 2.4, 18.4 * gone, z + 4.4 * gone, 2 * face, 4 * face, 0.9, 0.1, 0xFFE0366B, false);
    }
    let hat = ease((t - 4.7) / 0.35);
    if (t > 4.6) {
        let y = (28.5 + 5 * (1 - hat)) * gone;
        h.ground(x + 0.4 * bob, y, z, 9.6 * gone, 1 * gone, 9.6 * gone, 0.08 * bob, 0xFF2A2433, false);
        h.ground(x + 0.4 * bob, y + 3.2 * gone, z, 6 * gone, 5.6 * gone, 6 * gone, 0.08 * bob, 0xFF2A2433, false);
        h.ground(x + 0.4 * bob, y + 1.3 * gone, z, 6.3 * gone, 1.4 * gone, 6.3 * gone, 0.08 * bob, 0xFFFF7AB6, false);
    }
    let nose = snap((t - 5.7) / 0.2) * gone;
    if (nose > 0.02) for (let i = 0; i < 3; i++) h.ground(x, 24.2 * gone, z + (4.2 + 1.4 * i) * gone, (1.5 - 0.4 * i) * nose, (1.5 - 0.4 * i) * nose, 1.5 * nose, 0, 0xFFFF8A2E, false);
  } },
  REVERSE: { seconds: 5.5, looping: false, pose(r, t) {
    // Takes a hit, grins, and holds up the card.
    let hit = ease((t - 0.3) / 0.1) * (1 - ease((t - 0.7) / 0.5)), reach = ease((t - 1.1) / 0.3) * (1 - ease((t - 1.6) / 0.2)), show = ease((t - 1.6) / 0.18) * (1 - ease((t - 5) / 0.4)), push = jab((t - 2.3) / 0.5);
    r.lean = -0.35 * hit - 0.08 * show + 0.2 * push;
    r.headX = -0.3 * hit + 0.14 * show;
    r.headZ = 0.12 * show;
    r.turn = 0.3 * reach + 0.45 * show;
    r.headY = -0.3 * reach - 0.45 * show;
    r.right(0.5 * reach - (1.55 + 0.1 * push) * show + 0.5 * hit, -0.45 * show, 0.08 + 0.6 * hit);
    r.left(0.4 * hit + 0.25 * show, 0, 0.08 + 0.6 * hit + 0.55 * show);
    r.legs(-0.25 * hit - 0.18 * show, 0.25 * hit + 0.2 * show, 0.1);
  }, props(h, t) {
    // What was thrown at the player comes flying, and goes back faster.
    let inn = (t + 0.1) / 0.45, back = (t - 2.5) / 0.5;
    if (inn > 0 && inn < 1) h.ground(0, 19, 42 - 37 * inn, 4, 4, 4, t * 9, 0xFFFF5A3C, true);
    let k = snap((t - 1.6) / 0.3) * (1 - ease((t - 4.9) / 0.35)), turn = PI * 2 * ease((t - 1.6) / 0.5), pulse = 1 + 0.05 * sin(t * 9);
    if (k > 0.02) {
        let x = -9, y = 17 + 0.5 * sin(t * 3), z = 13, s = 0.85 * k * pulse, wide = Math.max(0.12, Math.abs(Math.cos(turn)));
        h.ground(x, y, z, 14 * s * wide, 20 * s, 0.8, 0, 0xFFFFFFFF, false);
        h.ground(x, y, z + 0.3, 12.4 * s * wide, 18.4 * s, 0.8, 0, 0xFFFF3D8B, true);
        if (wide > 0.85) {
            // Two arrows, one up and one down.
            for (let i = -1; i < 2; i += 2) {
                h.ground(x + 2.4 * i * s, y - 0.6 * i * s, z + 0.8, 1.9 * s, 7 * s, 0.6, 0, 0xFFFFFFFF, true);
                for (let j = -1; j < 2; j += 2) h.ground(x + (2.4 * i + 1.3 * j) * s, y + 3 * i * s, z + 0.8, 1.7 * s, 4.2 * s, 0.6, 0.75 * j * i, 0xFFFFFFFF, true);
                h.ground(x + 4.4 * i * s, y - 7 * i * s, z + 0.8, 1.5 * s, 1.5 * s, 0.6, PI / 4, 0xFFFFFFFF, true);
            }
        }
        for (let i = 0; i < 8; i++) {
            let a = i * PI / 4 + t * 1.6;
            h.ground(x + 13 * s * sin(a), y + 13.5 * s * sin(a + PI / 2), z - 0.8, 1.3 * k, 3.4 * k, 0.6, -a, i % 2 == 0 ? 0xFFFF8FC2 : 0xFFFFD1E6, true);
        }
    }
    if (back > 0 && back < 1) for (let i = 0; i < 4; i++) h.ground(-9, 18, 17 + 46 * back - 4.5 * i, 5 - i, 5 - i, 5 - i, t * 14, i == 0 ? 0xFFFF3D8B : 0xFFFF8FC2, true);
  } },
  BLACK_HOLE: { seconds: 7.5, looping: false, pose(r, t) {
    let raise = ease((t - 0.2) / 0.6) * (1 - ease((t - 6.3) / 0.3)), pull = ease((t - 2.6) / 1.6) * (1 - ease((t - 6.1) / 0.15)), drop = ease((t - 6.1) / 0.2) * (1 - ease((t - 6.9) / 0.4));
    r.air = pull > 0.02;
    r.up = 5 * pull + 0.8 * pull * sin(t * 17) - 3 * drop;
    r.lean = 0.35 * drop;
    r.headX = -0.45 * raise + 0.3 * drop;
    r.spin = 0.5 * pull * sin(t * 2.3);
    r.right(-2.75 * raise - 0.5 * drop, 0, 0.1 + 0.28 * raise + 0.08 * pull * sin(t * 21) + 0.5 * drop);
    r.left(-2.75 * raise - 0.5 * drop, 0, 0.1 + 0.28 * raise - 0.08 * pull * sin(t * 21) + 0.5 * drop);
    r.legs(0.45 * pull * sin(t * 9) - 0.5 * drop, -0.45 * pull * sin(t * 9) + 0.3 * drop, 0.1 + 0.08 * pull);
  }, props(h, t) {
    let grow = snap((t - 0.6) / 0.7), pull = ease((t - 2.6) / 1.6), shut = ease((t - 5.9) / 0.2), s = (4.5 + 3.5 * pull) * grow * (1 - shut) * (1 + 0.04 * sin(t * 23)), y = 41 + 5 * pull;
    if (s > 0.05) {
        // Black inside, a burning edge, and a flat ring around it.
        h.ground(0, y, 0, s * 1.18, s * 0.8, s * 0.8, t * 2, 0xFFFF9A3C, true);
        h.ground(0, y, 0, s * 0.8, s * 1.18, s * 0.8, t * 2, 0xFFFF6A2E, true);
        h.ground(0, y, 0, s, s, s * 1.3, t * 2, 0xFF050308, false);
        h.ground(0, y, 0, s, s, s * 1.3, t * 2 + PI / 4, 0xFF050308, false);
        for (let i = 0; i < 18; i++) {
            let a = i * PI / 9 + t * 3.4, far = s * (1.35 + 0.12 * (i % 3));
            h.ground(far * sin(a), y + 0.22 * far * sin(a), far * sin(a + PI / 2), s * 0.34, s * 0.09, s * 0.34, 0.2, i % 3 == 0 ? 0xFFFFE9B0 : i % 3 == 1 ? 0xFFFFB04A : 0xFFFF7A3C, true);
        }
    }
    // Bits of the ground, flowers and a poor sheep go round and inn.
    let stuff = [0xFF6FAE45, 0xFF8A6239, 0xFF9A9AA2, 0xFFFF8FC2, 0xFF6FAE45, 0xFF7A5230];
    for (let i = 0; i < 20; i++) {
        let p = (t - 1.3 - 0.21 * i) / 1.7;
        if (p <= 0 || p >= 1 || t > 5.95) continue;
        let q = p * p * (3 - 2 * p), a = i * 2.4 + 7 * p * p, far = 25 * (1 - q) + 2, z = 3.4 * (1 - 0.75 * p);
        h.ground(far * sin(a), 1 + (y - 1) * q, far * sin(a + PI / 2), z, z * (1 + p), z, a * 2, stuff[i % 6], false);
    }
    let sheep = (t - 3.4) / 2.2;
    if (sheep > 0 && sheep < 1) {
        let q = sheep * sheep * (3 - 2 * sheep), a = 1 + 6 * sheep, far = 24 * (1 - q), x = far * sin(a), yy = 5 + (y - 5) * q, z = far * sin(a + PI / 2), k = 1 - 0.8 * q * q;
        h.ground(x, yy, z, 11 * k, 7 * k, 7 * k, 5 * sheep, 0xFFF4F1EA, false);
        h.ground(x + 6.6 * k * sin(5 * sheep + PI / 2), yy + 6.6 * k * sin(5 * sheep) + k, z, 4 * k, 4 * k, 4 * k, 5 * sheep, 0xFFD9B79A, false);
    }
    let pop = (t - 6.05) / 0.55;
    if (pop > 0 && pop < 1) for (let i = 0; i < 20; i++) {
        let a = i * PI / 10, far = 3 + 32 * ease(pop), z = 3 * (1 - pop);
        h.ground(far * sin(a), y, far * sin(a + PI / 2), z * 1.6, z * 0.5, z * 1.6, 0, i % 2 == 0 ? 0xFFFFE9B0 : 0xFFB06CFF, true);
    }
  } },
  SHARK: { seconds: 8, looping: true, pose(r, t) {
    // Stands on a tiny island and turns after the fin. Then it jumps.
    let b = t % 8, fear = ease((b - 1) / 1) * (1 - ease((b - 7.5) / 0.4)), duck = ease((b - 5.3) / 0.25) * (1 - ease((b - 6.9) / 0.4)), a = b * PI / 2.2, look = b < 5.2 ? sin(a) : 0;
    r.headY = -0.9 * look * (1 - duck);
    r.turn = -0.35 * look * (1 - duck);
    r.headX = 0.25 * (1 - duck) * ease(b / 0.5) + 0.3 * duck;
    r.up = -7 * duck;
    r.lean = 0.6 * duck;
    r.shoulders = 0.9 * fear;
    r.tilt = 0.02 * fear * sin(t * 40);
    r.right(-1.25 * fear - 1.7 * duck, -0.7 * fear, 0.05 + 0.2 * duck);
    r.left(-1.25 * fear - 1.7 * duck, 0.7 * fear, 0.05 + 0.2 * duck);
    r.legs(-1.05 * duck + 0.05 * fear * sin(t * 31), -1.05 * duck - 0.05 * fear * sin(t * 31), 0.03);
  }, props(h, t) {
    let b = t % 8, k = snap(t / 0.4), jump = (b - 5.3) / 1.5;
    let sea = 0xFF2E86D8, foam = 0xFFCDEBFF, grey = 0xFF6C7D92, white = 0xFFEFF4F8;
    h.ground(0, 0.5, 0, 15 * k, 1, 15 * k, 0, 0xFFF1DFA4, false);
    h.ground(0, 0.35, 0, 19 * k, 0.5, 11 * k, 0, 0xFFE3CC88, false);
    h.ground(0, 0.35, 0, 11 * k, 0.5, 19 * k, 0, 0xFFE3CC88, false);
    for (let i = 0; i < 16; i++) {
        let a = i * PI / 8, far = (21 + 1.5 * sin(t * 2 + i)) * k;
        h.ground(far * sin(a), 0.35 + 0.25 * sin(t * 3 + i * 2), far * sin(a + PI / 2), 9 * k, 0.6, 9 * k, 0, i % 2 == 0 ? sea : 0xFF3D97E6, false);
    }
    if (b < 5.2) {
        // Only the fin, with a wake behind it.
        let a = b * PI / 2.2, inn = ease(b / 0.4) * (1 - ease((b - 4.8) / 0.35));
        for (let i = 0; i < 4; i++) h.ground(21 * sin(a - 0.05 * i), (1.2 + 1.5 * (3 - i) - 2 * (1 - inn)) * k, 21 * sin(a - 0.05 * i + PI / 2), 2.2, 1.7 * inn, 2.2, 0, grey, false);
        for (let i = 1; i < 7; i++) h.ground((21 + 0.5 * (i % 2 == 0 ? i : -i)) * sin(a - 0.1 - 0.08 * i), 0.9, (21 + 0.5 * (i % 2 == 0 ? i : -i)) * sin(a - 0.1 - 0.08 * i + PI / 2), (2 - 0.2 * i) * inn, 0.5, (2 - 0.2 * i) * inn, 0, foam, false);
    }
    if (jump > 0 && jump < 1) {
        // Over the player's head inn an arc, mouth open.
        let x = 27 - 54 * jump, y = 160 * jump * (1 - jump) - 2, turn = PI - Math.atan2(160 * (1 - 2 * jump), 54), bite = 0.25 + 0.25 * sin(t * 16);
        h.piece(x, y, turn, 0, 0, 19, 7.5, 7.5, turn, grey);
        h.piece(x, y, turn, 1, 2.6, 16, 3, 7.8, turn, white);
        h.piece(x, y, turn, 11.5, -1.4, 7, 3.6, 6, turn + 0.1, grey);
        h.piece(x, y, turn, 10.5, 3.4 + bite, 5.5, 1.8, 5.4, turn + 0.2 + bite, white);
        h.piece(x, y, turn, 9.5, 1.4, 5, 2, 5, turn, 0xFF9A2338);
        for (let i = 0; i < 3; i++) h.piece(x, y, turn, 10 + 1.7 * i, 0.8, 0.9, 1.2, 5.6, turn, 0xFFFFFFFF);
        h.piece(x, y, turn, 9.4, -1.6, 1.2, 1.2, 6.4, turn, 0xFF11151C);
        h.piece(x, y, turn, -0.5, -5.4, 4.5, 4.5, 1.2, turn + 0.5, grey);
        h.piece(x, y, turn, 1, 1.6, 4, 1.2, 15, turn - 0.3, grey);
        h.piece(x, y, turn, -11, 0, 5, 4, 3.6, turn, grey);
        h.piece(x, y, turn, -14.5, -2.6, 2.4, 6.5, 1.2, turn + 0.5, grey);
        h.piece(x, y, turn, -14.2, 2.2, 2.2, 4.5, 1.2, turn - 0.5, grey);
    }
    for (let n = 0; n < 2; n++) {
        let p = (b - 5.3 - 1.5 * n) / 0.6;
        if (p > 0 && p < 1) for (let i = 0; i < 9; i++) {
            let a = i * PI / 4.5, z = 2.6 * (1 - p);
            h.ground((n == 0 ? 25 : -25) + 8 * p * sin(a), 1 + 40 * p * (1 - p), 8 * p * sin(a + PI / 2), z, z, z, a, i % 2 == 0 ? foam : sea, false);
        }
    }
  } },
  TORNADO: { seconds: 7, looping: true, pose(r, t) {
    let b = t % 7, inn = ease((b - 0.5) / 1.5) * (1 - ease((b - 5.6) / 0.7)), dizzy = ease((b - 5.9) / 0.3) * (1 - ease((b - 6.7) / 0.3)), wind = ease(b / 0.3) * (1 - ease((b - 0.5) / 0.3));
    // Whole turns only, so that it ends where it began.
    r.spin = -0.5 * wind + 20 * PI * (b < 0.5 ? 0 : ease((b - 0.5) / 5.6));
    r.air = inn > 0.02;
    r.up = (8 + 2 * sin(t * 4)) * inn;
    r.headX = -0.15 * inn + 0.2 * dizzy;
    r.headZ = 0.35 * dizzy * sin(t * 9);
    r.tilt = 0.1 * inn * sin(t * 3) + 0.15 * dizzy * sin(t * 9 + 1);
    r.right(-0.2 * dizzy, 0, 0.1 + 1.45 * inn + 0.5 * dizzy);
    r.left(-0.2 * dizzy, 0, 0.1 + 1.45 * inn + 0.5 * dizzy);
    r.legs(0.12 * inn, -0.12 * inn, 0.04);
  }, props(h, t) {
    let b = t % 7, inn = ease((b - 0.4) / 1.5) * (1 - ease((b - 5.5) / 0.7));
    if (inn < 0.02) {
        // Little birds round the head afterwards.
        let d = ease((b - 6) / 0.2) * (1 - ease((b - 6.8) / 0.2));
        if (d > 0.02) for (let i = 0; i < 3; i++) { let a = t * 5 + i * 2.1; h.head(7 * sin(a), 10 + 0.6 * sin(t * 8 + i), 7 * sin(a + PI / 2), 2 * d, 1.6 * d, 2 * d, 0, 0xFFFFE066, false); }
        return;
    }
    for (let i = 0; i < 12; i++) {
        // Rings, wider and slower towards the top, swaying like a rope.
        let high = i / 11, far = (5 + 19 * high * high + 3 * high) * inn, y = 1 + 50 * high * inn, sx = 3.4 * sin(t * 2.2 + high * 4) * high * inn, sz = 3.4 * sin(t * 1.8 + high * 3) * high * inn;
        for (let j = 0; j < 4; j++) {
            let a = j * PI / 2 + t * (13 - 6 * high) + i * 0.8, wide = far * 0.5;
            h.ground(sx + far * sin(a), y, sz + far * sin(a + PI / 2), wide, 1.3 * inn, wide, 0.1 * sin(a), (i + j) % 3 == 0 ? 0xFFFFFFFF : (i + j) % 3 == 1 ? 0xFFC3D2E6 : 0xFFA4B6CE, false);
        }
    }
    let stuff = [0xFF8A6239, 0xFF6FAE45, 0xFFFF8FC2, 0xFF9A9AA2, 0xFFB98A4E];
    for (let i = 0; i < 11; i++) {
        let high = (i * 0.37 + t * 0.16) % 1, far = (9 + 20 * high * high) * inn, a = t * (8 - 3 * high) + i * 2.4, z = (2.2 + (i % 3) * 0.8) * inn;
        h.ground(far * sin(a), 3 + 48 * high, far * sin(a + PI / 2), z, z, z, t * 6 + i, stuff[i % 5], false);
    }
  } },
}

/** The ones that can be heard in game. */
export const EMOTES_WITH_SOUND = new Set<string>(["TROMBONE","AIRHORN","FART","BURP","GOAT","VILLAGER","CREEPER","BRUH","CRICKETS","RIMSHOT","JUMPSCARE","SUS","GRASS","CLOWN","LAG","NPC","BRAIN","STONKS","DUCK","BANANA","TOILET","MEWING","CAT_VIBE","BONK","TABLE_FLIP","DRAMA","GHOST","ASCEND","POTATO","WORM","SPEEN","RAINCLOUD","COPIUM","SALT","CART","ROOMBA","CACTUS","MICROWAVE","ALARM","GOOSE","GG","UFO","MIME","STAIRS","CANNON","TRAIN","JETPACK","LOOTBOX","PUPPET","PEARL","SLIME","PHOENIX","ANGEL","VENDING","TREASURE","SNOWMAN","REVERSE","BLACK_HOLE","SHARK","TORNADO","TNT","FIREWORK","TOTEM","BONES","CRYSTAL","BOX","CLAP","HIMEDERE"])
