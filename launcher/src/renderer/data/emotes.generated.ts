// Written by scripts/emotes.cjs from the game's Emote.java. Don't edit.
/* eslint-disable */
import type { Rig } from './emoteRig'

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

export const EMOTE_MOVES: Record<string, { seconds: number; looping: boolean; pose(r: Rig, t: number): void }> = {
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
}
