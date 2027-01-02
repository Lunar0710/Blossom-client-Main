/**
 * How each pet gets around on the ground, and the trick it does now and then
 * while you stand still. The same formulas as PetMotion.java in the client.
 */
export type Gait = 'trot' | 'hop' | 'leap' | 'waddle' | 'slide' | 'crawl' | 'tumble' | 'wobble' | 'flit' | 'glide' | 'march' | 'fin' | 'pulse' | 'bin' | 'gallop' | 'blob' | 'sled' | 'ball'
export type Trick = 'none' | 'peck' | 'spin' | 'leap' | 'chase' | 'roll' | 'buck' | 'bounce' | 'somersault' | 'twist' | 'flop' | 'boo' | 'dance' | 'breach' | 'rattle' | 'flap' | 'roar' | 'puddle' | 'melt' | 'sniff'

export interface PetPose { x: number; y: number; z: number; yaw: number; lean: number; roll: number; tumble: number; side: number; sq: number }

const { PI, sin, cos, abs, max, floor } = Math
/** 0 while waiting, then from 0 to 1 for `length` out of every `every` seconds. */
const part = (t: number, every: number, length: number) => Math.max(0, (t % every - (every - length)) / length)
const smooth = (from: number, to: number, v: number) => { const p = Math.min(1, Math.max(0, (v - from) / (to - from))); return p * p * (3 - 2 * p) }
const ease = (p: number) => smooth(0, 1, p)

