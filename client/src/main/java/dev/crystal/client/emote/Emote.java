package dev.crystal.client.emote;

import dev.crystal.client.util.CosmeticLoadout.Box;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

import java.util.ArrayList;
import java.util.List;

/**
 * The emotes. Each one moves a small figure ({@link Rig}): hips, back, head and
 * limbs, so the whole body takes part and arms and head stay on the shoulders
 * when the back bends. Angles are radians; an arm at x = -PI points straight
 * up, at -PI/2 straight ahead, and a positive {@code out} lifts it sideways.
 *
 * The names are also what the server and the launcher know the emotes by.
 */
public enum Emote {

    WAVE("Winken", 2.8f, false) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.35f), swing = sin(t * 11f);
            r.side = -0.8f * in;
            r.tilt = 0.07f * in + 0.015f * swing;
            r.headZ = 0.14f * in;
            r.headX = -0.08f * in;
            r.right(-0.15f * in, 0f, (2.45f + 0.28f * swing) * in);
            r.left(0.06f * in, 0f, 0.12f + 0.03f * sin(t * 3f));
            r.legs(0f, 0f, 0.05f * in);
        }
    },
    CHEER("Jubeln", 3f, false) {
        @Override void pose(Rig r, float t) {
            // Three jumps; the arms are thrown up with each and sink a little when landing.
            float hop = Math.abs(sin(t * 6.3f)), up = hop * hop;
            r.up = 4.5f * up;
            r.lean = 0.12f * (1f - up) - 0.14f * up;
            r.headX = -0.35f * up;
            float arms = 2.1f + 0.75f * up;
            r.right(-0.1f, 0f, arms);
            r.left(-0.1f, 0f, arms);
            r.legs(0.55f * up, 0.2f * up, 0.1f + 0.08f * up);
        }
    },
    CLAP("Klatschen", 3f, false) {
        @Override void pose(Rig r, float t) {
            // Quick together, slower apart, like real hands.
            float phase = t * 2.6f % 1f, open = phase < 0.25f ? 1f - ease(phase / 0.25f) : ease((phase - 0.25f) / 0.75f);
            float beat = 1f - open;
            r.lean = 0.05f + 0.05f * beat;
            r.up = 0.5f * open;
            r.headX = 0.1f * beat;
            r.headZ = 0.06f * sin(t * 4f);
            r.right(-1.35f - 0.12f * open, -0.42f + 0.5f * open, 0f);
            r.left(-1.35f - 0.12f * open, 0.42f - 0.5f * open, 0f);
            r.legs(0f, 0f, 0.05f);
        }
    },
    DANCE("Tanzen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Two parts of eight beats that melt into each other: a side step, then arms in the air.
            float beats = t * 2.1f, p = beats * PI, part = beats % 16f;
            float b = ease((part - 7.5f) / 0.8f) * (1f - ease((part - 15.2f) / 0.8f)), a = 1f - b;
            float step = sin(p / 2f), bounce = Math.abs(sin(p)), roll = sin(p / 2f - 0.6f);
            r.side = 2.2f * step;
            r.up = 0.9f * bounce;
            r.turn = 0.32f * roll * a + 0.12f * roll * b;
            r.tilt = -0.1f * step * a + 0.16f * step * b;
            r.lean = 0.08f * a * bounce;
            r.headY = -0.2f * roll;
            r.headX = 0.12f * bounce - 0.05f;
            r.headZ = 0.12f * step;
            // Side step: one fist up in front, the other back, in turns.
            float pump = sin(p / 2f + 0.4f);
            r.right(a * (-0.9f - 0.9f * pump) + b * -0.2f, -0.25f * a, a * 0.15f + b * (2.3f + 0.35f * step));
            r.left(a * (-0.9f + 0.9f * pump) + b * -0.2f, 0.25f * a, a * 0.15f + b * (2.3f - 0.35f * step));
            r.rightLeg(0.38f * Math.max(0f, step), 0.05f + 0.16f * Math.max(0f, -step));
            r.leftLeg(0.38f * Math.max(0f, -step), 0.05f + 0.16f * Math.max(0f, step));
        }
    },
    BOW("Verbeugen", 2.8f, false) {
        @Override void pose(Rig r, float t) {
            // Down, a moment of rest, and up again; one hand on the heart, the other behind the back.
            float d = ease(t / 0.7f) * (1f - ease((t - 1.9f) / 0.7f));
            r.lean = 0.85f * d;
            r.headX = 0.25f * d;
            r.right(-0.95f * d, -0.75f * d, 0.1f);
            r.left(0.55f * d, 0.45f * d, 0.12f);
            r.leftLeg(0.22f * d, 0.03f);
            r.rightLeg(-0.12f * d, 0.03f);
        }
    },
    FACEPALM("Facepalm", 2.8f, false) {
        @Override void pose(Rig r, float t) {
            // Looks up in disbelief, then the hand lands and the head shakes in it.
            float up = ease(t / 0.35f) * (1f - ease((t - 0.45f) / 0.2f)), hit = ease((t - 0.45f) / 0.18f);
            float shake = hit * sin((t - 0.6f) * 6f) * Math.max(0f, 1f - (t - 0.6f) / 2.2f);
            r.lean = -0.08f * up + 0.2f * hit;
            r.headX = -0.5f * up + 0.42f * hit;
            r.headY = 0.2f * shake;
            r.right(-0.8f * up - 2.15f * hit, -0.62f * hit + 0.1f * shake, 0.35f * up);
            r.left(0.1f * hit, 0f, 0.1f + 0.35f * up);
            r.legs(0f, 0f, 0.04f);
        }
    },
    POINT("Zeigen", 2.4f, false) {
        @Override void pose(Rig r, float t) {
            // Winds up, thrusts forward a little too far and settles.
            float wind = ease(t / 0.28f) * (1f - ease((t - 0.28f) / 0.16f)), out = snap((t - 0.28f) / 0.3f);
            r.turn = 0.35f * wind - 0.28f * out;
            r.lean = -0.06f * wind + 0.16f * out;
            r.headY = 0.2f * out - 0.2f * wind;
            r.right(0.5f * wind - 1.5f * out, 0.22f * out, 0.1f + 0.3f * wind);
            r.left(0.2f * out, 0f, 0.35f * out + 0.1f);
            r.rightLeg(-0.32f * out, 0.04f);
            r.leftLeg(0.3f * out, 0.04f);
        }
    },
    SALUTE("Salutieren", 2.6f, false) {
        @Override void pose(Rig r, float t) {
            // Heels together, chest out, the hand snaps to the brow and stays there.
            float up = snap(t / 0.28f), cut = ease((t - 2.1f) / 0.2f), hand = up * (1f - cut);
            r.lean = -0.07f * up;
            r.headX = -0.06f * up;
            r.up = 0.35f * up;
            r.right(-1.75f * hand - 0.9f * cut, -0.55f * hand, 0.75f * hand + 0.1f);
            r.left(0.02f, 0f, 0.02f);
        }
    },
    SHRUG("Schulterzucken", 2.2f, false) {
        @Override void pose(Rig r, float t) {
            float up = snap(t / 0.4f) * (1f - ease((t - 1.6f) / 0.4f));
            r.shoulders = 1.3f * up;
            r.headZ = 0.3f * up;
            r.headX = -0.05f * up;
            r.lean = -0.06f * up;
            r.side = 0.5f * up;
            r.right(-0.75f * up, 0.55f * up, 0.55f * up + 0.05f);
            r.left(-0.75f * up, -0.55f * up, 0.55f * up + 0.05f);
            r.legs(0f, 0f, 0.05f);
        }
    },
    THINK("Nachdenken", 4f, false) {
        @Override void pose(Rig r, float t) {
            // Weight on one leg, hand at the chin, looks up and to the side; the foot taps.
            float in = ease(t / 0.45f), look = ease((t - 1.3f) / 0.5f) * (1f - ease((t - 3f) / 0.4f));
            r.side = 0.9f * in;
            r.tilt = -0.05f * in;
            r.headX = 0.14f * in - 0.38f * look;
            r.headY = -0.12f * in + 0.42f * look;
            r.headZ = -0.12f * in;
            r.right(-1.95f * in, -0.72f * in, 0.1f);
            r.left(-0.75f * in, 0.95f * in, 0f);
            r.rightLeg(-0.12f * in * Math.max(0f, sin(t * 9f)), 0.12f * in);
            r.leftLeg(0f, 0.03f);
        }
    },
    LAUGH("Lachen", 3f, false) {
        @Override void pose(Rig r, float t) {
            // Bent over, both hands on the belly, shaking; then the head goes back.
            float in = ease(t / 0.3f), back = ease((t - 1.5f) / 0.35f), shake = sin(t * 21f);
            r.lean = in * (0.42f - 0.62f * back) + 0.03f * shake;
            r.headX = in * (0.2f - 0.65f * back) + 0.05f * shake;
            r.shoulders = 0.35f + 0.35f * shake;
            r.right(-0.85f * in, -0.68f * in, 0.12f);
            r.left(-0.85f * in, 0.68f * in, 0.12f);
            r.legs(0f, 0f, 0.07f);
        }
    },
    SIT("Hinsetzen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Down onto the ground, leaning back on both hands, breathing.
            float in = ease(t / 0.45f), breath = sin(t * 1.7f);
            r.up = -10f * in;
            r.lean = (-0.3f + 0.02f * breath) * in;
            r.headX = 0.2f * in;
            r.headY = 0.3f * sin(t * 0.5f) * in;
            r.right(0.85f * in, 0f, 0.22f);
            r.left(0.85f * in, 0f, 0.22f);
            r.rightLeg(-1.5f * in, 0.14f * in);
            r.leftLeg((-1.5f + 0.12f * Math.max(0f, sin(t * 2.4f))) * in, 0.14f * in);
        }
    },
    TWIRL("Drehung", 2f, false) {
        @Override void pose(Rig r, float t) {
            // Takes a swing, turns around itself twice on one leg and lands with open arms.
            float wind = ease(t / 0.3f) * (1f - ease((t - 0.3f) / 0.15f)), go = ease((t - 0.3f) / 1.1f), land = ease((t - 1.3f) / 0.25f);
            float air = go * (1f - land);
            r.spin = (-0.5f * wind + 4f * PI * go) % (2f * PI);
            r.up = 1.6f * sin(PI * go);
            r.lean = 0.08f * wind;
            r.headX = -0.12f * air;
            float out = 1.1f * wind + 2.6f * air + 1.25f * land;
            r.right(-0.35f * land, 0f, out);
            r.left(-0.35f * land, 0f, out);
            r.rightLeg(0.75f * air, 0.05f);
            r.leftLeg(0f, 0.04f);
        }
    },
    SIX_SEVEN("67", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Both palms up, weighing one against the other.
            float s = sin(t * 6.5f), in = ease(t / 0.25f);
            r.right((-1.15f - 0.42f * s) * in, 0.12f * in, 0.1f);
            r.left((-1.15f + 0.42f * s) * in, -0.12f * in, 0.1f);
            r.tilt = 0.07f * s;
            r.shoulders = 0.3f + 0.3f * Math.abs(s);
            r.headZ = -0.14f * s;
            r.headX = -0.06f;
            r.up = 0.5f * Math.abs(s);
            r.legs(0f, 0f, 0.07f);
        }
    },
    DAB("Dab", 2f, false) {
        @Override void pose(Rig r, float t) {
            float d = snap(t / 0.25f);
            r.lean = 0.16f * d;
            r.tilt = 0.12f * d;
            r.headX = 0.5f * d;
            r.headY = 0.55f * d;
            r.right(-1.95f * d, -0.75f * d, 0.1f);
            r.left(0f, 0f, 2.05f * d);
            r.rightLeg(0f, 0.2f * d);
            r.leftLeg(0f, 0.1f * d);
        }
    },
    FLOSS("Floss", 0f, true) {
        @Override void pose(Rig r, float t) {
            // The arms swing past the hips, one side in front and the next behind.
            float p = t * 9f, s = sin(p), front = sin(p / 2f + 0.8f);
            r.side = -1.7f * s;
            r.tilt = 0.12f * s;
            r.right(-0.45f * front, 0f, 0.8f * s);
            r.left(-0.45f * front, 0f, -0.8f * s);
            r.headZ = -0.1f * s;
            r.rightLeg(0f, 0.12f - 0.1f * s);
            r.leftLeg(0f, 0.12f + 0.1f * s);
        }
    },
    GRIDDY("Griddy", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Heel taps with swinging arms, then the hands make glasses.
            float p = t * 8f, s = sin(p), part = t % 4f, eyes = ease((part - 2.4f) / 0.25f) * (1f - ease((part - 3.7f) / 0.25f)), a = 1f - eyes;
            r.up = 1.6f * Math.abs(s);
            r.lean = 0.14f + 0.05f * s;
            r.turn = 0.12f * sin(p / 2f);
            r.headX = 0.08f * s;
            float arms = 0.1f + 0.8f * sin(p / 2f);
            r.right(arms * a - 2.0f * eyes, -0.5f * eyes, 0.12f);
            r.left(arms * a - 2.0f * eyes, 0.5f * eyes, 0.12f);
            r.rightLeg(-0.55f * Math.max(0f, s), 0.05f);
            r.leftLeg(-0.55f * Math.max(0f, -s), 0.05f);
        }
    },
    ROBOT("Roboter", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Snaps from pose to pose and holds each for a moment.
            float beat = t * 1.9f, step = (float) Math.floor(beat), k = ease((beat - step) / 0.3f);
            float a = lerp(robot(step - 1f), robot(step), k), b = lerp(robot(step + 1f), robot(step + 2f), k);
            r.turn = 0.4f * a;
            r.headY = -0.7f * a;
            r.tilt = 0.06f * b;
            r.right(-0.8f - 0.8f * a, 0f, 0.15f);
            r.left(-0.8f + 0.8f * a, 0f, 0.15f + 0.6f * Math.max(0f, b));
            r.legs(-0.2f * Math.max(0f, a), -0.2f * Math.max(0f, -a), 0.06f);
        }
    },
    DISCO("Disco", 0f, true) {
        @Override void pose(Rig r, float t) {
            float p = t * 6f, up = ease(0.5f + 0.9f * sin(p / 2f)), bounce = Math.abs(sin(p / 2f));
            r.side = 1.6f * (1f - 2f * up);
            r.up = 0.7f * bounce;
            r.turn = 0.3f * (1f - 2f * up);
            r.tilt = 0.12f * (2f * up - 1f);
            r.headX = 0.2f - 0.45f * up;
            r.headY = 0.3f - 0.6f * up;
            r.right(-0.35f, -0.65f * (1f - up), 2.4f * up + 0.1f);
            r.left(0.2f, 0.4f, 0.55f);
            r.rightLeg(0f, 0.08f + 0.16f * up);
            r.leftLeg(0f, 0.08f + 0.16f * (1f - up));
        }
    },
    GUITAR("Luftgitarre", 0f, true) {
        @Override void pose(Rig r, float t) {
            float strum = sin(t * 15f), sway = sin(t * 3.4f), nod = Math.abs(sin(t * 7.5f));
            r.lean = -0.16f + 0.1f * sway;
            r.turn = 0.25f;
            r.tilt = -0.1f;
            r.headX = 0.35f * nod;
            r.right(-0.6f + 0.22f * strum, -0.55f, 0.15f);
            r.left(-1.15f + 0.08f * sway, -0.35f + 0.15f * sway, 0.35f);
            r.rightLeg(0.2f, 0.12f);
            r.leftLeg(-0.32f - 0.12f * nod, 0.14f);
        }
    },
    HEADBANG("Headbang", 0f, true) {
        @Override void pose(Rig r, float t) {
            float b = sin(t * 11f);
            r.lean = 0.3f + 0.16f * b;
            r.headX = 0.25f + 0.65f * b;
            r.right(-2.5f + 0.2f * b, 0f, 0.35f);
            r.left(-2.5f + 0.2f * b, 0f, 0.35f);
            r.legs(-0.15f, 0.2f, 0.16f);
        }
    },
    JACKS("Hampelmann", 0f, true) {
        @Override void pose(Rig r, float t) {
            float o = 0.5f - 0.5f * (float) Math.cos(t * 9f);
            r.up = 2.4f * Math.abs(sin(t * 9f));
            r.right(-0.05f, 0f, 0.1f + 2.75f * o);
            r.left(-0.05f, 0f, 0.1f + 2.75f * o);
            r.legs(0f, 0f, 0.42f * o);
        }
    },
    PUSHUPS("Liegestütze", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Lies on hands and toes; the arms fold by turning out as it goes down.
            float in = ease(t / 0.4f), down = in * (0.5f - 0.5f * (float) Math.cos(Math.max(0f, t - 0.4f) * 4.2f));
            r.air = true;
            r.up = -6.5f * in - 3f * down;
            r.lean = 1.1f * in + 0.3f * down;
            r.headX = -0.45f * in;
            r.right(-r.lean, 0f, 1.14f * down);
            r.left(-r.lean, 0f, 1.14f * down);
            r.legs(1.09f * in + 0.27f * down, 1.09f * in + 0.27f * down, 0.03f);
        }
    },
    SLEEP("Schlafen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // On the back, hands behind the head, breathing.
            float in = ease(t / 0.6f), breath = sin(t * 1.5f);
            r.air = true;
            r.up = -10f * in + 0.25f * breath * in;
            r.lean = -1.32f * in;
            r.headX = -0.75f * in + 0.03f * breath;
            r.right(-2.75f * in, 0f, 0.55f * in);
            r.left(-2.75f * in, 0f, 0.55f * in);
            r.legs(-1.5f * in, -1.5f * in, 0.08f);
        }
    },
    CRY("Weinen", 3.6f, false) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.4f), sob = Math.max(0f, sin(t * 9f)) * in;
            r.lean = 0.26f * in + 0.05f * sob;
            r.headX = 0.42f * in + 0.08f * sob;
            r.headZ = 0.06f * sin(t * 2.2f) * in;
            r.shoulders = 0.9f * sob;
            r.right(-2.05f * in, -0.5f * in, 0.05f);
            r.left(-2.05f * in, 0.5f * in, 0.05f);
            r.legs(0f, 0f, 0.03f);
        }
    },
    CHICKEN("Huhn", 0f, true) {
        @Override void pose(Rig r, float t) {
            float flap = Math.abs(sin(t * 10f)), peck = Math.max(0f, sin(t * 5f)), walk = sin(t * 10f);
            r.lean = 0.35f + 0.12f * peck;
            r.headX = -0.35f + 0.5f * peck;
            r.up = 0.8f * flap;
            r.turn = 0.12f * walk;
            r.right(0.65f, 0f, 0.35f + 0.75f * flap);
            r.left(0.65f, 0f, 0.35f + 0.75f * flap);
            r.legs(-0.35f * Math.max(0f, walk), -0.35f * Math.max(0f, -walk), 0.08f);
        }
    },
    BACKFLIP("Rückwärtssalto", 1.8f, false) {
        @Override void pose(Rig r, float t) {
            // Bends, jumps, goes over backwards in one piece and lands with the arms up.
            float wind = ease(t / 0.3f) * (1f - ease((t - 0.3f) / 0.12f)), go = ease((t - 0.35f) / 0.7f), land = ease((t - 1.05f) / 0.2f);
            float over = -2f * PI * go % (2f * PI), arc = sin(PI * go);
            r.air = true;
            r.up = 15f * arc;
            r.lean = over + 0.3f * wind;
            r.headX = 0.6f * over;
            float arms = 2.7f * Math.max(arc, land * 0.95f);
            r.right(0.7f * wind, 0f, arms + 0.1f);
            r.left(0.7f * wind, 0f, arms + 0.1f);
            r.legs(over - 0.7f * arc, over - 0.7f * arc, 0.05f);
        }
    },
    HANDSTAND("Handstand", 0f, true) {
        @Override void pose(Rig r, float t) {
            float up = ease(t / 0.7f), wob = sin(t * 2.3f) * up;
            r.air = true;
            r.up = 8.5f * up;
            r.lean = (PI + 0.04f * wob) * up;
            r.headX = 0.45f * PI * up;
            r.right(-PI * up, 0f, 0.12f);
            r.left(-PI * up, 0f, 0.12f);
            r.legs((PI + 0.25f + 0.15f * wob) * up, (PI - 0.25f - 0.15f * wob) * up, 0.08f);
        }
    },
    HEART("Herz", 2.8f, false) {
        @Override void pose(Rig r, float t) {
            float in = snap(t / 0.4f), beat = Math.abs(sin(t * 5f));
            r.right(-0.05f, 0f, 2.72f * in);
            r.left(-0.05f, 0f, 2.72f * in);
            r.shoulders = 0.6f * in;
            r.headZ = 0.16f * sin(t * 2.5f) * in;
            r.side = 0.8f * sin(t * 2.5f) * in;
            r.up = 0.5f * beat;
            r.legs(0f, 0f, 0.04f);
        }
    },
    BOXING("Boxen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Guard up, light on the feet; left, right, pause.
            float p = t * 1.5f % 1f, l = jab(p / 0.22f), h = jab((p - 0.25f) / 0.28f);
            r.up = 0.9f * Math.abs(sin(t * 7f));
            r.lean = 0.12f + 0.08f * h;
            r.turn = -0.3f * l + 0.5f * h;
            r.headY = -r.turn;
            r.headX = 0.1f;
            r.right(-1.95f + 0.45f * h, -0.35f + 0.1f * h, 0.1f);
            r.left(-1.95f + 0.45f * l, 0.35f - 0.1f * l, 0.1f);
            r.legs(0.28f, -0.28f, 0.08f);
        }
    },
    KICK("Karate", 2f, false) {
        @Override void pose(Rig r, float t) {
            float guard = ease(t / 0.3f), kick = snap((t - 0.5f) / 0.2f) * (1f - ease((t - 1.0f) / 0.3f));
            r.lean = 0.08f * guard - 0.5f * kick;
            r.headX = 0.35f * kick;
            r.right(-1.7f * guard + 1.2f * kick, -0.3f * guard, 0.1f + 0.5f * kick);
            r.left(-1.3f * guard, 0.4f * guard, 0.1f + 0.4f * kick);
            r.rightLeg(0.25f * guard - 1.95f * kick, 0.04f);
            r.leftLeg(-0.15f * guard + 0.2f * kick, 0.04f);
        }
    },
    ZOMBIE("Zombie", 0f, true) {
        @Override void pose(Rig r, float t) {
            float s = sin(t * 2.6f), jerk = sin(t * 7.3f) * 0.05f;
            r.lean = 0.14f;
            r.tilt = 0.12f * s;
            r.side = 0.8f * s;
            r.headZ = 0.35f + 0.08f * s;
            r.headX = -0.1f + jerk;
            r.right(-1.55f + 0.12f * s + jerk, -0.05f, 0.05f);
            r.left(-1.3f - 0.12f * s, 0.05f, 0.05f);
            r.legs(-0.22f * Math.max(0f, s), -0.22f * Math.max(0f, -s), 0.05f);
        }
    },
    PENGUIN("Pinguin", 0f, true) {
        @Override void pose(Rig r, float t) {
            float s = sin(t * 6f);
            r.tilt = 0.2f * s;
            r.side = 1.1f * s;
            r.headZ = -0.12f * s;
            r.right(0.1f, 0f, 0.55f + 0.12f * s);
            r.left(0.1f, 0f, 0.55f - 0.12f * s);
            r.rightLeg(0f, 0.06f + 0.22f * Math.max(0f, s));
            r.leftLeg(0f, 0.06f + 0.22f * Math.max(0f, -s));
        }
    },
    HELICOPTER("Hubschrauber", 0f, true) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.8f), speed = Math.min(t, 2f);
            r.spin = (3f * speed * speed + 12f * Math.max(0f, t - 2f)) % (2f * PI);
            r.up = 1.2f * in + 0.8f * sin(t * 4f) * in;
            r.lean = 0.05f * in;
            r.headX = -0.2f * in;
            r.right(0f, 0f, 1.57f * in);
            r.left(0f, 0f, 1.57f * in);
            r.legs(0.12f * in, -0.12f * in, 0.03f);
        }
    },
    T_POSE("T-Pose", 0f, true) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.3f);
            r.up = 0.6f * in + 0.4f * sin(t * 1.6f) * in;
            r.headX = -0.1f * in;
            r.right(0f, 0f, 1.57f * in);
            r.left(0f, 0f, 1.57f * in);
        }
    },
    FLEX("Muskeln", 3.6f, false) {
        @Override void pose(Rig r, float t) {
            float l = ease(t / 0.3f) * (1f - ease((t - 1.1f) / 0.3f)), h = ease((t - 1.1f) / 0.3f) * (1f - ease((t - 2.2f) / 0.3f)), both = ease((t - 2.2f) / 0.3f);
            float pump = 0.12f * sin(t * 12f);
            r.turn = -0.4f * l + 0.4f * h;
            r.headY = 0.6f * l - 0.6f * h;
            r.lean = -0.1f * both;
            r.shoulders = 0.6f * (both + 0.4f);
            r.right(-0.2f, 0f, 0.35f + (1.75f + pump) * Math.max(h, both));
            r.left(-0.2f, 0f, 0.35f + (1.75f + pump) * Math.max(l, both));
            r.legs(0f, 0f, 0.14f);
        }
    },
    NINJA("Ninja-Lauf", 0f, true) {
        @Override void pose(Rig r, float t) {
            float s = sin(t * 14f);
            r.lean = 0.55f;
            r.headX = -0.45f;
            r.up = 1.2f * Math.abs(s);
            r.turn = 0.06f * s;
            r.right(0.95f + 0.05f * s, 0f, 0.22f);
            r.left(0.95f - 0.05f * s, 0f, 0.22f);
            r.legs(0.95f * s, -0.95f * s, 0.02f);
        }
    },
    SUPERHERO("Superheld", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Hangs in the air face down, one fist ahead.
            float in = ease(t / 0.6f), wob = sin(t * 2.2f) * in;
            r.air = true;
            r.up = 4f * in + 0.8f * wob;
            r.lean = 1.35f * in + 0.04f * wob;
            r.tilt = 0.06f * wob;
            r.headX = -0.95f * in;
            r.right(-2.95f * in, 0f, 0.05f);
            r.left(0.1f * in, 0f, 0.12f);
            r.legs(1.4f * in + 0.05f * wob, 1.4f * in - 0.05f * wob, 0.04f);
        }
    },
    SWIM("Schwimmen", 0f, true) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.5f), a = t * 5f % (2f * PI), kick = sin(t * 15f);
            r.air = true;
            r.up = 1f * in + 0.4f * sin(t * 5f) * in;
            r.lean = 1.4f * in;
            r.turn = 0.12f * sin(a) * in;
            r.headX = -0.55f * in;
            r.headY = 0.35f * sin(a) * in;
            r.right(-a * in, 0f, 0.15f);
            r.left((-a - PI) % (2f * PI) * in, 0f, 0.15f);
            r.legs((1.45f + 0.25f * kick) * in, (1.45f - 0.25f * kick) * in, 0.04f);
        }
    },
    MEDITATE("Meditieren", 0f, true) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.8f), breath = sin(t * 1.4f) * in;
            r.air = true;
            r.up = -4f * in + 1.2f * breath;
            r.headX = 0.12f * in;
            r.right(-0.75f * in, 0.2f * in, 0.35f * in);
            r.left(-0.75f * in, -0.2f * in, 0.35f * in);
            r.legs(-1.4f * in, -1.4f * in, 0.5f * in);
        }
    },
    MOONWALK("Moonwalk", 0f, true) {
        @Override void pose(Rig r, float t) {
            float s = sin(t * 5f), tip = Math.max(0f, sin(t * 2.5f - 1.2f));
            r.side = 0.5f * s;
            r.lean = 0.1f;
            r.headX = 0.3f - 0.1f * s;
            r.headY = 0.25f;
            r.turn = 0.15f * s;
            r.right(0.55f * s - 1.9f * tip * (1f - Math.abs(s) * 0.2f), -0.5f * tip, 0.08f);
            r.left(-0.55f * s, 0f, 0.08f);
            r.legs(0.5f * s, -0.5f * s, 0.03f);
        }
    },
    CARTWHEEL("Radschlag", 1.9f, false) {
        @Override void pose(Rig r, float t) {
            float wind = ease(t / 0.3f), go = ease((t - 0.35f) / 0.95f), land = ease((t - 1.45f) / 0.25f);
            float over = 2f * PI * go % (2f * PI);
            r.air = true;
            r.up = 9f * sin(PI * go) * sin(PI * go);
            r.tilt = over;
            r.headZ = 0.6f * over;
            float arms = 2.6f * wind * (1f - land);
            r.right(0f, 0f, arms + 0.1f);
            r.left(0f, 0f, arms + 0.1f);
            float open = 0.55f * sin(PI * go);
            r.rightLeg(0f, over + open);
            r.leftLeg(0f, -over + open);
        }
    },
    PLANE("Flugzeug", 0f, true) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.4f), bank = sin(t * 1.8f) * in;
            r.tilt = 0.32f * bank;
            r.lean = 0.35f * in;
            r.headX = -0.3f * in;
            r.headZ = -0.15f * bank;
            r.side = 1.5f * bank;
            r.right(0.25f * in, 0f, 1.5f * in);
            r.left(0.25f * in, 0f, 1.5f * in);
            float run = sin(t * 11f) * in;
            r.legs(0.35f * run, -0.35f * run, 0.05f);
        }
    },
    CONDUCTOR("Dirigieren", 0f, true) {
        @Override void pose(Rig r, float t) {
            float p = t * 4.4f, a = sin(p), b = sin(p * 2f);
            r.turn = 0.12f * a;
            r.headX = 0.1f * b;
            r.headY = 0.2f * a;
            r.right(-1.45f - 0.45f * b, 0.1f, 0.2f + 0.4f * Math.max(-0.4f, a));
            r.left(-1.45f + 0.45f * b, -0.1f, 0.2f + 0.4f * Math.max(-0.4f, a));
            r.legs(0f, 0f, 0.05f);
        }
    },
    DRUMS("Schlagzeug", 0f, true) {
        @Override void pose(Rig r, float t) {
            float s = sin(t * 13f), cym = Math.max(0f, sin(t * 3.25f));
            r.lean = 0.2f;
            r.headX = 0.12f + 0.2f * Math.abs(s);
            r.turn = 0.2f * sin(t * 3.25f);
            r.right(-1.15f - 0.4f * s, -0.15f, 0.15f + 0.45f * cym);
            r.left(-1.15f + 0.4f * s, 0.15f, 0.15f);
            r.rightLeg(-0.3f * Math.max(0f, sin(t * 6.5f)), 0.16f);
            r.leftLeg(0f, 0.16f);
        }
    },
    SNEEZE("Niesen", 2.6f, false) {
        @Override void pose(Rig r, float t) {
            float back = ease(t / 0.9f) * (1f - ease((t - 1.1f) / 0.1f)), go = snap((t - 1.1f) / 0.14f) * (1f - ease((t - 1.6f) / 0.6f));
            r.lean = -0.24f * back + 0.75f * go;
            r.headX = -0.45f * back + 0.4f * go;
            r.shoulders = 0.8f * back;
            r.right(-0.5f * back - 1.7f * go, -0.55f * go, 0.2f);
            r.left(-0.2f * back + 0.6f * go, 0f, 0.2f);
            r.rightLeg(0.2f * go, 0.05f);
            r.leftLeg(-0.2f * go, 0.05f);
        }
    },
    SHIVER("Frieren", 0f, true) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.3f), z = sin(t * 38f), slow = sin(t * 2f);
            r.lean = 0.18f * in;
            r.side = 0.18f * z;
            r.shoulders = 0.9f * in;
            r.headX = 0.15f * in;
            r.headY = 0.05f * z + 0.15f * slow;
            r.right(-1.05f * in, -0.75f * in, 0.05f + 0.02f * z);
            r.left(-1.2f * in, 0.75f * in, 0.05f - 0.02f * z);
            r.legs(0.03f * z, -0.03f * z, -0.02f);
        }
    },
    RAGE("Ausrasten", 0f, true) {
        @Override void pose(Rig r, float t) {
            float s = sin(t * 12f);
            r.lean = 0.24f + 0.06f * s;
            r.headX = -0.1f;
            r.headY = 0.35f * sin(t * 9f);
            r.up = 0.7f * Math.abs(s);
            r.right(-1.5f - 0.75f * s, 0f, 0.3f);
            r.left(-1.5f + 0.75f * s, 0f, 0.3f);
            r.legs(-0.55f * Math.max(0f, s), -0.55f * Math.max(0f, -s), 0.08f);
        }
    },
    KISS("Luftkuss", 2.4f, false) {
        @Override void pose(Rig r, float t) {
            float mouth = ease(t / 0.4f) * (1f - ease((t - 0.9f) / 0.35f)), out = ease((t - 0.9f) / 0.35f);
            r.lean = 0.05f * mouth + 0.12f * out;
            r.headX = 0.12f * mouth - 0.12f * out;
            r.headZ = 0.16f * out;
            r.right(-2.05f * mouth - 1.45f * out, -0.6f * mouth + 0.35f * out, 0.1f);
            r.left(0.35f, 0.35f, 0.1f);
            r.rightLeg(0f, 0.03f);
            r.leftLeg(0.35f * out, 0.03f);
        }
    },
    BEG("Bitte bitte", 0f, true) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.35f), s = sin(t * 8f);
            r.lean = 0.2f * in + 0.05f * s;
            r.headX = -0.28f * in;
            r.headZ = 0.14f * sin(t * 2f) * in;
            r.up = 0.3f * Math.abs(s);
            r.right((-1.4f + 0.12f * s) * in, -0.42f * in, 0f);
            r.left((-1.4f + 0.12f * s) * in, 0.42f * in, 0f);
            r.legs(0f, 0f, 0.02f);
        }
    },
    NOPE("Nein", 2.4f, false) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.25f), s = sin(t * 9f);
            r.headY = 0.5f * s * in;
            r.lean = -0.06f * in;
            r.right(-1.45f * in, (-0.1f - 0.4f * s) * in, 0.05f);
            r.left(-1.45f * in, (0.1f + 0.4f * s) * in, 0.05f);
            r.legs(0f, 0f, 0.06f);
        }
    },
    NOD("Nicken", 2f, false) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.2f), s = sin(t * 9.5f);
            r.headX = (0.12f + 0.32f * s) * in;
            r.lean = 0.05f * in + 0.03f * s;
            r.right(-1.35f * in, 0.1f * in, 0.05f);
            r.left(0.3f * in, 0.3f * in, 0.1f);
            r.legs(0f, 0f, 0.04f);
        }
    },
    WINDMILL("Windmühle", 0f, true) {
        @Override void pose(Rig r, float t) {
            float a = t * 8f % (2f * PI);
            r.lean = 0.06f * sin(a);
            r.up = 0.4f + 0.4f * sin(a);
            r.right(-a, 0f, 0.12f);
            r.left((-a - PI) % (2f * PI), 0f, 0.12f);
            r.legs(0f, 0f, 0.1f);
        }
    },
    ARCHER("Bogenschütze", 2.6f, false) {
        @Override void pose(Rig r, float t) {
            float aim = ease(t / 0.4f), pull = ease((t - 0.45f) / 0.8f) * (1f - ease((t - 1.6f) / 0.08f)), loose = ease((t - 1.6f) / 0.1f);
            r.turn = -0.9f * aim;
            r.headY = 0.85f * aim;
            r.lean = -0.06f * pull;
            r.left(-1.55f * aim, 0.85f * aim, 0.05f);
            r.right(-1.5f * aim, (0.55f - 0.6f * pull + 0.5f * loose) * aim, 0.1f + 0.35f * loose);
            r.rightLeg(0.22f * aim, 0.12f);
            r.leftLeg(-0.22f * aim, 0.12f);
        }
    },
    GOLF("Golf", 2.8f, false) {
        @Override void pose(Rig r, float t) {
            float set = ease(t / 0.4f), wind = ease((t - 0.5f) / 0.7f) * (1f - ease((t - 1.3f) / 0.16f)), hit = ease((t - 1.3f) / 0.24f);
            r.lean = 0.3f * set - 0.25f * hit;
            r.turn = -0.75f * wind + 0.9f * hit;
            r.headY = 0.75f * wind - 0.55f * hit;
            r.headX = 0.25f * set - 0.4f * hit;
            float arms = -0.75f * set - 0.9f * wind - 1.4f * hit;
            r.right(arms, -0.3f, 0f);
            r.left(arms, 0.3f, 0f);
            r.rightLeg(0.25f * hit, 0.16f);
            r.leftLeg(0f, 0.16f);
        }
    },
    HOOPS("Korbwurf", 2.2f, false) {
        @Override void pose(Rig r, float t) {
            float dip = ease(t / 0.45f) * (1f - ease((t - 0.45f) / 0.2f)), shot = ease((t - 0.45f) / 0.25f), fall = ease((t - 1.0f) / 0.3f);
            r.lean = 0.25f * dip - 0.06f * shot;
            r.up = 6f * sin(PI * Math.max(0f, Math.min(1f, (t - 0.5f) / 0.65f)));
            r.headX = 0.1f * dip - 0.3f * shot;
            r.right(-0.9f * dip - (2.6f - 0.7f * fall) * shot, -0.15f, 0.05f);
            r.left(-0.9f * dip - (2.4f - 2.1f * fall) * shot, 0.15f, 0.05f);
            r.legs(0.25f * shot * (1f - fall), 0.1f * shot * (1f - fall), 0.06f);
        }
    },
    HULA("Hula-Hoop", 0f, true) {
        @Override void pose(Rig r, float t) {
            float p = t * 7f;
            r.side = 1.5f * sin(p);
            r.tilt = -0.14f * sin(p);
            r.lean = 0.12f * (float) Math.cos(p);
            r.headZ = 0.1f * sin(p);
            r.right(-0.1f, 0f, 1.35f);
            r.left(-0.1f, 0f, 1.35f);
            r.rightLeg(0f, 0.12f + 0.06f * sin(p));
            r.leftLeg(0f, 0.12f - 0.06f * sin(p));
        }
    },
    SNOW_ANGEL("Schneeengel", 0f, true) {
        @Override void pose(Rig r, float t) {
            float in = ease(t / 0.6f), o = 0.5f - 0.5f * (float) Math.cos(Math.max(0f, t - 0.5f) * 3.5f);
            r.air = true;
            r.up = -8.2f * in;
            r.lean = -1.5f * in;
            r.headX = -0.9f * in;
            r.right(0f, (0.2f + 2f * o) * in, 0f);
            r.left(0f, (-0.2f - 2f * o) * in, 0f);
            r.legs(-1.5f * in, -1.5f * in, 0.05f);
        }
    },
    LASSO("Cowboy", 0f, true) {
        @Override void pose(Rig r, float t) {
            float p = t * 8f, s = sin(t * 8f);
            r.up = 0.9f * Math.abs(sin(t * 4f));
            r.lean = 0.1f;
            r.turn = 0.12f * sin(t * 4f);
            r.headX = -0.1f;
            r.right(-2.8f + 0.28f * s, 0f, 0.2f + 0.28f * (float) Math.cos(p));
            r.left(-0.85f + 0.12f * s, 0.35f, 0.05f);
            r.legs(-0.15f, -0.15f, 0.3f);
        }
    },
    MONKEY("Affe", 0f, true) {
        @Override void pose(Rig r, float t) {
            float s = sin(t * 7f);
            r.lean = 0.42f;
            r.headX = -0.35f;
            r.headZ = 0.18f * s;
            r.tilt = 0.12f * s;
            r.up = 0.9f * Math.abs(s);
            r.right(-0.42f, 0f, 0.35f + 1.9f * Math.max(0f, s));
            r.left(-0.42f, 0f, 0.35f + 1.9f * Math.max(0f, -s));
            r.legs(0f, 0f, 0.28f);
        }
    },
    SURF("Surfen", 0f, true) {
        @Override void pose(Rig r, float t) {
            float s = sin(t * 2.4f), q = sin(t * 5.1f);
            r.turn = 0.75f;
            r.headY = -0.65f;
            r.lean = 0.2f + 0.1f * s;
            r.tilt = 0.14f * s;
            r.side = 1f * s;
            r.right(-0.15f, 0f, 1.35f + 0.25f * q);
            r.left(-0.15f, 0f, 1.35f - 0.25f * q);
            r.legs(0.12f, -0.12f, 0.42f);
        }
    },
    FAINT("Umfallen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Hand to the brow, sways, and falls over backwards; stays down.
            float brow = ease(t / 0.4f), k = Math.max(0f, Math.min(1f, (t - 1.1f) / 0.6f)), fall = k * k;
            float bump = t > 1.7f ? Math.abs(sin((t - 1.7f) * 12f)) * Math.max(0f, 1f - (t - 1.7f) * 2.5f) : 0f;
            r.air = true;
            r.up = -8.2f * fall + 1.2f * bump;
            r.side = 0.8f * sin(t * 4f) * brow * (1f - fall);
            r.lean = -0.12f * brow * (1f - fall) - 1.5f * fall;
            r.headX = -0.25f * brow * (1f - fall) - 0.9f * fall;
            r.right(-2.2f * brow * (1f - fall), -0.55f * brow * (1f - fall) + 1.4f * fall, 0.1f);
            r.left(0f, -1.1f * fall, 0.15f);
            r.legs(-1.5f * fall, -1.5f * fall, 0.05f + 0.15f * fall);
        }
    },
    SCUBA("Scuba", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Holds its nose, waves and wiggles all the way under, then pops back up.
            float in = ease(t / 0.3f), part = t % 4f;
            float under = ease((part - 0.9f) / 1.7f) * (1f - snap((part - 3.1f) / 0.4f));
            float wiggle = sin(t * 12f), sway = sin(t * 6f);
            float knee = 0.95f * under, apart = 0.06f + 0.3f * under;
            r.air = true;
            r.up = -12f * (1f - (float) (Math.cos(knee) * Math.cos(apart)));
            r.side = (1.1f + 0.5f * under) * wiggle;
            r.turn = 0.22f * sway;
            r.tilt = -0.09f * wiggle;
            r.lean = 0.06f + 0.2f * under;
            r.headZ = 0.16f * sway * in;
            r.headX = -0.16f * in - 0.12f * under;
            r.right(-2.05f * in, -0.66f * in, 0.06f);
            r.left((-0.25f - 0.2f * sway) * in, 0f, (2.55f + 0.35f * wiggle) * in);
            r.legs(-knee, -knee, apart);
        }
    },
    ORANGE("Orange", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Arms swing across the body while the knees go in and out.
            float p = t * 7.5f, s = sin(p), c = sin(p + PI / 2f), hop = Math.abs(sin(p));
            float in = ease(t / 0.25f);
            r.up = 1.1f * hop;
            r.side = 1.4f * s;
            r.turn = 0.3f * c;
            r.tilt = -0.14f * s;
            r.lean = 0.1f + 0.06f * hop;
            r.headZ = 0.2f * sin(p - 0.7f);
            r.headX = -0.06f * hop;
            r.right((-0.8f - 0.6f * c) * in, -0.55f * s * in, (0.45f + 0.75f * s) * in);
            r.left((-0.8f + 0.6f * c) * in, -0.55f * s * in, (0.45f - 0.75f * s) * in);
            r.rightLeg(-0.45f * Math.max(0f, c), 0.08f + 0.22f * Math.max(0f, -s));
            r.leftLeg(-0.45f * Math.max(0f, -c), 0.08f + 0.22f * Math.max(0f, s));
        }
    },
    RIDER("Reiter", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Rides an invisible horse; every second bar the lasso comes out.
            float p = t * 8.4f, hop = Math.abs(sin(p)), foot = sin(p / 2f), in = ease(t / 0.3f);
            float lasso = ease((t % 6f - 3f) / 0.35f) * (1f - ease((t % 6f - 5.5f) / 0.35f)), reins = 1f - lasso;
            r.up = 1.7f * hop;
            r.lean = 0.1f + 0.08f * hop;
            r.side = 0.9f * foot;
            r.headX = 0.08f - 0.16f * hop;
            r.headY = -0.2f * lasso;
            r.right((-1.35f - 0.2f * hop) * reins * in - 2.9f * lasso + 0.35f * sin(t * 13f) * lasso,
                    -0.42f * reins, 0.35f * sin(t * 13f + PI / 2f) * lasso + 0.1f);
            r.left((-1.35f - 0.2f * hop) * in, 0.42f * in, 0.05f);
            r.rightLeg(-0.75f * Math.max(0f, foot), 0.3f);
            r.leftLeg(-0.75f * Math.max(0f, -foot), 0.3f);
        }
    },
    SPRINKLER("Rasensprenger", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Ticks round in little jerks, then runs back in one go.
            float part = t % 3.2f, steps = Math.min(8f, (float) Math.floor(part * 4f) + ease((part * 4f % 1f) * 2.2f));
            float back = ease((part - 2.2f) / 0.9f), turn = 0.95f - 0.24f * steps * (1f - back) - 1.92f * 0.99f * back * (part > 2.2f ? 1f : 0f);
            float dip = Math.abs(sin(t * 12.6f)), in = ease(t / 0.3f);
            r.turn = Math.max(-1f, Math.min(1f, turn));
            r.up = 0.7f * dip;
            r.headY = -0.35f * r.turn;
            r.lean = 0.06f;
            r.right(-1.55f * in, -0.1f * in, (0.1f + 0.05f * dip) * in);
            r.left(-2.6f * in, 0.9f * in, 0.45f * in);
            r.legs(-0.18f * dip, 0f, 0.16f);
        }
    },
    SHUFFLE("Shuffle", 0f, true) {
        @Override void pose(Rig r, float t) {
            // The running man: one knee up while the other foot slides back, arms pumping.
            float p = t * 9.5f, s = sin(p), c = sin(p + PI / 2f), in = ease(t / 0.25f);
            float spin = ease((t % 5f - 4f) / 0.8f);
            r.spin = 2f * PI * spin % (2f * PI);
            r.up = 1.3f * Math.abs(c);
            r.lean = 0.16f;
            r.headX = -0.08f + 0.08f * Math.abs(s);
            r.shoulders = 0.4f * Math.abs(s);
            r.right((-0.9f - 0.75f * s) * in, -0.2f * in, 0.18f);
            r.left((-0.9f + 0.75f * s) * in, 0.2f * in, 0.18f);
            r.rightLeg(s > 0f ? -1.05f * s : -0.55f * s, 0.04f);
            r.leftLeg(s < 0f ? 1.05f * s : 0.55f * s, 0.04f);
        }
    },
    LOSER("Take the L", 0f, true) {
        @Override void pose(Rig r, float t) {
            // An L at the forehead, hopping from leg to leg and kicking out.
            float p = t * 7f, s = sin(p), hop = Math.abs(s), in = ease(t / 0.3f);
            r.up = 2.2f * hop;
            r.side = 1.2f * sin(p / 2f);
            r.tilt = 0.12f * sin(p / 2f);
            r.turn = 0.2f * sin(p / 2f - 0.5f);
            r.headZ = -0.14f * sin(p / 2f);
            r.headX = -0.1f;
            r.right(-2.3f * in, -0.5f * in, 0.08f);
            r.left(-0.3f * s * in, 0f, (0.75f + 0.3f * hop) * in);
            r.rightLeg(s > 0f ? -0.25f * s : 0f, s > 0f ? 0.85f * s : 0.05f);
            r.leftLeg(s < 0f ? 0.25f * s : 0f, s < 0f ? -0.85f * s : 0.05f);
        }
    },
    MACARENA("Macarena", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Out, out, shoulder, shoulder, head, head, hip, hip; then the hips circle and a quarter jump follows.
            float b = t * 2.5f % 12f, end = 1f - ease(b - 11f), hips = ease(b - 8f) * end, s = sin(t * 7.8f);
            float ra = lerp(lerp(lerp(-1.55f * ease(b), -1.7f, ease(b - 2f)), -2.65f, ease(b - 4f)), 0.2f, ease(b - 6f));
            float la = lerp(lerp(lerp(-1.55f * ease(b - 1f), -1.7f, ease(b - 3f)), -2.65f, ease(b - 5f)), 0.2f, ease(b - 7f));
            float ry = lerp(lerp(-0.95f * ease(b - 2f), -0.5f, ease(b - 4f)), 0f, ease(b - 6f));
            float ly = lerp(lerp(0.95f * ease(b - 3f), 0.5f, ease(b - 5f)), 0f, ease(b - 7f));
            r.up = 0.5f * Math.abs(s) + 2.6f * jab(b - 11f);
            r.side = 0.5f * s + 1.3f * s * hips;
            r.tilt = 0.12f * s * hips;
            r.turn = 0.2f * sin(t * 7.8f + 1.2f) * hips;
            r.headZ = 0.08f * s;
            r.right(ra * end, ry * end, 0.05f + 0.55f * ease(b - 6f) * end);
            r.left(la * end, ly * end, 0.05f + 0.55f * ease(b - 7f) * end);
            r.legs(0f, 0f, 0.1f);
        }
    },
    BREAKDANCE("Breakdance", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Drops onto the back and spins there, legs scissoring in the air.
            float in = ease(t / 0.45f), p = t * 9f, s = sin(p), c = sin(p + PI / 2f);
            r.air = true;
            r.up = -9.2f * in;
            r.lean = -1.42f * in;
            r.spin = 7.5f * Math.max(0f, t - 0.25f) % (2f * PI);
            r.headX = 0.35f * in;
            r.right(-0.35f * in, 0f, 1.25f * in);
            r.left(-0.35f * in, 0f, 1.25f * in);
            r.rightLeg((-2f + 0.45f * s) * in, (0.35f + 0.4f * c) * in);
            r.leftLeg((-2f - 0.45f * s) * in, (0.35f - 0.4f * c) * in);
        }
    },
    TWIST("Twist", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Hips one way, shoulders the other, slowly down to the knees and up again.
            float s = sin(t * 9f), low = 0.5f - 0.5f * sin(t * 1.3f + PI / 2f), in = ease(t / 0.3f);
            r.turn = 0.5f * s;
            r.side = 0.7f * s;
            r.headY = -0.35f * s;
            r.headX = -0.05f;
            r.tilt = 0.08f * s;
            r.lean = 0.08f + 0.22f * low;
            r.right((-0.95f - 0.35f * s) * in, -0.2f * in, 0.35f * in);
            r.left((-0.95f + 0.35f * s) * in, 0.2f * in, 0.35f * in);
            r.rightLeg(-0.2f - 0.55f * low + 0.12f * s, 0.1f + 0.16f * low);
            r.leftLeg(-0.2f - 0.55f * low - 0.12f * s, 0.1f + 0.16f * low);
        }
    },
    JUMP_ROPE("Seilspringen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Small hops while the hands turn the rope; every fourth time a high one with crossed arms.
            float p = t * 2.3f, part = p % 1f, big = p % 4f >= 3f ? 1f : 0f, hop = jab(part), in = ease(t / 0.25f);
            float a = part * 2f * PI;
            r.up = (2.2f + 3.2f * big) * hop;
            r.lean = 0.05f - 0.06f * hop;
            r.headX = 0.08f - 0.1f * hop;
            r.right((-0.45f + 0.22f * sin(a)) * in, -0.75f * big * hop, (0.55f - 0.2f * big + 0.16f * sin(a + PI / 2f)) * in);
            r.left((-0.45f + 0.22f * sin(a)) * in, 0.75f * big * hop, (0.55f - 0.2f * big + 0.16f * sin(a + PI / 2f)) * in);
            r.legs(-0.25f * hop, -0.12f * hop, 0.03f);
        }
    },
    SQUATS("Kniebeugen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Down with the arms out, up with a push; the fifth one shakes.
            float p = t * 0.62f, low = 0.5f - 0.5f * sin(p * 2f * PI + PI / 2f), hard = p % 5f >= 4f ? low : 0f, shake = 0.05f * sin(t * 42f) * hard;
            r.lean = 0.42f * low;
            r.headX = -0.3f * low;
            r.headZ = shake * 1.6f;
            r.side = 3f * shake;
            r.right(-1.5f * low + shake, 0.05f, 0.08f);
            r.left(-1.5f * low - shake, -0.05f, 0.08f);
            r.legs(-1.12f * low, -1.12f * low, 0.14f + 0.12f * low);
        }
    },
    SPLITS("Spagat", 0f, true) {
        @Override void pose(Rig r, float t) {
            // A jump, down into the splits, a bounce, arms up like a show star; then back onto the feet.
            float part = t % 4.4f, up = jab(part / 0.6f), down = ease((part - 0.35f) / 0.3f) * (1f - ease((part - 3.6f) / 0.45f));
            float show = snap((part - 0.8f) / 0.35f) * (1f - ease((part - 3.4f) / 0.35f)), sway = sin(t * 5f) * show;
            r.air = true;
            r.up = 4.5f * up - 10.6f * down + 0.5f * Math.abs(sin((part - 0.65f) * 14f)) * down * (1f - ease((part - 0.65f) / 0.6f));
            r.tilt = 0.08f * sway;
            r.headX = -0.18f * show;
            r.headZ = 0.12f * sway;
            r.right(-0.2f * show, 0f, 0.1f + (2.35f + 0.18f * sway) * show + 0.6f * up);
            r.left(-0.2f * show, 0f, 0.1f + (2.35f - 0.18f * sway) * show + 0.6f * up);
            r.rightLeg(0f, 0.04f + 1.44f * down);
            r.leftLeg(0f, 0.04f + 1.44f * down);
        }
    },
    SELFIE("Selfie", 4f, false) {
        @Override void pose(Rig r, float t) {
            // The phone goes up, three faces for three pictures, a small jolt at each click.
            float up = snap(t / 0.4f) * (1f - ease((t - 3.5f) / 0.4f)), beat = Math.min(2.99f, Math.max(0f, (t - 0.5f) / 1f));
            int shot = (int) beat;
            float into = ease((beat - shot) / 0.3f), click = jab((beat - shot - 0.6f) / 0.25f);
            float from = shot == 0 ? 0f : shot == 1 ? 1f : -1f, to = shot == 0 ? 1f : shot == 1 ? -1f : 0.3f, s = lerp(from, to, into) * up;
            r.tilt = 0.12f * s;
            r.side = -1.2f * s;
            r.turn = -0.25f * up;
            r.headZ = 0.24f * s;
            r.headX = -0.12f * up + 0.06f * click;
            r.right((-1.95f - 0.06f * click) * up, 0.25f * up, 0.15f * up);
            // The free hand: victory sign, hip, then up high.
            float hip = shot == 1 ? into : shot == 2 ? 1f - into : 0f, high = shot == 2 ? into : 0f, sign = 1f - Math.max(hip, high);
            r.left((-1.9f * sign + 0.25f * hip - 0.2f * high) * up, 0.5f * sign * up, (0.25f * sign + 0.75f * hip + 2.5f * high) * up);
            r.legs(0f, -0.18f * Math.abs(s), 0.06f);
        }
    },
    ENERGY("Energiewelle", 4.2f, false) {
        @Override void pose(Rig r, float t) {
            // Both hands gather at the hip, shaking harder and harder, then everything goes forward.
            float charge = ease(t / 0.5f), fire = snap((t - 2.1f) / 0.16f), end = 1f - ease((t - 3.7f) / 0.45f);
            float c = charge * (1f - Math.min(1f, fire)), f = fire * end, shake = sin(t * 46f) * (0.03f * c * ease(t / 2f) + 0.035f * f);
            r.turn = 0.75f * c - 0.08f * f + shake;
            r.lean = 0.16f * c + 0.2f * f;
            r.side = 1.2f * c;
            r.headY = -0.65f * c;
            r.headX = -0.12f * f;
            r.right(-0.55f * c - 1.62f * f + shake, -0.75f * c - 0.32f * f, 0.05f);
            r.left(-0.15f * c - 1.62f * f - shake, 0.25f * c + 0.32f * f, 0.12f * c);
            r.rightLeg(0.45f * Math.max(c, f), 0.14f * Math.max(c, f));
            r.leftLeg(-0.5f * Math.max(c, f), 0.14f * Math.max(c, f));
        }
    },
    MATRIX("Matrix", 3.8f, false) {
        @Override void pose(Rig r, float t) {
            // Far back in slow motion while the arms row, then up again with a jolt.
            float back = ease(t / 0.7f) * (1f - snap((t - 2.9f) / 0.45f)), row = t * 6.5f, sway = sin(t * 2.4f) * back;
            r.lean = -1.25f * back;
            r.turn = 0.14f * sway;
            r.headX = 0.3f * back;
            r.right((0.5f + 0.7f * sin(row)) * back, 0f, (0.95f + 0.45f * sin(row + PI / 2f)) * back);
            r.left((0.5f - 0.7f * sin(row)) * back, 0f, (0.95f - 0.45f * sin(row + PI / 2f)) * back);
            r.legs(-0.55f * back, -0.4f * back, 0.2f * back);
        }
    },
    SAMURAI("Samurai", 4f, false) {
        @Override void pose(Rig r, float t) {
            // Hand on the hilt, stillness, one cut; a second from above, then the blade goes home.
            float low = ease(t / 0.45f), cut = snap((t - 1.25f) / 0.14f), raise = ease((t - 1.8f) / 0.3f), chop = snap((t - 2.2f) / 0.14f), home = ease((t - 2.9f) / 0.6f);
            float grip = low * (1f - Math.min(1f, cut)) + home * (1f - ease((t - 3.6f) / 0.35f)), wide = cut * (1f - raise), high = raise * (1f - Math.min(1f, chop)), down = chop * (1f - home);
            r.turn = 0.6f * grip - 0.75f * wide + 0.1f * high;
            r.lean = 0.3f * grip + 0.18f * wide - 0.12f * high + 0.45f * down;
            r.headY = -0.55f * grip + 0.6f * wide;
            r.headX = -0.2f * grip - 0.25f * down;
            r.right(-0.75f * grip - 1.45f * wide - 2.75f * high - 0.85f * down, -0.75f * grip + 0.35f * wide - 0.2f * high - 0.25f * down, 0.85f * wide);
            r.left(-0.35f * grip + 0.35f * wide - 2.75f * high - 0.85f * down, 0.35f * grip + 0.2f * high + 0.25f * down, 0.12f * grip + 0.45f * wide);
            float stance = low * (1f - ease((t - 3.5f) / 0.4f));
            r.rightLeg((-0.55f + 0.1f * down) * stance, 0.1f * stance);
            r.leftLeg(0.6f * stance, 0.12f * stance);
        }
    },
    BALLET("Ballett", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Bend, three turns on one leg with round arms, then a long line with one leg behind.
            float part = t % 5.4f, plie = jab(part / 0.7f), turn = ease((part - 0.5f) / 2.1f), on = ease((part - 0.45f) / 0.3f) * (1f - ease((part - 2.5f) / 0.4f));
            float line = ease((part - 2.8f) / 0.5f) * (1f - ease((part - 4.7f) / 0.5f)), breath = sin(t * 2f);
            r.spin = 6f * PI * turn;
            r.up = 1.2f * on;
            r.lean = 0.5f * line;
            r.headX = -0.55f * line - 0.1f * on;
            r.headZ = 0.06f * breath;
            r.right((-1.2f * on - 1.35f * line) - 0.35f * plie, -0.55f * on, 0.45f + 0.35f * on + 0.35f * plie);
            r.left((-1.2f * on + 0.3f * line) - 0.35f * plie, 0.55f * on, 0.45f + 0.35f * on + 0.35f * plie + 0.7f * line);
            r.rightLeg(-0.75f * on + 1.05f * line - 0.3f * plie, 0.12f + 0.6f * on + 0.25f * plie);
            r.leftLeg(-0.3f * plie, 0.04f + 0.3f * plie * (1f - on));
        }
    },
    CRAB("Krebs", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Four quick steps to one side, a snap with both claws, four back.
            float part = t % 3.2f, way = part < 1.6f ? 1f : -1f, half = part % 1.6f, go = ease(half / 1.1f), step = half < 1.1f ? sin(t * 22f) : 0f, in = ease(t / 0.3f);
            float pinch = half > 1.1f ? Math.abs(sin((half - 1.1f) * 4f * PI)) : 0.25f * Math.abs(step);
            r.side = way * (-5f + 10f * go) * in;
            r.up = 0.6f * Math.abs(step);
            r.lean = 0.12f;
            r.tilt = 0.08f * way * (half < 1.1f ? 1f : 0f);
            r.headY = -0.4f * way * (1f - ease((half - 1.1f) / 0.2f));
            r.right(-0.35f * in, -0.4f * pinch, (2.15f + 0.4f * pinch) * in);
            r.left(-0.35f * in, 0.4f * pinch, (2.15f + 0.4f * pinch) * in);
            r.rightLeg(-0.35f, (0.62f + 0.22f * step) * in);
            r.leftLeg(-0.35f, (0.62f - 0.22f * step) * in);
        }
    },
    CANCAN("Cancan", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Knee, kick, knee, kick; the legs take turns.
            float p = t * 1.9f, part = p % 1f;
            boolean right = p % 4f < 2f, high = p % 2f >= 1f;
            float k = jab(part), kick = (high ? 1.75f : 0.8f) * k, in = ease(t / 0.3f);
            r.up = 1.1f * jab(part * 1.2f);
            r.lean = -0.14f * (high ? k : 0f);
            r.side = (right ? 0.7f : -0.7f) * k;
            r.turn = (right ? 0.12f : -0.12f) * k;
            r.headZ = 0.12f * sin(p * PI / 2f);
            r.headX = -0.1f;
            r.right(0.3f * in, 0f, (0.85f + 0.12f * k) * in);
            r.left(0.3f * in, 0f, (0.85f + 0.12f * k) * in);
            r.rightLeg(right ? -kick : 0f, 0.04f);
            r.leftLeg(right ? 0f : -kick, 0.04f);
        }
    },
    BOWLING("Bowling", 4.4f, false) {
        @Override void pose(Rig r, float t) {
            // Aim, swing back, let go low, wait for it ... strike.
            float aim = ease(t / 0.4f) * (1f - ease((t - 0.8f) / 0.35f)), back = ease((t - 0.8f) / 0.45f) * (1f - ease((t - 1.3f) / 0.22f)), go = ease((t - 1.35f) / 0.25f) * (1f - ease((t - 2.4f) / 0.35f));
            float strike = snap((t - 2.8f) / 0.2f) * (1f - ease((t - 4f) / 0.35f)), hop = strike * Math.abs(sin((t - 2.8f) * 8f));
            r.lean = 0.08f * aim + 0.35f * back + 0.62f * go - 0.12f * strike;
            r.headX = -0.3f * back - 0.5f * go - 0.25f * strike;
            r.turn = 0.3f * back - 0.1f * go;
            r.up = 3f * hop;
            r.right(-1.3f * aim + 1.1f * back - 2.1f * go - 0.3f * strike, -0.35f * aim, 2.4f * strike);
            r.left(-1.3f * aim + 0.3f * go - 0.3f * strike, 0.35f * aim, 0.5f * back + 0.8f * go + 2.4f * strike);
            r.rightLeg(0.3f * back + 0.75f * go + 0.3f * hop, 0.05f);
            r.leftLeg(-0.35f * back - 0.75f * go + 0.15f * hop, 0.05f);
        }
    },
    SKATE("Eislaufen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Long pushes from side to side, hands behind the back now and then.
            float p = t * 2.6f, s = sin(p), in = ease(t / 0.4f), calm = ease((sin(t * 0.7f) - 0.1f) / 0.5f);
            float pushR = Math.max(0f, -s), pushL = Math.max(0f, s);
            r.side = -3.2f * s * in;
            r.tilt = -0.13f * s * in;
            r.lean = 0.42f * in;
            r.turn = 0.16f * s * in;
            r.headX = -0.32f * in;
            r.headZ = 0.08f * s;
            r.right(lerp(0.75f * s, 0.75f, calm) * in, -0.6f * calm * in, (0.35f * (1f - calm) + 0.06f) * in);
            r.left(lerp(-0.75f * s, 0.75f, calm) * in, 0.6f * calm * in, (0.35f * (1f - calm) + 0.06f) * in);
            r.rightLeg((-0.25f + 0.95f * pushL) * in, (0.05f + 0.35f * pushL) * in);
            r.leftLeg((-0.25f + 0.95f * pushR) * in, (0.05f + 0.35f * pushR) * in);
        }
    },
    CATWALK("Laufsteg", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Six crossing steps with a lot of hip, a pose, one turn.
            float part = t % 5.6f, walk = 1f - ease((part - 3f) / 0.3f) + ease((part - 5.3f) / 0.3f), s = sin(part * 2f * PI) * walk;
            float pose = snap((part - 3.1f) / 0.3f) * (1f - ease((part - 4.4f) / 0.3f));
            r.spin = 2f * PI * ease((part - 4.4f) / 0.8f);
            r.side = 1.5f * s - 1.4f * pose;
            r.tilt = -0.13f * s + 0.14f * pose;
            r.turn = 0.2f * s;
            r.headX = -0.1f;
            r.headY = -0.15f * s + 0.4f * pose;
            r.headZ = -0.14f * pose;
            r.right(0.45f * s + 0.25f * pose, 0f, 0.14f + 0.72f * pose);
            r.left(-0.45f * s - 0.3f * pose, 0f, 0.14f + 2.35f * pose);
            r.rightLeg(-0.5f * s, 0.02f - 0.08f * Math.abs(s));
            r.leftLeg(0.5f * s - 0.12f * pose, 0.02f - 0.08f * Math.abs(s) + 0.22f * pose);
        }
    },
    TSUNDERE("Tsundere", 5.8f, false) {
        @Override void pose(Rig r, float t) {
            // Hmph! Arms crossed, a peek, "it's not like I like you!", and then rather embarrassed about it.
            float cross = snap(t / 0.35f) * (1f - ease((t - 2.1f) / 0.25f)), hmph = jab((t - 0.35f) / 0.4f);
            float peek = ease((t - 1.2f) / 0.2f) * (1f - snap((t - 1.65f) / 0.18f));
            float burst = snap((t - 2.15f) / 0.25f) * (1f - ease((t - 3.45f) / 0.3f)), shake = burst * sin(t * 24f);
            float shy = ease((t - 3.55f) / 0.4f), sway = shy * sin(t * 3.4f), away = cross * (1f - 0.75f * peek);
            float tap = t > 0.8f && t < 2.1f ? Math.max(0f, sin(t * 15f)) : 0f;
            r.up = 1.6f * hmph + 1.2f * burst * Math.abs(sin(t * 12f));
            r.turn = 0.62f * away - 0.12f * burst + 0.5f * shy;
            r.lean = -0.09f * cross + 0.34f * burst + 0.1f * shy;
            r.side = 0.9f * cross + 0.8f * sway;
            r.tilt = 0.05f * cross + 0.05f * sway;
            r.shoulders = 0.8f * hmph + 1.5f * shy;
            r.headX = -0.3f * away - 0.1f * burst + 0.34f * shy;
            r.headY = 0.35f * away - 0.75f * peek - 0.25f * shy + 0.05f * shake;
            r.headZ = 0.06f * cross + 0.14f * sway;
            r.right(-1.02f * cross - 1.62f * burst - 0.85f * shy, -0.78f * cross - 0.5f * shy + 0.05f * shake, 0.04f);
            r.left(-0.92f * cross + 0.45f * burst - 0.85f * shy, 0.82f * cross + 0.5f * shy, 0.04f + 0.4f * burst);
            r.rightLeg(-0.12f * cross - 0.28f * tap - 0.7f * jab((t - 2.2f) / 0.3f), 0.05f - 0.07f * shy);
            r.leftLeg(0.12f * burst + 0.2f * shy, 0.05f - 0.07f * shy);
        }
    },
    VAPE("Vapen", 6f, false) {
        @Override void pose(Rig r, float t) {
            // A long pull, held for a moment, the head goes back and out comes the cloud; then a nod.
            float mouth = ease(t / 0.45f) * (1f - ease((t - 1.75f) / 0.35f)), pull = ease((t - 0.45f) / 1.1f) * (1f - ease((t - 2.2f) / 1.6f));
            float blow = ease((t - 2.1f) / 0.3f) * (1f - ease((t - 4.4f) / 0.4f)), cool = ease((t - 4.5f) / 0.35f), nod = cool * Math.max(0f, sin((t - 4.7f) * 7f));
            r.lean = 0.05f * mouth - 0.12f * pull - 0.1f * blow;
            r.shoulders = 0.9f * pull;
            r.turn = 0.12f * mouth;
            r.tilt = 0.04f * sin(t * 1.6f);
            r.side = 0.7f * sin(t * 1.6f);
            r.headX = 0.1f * mouth - 0.12f * pull - 0.42f * blow + 0.16f * nod;
            r.headZ = 0.08f * cool;
            r.right(-2.02f * mouth - 0.55f * (1f - mouth), -0.5f * mouth, 0.06f + 0.12f * (1f - mouth));
            r.left(0.3f, 0.3f, 0.08f);
            r.rightLeg(0f, 0.05f);
            r.leftLeg(-0.18f, 0.12f);
        }
        @Override void props(Props h, float t) {
            // A pink stick with a light and a metal tip.
            h.right(0f, 0.4f, 2.6f, 1.7f, 1.7f, 5.4f, 0f, 0xFFFF6FB5, false);
            h.right(0f, 0.4f, 5.8f, 1f, 1f, 1.4f, 0f, 0xFFD5D9E2, false);
            h.right(0f, 1.35f, 3.4f, 0.7f, 0.3f, 1.4f, 0f, 0xFFFFFFFF, true);
        }
    },
    PEACE("Peace", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Two fingers beside the eye, hips to one side, then the other side.
            float beat = t % 3.2f, side = ease(beat / 0.25f) - 2f * ease((beat - 1.6f) / 0.25f) + ease((beat - 3.0f) / 0.2f), in = ease(t / 0.3f), bounce = Math.abs(sin(t * 5f));
            float right = Math.max(0f, side), left = Math.max(0f, -side);
            r.up = 0.7f * bounce;
            r.side = -1.5f * side;
            r.tilt = 0.12f * side;
            r.headZ = 0.2f * side;
            r.headX = -0.05f;
            r.turn = -0.14f * side;
            r.right(lerp(0.2f, -2.35f, right) * in, -0.35f * right, lerp(0.75f, 0.35f, right) * in);
            r.left(lerp(0.2f, -2.35f, left) * in, 0.35f * left, lerp(0.75f, 0.35f, left) * in);
            r.rightLeg(0.4f * left, 0.04f);
            r.leftLeg(0.4f * right, 0.04f);
        }
    },
    NEKO("Katzenpfote", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Both paws up at the chin, one waves, the hips swing with it.
            float in = ease(t / 0.3f), s = sin(t * 4.2f), pawR = Math.max(0f, s), pawL = Math.max(0f, -s);
            r.up = 0.8f * Math.abs(sin(t * 4.2f));
            r.side = 1.1f * s;
            r.tilt = -0.08f * s;
            r.lean = 0.12f * in;
            r.headZ = -0.2f * s;
            r.headX = -0.1f;
            r.right((-1.75f - 0.35f * pawR) * in, (-0.45f + 0.15f * pawR) * in, 0.1f);
            r.left((-1.75f - 0.35f * pawL) * in, (0.45f - 0.15f * pawL) * in, 0.1f);
            r.rightLeg(0.1f * pawR, 0f);
            r.leftLeg(0.55f * pawR, 0f);
        }
    },
    TIPTOE("Anschleichen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Bent over, knees high, paws in front, a look to either side.
            float s = sin(t * 4.6f), upR = Math.max(0f, s), upL = Math.max(0f, -s);
            r.lean = 0.46f + 0.05f * Math.abs(s);
            r.up = 0.9f * Math.abs(s);
            r.tilt = 0.05f * s;
            r.headX = -0.32f;
            r.headY = 0.55f * sin(t * 1.35f);
            r.right(-1.45f - 0.3f * upL, -0.2f, 0.16f);
            r.left(-1.45f - 0.3f * upR, 0.2f, 0.16f);
            r.rightLeg(0.18f - 1.05f * upR, 0.05f);
            r.leftLeg(0.18f - 1.05f * upL, 0.05f);
        }
    },
    SKIP("Hopserlauf", 0f, true) {
        @Override void pose(Rig r, float t) {
            // A hop on every step, arms swinging far.
            float p = t * 6.6f, s = sin(p), hop = Math.abs(s);
            r.up = 3.6f * hop;
            r.lean = 0.1f;
            r.turn = 0.2f * s;
            r.headX = -0.12f * hop;
            r.headZ = 0.13f * s;
            r.right(1.05f * s, 0f, 0.28f);
            r.left(-1.05f * s, 0f, 0.28f);
            r.rightLeg(-1.0f * Math.max(0f, s) + 0.45f * Math.max(0f, -s), 0.03f);
            r.leftLeg(-1.0f * Math.max(0f, -s) + 0.45f * Math.max(0f, s), 0.03f);
        }
    },
    SWAGGER("Swagger", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Leaning back, one shoulder after the other, the head nods along.
            float p = t * 5f, s = sin(p), late = sin(p - 0.7f);
            r.lean = -0.13f;
            r.side = 1.7f * s;
            r.tilt = -0.11f * s;
            r.turn = 0.3f * late;
            r.shoulders = 0.5f * Math.abs(s);
            r.headX = 0.02f + 0.1f * sin(2f * p);
            r.headY = -0.2f * late;
            r.headZ = 0.12f * s;
            r.right(0.6f * late - 0.1f, -0.25f, 0.34f);
            r.left(-0.6f * late - 0.1f, 0.25f, 0.34f);
            r.legs(-0.5f * s, 0.5f * s, 0.09f);
        }
    },
    STAGGER("Taumeln", 0f, true) {
        @Override void pose(Rig r, float t) {
            // The world turns: from one side to the other, feet looking for the ground.
            float sway = 0.75f * sin(t * 1.7f) + 0.35f * sin(t * 3.1f), s = sin(t * 4.2f);
            r.side = 3.6f * sway;
            r.tilt = 0.24f * sway;
            r.lean = 0.2f + 0.18f * sin(t * 2.3f);
            r.turn = 0.25f * sin(t * 1.3f);
            r.headX = 0.22f;
            r.headY = 0.3f * sin(t * 0.9f);
            r.headZ = -0.3f * sway;
            r.right(-0.35f + 0.45f * sin(t * 2.1f), 0f, 0.65f + 0.45f * sway);
            r.left(-0.35f + 0.45f * sin(t * 2.6f + 1f), 0f, 0.65f - 0.45f * sway);
            r.legs(0.5f * s, -0.5f * s, 0.12f + 0.08f * Math.abs(sway));
        }
    },
    TREX("T-Rex", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Heavy steps, tiny arms, and a roar every few seconds.
            float s = sin(t * 5.4f), roar = jab((t % 5f - 3.6f) / 1.3f);
            r.lean = 0.62f - 0.3f * roar;
            r.up = 0.9f * Math.abs(s);
            r.tilt = 0.09f * s;
            r.headX = -0.38f + 0.07f * Math.abs(s) - 0.45f * roar;
            r.headY = 0.25f * sin(t * 1.1f) + 0.18f * sin(t * 26f) * roar;
            r.shoulders = -1.5f;
            r.right(-1.9f + 0.12f * sin(t * 10f) - 0.4f * roar, -0.3f, 0f);
            r.left(-1.9f + 0.12f * sin(t * 10f + 1.4f) - 0.4f * roar, 0.3f, 0f);
            r.legs(-0.8f * s, 0.8f * s, 0.13f);
        }
    },
    CONGA("Polonaise", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Hands on the shoulders in front: three steps and a kick, to one side and then the other.
            float beats = t * 2.2f, part = beats % 4f, s = sin(beats * PI), kick = jab(part - 3f), way = beats % 8f < 4f ? 1f : -1f;
            r.side = 1.9f * s;
            r.tilt = -0.1f * s - 0.12f * way * kick;
            r.turn = 0.12f * s;
            r.up = 1.1f * Math.abs(s);
            r.headZ = 0.12f * s;
            r.right(-1.5f, 0.12f, 0f);
            r.left(-1.5f, -0.12f, 0f);
            r.rightLeg(-0.38f * s * (1f - kick), 0.05f + 0.95f * kick * Math.max(0f, way));
            r.leftLeg(0.38f * s * (1f - kick), 0.05f + 0.95f * kick * Math.max(0f, -way));
        }
    },
    SLOWMO("Zeitlupe", 0f, true) {
        @Override void pose(Rig r, float t) {
            // The run to the finish line, five times slower.
            float p = t * 1.9f, s = sin(p), air = Math.abs((float) Math.cos(p));
            r.lean = 0.3f;
            r.up = 3.4f * (1f - air);
            r.turn = 0.3f * s;
            r.headX = -0.28f;
            r.headY = -0.2f * s;
            r.headZ = 0.12f * sin(p * 0.5f);
            r.right(1.5f * s - 0.2f, -0.2f, 0.1f);
            r.left(-1.5f * s - 0.2f, 0.2f, 0.1f);
            r.legs(-1.15f * s, 1.15f * s, 0.02f);
        }
    },
    ROCKET("Rakete", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Off the ground on four small jets.
            float in = ease(t / 0.8f), s = sin(t * 2.4f);
            r.air = true;
            r.up = (5.5f + 0.9f * s) * in;
            r.lean = 0.28f * in;
            r.tilt = 0.06f * sin(t * 1.7f) * in;
            r.headX = -0.3f * in;
            r.right((0.32f + 0.05f * sin(t * 9f)) * in, 0f, 0.42f * in);
            r.left((0.32f + 0.05f * sin(t * 9f + 2f)) * in, 0f, 0.42f * in);
            r.legs((0.34f + 0.06f * s) * in, (0.46f - 0.06f * s) * in, 0.07f * in);
        }
    },
    SPARKLER("Wunderkerze", 0f, true) {
        @Override void pose(Rig r, float t) {
            // One in each hand, drawing loops of light into the air.
            float in = ease(t / 0.4f), a = t * 4.6f, s = sin(a), c = sin(a + PI / 2f), e = sin(2f * a);
            r.freeLegs = true;
            r.up = 0.7f * Math.abs(s);
            r.side = 1.2f * s * in;
            r.tilt = -0.07f * s * in;
            r.turn = 0.14f * s * in;
            r.headX = -0.16f * in;
            r.headZ = 0.12f * c * in;
            r.right((-1.75f + 0.38f * e) * in, 0.42f * s * in, 0.22f * in);
            r.left((-1.75f - 0.38f * e) * in, 0.42f * s * in, 0.22f * in);
        }
        @Override void props(Props h, float t) {
            float f = 1f + 0.35f * sin(t * 47f), g = 1f + 0.35f * sin(t * 39f + 2f);
            h.right(0f, 0.8f, 4.5f, 0.5f, 0.5f, 9f, 0f, 0xFF8C8F99, false);
            h.right(0f, 0.8f, 9f, 1.5f * f, 1.5f * f, 1.5f * f, t * 9f, 0xFFFFE79A, true);
            h.right(0f, 0.8f, 9f, 0.5f, 3.4f * g, 0.5f, t * 13f, 0xFFFFFFFF, true);
            h.left(0f, 0.8f, 4.5f, 0.5f, 0.5f, 9f, 0f, 0xFF8C8F99, false);
            h.left(0f, 0.8f, 9f, 1.5f * g, 1.5f * g, 1.5f * g, t * 11f, 0xFFFF9BD2, true);
            h.left(0f, 0.8f, 9f, 0.5f, 3.4f * f, 0.5f, t * -12f, 0xFFFFFFFF, true);
        }
    },
    FIREWORK("Feuerwerk", 7f, false) {
        @Override void pose(Rig r, float t) {
            // Down to the fuse, a jump back with both hands on the ears, watch it climb, and cheer.
            float low = ease(t / 0.5f) * (1f - ease((t - 1.45f) / 0.3f)), ears = ease((t - 1.55f) / 0.3f) * (1f - ease((t - 3.55f) / 0.3f));
            float look = ease((t - 2.65f) / 0.6f) * (1f - ease((t - 6.3f) / 0.5f)), joy = snap((t - 3.75f) / 0.35f) * (1f - ease((t - 6.4f) / 0.4f));
            float hop = joy * Math.abs(sin((t - 3.75f) * 6.2f)), start = jab((t - 1.5f) / 0.35f);
            r.up = 2.4f * start + 3.2f * hop * hop;
            r.lean = 0.85f * low + 0.16f * ears * (1f - look) - 0.12f * joy;
            r.shoulders = 1.3f * ears;
            r.headX = -0.2f * low + 0.3f * ears * (1f - look) - 0.62f * look;
            r.headZ = 0.05f * sin(t * 9f) * low;
            r.right(-1.35f * low - 2.55f * ears - 0.1f * joy, -0.1f * low - 0.5f * ears, 0.3f * ears + (2.3f + 0.4f * hop) * joy + 0.06f);
            r.left(0.55f * low - 2.55f * ears - 0.1f * joy, 0.5f * ears, 0.3f * ears + (2.3f + 0.4f * hop) * joy + 0.06f);
            r.rightLeg(-0.55f * low + 0.3f * hop, 0.06f + 0.06f * joy);
            r.leftLeg(0.5f * low + 0.1f * hop, 0.06f + 0.06f * joy);
        }
        @Override void props(Props h, float t) {
            if (t > 3.7f) return;
            float fly = Math.max(0f, t - 2.6f), y = 72f * fly * fly, wobble = t > 2.3f && t < 2.6f ? 0.25f * sin(t * 70f) : 0f;
            h.ground(wobble, 5f + y, 15f, 0.6f, 10f, 0.6f, 0f, 0xFFB98A5A, false);
            h.ground(wobble, 9f + y, 14.2f, 2.8f, 6.5f, 2.8f, 0f, 0xFFFF4FA3, false);
            h.ground(wobble, 9f + y, 14.2f, 3f, 1.1f, 3f, 0f, 0xFFFFFFFF, false);
            h.ground(wobble, 12.8f + y, 14.2f, 2f, 1.2f, 2f, 0f, 0xFFFFD34D, false);
            h.ground(wobble, 13.9f + y, 14.2f, 1f, 1.1f, 1f, 0f, 0xFFFFD34D, false);
            if (t > 1f) h.ground(wobble + 0.9f, 5.4f + y - (t < 2.6f ? 1.4f * (2.6f - t) : 0f), 14.2f, 1f, 1f, 1f, t * 20f, 0xFFFFB03A, true);
            if (t > 0.35f && t < 1.35f) h.right(0f, -0.6f, 0f, 0.5f, 3f, 0.5f, 0f, 0xFFE8C48A, false);
            if (t > 0.35f && t < 1.35f) h.right(0f, -2.3f, 0f, 1f, 1f, 1f, t * 15f, 0xFFFF8A2A, true);
        }
    },
    COFFEE("Kaffeepause", 0f, true) {
        @Override void pose(Rig r, float t) {
            // The cup warms the hand, a long sip, and a sigh.
            float in = ease(t / 0.4f), p = t % 6.4f, sip = ease((p - 1.4f) / 0.55f) * (1f - ease((p - 3.1f) / 0.5f)), ah = jab((p - 3.5f) / 1.7f), idle = sin(t * 1.5f);
            r.freeLegs = true;
            r.side = 0.6f * idle * in;
            r.tilt = 0.03f * idle * in;
            r.lean = -0.1f * sip - 0.08f * ah;
            r.shoulders = 0.9f * ah;
            r.headX = 0.12f * (1f - sip) * in - 0.3f * sip - 0.12f * ah;
            r.headY = 0.35f * sin(t * 0.55f) * (1f - sip) * in;
            r.headZ = 0.12f * ah;
            r.right((-1.2f - 0.68f * sip) * in, (-0.3f - 0.28f * sip) * in, 0.04f);
            r.left(0.28f * in, 0.35f * in, 0.12f * in);
        }
        @Override void props(Props h, float t) {
            h.right(0f, 0.4f, 3.6f, 3f, 3f, 4.4f, 0f, 0xFFF6F1EA, false);
            h.right(0f, 0.4f, 3.4f, 3.3f, 3.3f, 1.9f, 0f, 0xFFFF6FB5, false);
            h.right(0f, 0.4f, 6f, 3.4f, 3.4f, 0.7f, 0f, 0xFF3A3138, false);
            h.right(0f, 1.4f, 6.5f, 0.9f, 0.7f, 0.4f, 0f, 0xFF1D181C, false);
        }
    },
    POPCORN("Popcorn", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Hand in, hand to the mouth, chew, and don't miss a thing; now and then something shocking.
            float in = ease(t / 0.35f), p = t % 1.5f, eat = ease((p - 0.35f) / 0.3f) * (1f - ease((p - 0.85f) / 0.35f)), chew = sin(t * 17f) * (p > 0.8f || p < 0.3f ? 1f : 0f);
            float wow = jab((t % 7.5f - 5.6f) / 1.2f);
            r.freeLegs = true;
            r.lean = 0.1f * in - 0.2f * wow;
            r.up = 1.4f * wow;
            r.shoulders = 0.8f * wow;
            r.headX = 0.08f * in + 0.05f * chew - 0.1f * eat - 0.12f * wow;
            r.headY = 0.16f * sin(t * 0.8f) * in;
            r.headZ = 0.06f * sin(t * 1.3f);
            r.left(-1.12f * in, 0.5f * in, 0f);
            r.right((-1.28f - 0.85f * eat) * in, (-0.72f + 0.12f * eat) * in, 0f);
        }
        @Override void props(Props h, float t) {
            float p = t % 1.5f;
            h.left(0f, 1f, 4.4f, 5.4f, 5.4f, 5.6f, 0f, 0xFFF7F3EE, false);
            for (int i = -1; i < 2; i += 2) {
                h.left(i * 1.5f, 1f, 4.4f, 1.1f, 5.6f, 5.6f, 0f, 0xFFE5344C, false);
                h.left(0f, 1f + i * 1.5f, 4.4f, 5.6f, 1.1f, 5.6f, 0f, 0xFFE5344C, false);
            }
            h.left(-1.3f, 0f, 7.6f, 2f, 2f, 1.6f, 0.4f, 0xFFFFF0B8, false);
            h.left(1.2f, 0.2f, 7.5f, 2.1f, 1.8f, 1.5f, 0.9f, 0xFFFFE48A, false);
            h.left(0.2f, 2.3f, 7.7f, 2.2f, 1.9f, 1.7f, 0.2f, 0xFFFFF6D6, false);
            h.left(0f, 0.8f, 8.3f, 1.6f, 1.6f, 1.4f, 0.6f, 0xFFFFE48A, false);
            if (p > 0.3f && p < 0.9f) h.right(0f, 0.3f, 2.4f, 1.4f, 1.4f, 1.2f, 0.5f, 0xFFFFF0B8, false);
        }
    },
    PHONE("Am Handy", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Scrolling, scrolling, a good one, and on.
            float in = ease(t / 0.4f), p = t % 1.3f, swipe = jab(p / 0.45f), lol = ease((t % 9f - 5.8f) / 0.25f) * (1f - ease((t % 9f - 7.6f) / 0.35f)), shake = lol * sin(t * 21f);
            r.freeLegs = true;
            r.side = 0.9f * in;
            r.tilt = -0.04f * in;
            r.lean = 0.12f * in - 0.2f * lol;
            r.up = 0.5f * Math.abs(shake);
            r.shoulders = 0.5f * lol + 0.4f * shake;
            r.headX = 0.36f * in - 0.62f * lol + 0.05f * shake;
            r.headZ = -0.06f * in + 0.12f * lol;
            r.right(-1.42f * in, -0.45f * in, 0f);
            r.left((-1.36f - 0.16f * swipe) * in * (1f - lol) - 0.8f * lol, (0.62f - 0.06f * swipe) * in * (1f - lol) + 0.75f * lol, 0f);
        }
        @Override void props(Props h, float t) {
            float p = t % 1.3f, move = 2.6f * ease(p / 0.45f);
            h.right(0f, 0.4f, 4.6f, 3.8f, 0.7f, 6.8f, 0f, 0xFF1C1A22, false);
            h.right(0f, 0.8f, 4.6f, 3.3f, 0.12f, 6.2f, 0f, 0xFFBFE3FF, true);
            for (int i = 0; i < 3; i++) {
                float z = 1.9f + i * 2.6f + move, inside = z < 7.1f ? 1f : 0f;
                h.right(0f, 0.9f, Math.min(z, 7.1f), 2.7f * inside, 0.1f, 1.7f * inside, 0f, i == 1 ? 0xFFFF6FB5 : 0xFFFFFFFF, true);
            }
            h.right(-1.1f, 0f, 7f, 0.9f, 0.3f, 0.9f, 0f, 0xFF6C7DFF, true);
        }
    },
    KARAOKE("Karaoke", 0f, true) {
        @Override void pose(Rig r, float t) {
            // A quiet verse with closed fists, then the chorus with everything there is.
            float in = ease(t / 0.35f), part = t % 9f, big = ease((part - 4.4f) / 0.4f) * (1f - ease((part - 8.5f) / 0.4f)), s = sin(t * 4.4f), hold = ease((part - 6.4f) / 0.5f) * (1f - ease((part - 7.7f) / 0.3f));
            r.freeLegs = true;
            r.side = 1.5f * s * in;
            r.tilt = -0.07f * s * in;
            r.up = 1.1f * Math.abs(s) * big * (1f - hold);
            r.lean = 0.06f * in - 0.2f * big - 0.16f * hold;
            r.turn = 0.12f * s;
            r.headX = 0.1f * in - 0.28f * big - 0.14f * hold;
            r.headZ = 0.1f * s;
            r.headY = 0.08f * sin(t * 23f) * hold;
            r.right((-1.52f - 0.08f * big) * in, -0.56f * in, 0.06f + 0.18f * big);
            r.left(-0.25f * in - 0.35f * (1f - big) * Math.max(0f, s), 0f, 0.12f + (1.35f + 0.3f * s) * big + 0.75f * hold);
        }
        @Override void props(Props h, float t) {
            h.right(0f, 0.9f, 2.9f, 1.2f, 1.2f, 4.2f, 0f, 0xFF2A2630, false);
            h.right(0f, 0.9f, 4.9f, 1.5f, 1.5f, 0.5f, 0f, 0xFFFF4FA3, true);
            h.right(0f, 0.9f, 6.1f, 2f, 2f, 2f, 0f, 0xFFC9CED8, false);
            h.right(0f, 0.9f, 6.1f, 1.4f, 1.4f, 2.5f, 0.78f, 0xFFDDE1E8, false);
        }
    },
    JUGGLE("Jonglieren", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Three balls, the hands in turns, the eyes on the highest one.
            float in = ease(t / 0.3f), p = t * 7.854f, right = sin(p), left = sin(p + PI);
            r.headX = (-0.3f + 0.05f * sin(p * 2f)) * in;
            r.headY = 0.12f * sin(p * 0.5f) * in;
            r.lean = 0.04f * in;
            r.right((-1.24f - 0.2f * right) * in, (0.05f + 0.1f * right) * in, 0f);
            r.left((-1.24f - 0.2f * left) * in, (-0.05f - 0.1f * left) * in, 0f);
            r.legs(0f, 0f, 0.08f * in);
        }
        @Override void props(Props h, float t) {
            // Every ball crosses in 1.2 s; the hands are 0.4 s apart.
            for (int i = 0; i < 3; i++) {
                float q = (t / 1.2f + i * 0.6667f) % 2f, half = q < 1f ? q : q - 1f, way = q < 1f ? -1f : 1f, k = Math.max(0f, (half - 0.22f) / 0.78f);
                float dip = half < 0.22f ? sin(half / 0.22f * PI) : 0f;
                h.ground(way * (5.2f - 10.4f * k), 21f - 1.6f * dip + 62f * k * (1f - k), 10f, 2.6f, 2.6f, 2.6f, q * 6f, i == 0 ? 0xFFFF4FA3 : i == 1 ? 0xFFFFD34D : 0xFF58C7FF, false);
            }
        }
    },
    AURA("Aura farmen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Calm on top, all in the arms: one rolls ahead, the other rests behind, then they change.
            float in = ease(t / 0.5f), p = t * 3.7f, part = t % 6.8f, k = ease((part - 3.1f) / 0.35f) * (1f - ease((part - 6.45f) / 0.35f)), a = sin(p), b = sin(p + PI / 2f);
            float frontX = -1.45f + 0.42f * a, frontY = 0.42f * b, backX = 0.4f + 0.2f * a, back = 0.42f + 0.1f * b;
            r.freeLegs = true;
            r.side = 1.6f * b * in;
            r.tilt = -0.08f * b * in;
            r.lean = -0.08f * in;
            r.turn = (0.24f - 0.48f * k) * in;
            r.up = 0.5f * Math.abs(a);
            r.headX = -0.1f * in;
            r.headY = (-0.18f + 0.36f * k) * in;
            r.headZ = 0.1f * b * in;
            r.right(lerp(frontX, backX, k) * in, lerp(-0.2f + frontY, 0f, k) * in, lerp(0.05f, back, k) * in);
            r.left(lerp(backX, frontX, k) * in, lerp(0f, 0.2f - frontY, k) * in, lerp(back, 0.05f, k) * in);
        }
        @Override void props(Props h, float t) {
            // They come down onto the nose first.
            float y = 3.9f + 9f * (1f - ease(t / 0.5f)), shine = t % 3f * 9f - 4f;
            h.head(-2f, y, 4.5f, 3.2f, 1.9f, 0.7f, 0f, 0xFF101014, false);
            h.head(2f, y, 4.5f, 3.2f, 1.9f, 0.7f, 0f, 0xFF101014, false);
            h.head(0f, y + 0.6f, 4.5f, 8.7f, 0.7f, 0.8f, 0f, 0xFF101014, false);
            h.head(-4.4f, y + 0.6f, 2.2f, 0.5f, 0.7f, 5f, 0f, 0xFF101014, false);
            h.head(4.4f, y + 0.6f, 2.2f, 0.5f, 0.7f, 5f, 0f, 0xFF101014, false);
            if (shine > -3f && shine < 3f) h.head(shine, y, 4.9f, 0.5f, 1.7f, 0.12f, 0.4f, 0xFFFFFFFF, true);
        }
    },
    KAZOTSKY("Kasatschok", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Arms crossed, deep in the knees, a kick on every beat; after eight a jump with everything out.
            float in = ease(t / 0.4f), beats = t * 3.4f, part = beats % 10f, s = sin(beats * PI), jump = jab((part - 8f) / 2f), low = in * (1f - jump), kr = Math.max(0f, s), kl = Math.max(0f, -s);
            r.up = 5.5f * jump + 0.9f * Math.abs(s) * low;
            r.lean = 0.2f * low - 0.15f * jump;
            r.turn = 0.12f * s * low;
            r.headX = -0.18f * in;
            r.headZ = 0.1f * s * low;
            r.shoulders = 0.7f * Math.abs(s) * low;
            r.right(-1.3f * low - 0.2f * jump, -0.8f * low, 0.02f + 2.0f * jump);
            r.left(-1.18f * low - 0.2f * jump, 0.8f * low, 0.02f + 2.0f * jump);
            r.rightLeg((-0.92f - 0.62f * kr) * low - 0.35f * jump, 0.1f + 0.85f * jump);
            r.leftLeg((-0.92f - 0.62f * kl) * low - 0.35f * jump, 0.1f + 0.85f * jump);
        }
    },
    CHEF_KISS("Chef's Kiss", 3.4f, false) {
        @Override void pose(Rig r, float t) {
            // Fingertips together, a kiss on them, and the hand opens to the sky.
            float up = ease(t / 0.45f) * (1f - ease((t - 1.3f) / 0.16f)), kiss = jab((t - 0.95f) / 0.4f), out = snap((t - 1.3f) / 0.35f) * (1f - ease((t - 2.85f) / 0.4f)), nod = out * Math.max(0f, sin((t - 1.8f) * 8f));
            r.lean = 0.08f * up + 0.06f * kiss - 0.14f * out;
            r.up = 0.9f * out;
            r.side = -0.8f * out;
            r.turn = 0.1f * up - 0.18f * out;
            r.headX = 0.12f * up + 0.14f * kiss - 0.22f * out + 0.1f * nod;
            r.headZ = 0.14f * out;
            r.right(-2.16f * up - 1.75f * out, -0.6f * up + 0.25f * out, 0.06f + 0.55f * out);
            r.left(0.3f * up + 0.2f * out, 0.3f * up, 0.1f + 0.22f * out);
            r.rightLeg(0f, 0.05f);
            r.leftLeg(-0.14f * out, 0.08f);
        }
    },
    PROPOSE("Antrag", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Down on one knee, the box comes out, opens, and now the waiting.
            float in = ease(t / 0.6f), show = ease((t - 0.55f) / 0.45f), hope = show * sin(t * 2.2f);
            r.lean = 0.12f * in;
            r.headX = -0.32f * show;
            r.headZ = 0.09f * hope;
            r.shoulders = 0.5f * show;
            r.right((-0.5f * in - 0.98f * show), -0.36f * show, 0.03f);
            r.left((-0.5f * in - 0.92f * show), 0.42f * show, 0.03f);
            r.rightLeg(1.32f * in, 0.05f);
            r.leftLeg(-1.12f * in, 0.05f);
        }
        @Override void props(Props h, float t) {
            float open = ease((t - 1.05f) / 0.3f), f = 1f + 0.25f * sin(t * 5f);
            if (t < 0.45f) return;
            h.right(1.6f, 0f, 3.2f, 4.2f, 3.6f, 2.4f, 0f, 0xFF8E1F3F, false);
            h.right(1.6f, 0f, 4.5f, 3.4f, 2.8f, 0.3f, 0f, 0xFF2B0E18, false);
            h.right(1.6f, lerp(0f, 1.9f, open), lerp(5.1f, 6.4f, open), 4.2f, lerp(3.6f, 0.9f, open), lerp(1.2f, 3.6f, open), 0f, 0xFFA5284B, false);
            if (open > 0.5f) {
                h.right(1.6f, -0.2f, 5.2f, 1.7f, 0.5f, 1.3f, 0f, 0xFFFFCB45, true);
                h.right(1.6f, -0.2f, 6.3f, 1.2f * f, 1f * f, 1.2f * f, 0f, 0xFFBDF4FF, true);
            }
        }
    },
    SNOWBALL("Schneeball", 3.6f, false) {
        @Override void pose(Rig r, float t) {
            // Scoop it up, press it round, wind up, throw, and laugh about it.
            float low = ease(t / 0.4f) * (1f - ease((t - 0.7f) / 0.35f)), press = ease((t - 0.75f) / 0.3f) * (1f - ease((t - 1.6f) / 0.2f)), rub = press * sin(t * 19f);
            float wind = ease((t - 1.6f) / 0.35f) * (1f - ease((t - 2.05f) / 0.12f)), off = snap((t - 2.05f) / 0.25f) * (1f - ease((t - 2.6f) / 0.35f)), joy = ease((t - 2.65f) / 0.25f), ha = joy * Math.abs(sin(t * 13f));
            r.lean = 0.95f * low + 0.1f * press - 0.2f * wind + 0.38f * off - 0.08f * joy;
            r.turn = 0.55f * wind - 0.4f * off;
            r.up = 0.8f * ha;
            r.headX = -0.15f * low + 0.25f * press - 0.12f * joy;
            r.headY = -0.5f * wind + 0.35f * off;
            r.right(-1.2f * low - 1.3f * press - 2.75f * wind - 0.85f * off - 0.75f * joy, (-0.5f + 0.1f * rub) * press - 0.3f * off - 0.65f * joy, 0.35f * wind + 0.05f);
            r.left(-1.2f * low - (1.3f + 0.06f * rub) * press - 1.4f * wind + 0.5f * off - 0.75f * joy, (0.5f + 0.1f * rub) * press + 0.65f * joy, 0.2f * off + 0.05f);
            r.rightLeg(-0.35f * low + 0.42f * wind - 0.2f * off, 0.06f);
            r.leftLeg(0.3f * low - 0.42f * wind + 0.35f * off, 0.06f);
        }
        @Override void props(Props h, float t) {
            float size = 1.4f + 1.9f * ease((t - 0.6f) / 0.8f), fly = t - 2.17f;
            if (t > 0.45f && fly < 0f) {
                h.right(0.6f, -0.9f, 0.8f, size, size, size, 0.3f, 0xFFF4FAFF, false);
                h.right(0.6f, -0.9f, 0.8f, size * 1.15f, size * 0.7f, size * 0.7f, 0.9f, 0xFFDCEBFA, false);
            }
            if (fly >= 0f && fly < 0.62f) h.ground(-3f + 4f * fly, 27f + 18f * fly - 95f * fly * fly, 9f + 150f * fly, 3.3f, 3.3f, 3.3f, fly * 14f, 0xFFF4FAFF, false);
        }
    },
    UMBRELLA("Regenschirm", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Dry underneath; now and then a hand goes out to see if it still rains.
            float in = ease(t / 0.4f), s = sin(t * 2.1f), p = t % 7f, feel = ease((p - 3f) / 0.4f) * (1f - ease((p - 5.4f) / 0.4f));
            r.freeLegs = true;
            r.side = 0.8f * s * in;
            r.tilt = 0.03f * s * in;
            r.headX = -0.24f * feel;
            r.headY = 0.42f * feel + 0.12f * sin(t * 0.7f) * (1f - feel);
            r.headZ = 0.06f * s;
            r.right((-1.5f + 0.03f * s) * in, -0.22f * in, 0f);
            r.left(-1.35f * feel, -0.35f * feel, 0.1f + 0.05f * s);
        }
        @Override void props(Props h, float t) {
            float up = ease((t - 0.15f) / 0.4f), a = t * 0.9f, z = 16.5f, w = 0.25f + 0.75f * up;
            h.right(0f, 0.8f, 7f, 0.8f, 0.8f, 20f, 0f, 0xFFE9DDE6, false);
            h.right(0f, 0.8f, -3.4f, 1.3f, 1.3f, 2.4f, 0f, 0xFF7A4A35, false);
            for (int i = 0; i < 2; i++) {
                float b = a + i * 0.7854f;
                int c = i == 0 ? 0xFFFF6FB5 : 0xFFFFD3E8;
                h.right(0f, 0.8f, z - 1.6f + 0.05f * i, 21f * w, 21f * w, 0.9f, b, c, false);
                h.right(0f, 0.8f, z - 0.7f + 0.05f * i, 17f * w, 17f * w, 1f, b, c, false);
                h.right(0f, 0.8f, z + 0.3f + 0.05f * i, 12f * w, 12f * w, 1f, b, c, false);
            }
            h.right(0f, 0.8f, z + 1.2f, 5f * w, 5f * w, 0.9f, a, 0xFFFF6FB5, false);
            h.right(0f, 0.8f, z + 2.4f, 0.9f, 0.9f, 1.8f, 0f, 0xFFE9DDE6, false);
        }
    },
    VIOLIN("Kleinste Geige", 0f, true) {
        @Override void pose(Rig r, float t) {
            // The smallest violin of the world plays just for you.
            float in = ease(t / 0.4f), bow = sin(t * 3.4f + 0.7f * sin(t * 1.3f)), s = sin(t * 1.7f);
            r.side = 1.1f * s * in;
            r.tilt = 0.06f * s * in;
            r.lean = 0.1f * in;
            r.shoulders = 0.6f * in;
            r.headX = 0.16f * in + 0.04f * bow;
            r.headY = 0.22f * in;
            r.headZ = (0.24f + 0.05f * s) * in;
            r.left(-1.55f * in, 0.18f * in, 0.05f);
            r.right((-1.5f + 0.05f * bow) * in, (-0.55f + 0.2f * bow) * in, 0f);
            r.rightLeg(0f, 0.05f);
            r.leftLeg(-0.14f * in, 0.09f);
        }
        @Override void props(Props h, float t) {
            h.left(0f, 2f, 2.7f, 2.6f, 1.7f, 0.8f, 0f, 0xFFB5602B, false);
            h.left(0f, 0.4f, 2.7f, 1.8f, 1.6f, 0.8f, 0f, 0xFF9C4F21, false);
            h.left(0f, -0.9f, 2.7f, 2.4f, 1.5f, 0.8f, 0f, 0xFFB5602B, false);
            h.left(0f, -3f, 2.9f, 0.6f, 3.2f, 0.5f, 0f, 0xFF3B2416, false);
            h.left(0f, -0.6f, 3.2f, 0.4f, 6f, 0.12f, 0f, 0xFFF3E6C8, false);
            h.right(3.2f, -0.4f, 2.9f, 9f, 0.4f, 0.4f, 0f, 0xFF5A3420, false);
            h.right(3.2f, -0.4f, 2.5f, 8.2f, 0.2f, 0.2f, 0f, 0xFFF6F1EA, false);
        }
    },
    MIC_DROP("Mic Drop", 3.8f, false) {
        @Override void pose(Rig r, float t) {
            // Arm out, fingers open, and there is nothing left to say.
            float out = snap(t / 0.4f) * (1f - ease((t - 1.35f) / 0.3f)), drop = jab((t - 0.78f) / 0.35f), cool = ease((t - 1.45f) / 0.35f), nod = cool * Math.max(0f, sin((t - 2f) * 7f));
            r.lean = -0.06f * out - 0.12f * cool;
            r.up = 0.6f * drop;
            r.turn = 0.55f * cool;
            r.side = 0.9f * cool;
            r.headX = 0.1f * out - 0.2f * cool + 0.14f * nod;
            r.headY = 0.12f * out + 0.2f * cool;
            r.right(-1.5f * out - 1.02f * cool, 0.1f * out - 0.78f * cool, 0.05f + 0.12f * drop);
            r.left(-0.92f * cool, 0.82f * cool, 0.08f);
            r.rightLeg(-0.1f * cool, 0.05f);
            r.leftLeg(0.12f * cool, 0.08f);
        }
        @Override void props(Props h, float t) {
            float fall = t - 0.85f;
            if (fall < 0f) {
                h.right(0f, -1.1f, 0f, 4.2f, 1.2f, 1.2f, 0f, 0xFF2A2630, false);
                h.right(-3f, -1.1f, 0f, 2.1f, 2.1f, 2.1f, 0f, 0xFFC9CED8, false);
                return;
            }
            // Down, a small bounce, and there it lies.
            float y = fall < 0.38f ? 21f - 138f * fall * fall : Math.max(0f, 5f * sin((fall - 0.38f) / 0.3f * PI)) * (fall < 0.68f ? 1f : 0f);
            float a = fall < 0.68f ? fall * 9.2f : 6.283f;
            h.ground(-5f, y + 1f, 10.5f, 4.2f, 1.2f, 1.2f, a, 0xFF2A2630, false);
            h.ground(-5f - 3f * (float) Math.cos(a), y + 1.1f - 3f * sin(a), 10.5f, 2.1f, 2.1f, 2.1f, a, 0xFFC9CED8, false);
        }
    };

    private static final float PI = (float) Math.PI;
    /** How long it moves in and out of the pose, in seconds. */
    private static final float EASE = 0.22f;
    private static final Rig RIG = new Rig();

    private final String label;
    private final float duration;
    private final boolean looping;

    Emote(String label, float duration, boolean looping) {
        this.label = label;
        this.duration = duration;
        this.looping = looping;
    }

    public String label() { return label; }

    /** Goes on while the player walks and runs. */
    public boolean moves() {
        return switch (this) {
            case SPARKLER, COFFEE, POPCORN, PHONE, KARAOKE, AURA, UMBRELLA, TIPTOE, SKIP, SWAGGER, STAGGER, TREX, CONGA, SLOWMO, ROCKET, NINJA, MOONWALK, ZOMBIE, PENGUIN, PLANE, MONKEY, CRAB, RIDER, CHICKEN,
                    ROBOT, SKATE, CATWALK, GRIDDY, SHUFFLE, SURF -> true;
            default -> false;
        };
    }

    /** The emote with this name ("DANCE"), or null for an unknown one. */
    public static Emote byName(String name) {
        for (Emote e : values()) if (e.name().equals(name)) return e;
        return null;
    }
    public boolean isLooping() { return looping; }
    public float duration() { return duration; }
    public boolean isOver(float t) { return !looping && t >= duration; }

    /** Poses the model t seconds into the emote, easing in at the start and out at the end. */
    public void apply(PlayerModel model, float t) {
        float blend = ease(t / EASE);
        if (!looping) blend = Math.min(blend, ease((duration - t) / EASE));
        RIG.clear();
        pose(RIG, t);
        RIG.apply(model, blend);
    }

    /**
     * The same figure as flat strokes, for the small pictures on the emote wheel. Six of them: body,
     * head, right and left arm, right and left leg, each as x1, y1, x2, y2 and depth. Seen from the
     * front and a little from above, in skin pixels, with the feet at about y 24.
     */
    public float[][] strokes(float seconds) {
        float t = looping ? seconds : seconds % (duration + 0.6f), blend = ease(t / EASE);
        if (!looping) blend = Math.min(blend, ease((duration - t) / EASE));
        RIG.clear();
        float[][] rest = RIG.strokes();
        pose(RIG, t);
        float[][] now = RIG.strokes();
        for (int i = 0; i < now.length; i++) for (int k = 0; k < 5; k++) now[i][k] = lerp(rest[i][k], now[i][k], blend);
        return now;
    }

    abstract void pose(Rig rig, float t);

    /** What it holds in its hands at that moment, and what stands or flies around it. */
    void props(Props props, float t) {}

    /** The things of this emote t seconds into it; empty for most. */
    public Props held(float t) {
        Props props = new Props();
        if (looping || t < duration) props(props, t);
        return props;
    }

    /**
     * Boxes at a hand, the head or the ground, in skin pixels with y up and +z to the front. A hand's zero is
     * the middle of its end; with the arm held out ahead, +z is up there. {@code turn} is around z.
     */
    public static final class Props {
        public final List<Box> right = new ArrayList<>(0), left = new ArrayList<>(0), head = new ArrayList<>(0), ground = new ArrayList<>(0);

        void right(float x, float y, float z, float w, float h, float d, float turn, int color, boolean glow) { right.add(new Box(x - 1f, y - 10f, z, w, h, d, turn, color, glow)); }
        void left(float x, float y, float z, float w, float h, float d, float turn, int color, boolean glow) { left.add(new Box(x + 1f, y - 10f, z, w, h, d, turn, color, glow)); }
        void head(float x, float y, float z, float w, float h, float d, float turn, int color, boolean glow) { head.add(new Box(x, y, z, w, h, d, turn, color, glow)); }
        void ground(float x, float y, float z, float w, float h, float d, float turn, int color, boolean glow) { ground.add(new Box(x, y - 24f, z, w, h, d, turn, color, glow)); }
    }

    /** Where a point at a hand is at that moment, in blocks: to the right, up from the feet, ahead. */
    float[] atHand(float t, boolean rightHand, float x, float y, float z) {
        RIG.clear();
        pose(RIG, t);
        return RIG.atHand(rightHand, x, y, z);
    }

    static float sin(float v) { return (float) Math.sin(v); }

    /** 0 to 1, starting and ending softly. */
    static float ease(float v) {
        v = Math.max(0f, Math.min(1f, v));
        return v * v * (3f - 2f * v);
    }

    /** 0 to 1 with a small overshoot, for movements with some force behind them. */
    static float snap(float v) {
        v = Math.max(0f, Math.min(1f, v)) - 1f;
        return 1f + 2.4f * v * v * v + 1.4f * v * v;
    }

    static float lerp(float a, float b, float k) { return a + (b - a) * k; }

    /** Out and back again within 0 to 1. */
    static float jab(float v) { return v <= 0f || v >= 1f ? 0f : sin(PI * ease(v)); }

    /** The robot's pose at a beat, -1 to 1. */
    static float robot(float beat) {
        int i = Math.floorMod((int) beat, 4);
        return i == 0 ? 1f : i == 1 ? -0.4f : i == 2 ? -1f : 0.5f;
    }

    /** The figure an emote moves; lengths are skin pixels. */
    static final class Rig {
        /** The hips: up and to the player's left. The back bends forward, turns and tilts above them; spin turns everything. */
        float up, side, lean, turn, tilt, spin, shoulders;
        float headX, headY, headZ;
        /** Off its feet: up alone says how high the hips are. */
        boolean air;
        /** The legs walk and stand as the game has them. */
        boolean freeLegs;
        private float rax, ray, raz, lax, lay, laz, rlx, rlz, llx, llz;

        void clear() {
            up = side = lean = turn = tilt = spin = shoulders = headX = headY = headZ = 0f;
            air = freeLegs = false;
            rax = ray = raz = lax = lay = laz = rlx = rlz = llx = llz = 0f;
        }

        void right(float x, float y, float out) { rax = x; ray = y; raz = out; }
        void left(float x, float y, float out) { lax = x; lay = y; laz = -out; }
        void rightLeg(float x, float out) { rlx = x; rlz = out; }
        void leftLeg(float x, float out) { llx = x; llz = -out; }
        void legs(float right, float left, float out) { rightLeg(right, out); leftLeg(left, out); }

        void apply(PlayerModel m, float blend) {
            float yaw = turn + spin;
            float hipY = hipY(), hipX = side;
            at(m.body, hipX, hipY, 0f, -12f, yaw, blend);
            turn(m.body, lean, yaw, tilt, blend);
            at(m.head, hipX, hipY, 0f, -12f, yaw, blend);
            turn(m.head, lean * 0.4f + headX, yaw + headY, tilt * 0.4f + headZ, blend);
            at(m.rightArm, hipX, hipY, -5f, -10f - shoulders, yaw, blend);
            turn(m.rightArm, lean + rax, yaw + ray, tilt + raz, blend);
            at(m.leftArm, hipX, hipY, 5f, -10f - shoulders, yaw, blend);
            turn(m.leftArm, lean + lax, yaw + lay, tilt + laz, blend);
            // The legs hang from the hips and only turn along with a spin.
            float c = (float) Math.cos(spin), s = sin(spin);
            move(m.rightLeg, hipX - 1.9f * c, hipY, 1.9f * s, blend);
            if (!freeLegs) turn(m.rightLeg, rlx, spin, rlz, blend);
            move(m.leftLeg, hipX + 1.9f * c, hipY, -1.9f * s, blend);
            if (!freeLegs) turn(m.leftLeg, llx, spin, llz, blend);
        }

        float[] atHand(boolean rightHand, float x, float y, float z) {
            float yaw = turn + spin, ax = lean + (rightHand ? rax : lax), ay = yaw + (rightHand ? ray : lay), az = tilt + (rightHand ? raz : laz);
            float[] p = joint(side, hipY(), rightHand ? -5f : 5f, -10f - shoulders, yaw);
            // The point in the arm's own space (y down, front to -z), then turned like ModelPart does.
            float px = x + (rightHand ? -1f : 1f), py = 10f - y, pz = -z;
            float y1 = py * (float) Math.cos(ax) - pz * sin(ax), z1 = py * sin(ax) + pz * (float) Math.cos(ax);
            float x2 = px * (float) Math.cos(ay) + z1 * sin(ay), z2 = -px * sin(ay) + z1 * (float) Math.cos(ay);
            float x3 = x2 * (float) Math.cos(az) - y1 * sin(az), y3 = x2 * sin(az) + y1 * (float) Math.cos(az);
            float k = 0.9375f / 16f;
            return new float[]{-(p[0] + x3) * k, (24f - p[1] - y3) * k, -(p[2] + z2) * k};
        }

        float[][] strokes() {
            float yaw = turn + spin, c = (float) Math.cos(spin), s = sin(spin), hipY = hipY();
            return new float[][]{
                    stroke(joint(side, hipY, 0f, -12f, yaw), lean, yaw, tilt, 12f),
                    stroke(joint(side, hipY, 0f, -12f, yaw), lean * 0.4f + headX, yaw + headY, tilt * 0.4f + headZ, -8f),
                    stroke(joint(side, hipY, -6f, -11f - shoulders, yaw), lean + rax, yaw + ray, tilt + raz, 11f),
                    stroke(joint(side, hipY, 6f, -11f - shoulders, yaw), lean + lax, yaw + lay, tilt + laz, 11f),
                    stroke(new float[]{side - 2f * c, hipY, 2f * s}, rlx, spin, rlz, 12f),
                    stroke(new float[]{side + 2f * c, hipY, -2f * s}, llx, spin, llz, 12f)};
        }

        /** From a joint along the part's own length; what comes towards the viewer (z below 0) is drawn lower and a little aside. */
        private static float[] stroke(float[] from, float x, float y, float z, float length) {
            float up = length * (float) Math.cos(x), out = length * sin(x), over = out * sin(y), cz = (float) Math.cos(z), sz = sin(z);
            float ex = from[0] + over * cz - up * sz, ey = from[1] + over * sz + up * cz, ez = from[2] + out * (float) Math.cos(y);
            return new float[]{from[0] - from[2] * 0.22f, from[1] - from[2] * 0.3f, ex - ez * 0.22f, ey - ez * 0.3f, (from[2] + ez) / 2f};
        }

        /** With both legs spread the hips come down, so the feet stay on the ground. */
        private float hipY() {
            float reach = Math.max((float) (Math.cos(rlx) * Math.cos(rlz)), (float) (Math.cos(llx) * Math.cos(llz)));
            return 12f - up + (air || up < -2f ? 0f : 12f * (1f - reach));
        }

        /** Puts a part where (x, y) of the straight back ends up, measured from the hips; same order as ModelPart: x, then y, then z. */
        private void at(ModelPart part, float hipX, float hipY, float x, float y, float yaw, float blend) {
            float[] p = joint(hipX, hipY, x, y, yaw);
            move(part, p[0], p[1], p[2], blend);
        }

        private float[] joint(float hipX, float hipY, float x, float y, float yaw) {
            float cx = (float) Math.cos(lean), sx = sin(lean), cy = (float) Math.cos(yaw), sy = sin(yaw), cz = (float) Math.cos(tilt), sz = sin(tilt);
            float y1 = y * cx, z1 = y * sx;
            float x2 = x * cy + z1 * sy, z2 = -x * sy + z1 * cy;
            return new float[]{hipX + x2 * cz - y1 * sz, hipY + x2 * sz + y1 * cz, z2};
        }

        private static void move(ModelPart part, float x, float y, float z, float blend) {
            part.x += (x - part.x) * blend;
            part.y += (y - part.y) * blend;
            part.z += (z - part.z) * blend;
        }

        private static void turn(ModelPart part, float x, float y, float z, float blend) {
            part.xRot += (x - part.xRot) * blend;
            part.yRot += (y - part.yRot) * blend;
            part.zRot += (z - part.zRot) * blend;
        }
    }
}