/** Pixels and degrees; t in seconds, m the pace from 0 to 1. */
export function petMotion(gait: Gait, trick: Trick, t: number, m: number): PetPose {
  const i = 1 - m
  let x = 0, y = 0, z = 0, yaw = sin(0.6 * t) * 16 * i, lean = 0, roll = 0, tumble = 0, side = 0, sq = 1
  let p, q, slide, walk
  switch (gait) {
    case 'trot': y = abs(sin(9*t)) * 0.7 * m; lean = sin(9*t) * 4 * m; z = -2 * m; break
    case 'hop': y = abs(sin(7*t)) * 3 * m; lean = -cos(14*t) * 7 * m; z = -2 * m; break
    case 'leap': y = max(0, sin(6*t)) * 5 * m; lean = -cos(6*t) * 16 * m; sq = 1 - max(0, -sin(6*t)) * 0.2 * m; z = -2 * m; break
    case 'waddle': roll = sin(10*t) * 9 * m; yaw += cos(10*t) * 7 * m; z = -2 * m; break
    case 'slide': slide = smooth(0.9, 1, m); walk = m * (1 - slide); roll = sin(8*t) * 13 * walk; yaw += cos(8*t) * 10 * walk; tumble = 78 * slide; y = slide * (-3 + sin(11*t) * 0.3); yaw += sin(3*t) * 8 * slide; z = -2 * m; break
    case 'crawl': yaw += sin(6*t) * 11 * m; roll = cos(6*t) * 4 * m; z = -2 * m; break
    case 'tumble': y = abs(sin(5*t)) * 1.2 * m; lean = sin(5*t) * 9 * m; roll = cos(5*t) * 6 * m; z = -2 * m; break
    case 'wobble': sq = 1 + sin(12*t) * 0.07 * m; roll = sin(6*t) * 6 * m; z = -3 * m; break
    case 'flit': p = part(t, 3, 0.9); y = sin(p * PI) * 3 * i + (1.2 + abs(sin(5*t)) * 2) * m; x = sin(p * PI) * -2 * i; roll = sin(9*t) * 6 * m; break
    case 'glide': y = 0.5 + sin(2*t) * 0.5; x = sin(1.3*t) * 1.5; lean = 14 * m; z = -3 * m; break
    case 'march': y = abs(sin(8*t)) * 0.6 * m; roll = (sin(8*t) > 0 ? 3 : -3) * m; yaw = floor(sin(0.9*t) * 2.5) * 12 * i; break
    case 'fin': x = sin(1.1*t) * 5 * i; z = cos(1.1*t) * 7 * i - 2 * m; yaw = (t * 1.1 * 57.29578 + 90) % 360 * i + sin(5*t) * 9 * m; roll = sin(5*t) * 7 * m; break
    case 'pulse': sq = 1 + sin(4*t) * 0.06 * i + sin(9*t) * 0.16 * m; y = max(0, sin(9*t)) * 2.4 * m; z = -2 * m; break
    case 'bin': y = abs(sin(7*t)) * 1.8 * m; roll = sin(7*t) * 9 * m; z = -2 * m; break
    case 'gallop': y = max(0, sin(10*t)) * 1.7 * m; lean = -cos(10*t) * 9 * m; z = -2 * m; break
    case 'blob': q = sin(7*t); y = max(0, q) * 4.5 * m; sq = 1 + (q > 0 ? q * 0.2 : q * 0.34) * m + sin(3*t) * 0.05 * i; z = -2 * m; break
    case 'sled': y = abs(sin(13*t)) * 0.25 * m; lean = -7 * m; roll = sin(3*t) * 8 * m; yaw += cos(3*t) * 12 * m; z = -3 * m; break
    case 'ball': q = smooth(0.35, 0.8, m); tumble = (t * 460) % 360 * q; y = abs(sin(8*t)) * 0.8 * q; z = -2 * m; break
  }
  switch (trick) {
    case 'peck': p = part(t, 5, 1.5); lean += abs(sin(p * PI * 3)) * 32 * i; break
    case 'spin': p = part(t, 10, 2); yaw += ease(p) * 720 * i; sq *= 1 - sin(p * PI) * 0.15 * i; break
    case 'leap': p = part(t, 6, 0.9); y += sin(p * PI) * 7 * i; lean += -cos(p * PI) * 18 * (p > 0 ? 1 : 0) * i; break
    case 'chase': p = part(t, 9, 2.2); yaw += ease(p) * 1080 * i; roll += sin(p * PI) * 12 * i; break
    case 'roll': p = part(t, 11, 2); side += ease(p) * 360 * i; y += sin(p * PI) * 1.2 * i; break
    case 'buck': p = part(t, 8, 1.1); lean += sin(p * PI * 2) * 20 * i; y += abs(sin(p * PI * 2)) * 2.2 * i; break
    case 'bounce': p = part(t, 7, 1.8); y += abs(sin(p * PI * 3)) * 4 * i; break
    case 'somersault': p = part(t, 8, 1.4); tumble += ease(p) * 360 * i; y += sin(p * PI) * 3 * i; break
    case 'twist': p = part(t, 6, 0.9); yaw += ease(p) * 360 * i; y += sin(p * PI) * 6 * i; break
    case 'flop': p = part(t, 14, 6); q = smooth(0, 0.08, p) * (1 - smooth(0.88, 1, p)); side += q * 90 * i; y -= q * 1.6 * i; break
    case 'boo': p = part(t, 9, 2.4); q = sin(p * PI); y -= q * q * 9 * i; yaw += ease(p) * 360 * i; break
    case 'dance': p = part(t, 8, 2.4); q = p > 0 ? 1 : 0; roll += (sin(p * PI * 8) > 0 ? 12 : -12) * q * i; y += abs(sin(p * PI * 8)) * 1.5 * i; break
    case 'breach': p = part(t, 9, 1.3); y += sin(p * PI) * 12 * i; lean += -cos(p * PI) * 48 * (p > 0 ? 1 : 0) * i; break
    case 'rattle': p = part(t, 8, 1.3); roll += sin(p * PI * 10) * sin(p * PI) * 13 * i; y += abs(sin(p * PI * 5)) * 1.2 * i; break
    case 'flap': p = part(t, 7, 1.6); y += abs(sin(p * PI * 3)) * 3.4 * i; roll += sin(p * PI * 6) * 6 * i; break
    case 'roar': p = part(t, 7, 2); q = smooth(0, 0.2, p) * (1 - smooth(0.8, 1, p)); lean -= q * 17 * i; yaw += sin(p * PI * 4) * 10 * q * i; break
    case 'puddle': p = part(t, 8, 2.4); q = smooth(0, 0.25, p) * (1 - smooth(0.7, 0.8, p)); sq *= 1 - q * 0.6 * i; y += sin(smooth(0.72, 1, p) * PI) * 6 * i; break
    case 'melt': p = part(t, 10, 3.5); q = smooth(0, 0.4, p) * (1 - smooth(0.75, 1, p)); sq *= 1 - q * 0.42 * i; roll += sin(p * PI * 6) * 5 * q * i; break
    case 'sniff': p = part(t, 6, 2.6); q = smooth(0, 0.15, p) * (1 - smooth(0.85, 1, p)); lean += (12 + sin(p * PI * 14) * 5) * q * i; yaw += sin(p * PI * 2) * 42 * q * i; break
  }
  return { x, y, z, yaw, lean, roll, tumble, side, sq }
}
