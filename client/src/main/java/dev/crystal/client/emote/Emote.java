package dev.crystal.client.emote;

import dev.crystal.client.util.CosmeticLoadout.Box;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The emotes. Each one moves a small figure ({@link Rig}): hips, back, head and
 * limbs, so the whole body takes part and arms and head stay on the shoulders
 * when the back bends. Angles are radians; an arm at x = -PI points straight
 * up, at -PI/2 straight ahead, and a positive {@code out} lifts it sideways.
 *
 * The names are also what the server and the launcher know the emotes by.
 * Also compiled into the 1.8.9 client (client-1.8.9/build.gradle), so only syntax of Java 8 here.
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
    BLOOM("Aufblühen", 6.2f, false) {
        @Override void pose(Rig r, float t) {
            // Curled up like a bud, then everything opens at once; a slow turn of the arms while the flowers stand.
            float bud = ease(t / 0.6f) * (1f - ease((t - 1.05f) / 0.35f)), open = snap((t - 1.1f) / 0.55f) * (1f - ease((t - 5.5f) / 0.6f));
            float sway = open * sin((t - 1.1f) * 1.9f), breath = open * sin(t * 3.1f);
            r.lean = 0.75f * bud - 0.13f * open;
            r.up = 1.4f * open + 0.4f * breath;
            r.side = 0.9f * sway;
            r.tilt = 0.06f * sway;
            r.shoulders = 0.9f * bud;
            r.headX = 0.5f * bud - 0.28f * open;
            r.headZ = 0.1f * sway;
            r.right(-1.45f * bud - 0.25f * open, -0.75f * bud, 0.05f + (1.95f + 0.16f * breath) * open);
            r.left(-1.45f * bud - 0.25f * open, 0.75f * bud, 0.05f + (1.95f - 0.16f * breath) * open);
            r.rightLeg(-0.1f * open, 0.05f + 0.06f * open);
            r.leftLeg(0.12f * open, 0.05f + 0.06f * open);
        }
        @Override void props(Props h, float t) {
            // Eight blossoms around the player, one after the other: the stalk grows, then five petals fold out.
            for (int i = 0; i < 8; i++) {
                float at = 1.15f + i * 0.09f, away = 1f - ease((t - 5.5f) / 0.5f), grow = ease((t - at) / 0.45f) * away, open = snap((t - at - 0.3f) / 0.45f) * away;
                if (grow > 0.02f) {
                    float angle = i * PI / 4f + 0.35f, far = 15f + 3.5f * (i % 2), x = sin(angle) * far, z = sin(angle + PI / 2f) * far, tall = (6f + 3f * (i % 3)) * grow, lean = 0.12f * sin(t * 2f + i);
                    int color = i % 3 == 0 ? 0xFFFFB3D4 : i % 3 == 1 ? 0xFFFF7DB6 : 0xFFFFE3EF;
                    h.ground(x, tall / 2f, z, 0.6f, tall, 0.6f, 0f, 0xFF5FA052, false);
                    h.ground(x + 0.9f, tall * 0.45f, z, 1.8f * grow, 0.8f, 0.5f, 0.6f, 0xFF6FB55E, false);
                    for (int k = 0; k < 5; k++) {
                        float turn = k * PI * 0.4f + lean, out = 0.6f + 1.5f * open;
                        h.ground(x + sin(turn) * out, tall + sin(turn + PI / 2f) * out, z, 0.5f + 1.7f * open, 1f + 1.9f * open, 0.5f, -turn, color, true);
                    }
                    h.ground(x, tall, z, 1.2f, 1.2f, 0.9f, 0.78f, 0xFFFFD75E, true);
                }
            }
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
    },
    TOAST("Anstoßen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // The glass goes up to everyone around, then a sip.
            float in = ease(t / 0.4f), p = t % 5.2f, up = snap((p - 0.5f) / 0.45f) * (1f - ease((p - 1.9f) / 0.4f)), sip = ease((p - 2.4f) / 0.45f) * (1f - ease((p - 3.8f) / 0.4f)), s = sin(t * 1.6f);
            r.freeLegs = true;
            r.up = 0.9f * up;
            r.side = 0.7f * s * in;
            r.lean = -0.08f * up - 0.12f * sip;
            r.turn = 0.35f * sin(p * 2.2f) * up;
            r.headX = -0.18f * up - 0.32f * sip;
            r.headY = 0.25f * sin(t * 0.7f) * (1f - sip) * in;
            r.headZ = 0.08f * s * in;
            r.right((-1.25f - 0.95f * up - 0.62f * sip) * in, (-0.22f + 0.1f * up - 0.34f * sip) * in, 0.05f);
            r.left((0.2f - 0.5f * up) * in, 0.3f * in, 0.12f + 0.35f * up);
        }
        @Override void props(Props h, float t) {
            float f = 1f + 0.3f * sin(t * 31f);
            h.right(0f, 0.5f, 0.6f, 2f, 2f, 0.4f, 0f, 0xFFE6F2FF, false);
            h.right(0f, 0.5f, 2.6f, 0.5f, 0.5f, 3.8f, 0f, 0xFFE6F2FF, false);
            h.right(0f, 0.5f, 6f, 2f, 2f, 3.2f, 0f, 0xFFFFD267, true);
            h.right(0f, 0.5f, 7.8f, 2.2f, 2.2f, 0.7f, 0f, 0xFFFFF6DC, true);
            h.right(0.5f * f, 0.5f, 8.8f + 0.5f * f, 0.45f, 0.45f, 0.45f, t * 3f, 0xFFFFFFFF, true);
        }
    },
    THRONE("Thron", 0f, true) {
        @Override void pose(Rig r, float t) {
            // One leg over the other, a cheek on the fist, and a tired wave for the crowd.
            float in = ease(t / 0.5f), p = t % 6f, wave = ease((p - 3f) / 0.4f) * (1f - ease((p - 5.2f) / 0.4f));
            r.up = -3.6f * in;
            r.lean = -0.12f * in;
            r.tilt = -0.07f * in;
            r.headX = 0.08f * in;
            r.headY = (0.12f + 0.35f * wave) * in;
            r.headZ = (0.2f - 0.12f * wave) * in;
            r.left(-2.15f * in, 0.62f * in, 0.05f);
            r.right((-0.55f - 2.1f * wave) * in, -0.1f * (1f - wave) * in, (0.18f - 0.5f * wave + 0.16f * wave * sin(t * 9f)) * in);
            r.rightLeg(-1.32f * in, 0.06f);
            r.leftLeg((-1.62f - 0.05f * sin(t * 2.4f)) * in, -0.16f * in);
        }
        @Override void props(Props h, float t) {
            float y = -9f * (1f - ease(t / 0.45f));
            h.ground(0f, 3.4f + y, -0.6f, 11f, 6.4f, 8f, 0f, 0xFFD9A32C, false);
            h.ground(0f, 6.6f + y, -0.4f, 9f, 0.9f, 7.6f, 0f, 0xFFB3203C, false);
            h.ground(0f, 14f + y, -4.4f, 11f, 22f, 1.6f, 0f, 0xFFD9A32C, false);
            h.ground(0f, 15f + y, -3.5f, 8.4f, 16f, 0.6f, 0f, 0xFFB3203C, false);
            for (int i = -1; i < 2; i += 2) {
                h.ground(6.2f * i, 10.4f + y, -0.4f, 1.6f, 1.4f, 7.6f, 0f, 0xFFF2C24E, false);
                h.ground(6.2f * i, 7.4f + y, 2.6f, 1.4f, 5f, 1.4f, 0f, 0xFFD9A32C, false);
                h.ground(5.2f * i, 26.4f + y, -4.4f, 1.8f, 3.4f, 1.8f, 0f, 0xFFF2C24E, false);
            }
            h.ground(0f, 26.6f + y, -4.4f, 3.6f, 3.6f, 1.5f, 0.785f, 0xFFF2C24E, false);
            h.ground(0f, 26.6f + y, -4f, 1.7f, 1.7f, 1.4f, 0.785f, 0xFFFF5FA8, true);
            h.head(0f, 9f, 0f, 8.6f, 1.4f, 8.6f, 0f, 0xFFF2C24E, false);
            for (int i = 0; i < 4; i++) h.head(i % 2 == 0 ? -3.4f : 3.4f, 10.4f, i < 2 ? 3.4f : -3.4f, 1.6f, 1.8f, 1.6f, 0f, 0xFFF2C24E, false);
        }
    },
    FISHING("Angeln", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Nothing bites, nothing bites, and then a big one.
            float in = ease(t / 0.4f), p = t % 7f, bite = ease((p - 3.6f) / 0.15f) * (1f - ease((p - 4.7f) / 0.2f)), out = snap((p - 4.7f) / 0.35f) * (1f - ease((p - 6.4f) / 0.5f)), shake = bite * sin(t * 38f), s = sin(t * 1.3f);
            r.side = 0.5f * s * (1f - bite) * in;
            r.lean = 0.1f * bite - 0.12f * out;
            r.up = 1.6f * jab((p - 4.75f) / 0.4f);
            r.headX = 0.1f * in - 0.4f * out;
            r.headZ = 0.09f * s * (1f - bite - out) * in;
            r.right((-1.75f + 0.2f * bite - 0.45f * out + 0.04f * shake) * in, -0.12f * in, 0f);
            r.left((-1.5f + 0.2f * bite - 0.45f * out + 0.04f * shake) * in, 0.62f * in, 0f);
            r.rightLeg((0.22f * bite + 0.2f * out) * in, 0.08f);
            r.leftLeg((-0.3f * bite - 0.12f * out) * in, 0.08f);
        }
        @Override void props(Props h, float t) {
            float p = t % 7f, bite = ease((p - 3.6f) / 0.15f) * (1f - ease((p - 4.7f) / 0.2f)), out = ease((p - 4.72f) / 0.35f) * (1f - ease((p - 6.6f) / 0.3f));
            h.right(0f, -1f, 0.4f, 1.1f, 4.6f, 1.1f, 0f, 0xFF3A2A24, false);
            h.right(0.9f, -1.2f, 0.4f, 0.9f, 1.3f, 1.3f, 0f, 0xFFC9CED8, false);
            h.right(0f, -7.5f, 0.6f, 0.7f, 9f, 0.7f, 0f, 0xFFB4783C, false);
            h.right(0f, -15.5f, 0.8f, 0.45f, 8f, 0.45f, 0f, 0xFFD9A35A, false);
            float dip = bite * (0.8f + 0.7f * sin(t * 24f)), y = 0.8f + 0.3f * sin(t * 2.2f) - dip + 17f * out, a = 1.75f - 0.3f * bite + 0.57f * snap((p - 4.7f) / 0.35f) * (1f - ease((p - 6.4f) / 0.5f)), x = -2.6f, z = 29.5f * sin(a);
            h.ground(x, y + 0.5f, z, 1.5f, 0.9f, 1.5f, 0f, 0xFFFFFFFF, false);
            h.ground(x, y + 1.3f, z, 1.5f, 0.9f, 1.5f, 0f, 0xFFE8344A, false);
            float top = 22f - 29.5f * sin(a + PI / 2f), len = Math.max(1f, top - y - 1.5f);
            h.ground(x, y + 1.6f + len / 2f, z, 0.16f, len, 0.16f, 0f, 0xFFF2F6FF, false);
            if (out > 0.02f) {
                float w = 0.35f * sin(t * 26f);
                h.ground(x, y - 2.6f, z, 2.6f, 5.4f, 1.6f, w, 0xFFFF8A3A, false);
                h.ground(x + 3f * sin(w), y - 5.6f, z, 4f, 1.4f, 0.9f, w, 0xFFFFC04A, false);
                h.ground(x - 0.6f, y - 0.9f, z + 0.9f, 0.7f, 0.7f, 0.3f, 0f, 0xFF1D181C, false);
            }
        }
    },
    PAINT("Malen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // A few strokes, a step back with one eye shut, and on it goes.
            float in = ease(t / 0.4f), p = t % 5f, look = ease((p - 3.3f) / 0.4f) * (1f - ease((p - 4.6f) / 0.35f)), a = t * 4.4f, s = sin(a) * (1f - look), c = sin(a * 0.62f) * (1f - look);
            r.lean = (0.1f - 0.2f * look) * in;
            r.side = 0.8f * c * in;
            r.turn = 0.12f * c * in;
            r.headX = 0.06f * in;
            r.headY = -0.12f * c * in;
            r.headZ = (0.05f * s + 0.34f * look) * in;
            r.right((-1.55f - 0.22f * s + 0.3f * look) * in, (-0.2f + 0.3f * c) * in, 0f);
            r.left(-1.0f * in, 0.32f * in, 0.12f * in);
            r.rightLeg(0.12f * look, 0.06f);
            r.leftLeg(-0.12f * look, 0.06f);
        }
        @Override void props(Props h, float t) {
            float g = t % 20f;
            h.right(0f, -1.6f, 0f, 0.6f, 5f, 0.6f, 0f, 0xFFB4783C, false);
            h.right(0f, -4.5f, 0f, 0.9f, 1.2f, 0.9f, 0f, 0xFFFF4FA3, false);
            h.left(0f, 0f, 1.6f, 5.4f, 4.4f, 0.6f, 0f, 0xFFC98F55, false);
            h.left(-1.6f, 0.9f, 2.1f, 1.1f, 1.1f, 0.5f, 0f, 0xFFFF4FA3, false);
            h.left(0f, 1.3f, 2.1f, 1.1f, 1.1f, 0.5f, 0f, 0xFFFFD34D, false);
            h.left(1.6f, 0.8f, 2.1f, 1.1f, 1.1f, 0.5f, 0f, 0xFF4FA8FF, false);
            for (int i = -1; i < 2; i += 2) h.ground(4.6f * i, 11f, 18f, 0.8f, 22f, 0.8f, 0.09f * i, 0xFF8A5A34, false);
            h.ground(0f, 11.6f, 17.6f, 12f, 0.8f, 1.6f, 0f, 0xFF8A5A34, false);
            h.ground(0f, 18f, 17.4f, 14f, 12f, 0.6f, 0f, 0xFFFDFBF5, false);
            // What appears on it: sky, a hill, a trunk and a pink tree.
            if (g > 2f) h.ground(0f, 21.4f, 17.4f, 13f * ease((g - 2f) / 1.5f), 4.4f, 0.9f, 0f, 0xFF9FD8FF, false);
            if (g > 5f) h.ground(0f, 13.8f, 17.4f, 13f * ease((g - 5f) / 1.5f), 2.8f, 0.9f, 0f, 0xFF7FCB6A, false);
            if (g > 8f) h.ground(1.4f, 16.6f, 17.4f, 0.9f, 3.6f * ease((g - 8f) / 1f), 1.1f, 0f, 0xFF7A4A35, false);
            if (g > 10f) h.ground(1.4f, 19.6f, 17.4f, 6f * ease((g - 10f) / 1.4f), 3.6f, 1.3f, 0f, 0xFFFF9FCB, false);
            if (g > 12.5f) h.ground(-4f, 21.8f, 17.4f, 2f, 2f, 1.3f, 0.785f, 0xFFFFD34D, false);
        }
    },
    LASER("Lichtschwert", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Four cuts and a guard, always from the hips.
            float in = ease(t / 0.3f), p = t % 3.2f, a = ease(p / 0.35f) - ease((p - 0.8f) / 0.3f) + ease((p - 1.5f) / 0.3f) - ease((p - 2.2f) / 0.3f), b = jab((p - 0.6f) / 0.5f) + jab((p - 2f) / 0.5f), w = 2f * a - 1f;
            r.turn = 0.5f * w * in;
            r.side = -1.1f * w * in;
            r.lean = (0.12f + 0.22f * b) * in;
            r.tilt = 0.08f * w * in;
            r.headY = -0.42f * w * in;
            r.right((-1.35f - 0.75f * (1f - b)) * in, (-0.35f + 0.55f * w) * in, 0.05f);
            r.left((-1.3f - 0.7f * (1f - b)) * in, (0.5f + 0.4f * w) * in, 0f);
            r.rightLeg((0.35f - 0.3f * a) * in, 0.16f * in);
            r.leftLeg((-0.35f + 0.3f * a) * in, 0.16f * in);
        }
        @Override void props(Props h, float t) {
            float on = snap((t - 0.15f) / 0.3f), f = 1f + 0.06f * sin(t * 61f);
            h.right(0f, 0f, 0f, 1.3f, 1.3f, 5f, 0f, 0xFF3A3D48, false);
            h.right(0f, 0f, 2.5f, 1.7f, 1.7f, 0.8f, 0f, 0xFFC9CED8, false);
            h.right(0f, -0.7f, 0.6f, 0.5f, 0.4f, 0.8f, 0f, 0xFFFF4FA3, true);
            if (on <= 0.02f) return;
            h.right(0f, 0f, 2.9f + 10f * on, 0.8f, 0.8f, 20f * on, 0f, 0xFFFFFFFF, true);
            h.right(0f, 0f, 2.9f + 9.8f * on, 1.5f * f, 1.5f * f, 19.6f * on, 0.785f, 0x90FF6FC0, true);
        }
    },
    HOMERUN("Homerun", 4.6f, false) {
        @Override void pose(Rig r, float t) {
            // Wait for it, a full swing, a hand over the eyes: it is still flying.
            float wind = ease(t / 0.4f) * (1f - ease((t - 1.3f) / 0.14f)), hit = snap((t - 1.3f) / 0.28f) * (1f - ease((t - 2f) / 0.4f)), see = ease((t - 2.1f) / 0.4f);
            r.turn = 0.95f * wind - 1.15f * hit;
            r.lean = 0.14f * wind + 0.1f * hit - 0.14f * see;
            r.up = 0.5f * wind * sin(t * 9f) * (t < 1.2f ? 1f : 0f);
            r.headY = -0.9f * wind + 0.9f * hit;
            r.headX = -0.3f * see;
            r.right(-1.75f * wind - 1.45f * hit - 0.1f * see, 0.2f * wind - 0.55f * hit, 0.1f + 0.3f * wind);
            r.left(-1.55f * wind - 1.45f * hit - 2.35f * see, 0.85f * wind + 0.25f * hit + 0.62f * see, 0f);
            r.rightLeg(0.28f * wind + 0.35f * hit, 0.12f);
            r.leftLeg(-0.28f * wind - 0.35f * hit, 0.12f);
        }
        @Override void props(Props h, float t) {
            float see = ease((t - 2.1f) / 0.4f);
            h.right(0f, 0f, 2f, 0.9f, 0.9f, 7f, 0f, 0xFF3A2A24, false);
            h.right(0f, 0f, 8f, 1.5f, 1.5f, 6f, 0f, 0xFFD9A35A, false);
            h.right(0f, 0f, 13f, 2.2f, 2.2f, 5.4f, 0f, 0xFFE2B06A, false);
            if (t > 0.9f && t < 1.36f) { float k = (t - 0.9f) / 0.46f; h.ground(-2f, 20f - 2.5f * k, 60f - 46f * k, 2f, 2f, 2f, t * 20f, 0xFFFFFFFF, false); }
            if (t >= 1.36f && t < 3f) { float k = t - 1.36f; h.ground(-2f + 10f * k, 17.5f + 62f * k - 9f * k * k, 14f + 130f * k, 2f, 2f, 2f, t * 24f, 0xFFFFFFFF, true); }
        }
    },
    PIZZA("Pizza", 0f, true) {
        @Override void pose(Rig r, float t) {
            // A bite, the cheese pulls, chew with closed eyes.
            float in = ease(t / 0.35f), p = t % 3.4f, bite = ease((p - 0.4f) / 0.3f) * (1f - ease((p - 0.95f) / 0.6f)), chew = p > 1.3f ? sin(t * 15f) : 0f, joy = ease((p - 1.4f) / 0.4f) * (1f - ease((p - 3f) / 0.35f));
            r.freeLegs = true;
            r.up = 0.4f * joy * Math.abs(sin(t * 5f));
            r.lean = 0.1f * bite;
            r.tilt = 0.06f * sin(t * 2.6f) * joy;
            r.headX = 0.14f * bite - 0.14f * joy + 0.05f * chew;
            r.headZ = 0.14f * sin(t * 2.6f) * joy;
            r.right((-1.25f - 0.6f * bite) * in, (-0.35f - 0.15f * bite) * in, 0f);
            r.left((-0.95f - 0.25f * bite) * in, 0.5f * in, 0f);
        }
        @Override void props(Props h, float t) {
            float p = t % 13.6f, left = 1f - 0.26f * (float) Math.floor(p / 3.4f), pull = jab((t % 3.4f - 0.95f) / 0.6f);
            for (int i = 0; i < 4; i++) {
                float w = 6.4f - i * 1.6f, z = 1.4f + i * 1.7f;
                if (i / 4f >= left) continue;
                h.right(0.6f, 0.3f, z, w, 0.6f, 1.7f, 0f, i == 0 ? 0xFFC98A45 : 0xFFFFCB4A, false);
                if (i > 0 && i < 3) h.right(0.6f + (i == 1 ? 1.2f : -0.5f), -0.1f, z, 1.4f, 0.4f, 1.3f, 0f, 0xFFD8382E, false);
            }
            if (pull > 0.05f) h.right(0.6f, 0.9f, 7f + 1.5f * pull, 0.5f, 0.3f, 4f * pull, 0f, 0xFFFFE08A, false);
        }
    },
    BOOMBOX("Ghettoblaster", 0f, true) {
        @Override void pose(Rig r, float t) {
            // On the shoulder, and every step on the beat.
            float in = ease(t / 0.4f), b = t * 5.6f, s = sin(b), d = Math.abs(sin(b));
            r.freeLegs = true;
            r.up = -0.9f * d * in;
            r.side = 1.3f * s * in;
            r.tilt = 0.09f * s * in;
            r.turn = 0.16f * s * in;
            r.headX = 0.22f * d * in;
            r.headZ = (-0.12f + 0.08f * s) * in;
            r.right(-3f * in, 0f, -0.12f * in);
            r.left((-0.5f - 0.5f * d) * in, 0.3f * s * in, (0.3f + 0.2f * s) * in);
        }
        @Override void props(Props h, float t) {
            float b = 1f + 0.16f * Math.abs(sin(t * 5.6f));
            h.right(-0.8f, 4.4f, 0.4f, 4.6f, 6.4f, 12f, 0f, 0xFF2B2B34, false);
            h.right(-0.8f, 0.8f, 0.4f, 1.2f, 0.7f, 9f, 0f, 0xFFC9CED8, false);
            for (int i = -1; i < 2; i += 2) {
                h.right(-3.3f, 4.6f, 0.4f + 3.6f * i, 0.5f, 3.9f * b, 3.9f * b, 0f, 0xFFFF6FB5, false);
                h.right(-3.6f, 4.6f, 0.4f + 3.6f * i, 0.5f, 2f * b, 2f * b, 0f, 0xFF1D181C, false);
            }
            h.right(-3.4f, 3.4f, 0.4f, 0.5f, 1.4f, 2.4f, 0f, 0xFF7FF0FF, true);
        }
    },
    CARPET("Fliegender Teppich", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Cross-legged above the ground, arms folded, leaning into the bends.
            float in = ease(t / 0.6f), s = sin(t * 1.5f), c = sin(t * 2.3f);
            r.air = true;
            r.up = (1.2f + 1.1f * c) * in;
            r.tilt = 0.12f * s * in;
            r.lean = 0.08f * in;
            r.turn = 0.16f * s * in;
            r.headX = -0.1f * in;
            r.headY = 0.2f * s * in;
            r.right(-1.05f * in, -0.85f * in, 0f);
            r.left(-1.2f * in, 0.85f * in, 0f);
            r.rightLeg(-1.45f * in, -0.42f * in);
            r.leftLeg(-1.45f * in, -0.42f * in);
        }
        @Override void props(Props h, float t) {
            float in = ease(t / 0.6f), y = 10.2f * in + 1.1f * sin(t * 2.3f) * in, a = -0.12f * sin(t * 1.5f) * in;
            for (int i = 0; i < 6; i++) {
                float w = y + 0.7f * sin(t * 5f - i * 1.1f) * in, z = 13f - i * 4f;
                h.ground(0f, w, z, 17f, 0.8f, 4.1f, a, i % 5 == 0 ? 0xFFE8B94A : 0xFF8E2A6E, false);
                if (i > 0 && i < 5) h.ground(0f, w + 0.12f, z, 12f, 0.8f, 4.1f, a, i % 2 == 0 ? 0xFFD94F8F : 0xFFB93A7E, false);
            }
            for (int i = 0; i < 4; i++) h.ground(i % 2 == 0 ? -8f : 8f, y - 1f, i < 2 ? 15.6f : -9.6f, 0.9f, 1f, 2f, a, 0xFFFFD98A, false);
        }
    },
    READ("Lesen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Eyes along the lines, a page turns, and one part is really good.
            float in = ease(t / 0.4f), p = t % 5f, page = jab((p - 3.6f) / 0.7f), wow = jab((t % 10f - 6.4f) / 1.5f);
            r.freeLegs = true;
            r.lean = 0.1f * in - 0.12f * wow;
            r.headX = 0.36f * in - 0.2f * wow;
            r.headY = 0.13f * sin(t * 2.6f) * in * (1f - page);
            r.headZ = 0.08f * sin(t * 0.8f) * in;
            r.left((-1.12f - 0.22f * wow) * in, 0.36f * in, 0f);
            r.right((-1.12f - 0.22f * wow - 0.12f * page) * in, (-0.36f - 0.4f * page) * in, 0.1f * page);
        }
        @Override void props(Props h, float t) {
            h.left(-2.6f, -1f, 1.2f, 5.8f, 6.8f, 0.7f, 0.05f, 0xFF7A3AC0, false);
            h.left(-2.5f, -1f, 1.9f, 5.2f, 6.2f, 0.9f, 0.05f, 0xFFFFF8E8, false);
            for (int i = 0; i < 4; i++) h.left(-2.5f, 1f - i * 1.3f, 2.4f, i == 3 ? 2.4f : 4f, 0.35f, 0.1f, 0.05f, 0xFF8A8290, false);
            h.left(-6.4f, -1f, 1.6f, 1.4f, 6.8f, 0.7f, 0.05f, 0xFFFFD34D, false);
        }
    },
    GRILL("Grillmeister", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Turn it, turn it, and one goes high into the air.
            float in = ease(t / 0.4f), p = t % 4.8f, flip = jab((p - 2.6f) / 0.5f), look = jab((p - 2.7f) / 1.5f), s = sin(t * 3.4f);
            r.lean = (0.2f - 0.25f * look) * in;
            r.side = 0.8f * sin(t * 1.7f) * in;
            r.tilt = 0.04f * sin(t * 1.7f) * in;
            r.headX = 0.22f * in - 0.75f * look;
            r.right((-1.32f + 0.07f * s * (1f - look) - 0.6f * flip) * in, (-0.2f + 0.16f * s * (1f - look)) * in, 0f);
            r.left(0.45f * in, -0.35f * in, 0.38f * in);
            r.legs(0f, 0f, 0.07f);
        }
        @Override void props(Props h, float t) {
            float p = t % 4.8f, f = p - 2.75f, up = f > 0f && f < 1.2f ? 33f * f - 27.5f * f * f : 0f, k = 0.5f + 0.5f * sin(t * 17f);
            h.right(0f, -2.6f, 0.2f, 0.7f, 6f, 0.7f, 0f, 0xFF3A2A24, false);
            h.right(0f, -7f, 0f, 2.8f, 3.2f, 0.4f, 0f, 0xFFC9CED8, false);
            h.ground(0f, 11.4f, 15f, 14f, 3.6f, 8f, 0f, 0xFF2B2B34, false);
            h.ground(0f, 13.2f, 15f, 13f, 0.5f, 7f, 0f, 0xFFFF6A2A, true);
            for (int i = 0; i < 6; i++) h.ground(-5.5f + i * 2.2f, 13.7f, 15f, 0.5f, 0.4f, 7.6f, 0f, 0xFF8C8F99, false);
            for (int i = 0; i < 4; i++) h.ground(i % 2 == 0 ? -5.6f : 5.6f, 4.8f, i < 2 ? 12.4f : 17.6f, 0.9f, 9.6f, 0.9f, 0f, 0xFF4A4A55, false);
            h.ground(-3f, 14.5f + up, 14f, 3.4f, 1.2f, 3.4f, up > 0f ? f * 10.47f : 0f, 0xFF7A4226, false);
            h.ground(2f, 14.5f, 16f, 3.4f, 1.2f, 3.4f, 0f, 0xFF8E5030, false);
            h.ground(4.8f, 14.4f, 12.8f, 1.1f, 1.1f, 4.4f, 0f, 0xFFD8582E, false);
            h.ground(1.5f * k, 14f + k, 15f, 1f, 1.6f * k, 1f, 0f, 0xFFFFC23A, true);
        }
    },
    YOYO("Jo-Jo", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Down and up, down and up, and once around the world.
            float in = ease(t / 0.3f), p = t % 5f, spin = ease((p - 3.2f) / 0.2f) * (1f - ease((p - 4.7f) / 0.2f)), y = Math.abs(sin(t * 2.51f)) * (1f - spin);
            r.freeLegs = true;
            r.up = 0.6f * (1f - y) * in;
            r.side = 0.6f * sin(t * 2.5f) * in;
            r.headX = (0.34f * y - 0.1f * spin) * in;
            r.headY = -0.2f * in;
            r.right((-1.3f + 0.3f * y) * in, -0.05f * in, 0.05f);
            r.left(0.3f * in, 0f, 0.3f * in);
        }
        @Override void props(Props h, float t) {
            float p = t % 5f, spin = ease((p - 3.2f) / 0.2f) * (1f - ease((p - 4.7f) / 0.2f)), down = 1.5f + 13f * Math.abs(sin(t * 2.51f)) * (1f - spin), a = (p - 3.2f) * 8.4f;
            // While it circles, the string is short beads along the radius.
            float hy = 19f, hz = 11f, x = -6.2f, r = 10f * spin, oy = spin > 0.02f ? -r * (float) Math.cos(a) : -down, oz = spin > 0.02f ? r * sin(a) : 0f;
            for (int i = 1; i < 9; i++) h.ground(x, hy + oy * i / 9f, hz + oz * i / 9f, 0.22f, spin > 0.02f ? 0.7f : down / 8f, spin > 0.02f ? 0.7f : 0.22f, 0f, 0xFFF6F1EA, false);
            h.ground(x - 0.7f, hy + oy, hz + oz, 0.9f, 3.4f, 3.4f, 0f, 0xFFFF4FA3, false);
            h.ground(x + 0.7f, hy + oy, hz + oz, 0.9f, 3.4f, 3.4f, 0f, 0xFFFF4FA3, false);
            h.ground(x - 1.2f, hy + oy, hz + oz, 0.4f, 1.6f, 1.6f, 0f, 0xFFFFD34D, true);
            h.ground(x + 1.2f, hy + oy, hz + oz, 0.4f, 1.6f, 1.6f, 0f, 0xFFFFD34D, true);
        }
    },
    MAGIC("Zaubertrick", 5.6f, false) {
        @Override void pose(Rig r, float t) {
            // Show the empty hat, tap it twice, and out comes a rabbit.
            float in = ease(t / 0.4f), tap = jab((t - 1.1f) / 0.4f) + jab((t - 1.6f) / 0.4f), up = snap((t - 2.3f) / 0.4f), bow = ease((t - 4.1f) / 0.4f) * (1f - ease((t - 5f) / 0.4f));
            r.lean = 0.08f * in + 0.5f * bow - 0.1f * up;
            r.up = 0.9f * jab((t - 2.3f) / 0.5f);
            r.headX = 0.3f * in - 0.25f * up + 0.2f * bow;
            r.headZ = 0.08f * sin(t * 2f);
            r.left(-1.0f * in, 0.42f * in, 0f);
            r.right((-1.25f + 0.3f * tap - 0.1f * up) * in, -0.32f * in + 0.35f * up, 0.05f + 1.15f * up);
            r.leftLeg(-0.25f * bow, 0.06f);
        }
        @Override void props(Props h, float t) {
            float out = snap((t - 2.25f) / 0.45f), w = 0.14f * sin(t * 8f);
            h.left(0f, -2.4f, 1.6f, 4.8f, 4.8f, 5.4f, 0f, 0xFF1D1A26, false);
            h.left(0f, -2.4f, 4.4f, 7.4f, 7.4f, 0.6f, 0f, 0xFF1D1A26, false);
            h.left(0f, -2.4f, 3.2f, 5f, 5f, 1.1f, 0f, 0xFFE8344A, false);
            h.right(0f, -2.4f, 0f, 0.6f, 6.4f, 0.6f, 0f, 0xFF1D1A26, false);
            h.right(0f, -5.8f, 0f, 0.7f, 1f, 0.7f, 0f, 0xFFFFFFFF, true);
            if (out <= 0.02f) return;
            float z = 2f + 5f * out;
            h.left(0f, -2.4f, z, 3.6f, 3.4f, 3.4f, 0f, 0xFFFDFBFF, false);
            for (int i = -1; i < 2; i += 2) {
                h.left(1f * i, -2.2f, z + 3.4f, 0.9f, 0.8f, 3.8f + w * i, 0f, 0xFFFDFBFF, false);
                h.left(0.9f * i, -4.2f, z + 0.5f, 0.7f, 0.3f, 0.8f, 0f, 0xFF1D181C, false);
            }
            h.left(0f, -4.3f, z - 0.4f, 0.7f, 0.4f, 0.5f, 0f, 0xFFFF93AB, false);
        }
    },
    WEIGHTS("Gewichtheben", 5.4f, false) {
        @Override void pose(Rig r, float t) {
            // Off the floor, to the chest, shaking up over the head, and down with a bang.
            float low = ease(t / 0.4f) * (1f - ease((t - 0.8f) / 0.5f)), chest = ease((t - 0.9f) / 0.45f) * (1f - ease((t - 2f) / 0.45f)), top = ease((t - 2f) / 0.45f) * (1f - ease((t - 4.1f) / 0.22f)), end = ease((t - 4.15f) / 0.25f), shake = (chest * 0.5f + top) * sin(t * 43f);
            r.up = -4.5f * low - 1.6f * jab((t - 1.7f) / 0.45f);
            r.lean = 0.75f * low - 0.08f * chest - 0.06f * top - 0.12f * end;
            r.headX = -0.5f * low - 0.15f * top;
            r.shoulders = 1.6f * top;
            r.right(-0.95f * low - 1.45f * chest - (3.02f - 0.02f * shake) * top - 2.8f * end, 0f, 0.1f - 0.2f * top - 0.65f * end);
            r.left(-0.95f * low - 1.45f * chest - (3.02f + 0.02f * shake) * top - 2.8f * end, 0f, 0.1f - 0.2f * top - 0.65f * end);
            r.rightLeg(-0.75f * low + 0.32f * top, 0.16f + 0.06f * top);
            r.leftLeg(-0.75f * low - 0.38f * top, 0.16f + 0.06f * top);
        }
        @Override void props(Props h, float t) {
            float chest = ease((t - 0.8f) / 0.5f), top = ease((t - 2f) / 0.45f), fall = t - 4.1f, y = 3.6f + 16f * chest + 14.5f * top, z = 9.5f + 1f * chest - 9f * top, a = 0.012f * sin(t * 43f) * (chest + top);
            if (fall > 0f) { y = Math.max(3.6f, 34f - 190f * fall * fall); z = 1.5f + 9f * Math.min(1f, fall / 0.4f); if (fall > 0.4f && fall < 0.7f) y += 2f * sin((fall - 0.4f) / 0.3f * PI); }
            h.ground(0f, y, z, 32f, 0.9f, 0.9f, a, 0xFFC9CED8, false);
            for (int i = -1; i < 2; i += 2) {
                h.ground(12f * i, y + 12f * i * a, z, 1.6f, 7.2f, 7.2f, a, 0xFFE8344A, false);
                h.ground(13.8f * i, y + 13.8f * i * a, z, 1.4f, 5.6f, 5.6f, a, 0xFF3F86F0, false);
                h.ground(15.1f * i, y + 15f * i * a, z, 1f, 3.8f, 3.8f, a, 0xFFFFD34D, false);
            }
        }
    },
    YANDERE("Yandere", 7f, false) {
        @Override void pose(Rig r, float t) {
            // So in love, hands on the cheeks. Then the head tips over and nobody moves. Then as if nothing had been.
            float dark = snap((t - 2.5f) / 0.22f) * (1f - ease((t - 5.1f) / 0.35f)), sweet = ease(t / 0.4f) * (1f - dark), sway = sweet * sin(t * 3.6f);
            float creep = dark * ease((t - 3.4f) / 1.2f);
            r.up = 0.5f * Math.abs(sway);
            r.side = 1.1f * sway;
            r.tilt = 0.08f * sway;
            r.shoulders = 1.2f * sweet;
            r.lean = 0.06f * sweet + (0.1f + 0.2f * creep) * dark;
            r.headX = -0.12f * sweet + (0.18f - 0.24f * creep) * dark;
            r.headZ = 0.14f * sway + 0.55f * dark + 0.03f * creep * sin(t * 40f);
            r.right(-2.2f * sweet - 0.12f * dark, -0.5f * sweet, 0.1f);
            r.left(-2.2f * sweet - 0.12f * dark, 0.5f * sweet, 0.1f);
            r.rightLeg(0f, 0.03f - 0.06f * sweet);
            r.leftLeg(0.22f * Math.max(0f, sway), 0.03f - 0.06f * sweet);
        }
        @Override void props(Props h, float t) {
            // Hearts that go round the head: pink, and for a while very dark.
            float in = ease(t / 0.6f) * (1f - ease((t - 6.5f) / 0.4f));
            boolean dark = t > 2.5f && t < 5.2f;
            for (int i = 0; i < 5; i++) {
                float a = i * PI * 0.4f + t * (dark ? 0.5f : 1.7f), x = 9f * sin(a), z = 9f * sin(a + PI / 2f), y = 5f + 1.6f * sin(t * 2f + i * 2f), k = in * (dark ? 1.35f : 1f);
                int c = dark ? 0xFF8E0A2A : 0xFFFF6FAE;
                h.head(x - 0.45f * k, y, z, 1.2f * k, 2.1f * k, 0.8f * k, 0.785f, c, !dark);
                h.head(x + 0.45f * k, y, z, 1.2f * k, 2.1f * k, 0.8f * k, -0.785f, c, !dark);
            }
            for (int i = -1; i < 2; i += 2) h.head(2.6f * i, 2f, 4.15f, 1.7f, 0.8f, 0.2f, 0f, 0xFFFF7E9C, false);
        }
    },
    KUUDERE("Kuudere", 6.2f, false) {
        @Override void pose(Rig r, float t) {
            // Pushes the glasses up, crosses the arms, one cold look, and turns away with a flick of the hair.
            float push = ease((t - 0.3f) / 0.4f) * (1f - ease((t - 1.6f) / 0.4f)), cross = ease((t - 1.8f) / 0.45f) * (1f - ease((t - 3.8f) / 0.35f));
            float flick = ease((t - 3.9f) / 0.35f) * (1f - snap((t - 4.5f) / 0.3f)), away = ease((t - 4.4f) / 0.45f), look = ease((t - 2.5f) / 0.3f) * (1f - ease((t - 3.5f) / 0.3f));
            r.side = 0.8f * cross;
            r.lean = -0.05f * push - 0.05f * cross;
            r.turn = -0.35f * push * 0.5f + 0.3f * cross + 0.75f * away;
            r.headX = 0.24f * push - 0.16f * cross - 0.16f * away;
            r.headY = 0.12f * push + 0.3f * cross - 0.7f * look + 0.3f * away;
            r.headZ = 0.08f * look - 0.16f * flick;
            r.right(-2.12f * push - 1.02f * cross - 2.3f * flick - 0.1f * away, -0.6f * push - 0.78f * cross + 0.25f * flick, 0.05f + 0.4f * flick + 0.25f * away * (1f - ease((t - 5f) / 0.5f)));
            r.left(-0.95f * push - 0.92f * cross, 0.85f * push + 0.82f * cross, 0.04f);
            r.rightLeg(-0.1f * cross, 0.05f);
            r.leftLeg(0.14f * away, 0.05f);
        }
        @Override void props(Props h, float t) {
            float y = 3.9f + 0.45f * jab((t - 0.7f) / 0.5f), shine = -5f + 14f * ease((t - 1f) / 0.55f);
            for (int i = -1; i < 2; i += 2) {
                h.head(2.05f * i, y + 1f, 4.6f, 3.3f, 0.4f, 0.4f, 0f, 0xFF27304A, false);
                h.head(2.05f * i, y - 1f, 4.6f, 3.3f, 0.4f, 0.4f, 0f, 0xFF27304A, false);
                h.head(3.6f * i, y, 4.6f, 0.4f, 2f, 0.4f, 0f, 0xFF27304A, false);
                h.head(0.6f * i, y, 4.6f, 0.4f, 2f, 0.4f, 0f, 0xFF27304A, false);
                h.head(4.35f * i, y + 0.8f, 2.4f, 0.35f, 0.4f, 4.6f, 0f, 0xFF27304A, false);
            }
            if (shine > -3.6f && shine < 3.6f) h.head(shine, y, 4.75f, 0.8f, 2.3f, 0.25f, 0.35f, 0xFFEAF8FF, true);
        }
    },
    DANDERE("Dandere", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Far too shy: the fingertips meet, the eyes stay on the floor, and now and then both hands go over the face.
            float in = ease(t / 0.4f), p = t % 6.5f, hide = snap((p - 3.6f) / 0.25f) * (1f - ease((p - 5.4f) / 0.45f)), look = ease((p - 2.6f) / 0.3f) * (1f - ease((p - 3.4f) / 0.15f));
            float poke = (1f - hide) * Math.max(0f, sin(t * 7f)), s = sin(t * 1.9f), shake = hide * sin(t * 22f);
            r.side = 0.6f * s * in;
            r.turn = 0.12f * s * in;
            r.lean = (0.1f + 0.14f * hide) * in;
            r.shoulders = (1f + 0.5f * hide) * in;
            r.headX = (0.34f + 0.1f * hide - 0.42f * look) * in;
            r.headY = (0.22f * s * (1f - hide) + 0.05f * shake) * in;
            r.headZ = (0.1f * s + 0.06f * look) * in;
            r.right((-1.12f - 1.12f * hide) * in, (-0.62f + 0.1f * poke + 0.05f * hide) * in, 0f);
            r.left((-1.12f - 1.12f * hide) * in, (0.62f - 0.1f * poke - 0.05f * hide) * in, 0f);
            r.rightLeg(0f, -0.06f * in);
            r.leftLeg(0.12f * in, -0.06f * in);
        }
        @Override void props(Props h, float t) {
            float p = t % 6.5f, hot = p > 3.5f && p < 5.6f ? 1f : 0.75f;
            for (int i = -1; i < 2; i += 2) {
                h.head(2.6f * i, 2f, 4.15f, 2f * hot, 0.9f, 0.2f, 0f, 0xFFFF7E9C, false);
                h.head(2.3f * i, 2f, 4.28f, 0.25f, 0.7f, 0.1f, 0.4f, 0xFFFFC2D0, false);
                h.head(3f * i, 2f, 4.28f, 0.25f, 0.7f, 0.1f, 0.4f, 0xFFFFC2D0, false);
            }
            // A drop of sweat runs down beside the forehead.
            float run = (t * 0.55f) % 1f;
            h.head(-4.3f, 7f - 4f * run, 3f, 0.5f, 1.5f, 1f, 0f, 0xFF9FE0FF, true);
            h.head(-4.3f, 8f - 4f * run, 3f, 0.45f, 0.8f, 0.5f, 0f, 0xFF9FE0FF, true);
        }
    },
    DEREDERE("Deredere", 5.4f, false) {
        @Override void pose(Rig r, float t) {
            // You're here! Waves with both arms, hops, and then hugs somebody made of air, round and round.
            float wave = ease(t / 0.25f) * (1f - ease((t - 1.9f) / 0.3f)), hug = snap((t - 2.2f) / 0.35f) * (1f - ease((t - 4.7f) / 0.35f)), hop = wave * Math.abs(sin(t * 7.5f)), s = sin(t * 15f), sway = hug * sin(t * 5f);
            r.air = hop > 0.05f;
            r.up = 3.2f * hop + 0.4f * hug;
            r.spin = 2f * PI * ease((t - 2.5f) / 1.9f);
            r.lean = -0.06f * wave + 0.06f * hug;
            r.side = 0.8f * sway;
            r.tilt = 0.07f * sway;
            r.shoulders = 1f * hug;
            r.headX = -0.2f * wave - 0.05f * hug;
            r.headZ = 0.06f * wave * s + 0.24f * hug;
            r.right(-0.1f * wave - 1.3f * hug, -0.72f * hug, (2.5f + 0.32f * s) * wave);
            r.left(-0.1f * wave - 1.42f * hug, 0.72f * hug, (2.5f - 0.32f * s) * wave);
            r.rightLeg(0.5f * hop, 0.04f);
            r.leftLeg(0.9f * hop + 0.55f * hug * Math.max(0f, sin(t * 2.6f)), 0.04f);
        }
        @Override void props(Props h, float t) {
            // Between the arms grows one big heart.
            float in = snap((t - 2.3f) / 0.4f) * (1f - ease((t - 4.7f) / 0.3f)), k = in * (1f + 0.1f * sin(t * 11f)), a = 2f * PI * ease((t - 2.5f) / 1.9f);
            if (in < 0.05f) return;
            float x = -11f * sin(a), z = 11f * sin(a + PI / 2f);
            h.ground(x - 1.35f * k, 20f, z, 3.6f * k, 6.2f * k, 2.4f * k, 0.785f, 0xFFFF5C9E, true);
            h.ground(x + 1.35f * k, 20f, z, 3.6f * k, 6.2f * k, 2.4f * k, -0.785f, 0xFFFF5C9E, true);
        }
    },
    LOVE_LETTER("Liebesbrief", 6f, false) {
        @Override void pose(Rig r, float t) {
            // Hidden behind the back, a deep breath, and out with it: head down, both arms forward. Please take it!
            float hold = ease(t / 0.4f) * (1f - ease((t - 1.9f) / 0.3f)), breath = jab((t - 1.2f) / 0.9f), give = snap((t - 2.05f) / 0.3f) * (1f - ease((t - 5.3f) / 0.5f)), peek = ease((t - 3.7f) / 0.3f) * (1f - ease((t - 4.6f) / 0.3f)), s = hold * sin(t * 4f), shake = give * sin(t * 34f);
            r.side = 0.8f * s;
            r.turn = 0.16f * s;
            r.lean = -0.07f * breath + (0.85f - 0.12f * peek) * give;
            r.shoulders = 1.3f * breath + 0.6f * give;
            r.headX = 0.2f * hold - 0.42f * breath + (0.42f - 0.95f * peek) * give;
            r.headY = -0.2f * s;
            r.headZ = 0.12f * peek;
            r.right(0.62f * hold - (2.3f + 0.02f * shake) * give, 0.45f * hold - 0.3f * give, 0.06f * hold);
            r.left(0.62f * hold - (2.3f - 0.02f * shake) * give, -0.45f * hold + 0.3f * give, 0.06f * hold);
            r.rightLeg(0f, 0.03f);
            r.leftLeg(0.2f * Math.max(0f, s), 0.03f);
        }
        @Override void props(Props h, float t) {
            float k = 1f + 0.12f * sin(t * 9f);
            h.right(1.9f, -1.8f, 0.4f, 7.2f, 5f, 0.6f, 0f, 0xFFFFF4F8, false);
            h.right(0.55f, -1f, 0.85f, 4.6f, 0.4f, 0.2f, -0.55f, 0xFFF2BFD2, false);
            h.right(3.25f, -1f, 0.85f, 4.6f, 0.4f, 0.2f, 0.55f, 0xFFF2BFD2, false);
            h.right(1.5f, -2.2f, 1f, 1.1f * k, 1.9f * k, 0.4f, 0.785f, 0xFFFF3D78, true);
            h.right(2.3f, -2.2f, 1f, 1.1f * k, 1.9f * k, 0.4f, -0.785f, 0xFFFF3D78, true);
        }
    },
    CHUUNI("Dunkle Macht", 6.6f, false) {
        @Override void pose(Rig r, float t) {
            // One hand over the eye. The sealed arm wakes up, is held down, breaks free: behold!
            float eye = ease(t / 0.45f) * (1f - ease((t - 1.9f) / 0.3f)), hold = ease((t - 2f) / 0.3f) * (1f - snap((t - 3.7f) / 0.2f)), free = snap((t - 3.75f) / 0.3f) * (1f - ease((t - 6f) / 0.5f)), shake = (hold + 0.25f * free) * sin(t * 46f);
            r.turn = 0.4f * eye - 0.3f * free;
            r.lean = -0.1f * eye + 0.42f * hold - 0.16f * free;
            r.side = 0.9f * eye + 0.15f * shake;
            r.up = -1.2f * hold + 1f * free;
            r.shoulders = 1.2f * hold;
            r.headX = 0.12f * eye + 0.3f * hold - 0.22f * free;
            r.headY = -0.35f * eye + 0.3f * free;
            r.headZ = 0.12f * eye;
            r.right(-2.15f * eye - (1.1f + 0.06f * shake) * hold - 2.75f * free, -0.62f * eye - 0.3f * hold, 0.05f + 0.3f * free);
            r.left(-0.2f * eye - 1.12f * hold - 2.15f * free, 0.95f * hold + 0.62f * free, 0.45f * eye);
            r.rightLeg(-0.25f * eye - 0.3f * hold - 0.35f * free, 0.1f);
            r.leftLeg(0.25f * eye + 0.3f * hold + 0.35f * free, 0.1f);
        }
        @Override void props(Props h, float t) {
            // A circle of signs opens on the ground; the arm carries its fire.
            float in = ease((t - 2.1f) / 0.8f) * (1f - ease((t - 6f) / 0.5f)), big = 0.6f + 0.4f * snap((t - 3.75f) / 0.35f), free = snap((t - 3.75f) / 0.3f) * (1f - ease((t - 6f) / 0.4f));
            if (t > 1.95f) for (int i = 0; i < 3; i++) h.right(0f, 2f + 2.6f * i, 0f, 4.7f, 0.9f, 4.7f, 0f, i == 1 ? 0xFFB44DFF : 0xFFF1ECF5, i == 1);
            if (in > 0.03f) for (int i = 0; i < 24; i++) {
                float a = i * PI / 12f + t * 0.8f, far = 17f * in * big;
                h.ground(sin(a) * far, 0.35f, sin(a + PI / 2f) * far, 2.6f, 0.4f, 2.6f, 0f, i % 2 == 0 ? 0xFF9A35F0 : 0xFF5A1AA8, true);
                if (i % 3 == 0) h.ground(sin(-a) * far * 0.62f, 0.35f + 1.4f * free * (1f + sin(t * 6f + i)), sin(-a + PI / 2f) * far * 0.62f, 1.5f, 1.5f, 1.5f, a, 0xFFE08BFF, true);
            }
            if (free > 0.05f) for (int i = 0; i < 6; i++) {
                float a = i * PI / 3f - t * 7f, w = (3.4f - 0.3f * i) * free;
                h.right(sin(a) * 1.6f, -2f - 2.2f * i, sin(a + PI / 2f) * 1.6f, w, 2.6f, w, a, i % 2 == 0 ? 0xFFB44DFF : 0xFF3B1066, true);
            }
        }
    },
    OJOU("Ohohoho!", 0f, true) {
        @Override void pose(Rig r, float t) {
            // The noble lady laughs at everybody, then hides behind her fan and looks down on them.
            float in = ease(t / 0.4f), p = t % 6f, fan = ease((p - 3.2f) / 0.35f) * (1f - ease((p - 5.6f) / 0.35f)), ha = (1f - fan) * in, bob = ha * Math.abs(sin(t * 9f));
            r.up = 0.5f * bob;
            r.side = 1f * in;
            r.turn = 0.3f * ha - 0.25f * fan * in;
            r.lean = (-0.22f + 0.05f * bob) * ha - 0.04f * fan;
            r.shoulders = 0.9f * bob;
            r.headX = (-0.3f - 0.07f * bob) * ha - 0.1f * fan * in;
            r.headY = 0.35f * fan * in;
            r.headZ = 0.12f * ha + 0.07f * fan * sin(t * 2f);
            r.left(-2.12f * ha - 0.5f * fan * in, 0.42f * ha + 0.95f * fan * in, 0.16f * ha);
            r.right((-0.55f - 0.8f * fan + 0.05f * fan * sin(t * 12f)) * in, (-0.95f + 0.45f * fan) * in, 0f);
            r.rightLeg(-0.14f * in, 0.03f);
            r.leftLeg(0.1f * in, 0.05f);
        }
        @Override void props(Props h, float t) {
            float p = t % 6f, open = 0.12f + 0.88f * ease((p - 3f) / 0.3f) * (1f - ease((p - 5.7f) / 0.3f));
            for (int i = -3; i <= 3; i++) {
                float a = i * 0.4f * open, x = 0f - sin(a) * 4.8f, z = 0.6f + sin(a + PI / 2f) * 4.8f;
                h.right(x, -0.6f + 0.1f * i, z, 2.6f, 0.3f, 6f, 0f, i % 2 == 0 ? 0xFFE8447E : 0xFFFFD3E4, false);
                h.right(0f - sin(a) * 7.6f, -0.6f + 0.1f * i, 0.6f + sin(a + PI / 2f) * 7.4f, 2.3f, 0.4f, 0.9f, 0f, 0xFFFFD34D, true);
            }
            h.right(0f, 0f, 0.4f, 1f, 0.9f, 2f, 0f, 0xFF6B2440, false);
        }
    },
    MAGICAL("Magical Girl", 7f, false) {
        @Override void pose(Rig r, float t) {
            // Up goes the wand, three turns in ribbons of light, and down into the pose everybody knows.
            float call = ease(t / 0.35f) * (1f - ease((t - 1.1f) / 0.3f)), fly = ease((t - 1.1f) / 0.6f) * (1f - ease((t - 3.9f) / 0.4f)), pose = snap((t - 4.2f) / 0.35f), s = sin(t * 2.4f);
            r.air = fly > 0.02f;
            r.up = 7f * fly + 0.4f * s * fly + 0.8f * jab((t - 4.2f) / 0.5f);
            r.spin = 6f * PI * ease((t - 1.1f) / 3f);
            r.lean = -0.1f * call - 0.12f * fly - 0.04f * pose;
            r.side = 1.2f * pose;
            r.tilt = 0.09f * pose;
            r.headX = -0.35f * call - 0.3f * fly;
            r.headZ = 0.2f * pose;
            r.right(-3f * call - 0.3f * fly - 1.62f * pose, -0.1f * pose, 0.05f + 1.5f * fly + 0.3f * pose);
            r.left(-0.15f * call - 0.3f * fly + 0.1f * pose, 0.6f * pose, 0.3f * call + 1.5f * fly + 0.75f * pose);
            r.rightLeg(0.15f * fly, 0.04f);
            r.leftLeg(-0.55f * fly + 0.75f * pose, 0.05f);
        }
        @Override void props(Props h, float t) {
            float f = 1f + 0.18f * sin(t * 8f), fly = ease((t - 1.1f) / 0.5f) * (1f - ease((t - 4.1f) / 0.4f)), star = snap((t - 4.35f) / 0.4f) * (1f - ease((t - 6.4f) / 0.4f));
            // The wand, a star on top with little wings.
            h.right(0f, -4f, 0f, 0.9f, 9f, 0.9f, 0f, 0xFFFFE3F0, false);
            h.right(0f, -9.4f, 0f, 3.4f * f, 3.4f * f, 1.4f, 0f, 0xFFFFD84D, true);
            h.right(0f, -9.4f, 0f, 3.4f * f, 3.4f * f, 1.3f, 0.785f, 0xFFFFF0A8, true);
            for (int i = -1; i < 2; i += 2) h.right(2.6f * i, -8f, 0f, 2.6f, 1.2f, 0.5f, -0.5f * i, 0xFFFFFFFF, true);
            if (fly > 0.03f) for (int i = 0; i < 26; i++) {
                // Two ribbons that climb round the body.
                float a = i * 0.5f - t * 6f + (i % 2) * PI, far = (9f + 1.5f * sin(i * 0.7f)) * fly;
                h.ground(sin(a) * far, 6f + i * 1.25f, sin(a + PI / 2f) * far, 2f, 1f, 2f, 0f, i % 2 == 0 ? 0xFFFF8AC4 : 0xFFA9E4FF, true);
            }
            if (star > 0.03f) for (int i = 0; i < 40; i++) {
                // Behind the pose a big star of light.
                float k = i / 4 * PI / 5f + 0.15f * t, n = k + PI / 5f, u = (i % 4) / 4f, one = (i / 4 % 2 == 0 ? 19f : 9f) * star * (1f - u), two = (i / 4 % 2 == 0 ? 9f : 19f) * star * u;
                h.ground(sin(k) * one + sin(n) * two, 18f + sin(k + PI / 2f) * one + sin(n + PI / 2f) * two, -9f, 2.7f * star, 2.7f * star, 0.8f, 0.785f - k, i % 4 == 0 ? 0xFFFFF0A8 : i / 4 % 2 == 0 ? 0xFFFFD84D : 0xFFFF9CCB, true);
            }
        }
    },
    MOE("Moe Moe Kyun", 5.2f, false) {
        @Override void pose(Rig r, float t) {
            // Heart of hands to the left, to the right, wind up, and kyun!
            float in = ease(t / 0.3f), swing = ease((t - 0.3f) / 0.3f) * (1f - 2f * ease((t - 1.1f) / 0.35f) + ease((t - 1.95f) / 0.3f)), wind = ease((t - 2f) / 0.3f) * (1f - snap((t - 2.55f) / 0.2f)), kyun = snap((t - 2.6f) / 0.25f);
            r.side = 1.5f * swing;
            r.tilt = 0.12f * swing;
            r.turn = 0.3f * swing;
            r.up = 0.8f * Math.abs(swing) - 0.8f * wind + 1.4f * jab((t - 2.6f) / 0.45f);
            r.lean = -0.12f * wind + 0.14f * kyun;
            r.headX = 0.05f * in - 0.12f * kyun;
            r.headZ = 0.2f * swing + 0.2f * kyun;
            r.right((-1.35f + 0.25f * wind - 0.2f * kyun) * in, (-0.55f - 0.12f * wind + 0.06f * kyun) * in, 0f);
            r.left((-1.35f + 0.25f * wind - 0.2f * kyun) * in, (0.55f + 0.12f * wind - 0.06f * kyun) * in, 0f);
            r.rightLeg(0f, 0.02f);
            r.leftLeg(0.25f * Math.max(0f, -swing) + 0.8f * kyun, 0.02f);
        }
        @Override void props(Props h, float t) {
            // The heart grows in front of the hands and flies off.
            float grow = ease((t - 0.3f) / 1.9f), go = Math.max(0f, t - 2.6f), k = (0.45f + 0.75f * grow + 0.35f * go) * (1f - ease((t - 4.1f) / 0.5f)), swing = ease((t - 0.3f) / 0.3f) * (1f - 2f * ease((t - 1.1f) / 0.35f) + ease((t - 1.95f) / 0.3f)), z = 13f + 26f * go, x = 4.2f * swing;
            if (t < 0.3f || k < 0.03f) return;
            h.ground(x - 1f * k, 19.5f, z, 2.7f * k, 4.7f * k, 1.6f * k, 0.785f, 0xFFFF5C9E, true);
            h.ground(x + 1f * k, 19.5f, z, 2.7f * k, 4.7f * k, 1.6f * k, -0.785f, 0xFFFF5C9E, true);
            h.ground(x + 1.4f * k, 20.6f + 0.3f * k, z + 0.9f * k, 0.8f * k, 0.8f * k, 0.3f, 0.785f, 0xFFFFD9E8, true);
        }
    },
    SULK("Schmollen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Squats in the corner under a private rain cloud and draws circles on the floor.
            float in = ease(t / 0.5f), a = t * 3.4f, sigh = jab((t % 6f - 4.4f) / 1.3f);
            r.up = -7.6f * in;
            r.lean = (0.5f - 0.1f * sigh) * in;
            r.shoulders = (0.4f + 1.2f * sigh) * in;
            r.headX = (0.3f - 0.2f * sigh) * in;
            r.headZ = 0.12f * in;
            r.right((-1.05f + 0.09f * sin(a)) * in, (-0.15f + 0.14f * sin(a + PI / 2f)) * in, 0f);
            r.left(-1.2f * in, 0.75f * in, 0f);
            r.rightLeg(-1.35f * in, 0.12f);
            r.leftLeg(-1.35f * in, 0.12f);
        }
        @Override void props(Props h, float t) {
            float in = ease((t - 0.4f) / 0.7f), s = 0.6f * sin(t * 1.3f);
            if (in < 0.03f) return;
            h.ground(s, 29f, 5f, 12f * in, 3.4f * in, 7f * in, 0f, 0xFF6C7386, false);
            h.ground(s - 2f, 31f, 5f, 6.5f * in, 3f * in, 5.4f * in, 0f, 0xFF7E869B, false);
            h.ground(s + 2.8f, 30.6f, 4.6f, 4.4f * in, 2.4f * in, 4.6f * in, 0f, 0xFF737B90, false);
            for (int i = 0; i < 12; i++) {
                float fall = (t * 1.5f + i * 0.37f) % 1f;
                h.ground(s - 4.6f + (i * 3.7f) % 9.4f, 27f - 26f * fall, 2.6f + (i * 2.3f) % 5f, 0.35f, 1.7f, 0.35f, 0f, 0xFF7FC4FF, true);
            }
        }
    },
    IDOL_FAN("Idol-Fan", 0f, true) {
        @Override void pose(Rig r, float t) {
            // First row, a light stick in each hand: over the head, round the sides, and forward on the beat.
            float in = ease(t / 0.3f), p = t % 5.6f, a = t * 9f, s = sin(a), up = 1f - ease((p - 2.6f) / 0.25f) + ease((p - 5.35f) / 0.25f), wheel = 1f - up, bounce = Math.abs(sin(a / 2f));
            r.up = 1f * bounce * in;
            r.lean = (-0.05f * up + 0.2f * wheel) * in;
            r.turn = 0.35f * wheel * s * in;
            r.side = 0.9f * up * s * in;
            r.tilt = 0.07f * up * s * in;
            r.headX = -0.16f * in;
            r.headZ = 0.1f * up * s * in;
            r.right((-0.1f * up - (1.5f + 0.95f * s) * wheel) * in, -0.3f * wheel * in, (2.72f + 0.34f * s) * up * in + 0.1f);
            r.left((-0.1f * up - (1.5f - 0.95f * s) * wheel) * in, 0.3f * wheel * in, (2.72f - 0.34f * s) * up * in + 0.1f);
            r.legs(-0.14f * bounce * wheel, 0.14f * bounce * wheel, 0.12f);
        }
        @Override void props(Props h, float t) {
            boolean pink = t % 2.8f < 1.4f;
            int a = pink ? 0xFFFF5CA8 : 0xFF59D8FF, b = pink ? 0xFF59D8FF : 0xFFFF5CA8;
            h.right(0f, 0.2f, 0f, 1.3f, 3.4f, 1.3f, 0f, 0xFFF4F1F6, false);
            h.right(0f, -5.4f, 0f, 1.5f, 8f, 1.5f, 0f, a, true);
            h.right(0f, -5.4f, 0f, 0.8f, 8.4f, 0.8f, 0f, 0xFFFFFFFF, true);
            h.left(0f, 0.2f, 0f, 1.3f, 3.4f, 1.3f, 0f, 0xFFF4F1F6, false);
            h.left(0f, -5.4f, 0f, 1.5f, 8f, 1.5f, 0f, b, true);
            h.left(0f, -5.4f, 0f, 0.8f, 8.4f, 0.8f, 0f, 0xFFFFFFFF, true);
        }
    },
    SENPAI("Senpai!", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Behind the cherry tree. A look round the trunk, seen? Back again, heart beating.
            float in = ease(t / 0.4f), p = t % 5.4f, peek = ease((p - 0.7f) / 0.5f) * (1f - snap((p - 3.3f) / 0.18f)), wow = peek * ease((p - 1.7f) / 0.3f), beat = jab((t * 2.2f) % 1f) * (1f - peek);
            r.side = (-1.5f + 7.5f * peek) * in;
            r.tilt = 0.26f * peek * in;
            r.lean = 0.1f * in;
            r.shoulders = (0.6f + 0.6f * beat) * in;
            r.headX = (0.12f * (1f - peek) - 0.05f * wow) * in;
            r.headZ = (0.14f * peek + 0.05f * wow * sin(t * 6f)) * in;
            r.right((-1.45f - 0.1f * peek) * in, (0.1f - 0.1f * peek) * in, 0f);
            r.left((-1.5f - 0.62f * wow + 0.1f * beat) * in, (0.15f + 0.4f * wow + 0.35f * (1f - peek)) * in, 0f);
            r.rightLeg(0f, 0.04f);
            r.leftLeg(0.1f * peek, 0.04f);
        }
        @Override void props(Props h, float t) {
            float in = snap(t / 0.45f);
            h.ground(1.5f, 17f * in, 9f, 4.6f, 34f * in, 3.6f, 0f, 0xFF6B3C50, false);
            for (int i = 0; i < 4; i++) h.ground(0.3f + 0.8f * i, (6f + 6.5f * i) * in, 10.85f, 1.5f, 0.6f, 0.2f, 0f, 0xFF3F2230, false);
            h.ground(2f, 37.5f * in, 9f, 15f * in, 5f * in, 10f * in, 0f, 0xFFFFB3D4, false);
            h.ground(0f, 41f * in, 8.5f, 8.5f * in, 3.4f * in, 7f * in, 0f, 0xFFFFC7DF, false);
            h.ground(7f, 36.4f * in, 10.5f, 6.5f * in, 3.6f * in, 6.5f * in, 0f, 0xFFFF9CC6, false);
            for (int i = -1; i < 2; i += 2) h.head(2.6f * i, 2f, 4.15f, 1.7f, 0.8f, 0.2f, 0f, 0xFFFF7E9C, false);
        }
    },
    MINE("Diamanten!", 6f, false) {
        @Override void pose(Rig r, float t) {
            // Four swings at the ore, the block gives way, and the find goes up into the air.
            float in = ease(t / 0.3f), work = in * (1f - ease((t - 2.5f) / 0.25f)), p = t % 0.62f, hit = ease(p / 0.36f) - snap((p - 0.38f) / 0.14f), low = ease((t - 2.7f) / 0.35f) * (1f - ease((t - 3.3f) / 0.3f)), win = snap((t - 3.3f) / 0.4f), hop = win * Math.abs(sin(t * 6.5f));
            r.lean = (0.34f - 0.3f * hit) * work + 0.95f * low - 0.12f * win;
            r.turn = -0.3f * hit * work;
            r.up = 2.2f * hop;
            r.headX = -0.1f * work - 0.3f * low - 0.35f * win;
            r.right((-1.05f - 1.5f * hit) * work - 1.1f * low - 2.95f * win, -0.22f * work, 0.05f + 0.1f * win);
            r.left((-1f - 1.35f * hit) * work - 1.1f * low - 2.95f * win, 0.45f * work, 0.05f + 0.1f * win);
            r.rightLeg(0.3f * work + 0.3f * hop, 0.06f);
            r.leftLeg(-0.3f * work, 0.06f);
        }
        @Override void props(Props h, float t) {
            float k = 1f - ease((t - 2.52f) / 0.16f), s = t < 2.5f ? Math.max(0f, sin((t % 0.62f - 0.5f) * 26f)) * (t % 0.62f > 0.5f ? 0.5f : 0f) : 0f;
            if (k > 0.02f) {
                h.ground(0f, 5f * k, 16f + s, 10f * k, 10f * k, 10f * k, 0f, 0xFF7D7F86, false);
                for (int i = 0; i < 12; i++) h.ground((-3.2f + 3.2f * (i % 3)) * k, (i % 6 < 3 ? 7.4f : 2.8f) * k + (i % 2 == 0 ? 0.6f : 0f), 16f + s + (i < 6 ? -5.1f : 5.1f) * k, 1.9f * k, 1.6f * k, 0.4f, 0f, i % 2 == 0 ? 0xFF58E6E0 : 0xFF9BFAF4, true);
                for (int i = 0; i < 3; i++) h.ground((-2f + 3f * i) * k, 10.1f * k, (14f + 1.8f * i) + s, 1.8f * k, 0.3f, 1.7f * k, 0f, 0xFF58E6E0, true);
            }
            if (t < 2.75f) {
                h.right(0f, 0f, 3f, 1f, 1f, 12f, 0f, 0xFF6B4A2A, false);
                h.right(0f, 0f, 9.2f, 1.3f, 5f, 1.4f, 0f, 0xFF4FE0DA, false);
                h.right(0f, -3.3f, 8.5f, 1.2f, 2.2f, 1.3f, 0f, 0xFF9BFAF4, false);
                h.right(0f, 3.3f, 8.5f, 1.2f, 2.2f, 1.3f, 0f, 0xFF35B9B5, false);
            }
            float up = ease((t - 3.1f) / 0.45f), y = lerp(1.6f, 36.5f, up) + (t > 3.5f ? 2.2f * Math.abs(sin(t * 6.5f)) : 0f);
            if (t > 2.6f) {
                h.ground(0f, y, lerp(15f, 1f, up), 3.6f, 3.6f, 1.6f, 0.785f, 0xFF58E6E0, true);
                h.ground(0f, y + 0.5f, lerp(15f, 1f, up) + 0.5f, 1.9f, 1.9f, 1.2f, 0.785f, 0xFFD6FFFC, true);
            }
        }
    },
    GAMER("Rage Quit", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Deep in the match, closer and closer to the screen, lost, and the keyboard pays for it.
            float in = ease(t / 0.45f), p = t % 7.5f, near = ease((p - 1.5f) / 1.6f) * (1f - ease((p - 4f) / 0.2f)), mad = ease((p - 4f) / 0.2f) * (1f - ease((p - 6.1f) / 0.3f)), slam = Math.abs(sin((p - 4f) * 9f)) * mad, sad = ease((p - 6.1f) / 0.3f) * (1f - ease((p - 7.1f) / 0.35f)), type = (1f - mad - sad) * in;
            r.up = (-3.6f + 1.4f * slam) * in;
            r.lean = (0.08f + 0.24f * near + 0.3f * mad * (1f - slam) - 0.15f * slam + 0.5f * sad) * in;
            r.headX = (-0.06f - 0.12f * near - 0.25f * slam + 0.5f * sad) * in;
            r.headY = 0.09f * sin(t * 3.3f) * type;
            r.headZ = 0.08f * sin(t * 1.9f) * type;
            r.right((-1.1f + 0.05f * sin(t * 23f) * (1f - mad)) * in - 1.45f * slam - 0.5f * sad, (-0.12f + 0.08f * sin(t * 5f) * (1f - mad) - 0.25f * sad) * in, 0.05f);
            r.left((-1.1f + 0.06f * sin(t * 27f + 1f) * (1f - mad)) * in - 1.45f * slam - 0.5f * sad, (0.15f + 0.25f * sad) * in, 0.05f);
            r.rightLeg((-1.45f - 0.1f * slam) * in, 0.12f);
            r.leftLeg((-1.45f + 0.07f * Math.abs(sin(t * 11f)) * type) * in, 0.12f);
        }
        @Override void props(Props h, float t) {
            float p = t % 7.5f, y = -14f * (1f - ease(t / 0.4f)), mad = ease((p - 4f) / 0.1f) * (1f - ease((p - 6.1f) / 0.3f)), jump = Math.abs(sin((p - 4f) * 9f + 1.2f)) * mad;
            boolean lost = p > 3.9f && p < 7f;
            h.ground(0f, 11.6f + y, 15f, 22f, 1f, 9f, 0f, 0xFF2A2433, false);
            for (int i = 0; i < 4; i++) h.ground(i % 2 == 0 ? -10f : 10f, 5.5f + y, i < 2 ? 11.5f : 18.5f, 1f, 11f, 1f, 0f, 0xFFFF5CA8, false);
            h.ground(0f, 12.6f + y, 17.5f, 2f, 1.6f, 1.4f, 0f, 0xFF17141D, false);
            h.ground(0f, 16f + y + 0.5f * jump, 17.5f, 11.4f, 6f, 1f, 0f, 0xFF17141D, false);
            h.ground(0f, 16f + y + 0.5f * jump, 16.9f, 10.4f, 5f, 0.3f, 0f, lost ? 0xFFE23A4E : 0xFF6FC8FF, true);
            h.ground(0f, 16f + y + 0.5f * jump, 18.1f, 2f, 2f, 0.3f, 0.785f, 0xFFFF8CC6, true);
            if (!lost) {
                h.ground(3f * sin(t * 2.3f), 16f + y, 16.7f, 1.3f, 2f, 0.3f, 0f, 0xFFFFE27A, true);
                h.ground(-3.4f * sin(t * 1.7f), 14.4f + y, 16.7f, 2f, 0.8f, 0.3f, 0f, 0xFF3FB56A, true);
            }
            h.ground(0f, 12.5f + y + 2.4f * jump, 12.4f, 9f, 0.8f, 3f, 0.18f * jump, 0xFF3A3346, false);
            for (int i = 0; i < 4; i++) h.ground(-3f + 2f * i, 13f + y + 2.4f * jump, 12.4f, 1.5f, 0.4f, 2.2f, 0.18f * jump, i % 2 == 0 ? 0xFFFF8CC6 : 0xFF8CE0FF, true);
            h.ground(0f, 5.6f + y, 0f, 8f, 1.4f, 7.6f, 0f, 0xFF2A2433, false);
            h.ground(0f, 13f + y, -4.4f, 8f, 15f, 1.4f, 0f, 0xFF2A2433, false);
            h.ground(0f, 13f + y, -5.2f, 3f, 15.2f, 0.5f, 0f, 0xFFFF5CA8, false);
            h.ground(0f, 2.6f + y, 0f, 1.6f, 5f, 1.6f, 0f, 0xFF8C8F99, false);
            for (int i = -1; i < 2; i += 2) h.head(4.5f * i, 4f, 0f, 1.4f, 3.6f, 3.2f, 0f, 0xFFFF5CA8, false);
            h.head(0f, 8.6f, 0f, 9.6f, 0.9f, 1.6f, 0f, 0xFF17141D, false);
            h.head(3.4f, 1f, 3.6f, 0.7f, 0.7f, 3f, 0f, 0xFF17141D, false);
        }
    },
    CAMPFIRE("Lagerfeuer", 0f, true) {
        @Override void pose(Rig r, float t) {
            // On a log by the fire, turning a marshmallow; it catches fire and gets blown out.
            float in = ease(t / 0.5f), p = t % 9f, burn = ease((p - 5f) / 0.25f) * (1f - ease((p - 7.2f) / 0.4f)), s = sin(t * 1.6f);
            r.up = -6f * in;
            r.lean = (0.16f - 0.1f * burn) * in;
            r.side = 0.4f * s * in;
            r.headX = (0.12f - 0.05f * burn) * in;
            r.headY = (-0.1f * burn + 0.22f * sin(t * 0.7f) * (1f - burn)) * in;
            r.headZ = 0.07f * s * in;
            r.right((-1.15f + 0.05f * s - 0.55f * burn) * in, (-0.1f - 0.28f * burn) * in, 0.03f);
            r.left((-0.85f - 0.12f * sin(t * 1.1f)) * in, 0.3f * in, 0.05f);
            r.rightLeg(-1.25f * in, 0.14f);
            r.leftLeg(-1.05f * in, 0.14f);
        }
        @Override void props(Props h, float t) {
            float p = t % 9f, in = ease(t / 0.4f), a = 0.5f + 0.5f * sin(t * 13f), b = 0.5f + 0.5f * sin(t * 17f + 2f);
            boolean fire = p > 4.9f && p < 6.6f;
            h.ground(0f, 2.6f * in, -1f, 15f, 5.2f * in, 5.2f, 0f, 0xFF6B4A2E, false);
            for (int i = -1; i < 2; i += 2) h.ground(7.6f * i, 2.6f * in, -1f, 0.5f, 3.8f * in, 3.8f, 0f, 0xFFD2A56A, false);
            for (int i = 0; i < 4; i++) h.ground(i < 2 ? (i == 0 ? -2f : 2f) : 0f, i < 2 ? 1f : 2.4f, 21f + (i < 2 ? 0f : i == 2 ? -2f : 2f), i < 2 ? 1.8f : 9f, 1.8f, i < 2 ? 9f : 1.8f, 0f, 0xFF4A3020, false);
            h.ground(0f, (4.2f + 0.6f * a) * in, 21f, 4.6f, (3f + 1.2f * a) * in, 4.6f, 0f, 0xFFFF6A1E, true);
            for (int i = -1; i < 2; i += 2) h.ground(1.7f * i, (5.4f + (i < 0 ? a : b)) * in, 21f - i, 1.7f, (3f + 2f * (i < 0 ? a : b)) * in, 1.7f, 0f, 0xFFFF8A2A, true);
            h.ground(0.6f * a, (6.4f + b) * in, 21f, 2.5f, (5f + 2f * b) * in, 2.5f, 0f, 0xFFFFA52A, true);
            h.ground(-0.6f * b, (7.4f + 1.5f * a) * in, 21f, 1.5f, (5f + 2f * a) * in, 1.5f, 0f, 0xFFFFE27A, true);
            h.right(0f, -4f, 0.3f, 0.5f, 11f, 0.5f, 0f, 0xFF8A5F38, false);
            h.right(0f, -10f, 0.3f, 2f, 2.4f, 2f, t * (fire ? 0f : 1.5f), p > 4.6f ? 0xFF8A5A3A : p > 2.6f ? 0xFFE8BE86 : 0xFFFFF8F0, false);
            if (fire) h.right(0f, -10.2f, 1.4f, 2.6f, 2.6f, 2f + 1.6f * a, 0f, 0xFFFF8A2A, true);
        }
    },
    DJ("DJ", 0f, true) {
        @Override void pose(Rig r, float t) {
            // One ear on the headphones, a hand on the record, and then the drop.
            float in = ease(t / 0.35f), p = t % 7f, a = t * 8f, beat = Math.abs(sin(a / 2f)), drop = ease((p - 3.5f) / 0.2f) * (1f - ease((p - 6.6f) / 0.35f)), mix = 1f - drop;
            r.up = 1.8f * beat * drop * in;
            r.side = 0.9f * sin(a / 2f) * in;
            r.lean = (0.14f * mix + 0.08f * beat) * in;
            r.turn = 0.12f * sin(a / 2f) * in;
            r.headX = (0.2f * mix + 0.2f * beat - 0.2f * drop) * in;
            r.headZ = (0.2f * mix) * in;
            r.right((-1.05f * mix + 0.06f * sin(t * 16f) * mix - (2.6f + 0.45f * beat) * drop) * in, (-0.2f * mix + 0.3f * sin(t * 16f) * mix) * in, 0.45f * drop);
            r.left((-2.5f * mix - 1.05f * drop) * in, (0.3f * mix + 0.15f * drop) * in, 0.3f * mix * in);
            r.legs(0.2f * beat * drop, -0.1f * beat * drop, 0.1f);
        }
        @Override void props(Props h, float t) {
            float y = -16f * (1f - ease(t / 0.4f)), beat = Math.abs(sin(t * 4f));
            h.ground(0f, 7f + y, 13f, 24f, 14f, 8f, 0f, 0xFF221B2B, false);
            h.ground(0f, 7f + y, 17.1f, 5f + beat, 5f + beat, 0.4f, 0.785f, 0xFFFF5CA8, true);
            for (int i = 0; i < 8; i++) h.ground(-10.5f + 3f * i, 1.6f + y + 1.4f * Math.abs(sin(t * 7f + i * 1.3f)), 17.1f, 1.8f, 1f + 2.8f * Math.abs(sin(t * 7f + i * 1.3f)), 0.4f, 0f, i % 2 == 0 ? 0xFF8CE0FF : 0xFFFF9CD0, true);
            for (int i = -1; i < 2; i += 2) {
                h.ground(6.6f * i, 14.4f + y, 13f, 7f, 0.8f, 7f, 0f, 0xFF0E0B13, false);
                h.ground(6.6f * i, 14.9f + y, 13f, 2.2f, 0.4f, 2.2f, 0f, i < 0 ? 0xFFFF5CA8 : 0xFF59D8FF, true);
                h.ground(6.6f * i + 2.3f * sin(t * 5f), 14.9f + y, 13f + 2.3f * sin(t * 5f + PI / 2f), 0.9f, 0.3f, 0.9f, 0f, 0xFFFFFFFF, true);
                h.head(4.6f * i, 4f, 0f, 1.5f, 4f, 3.6f, 0f, 0xFF59D8FF, false);
            }
            for (int i = 0; i < 3; i++) h.ground(-1.4f + 1.4f * i, 14.5f + y, 11.6f + 1.4f * (1f + sin(t * 2f + i * 2f)), 0.8f, 0.9f, 0.8f, 0f, 0xFFFFE27A, true);
            h.head(0f, 8.6f, 0f, 9.8f, 0.9f, 1.6f, 0f, 0xFF17141D, false);
        }
    },
    RAMEN("Ramen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Dip, lift, slurp; and now and then the whole soup from the bowl.
            float in = ease(t / 0.35f), q = t % 8f, drink = ease((q - 5.8f) / 0.35f) * (1f - ease((q - 7.3f) / 0.4f)), p = q % 1.9f, eat = ease((p - 0.45f) / 0.35f) * (1f - ease((p - 1.45f) / 0.35f)) * (1f - drink), slurp = eat * sin(t * 24f);
            r.freeLegs = true;
            r.lean = (0.14f + 0.07f * eat - 0.28f * drink) * in;
            r.headX = (0.22f - 0.06f * eat - 0.5f * drink + 0.015f * slurp) * in;
            r.headZ = 0.05f * sin(t * 1.3f) * in;
            r.left((-1.2f - 0.72f * drink) * in, (0.5f + 0.06f * drink) * in, 0f);
            r.right((-1.3f - 0.62f * eat - 0.5f * drink) * in, (-0.5f + 0.04f * eat) * in, 0f);
        }
        @Override void props(Props h, float t) {
            float q = t % 8f, p = q % 1.9f, eat = ease((p - 0.45f) / 0.35f) * (1f - ease((p - 1.45f) / 0.3f)), full = q > 5.7f && q < 7.9f ? 0f : 1f, long1 = 3.4f * (1f - ease((p - 0.9f) / 0.55f));
            h.left(0f, 0.6f, 2f, 4f, 4f, 1f, 0f, 0xFFB3203C, false);
            h.left(0f, 0.6f, 3.4f, 6.4f, 6.4f, 2.4f, 0f, 0xFFE8344A, false);
            h.left(0f, 0.6f, 4.7f, 6.8f, 6.8f, 0.5f, 0f, 0xFFFFF3E4, false);
            h.left(0f, 0.6f, 4.9f, 5.6f, 5.6f, 0.5f, 0f, 0xFFD98A3A, false);
            if (full > 0.5f) {
                for (int i = 0; i < 4; i++) h.left(-1.8f + 1.2f * i, 0.3f, 5.2f + 0.2f * (i % 2), 0.7f, 4.2f, 0.5f, 0.25f * (i - 1.5f), 0xFFFFE08A, false);
                h.left(1.4f, 1.8f, 5.5f, 2f, 1.6f, 0.6f, 0f, 0xFFFFFFFF, false);
                h.left(1.4f, 1.8f, 5.8f, 0.9f, 0.8f, 0.3f, 0f, 0xFFFFA52A, false);
                h.left(-2f, 2.4f, 6f, 1.8f, 0.4f, 2.6f, 0f, 0xFF24452E, false);
            }
            h.right(0.4f, -2.6f, 1.2f, 0.45f, 8.4f, 0.45f, 0.04f, 0xFF7A3A20, false);
            h.right(-0.5f, -2.6f, 1.2f, 0.45f, 8.4f, 0.45f, -0.04f, 0xFF7A3A20, false);
            if (full > 0.5f && eat > 0.15f && long1 > 0.2f) for (int i = 0; i < 3; i++) h.right(-0.7f + 0.7f * i, -6.2f, 0.8f - long1 / 2f, 0.5f, 0.6f, long1, 0f, 0xFFFFE08A, false);
        }
    },
    BUBBLE_TEA("Bubble Tea", 0f, true) {
        @Override void pose(Rig r, float t) {
            // A shake, a long sip through the thick straw, and pure happiness.
            float in = ease(t / 0.35f), p = t % 5.6f, shake = ease((p - 0.1f) / 0.2f) * (1f - ease((p - 1f) / 0.2f)), sip = ease((p - 1.4f) / 0.4f) * (1f - ease((p - 3.3f) / 0.35f)), joy = ease((p - 3.6f) / 0.3f) * (1f - ease((p - 5.1f) / 0.4f));
            r.freeLegs = true;
            r.up = 0.8f * joy * Math.abs(sin(t * 7f));
            r.side = 0.6f * joy * sin(t * 7f);
            r.lean = (0.05f + 0.06f * sip - 0.07f * joy) * in;
            r.shoulders = (0.6f * sip + 0.9f * joy) * in;
            r.headX = (0.16f * sip - 0.12f * joy) * in;
            r.headZ = (0.16f * joy * sin(t * 3.5f)) * in;
            r.right((-1.25f - 0.42f * sip + 0.16f * shake * sin(t * 30f)) * in, (-0.42f - 0.14f * sip) * in, 0.02f);
            r.left((-1.2f * Math.max(shake, sip) - 2.05f * joy) * in, (0.5f * Math.max(shake, sip) + 0.72f * joy) * in, 0.06f + 0.12f * joy);
        }
        @Override void props(Props h, float t) {
            float p = t % 5.6f, sip = ease((p - 1.4f) / 0.4f) * (1f - ease((p - 3.3f) / 0.35f));
            h.right(0f, 0.4f, 2.6f, 3.9f, 3.9f, 5.6f, 0f, 0xFFD9A878, false);
            h.right(0f, 0.4f, 4.6f, 4.1f, 4.1f, 2f, 0f, 0xFFF0CFA6, false);
            h.right(0f, 0.4f, 5.7f, 4.5f, 4.5f, 0.5f, 0f, 0xFFFF9CCB, false);
            for (int i = 0; i < 8; i++) h.right(i < 4 ? -1.4f + 0.95f * i : (i % 2 == 0 ? -2f : 2f), i < 4 ? (i % 2 == 0 ? 2.45f : 2.45f) : (i < 6 ? -0.8f : 1.2f), 0.5f + 0.9f * (i % 2) + 0.3f * sin(t * 4f + i), 0.9f, 0.5f, 0.9f, 0f, 0xFF2A1620, false);
            h.right(0.3f, 0.6f, 8f, 1f, 1f, 5f, 0f, 0xFFFF5CA8, false);
            if (sip > 0.5f) h.right(0.3f, 0.1f, 6.6f + 3f * (t * 2.2f % 1f), 0.8f, 0.2f, 0.8f, 0f, 0xFF2A1620, false);
            h.right(0f, -1.7f, 3f, 2.2f, 0.3f, 2.2f, 0.785f, 0xFFFFFFFF, false);
        }
    },
    BALLOONS("Luftballons", 7f, false) {
        @Override void pose(Rig r, float t) {
            // The balloons carry it away; one pops, then the next, and it lands on its bottom.
            float hold = ease(t / 0.4f), rise = ease((t - 0.5f) / 1.9f), k = Math.max(0f, t - 4.3f), fall = Math.min(1f, k * k * 5.2f), down = ease((t - 4.66f) / 0.12f) * (1f - ease((t - 5.8f) / 0.6f)), fly = rise * (1f - fall), bump = t > 4.74f && t < 5.3f ? Math.abs(sin((t - 4.74f) * 11.2f)) * (5.3f - t) : 0f, s = sin(t * 2.6f), kick = fly * sin(t * 9f) * (t > 3.3f ? 1f : 0.35f);
            r.air = true;
            r.up = (8f + 1.1f * s) * fly - 10f * down + 3f * bump;
            r.side = 1.6f * s * fly;
            r.tilt = 0.1f * s * fly;
            r.lean = -0.25f * down;
            r.headX = -0.4f * hold * (1f - fall) - 0.1f * down;
            r.headY = 0.5f * sin(t * 9f) * down * (1f - ease((t - 5.4f) / 0.3f));
            r.right((-2.98f * (1f - fall) + 0.8f * down) * hold, 0f, 0.05f + 0.2f * down);
            r.left(0.8f * down - 0.3f * fly, 0f, (0.5f + 0.55f * (t > 3.3f ? Math.abs(sin(t * 9f)) : 0.1f * s)) * fly + 0.2f * down);
            r.rightLeg(0.45f * kick - 1.5f * down, 0.08f + 0.1f * down);
            r.leftLeg(-0.45f * kick - 1.5f * down, 0.08f + 0.1f * down);
        }
        @Override void props(Props h, float t) {
            if (t > 4.3f) return;
            float w = 0.5f * sin(t * 2.2f), in = ease(t / 0.4f);
            for (int i = 0; i < 3; i++) {
                if (i == 1 && t > 3.3f || i == 2 && t > 3.9f) continue;
                float x = (i == 0 ? 0f : i == 1 ? -5f : 5f) + w, y = (i == 0 ? -15.5f : -11f) * in, z = i == 0 ? 0f : i == 1 ? 1.5f : -1.5f;
                int c = i == 0 ? 0xFFFF5CA8 : i == 1 ? 0xFF59D8FF : 0xFFFFD34D;
                h.right(x / 2f, y / 2f, z / 2f, 0.25f, 0f - y, 0.25f, i == 0 ? 0f : i == 1 ? -0.3f : 0.3f, 0xFFF4F1F6, false);
                h.right(x, y, z, 5.4f * in, 6.4f * in, 5.4f * in, 0f, c, false);
                h.right(x, y, z, 6.2f * in, 4.6f * in, 4.6f * in, 0f, c, false);
                h.right(x, y, z, 4.6f * in, 4.6f * in, 6.2f * in, 0f, c, false);
                h.right(x, y + 3.7f * in, z, 1.3f, 1f, 1.3f, 0f, c, false);
                h.right(x + 1.5f, y - 1.6f, z + 3f, 1.2f, 1.5f, 0.4f, 0f, 0xFFFFFFFF, false);
            }
        }
    },
    TNT("TNT", 6.4f, false) {
        @Override void pose(Rig r, float t) {
            // What a nice red box. Why is it blinking? Too late.
            float in = ease(t / 0.35f), panic = ease((t - 1.7f) / 0.2f) * (1f - ease((t - 3f) / 0.05f)), bang = ease((t - 3f) / 0.06f), blow = bang * (1f - ease((t - 3.25f) / 0.5f)), cough = jab((t - 4.3f) / 0.35f) + jab((t - 4.75f) / 0.35f), hold = in * (1f - bang), s = sin(t * 30f);
            r.up = 2.6f * jab((t - 3f) / 0.45f);
            r.lean = 0.06f * hold - 0.42f * blow + 0.35f * cough;
            r.turn = 0.2f * panic * sin(t * 11f);
            r.shoulders = 1.2f * panic;
            r.headX = 0.3f * hold * (1f - panic) + 0.1f * panic - 0.4f * blow + 0.2f * cough;
            r.headY = 0.75f * panic * sin(t * 13f);
            r.headZ = 0.14f * hold * (1f - panic) * sin(t * 2f);
            r.right((-1.28f + 0.07f * panic * s) * hold - 1f * blow - 1.95f * cough, -0.32f * hold - 0.5f * cough, 0.1f * hold + 1.15f * bang * (1f - ease((t - 4.1f) / 0.25f)));
            r.left((-1.28f - 0.07f * panic * s) * hold - 1f * blow, 0.32f * hold, 0.1f * hold + 1.15f * bang * (1f - ease((t - 4.1f) / 0.25f)));
            r.legs(0.4f * panic * sin(t * 22f) - 0.3f * blow, -0.4f * panic * sin(t * 22f) + 0.2f * blow, 0.05f + 0.12f * bang);
        }
        @Override void props(Props h, float t) {
            if (t < 3.02f) {
                float fast = t < 1.5f ? 0f : t < 2.4f ? 6f : 14f, puff = t > 2.7f ? 1f + 0.9f * (t - 2.7f) : 1f;
                boolean white = fast > 0f && sin(t * fast * 2f) > 0f;
                float x = 3.6f;
                h.right(x, 0f, 1f, 7.4f * puff, 7.4f * puff, 7.4f * puff, 0f, white ? 0xFFFFFFFF : 0xFFE0402E, white);
                h.right(x, 0f, 1f, 7.6f * puff, 7.6f * puff, 2.4f * puff, 0f, 0xFFF4F1F6, white);
                if (!white) for (int i = 0; i < 3; i++) h.right(x - 2.1f + 2.1f * i, -3.9f * puff, 1f, i == 1 ? 1.5f : 1.3f, 0.2f, 1.4f, 0f, 0xFF1D181C, false);
                h.right(x, 0f, 5.4f * puff, 0.5f, 0.5f, 1.6f, 0f, 0xFF3A2A24, false);
                if (t > 1.5f) h.right(x, 0f, 6.5f * puff, 1.2f, 1.2f, 1.2f, t * 9f, 0xFFFFD34D, true);
                return;
            }
            // Black from top to bottom, only the eyes look out.
            float gone = 1f - ease((t - 5.2f) / 0.5f);
            if (gone < 0.05f) return;
            h.head(0f, 4f, 0f, 8.9f * gone, 8.9f * gone, 8.9f * gone, 0f, 0xFF201C22, false);
            boolean shut = t > 3.9f && t < 4f || t > 4.15f && t < 4.25f;
            for (int i = -1; i < 2; i += 2) {
                h.head(2f * i * gone, 3.6f, 4.5f * gone, 1.9f * gone, shut ? 0.3f : 1.7f * gone, 0.3f, 0f, 0xFFFFFFFF, true);
                if (!shut) h.head(1.6f * i * gone, 3.6f, 4.7f * gone, 0.8f * gone, 1f * gone, 0.2f, 0f, 0xFF1D181C, false);
                h.head(3f * i * gone, 9.4f * gone, 0f, 1f, 2.6f * gone, 1f, -0.4f * i, 0xFF201C22, false);
            }
            h.head(0f, 9.8f * gone, 1f, 1f, 3f * gone, 1f, 0.2f, 0xFF201C22, false);
        }
    },
    FROZEN("Eingefroren", 6.4f, false) {
        @Override void pose(Rig r, float t) {
            // Cold, colder, a block of ice. Only the head still moves, until it breaks.
            float in = ease(t / 0.3f), ice = ease((t - 1.3f) / 0.5f), free = snap((t - 4.5f) / 0.3f) * (1f - ease((t - 5.1f) / 0.3f)), cold = in * (1f - ease((t - 1.5f) / 0.3f)) + ease((t - 5.1f) / 0.3f) * 0.6f, still = ice * (1f - ease((t - 4.45f) / 0.1f)), push = still * ease((t - 3.3f) / 0.5f), s = sin(t * 42f);
            r.side = 0.16f * s * cold + 0.5f * push * sin(t * 24f);
            r.up = 2.4f * free;
            r.lean = 0.16f * cold - 0.16f * free;
            r.shoulders = 1.2f * cold + 0.8f * still;
            r.headX = 0.12f * cold - 0.2f * push - 0.3f * free;
            r.headY = 0.06f * s * cold + 0.6f * sin((t - 1.8f) * 3.2f) * still * (1f - push);
            r.headZ = 0.14f * push * sin(t * 24f);
            r.right(-1.2f * cold - 0.42f * still, (-0.75f + 0.05f * s) * cold - 0.5f * still, 0.05f + 2.2f * free);
            r.left(-1.2f * cold - 0.42f * still, (0.75f + 0.05f * s) * cold + 0.5f * still, 0.05f + 2.2f * free);
            r.legs(0.05f * s * cold, -0.05f * s * cold, 0.02f + 0.25f * free);
        }
        @Override void props(Props h, float t) {
            float k = snap((t - 1.3f) / 0.5f);
            if (t > 1.3f && t < 4.5f) {
                float x = t > 3.3f ? 0.5f * sin(t * 24f) : 0f;
                h.ground(x, 10.6f * k, 0f, 18f, 21.2f * k, 13f, 0f, 0xFF9FD8F7, false);
                h.ground(x, 9f * k, 0f, 18.4f, 12f * k, 13.4f, 0f, 0xFF86C8EF, false);
                h.ground(x - 5f, 14f * k, 6.7f, 1.2f, 9f * k, 0.3f, 0.5f, 0xFFE2F6FF, true);
                h.ground(x - 2.6f, 13f * k, 6.7f, 0.7f, 5f * k, 0.3f, 0.5f, 0xFFE2F6FF, true);
                for (int i = 0; i < 4; i++) h.ground(x + (i % 2 == 0 ? -7f : 7f), 21.6f * k, i < 2 ? 4.4f : -4.4f, 2.6f, 1.4f + 0.8f * (i % 3), 2.6f, 0f, 0xFFF4FBFF, false);
                if (t > 3.6f) { h.ground(x + 2.6f, 15f, 6.8f, 0.5f, 7f, 0.3f, -0.6f, 0xFF3F7FA8, false); h.ground(x + 4f, 10.6f, 6.8f, 0.5f, 5f, 0.3f, 0.7f, 0xFF3F7FA8, false); }
                if (t > 4f) { h.ground(x - 1f, 8f, 6.8f, 0.5f, 7f, 0.3f, -0.8f, 0xFF3F7FA8, false); h.ground(x - 3f, 5f, 6.8f, 0.5f, 6f, 0.3f, 0.5f, 0xFF3F7FA8, false); }
            }
            if (t > 1.3f && t < 5.3f) {
                h.head(0f, 8.3f, 0f, 8.8f, 1f, 8.8f, 0f, 0xFFF4FBFF, false);
                h.head(0.1f, 2.2f, 4.5f, 0.8f, 1.9f, 0.7f, 0f, 0xFFBFE8FF, false);
            }
            float f = t - 4.5f;
            if (f > 0f && f < 0.75f) for (int i = 0; i < 10; i++) {
                float a = i * 0.63f, far = 7f + 34f * f;
                h.ground(far * sin(a), Math.max(1f, 5f + (i % 4) * 4f + 26f * f - 75f * f * f), far * sin(a + PI / 2f), 3.4f - i % 3, 3.4f - i % 3, 3f, a + f * 8f, i % 2 == 0 ? 0xFF9FD8F7 : 0xFFE2F6FF, false);
            }
        }
    },
    GRAVE("R.I.P.", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Hand on the heart, down it goes, a stone comes up, and a last flower.
            float in = ease(t / 0.3f), k = Math.max(0f, Math.min(1f, (t - 1f) / 0.55f)), fall = k * k, wilt = ease((t - 2.5f) / 0.5f), twitch = jab((t % 5f - 3.9f) / 0.5f) * wilt;
            r.air = true;
            r.up = -8.2f * fall;
            r.side = 0.9f * sin(t * 6f) * in * (1f - fall);
            r.lean = -0.14f * in * (1f - fall) - 1.5f * fall;
            r.headX = -0.35f * in * (1f - fall) - 0.1f * fall;
            r.headZ = 0.14f * sin(t * 6f) * in * (1f - fall);
            r.right((-1.15f * (1f - fall) - 0.95f * fall) * in, (-0.75f * (1f - fall) - 0.55f * fall) * in, 0f);
            r.left((-1.6f * (1f - fall) - (0.95f - 0.25f * twitch) * fall) * in, 0.55f * fall, 0.25f * (1f - fall));
            r.leftLeg(-1.5f * fall - 0.3f * twitch, 0.05f);
            r.rightLeg(-1.5f * fall, 0.05f);
        }
        @Override void props(Props h, float t) {
            float up = snap((t - 1.9f) / 0.4f);
            if (t < 1.9f) return;
            h.ground(0f, 8f * up, -29f, 13f, 16f * up, 3f, 0f, 0xFF8C8F99, false);
            h.ground(0f, 16.8f * up, -29f, 9.6f, 2f * up, 3f, 0f, 0xFF8C8F99, false);
            h.ground(0f, 0.8f, -29f, 17f, 1.6f, 6f, 0f, 0xFF6E717B, false);
            h.ground(0f, 11.4f * up, -27.3f, 1.3f, 7f * up, 0.5f, 0f, 0xFF4A4C55, false);
            h.ground(0f, 12.6f * up, -27.3f, 4.6f, 1.3f, 0.5f, 0f, 0xFF4A4C55, false);
            h.ground(-5f, 3f * up, -27.2f, 3.2f, 3.2f * up, 0.6f, 0f, 0xFF5E8F48, false);
            h.ground(4.6f, 14f * up, -27.3f, 2.4f, 3f * up, 0.5f, 0f, 0xFF5E8F48, false);
            float in = ease((t - 2.5f) / 0.3f);
            if (in < 0.05f) return;
            h.left(-1.6f, -0.6f, 3.4f * in, 0.5f, 0.5f, 7f * in, 0f, 0xFF4F9A48, false);
            h.left(-1.6f, -0.6f, 7.6f * in, 3.6f * in, 1.3f * in, 1.3f, 0f, 0xFFFF5C7A, false);
            h.left(-1.6f, -0.6f, 7.6f * in, 1.3f * in, 3.6f * in, 1.3f, 0f, 0xFFFF5C7A, false);
            h.left(-1.6f, -0.6f, 8.1f * in, 1.3f, 1.3f, 1.2f, 0f, 0xFFFFE27A, false);
            // And the soul on its way up.
            float s = (t - 2.6f) % 5f;
            if (s < 3.6f) for (int i = 0; i < 3; i++) h.ground((i == 1 ? 0f : 2.8f * (i - 1)) + 1.4f * sin(s * 2.4f), 7f + 9f * s + (i == 1 ? 1.2f : 0.3f + 0.5f * sin(s * 9f + i)), -13f, i == 1 ? 4f : 2.2f, i == 1 ? 5.4f : 1.8f, 1.6f, 0f, 0xFFF2F8FF, true);
            if (s < 3.6f) for (int i = -1; i < 2; i += 2) h.ground(0.9f * i + 1.4f * sin(s * 2.4f), 9.2f + 9f * s, -12f, 0.7f, 1.1f, 0.4f, 0f, 0xFF39414F, false);
        }
    },
    PANDA("Panda", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Sits, chews bamboo, chews more bamboo, and rolls over backwards for joy.
            float in = ease(t / 0.45f), p = t % 8f, roll = ease((p - 5f) / 0.45f) * (1f - ease((p - 7f) / 0.5f)), eat = 1f - roll, chew = sin(t * 15f) * eat, kick = roll * sin(t * 10f);
            r.air = true;
            r.up = (-10f + 0.9f * roll) * in;
            r.lean = (0.1f * eat - 1.05f * roll) * in;
            r.side = (0.4f * sin(t * 1.9f) * eat + 1.2f * sin(t * 5f) * roll) * in;
            r.tilt = 0.05f * sin(t * 1.9f) * in;
            r.headX = (0.12f + 0.05f * chew - 0.1f * roll) * in;
            r.headZ = (0.1f * sin(t * 1.9f) + 0.1f * kick) * in;
            r.right((-1.72f + 0.05f * chew) * in, (-0.5f + 0.15f * roll) * in, 0f);
            r.left((-1.5f + 0.05f * chew) * in, (0.52f - 0.15f * roll) * in, 0f);
            r.rightLeg((-1.42f - 1f * roll + 0.4f * kick) * in, 0.3f);
            r.leftLeg((-1.42f - 1f * roll - 0.4f * kick) * in, 0.3f);
        }
        @Override void props(Props h, float t) {
            for (int i = -1; i < 2; i += 2) {
                h.head(3.4f * i, 8.9f, 0f, 3f, 2.6f, 1.8f, 0f, 0xFF231F26, false);
                h.head(2.1f * i, 3.9f, 4.15f, 2.4f, 2f, 0.3f, 0.3f * i, 0xFF231F26, false);
                h.head(1.9f * i, 4f, 4.4f, 0.8f, 0.9f, 0.2f, 0f, 0xFFFFFFFF, false);
            }
            h.head(0f, 2.4f, 4.3f, 1.6f, 0.9f, 0.6f, 0f, 0xFF231F26, false);
            h.head(0f, 7.9f, 0f, 8.7f, 1f, 8.7f, 0f, 0xFFF7F4F1, false);
            h.right(-0.4f, 0.2f, -1.6f, 1.5f, 1.5f, 12f, 0f, 0xFF7BB53E, false);
            for (int i = 0; i < 3; i++) h.right(-0.4f, 0.2f, -5.6f + 3.8f * i, 1.9f, 1.9f, 0.5f, 0f, 0xFF5A8F2B, false);
            h.right(-2.2f, 0.2f, 3.4f, 3f, 0.4f, 1.3f, 0f, 0xFF8FD14F, false);
            h.right(1.6f, 0.2f, 2f, 2.8f, 0.4f, 1.2f, 0f, 0xFF8FD14F, false);
        }
    },
    PIANO("Klavier", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Softly, with closed eyes; then both hands come down like thunder.
            float in = ease(t / 0.45f), p = t % 8f, big = ease((p - 4.6f) / 0.3f) * (1f - ease((p - 7.5f) / 0.4f)), soft = 1f - big, beat = Math.abs(sin(t * 5f)), s = sin(t * 1.7f);
            r.up = (-3.6f + 0.6f * big * beat) * in;
            r.side = 0.9f * s * in;
            r.tilt = 0.06f * s * in;
            r.lean = (0.1f + 0.1f * soft * sin(t * 1.1f) + 0.22f * big * (1f - beat) - 0.1f * big * beat) * in;
            r.headX = (0.12f * soft + 0.3f * big * (1f - beat) - 0.3f * big * beat) * in;
            r.headZ = (0.13f * s * soft + 0.1f * big * sin(t * 10f)) * in;
            r.right((-1.12f + 0.05f * sin(t * 15f) * soft - 0.95f * big * beat) * in, (-0.1f + 0.3f * sin(t * 1.3f)) * in, 0.08f * in);
            r.left((-1.12f + 0.05f * sin(t * 13f + 1f) * soft - 0.95f * big * beat) * in, (0.1f + 0.3f * sin(t * 0.9f + 1f)) * in, 0.08f * in);
            r.rightLeg((-1.25f + 0.1f * beat) * in, 0.05f);
            r.leftLeg(-1.4f * in, 0.05f);
        }
        @Override void props(Props h, float t) {
            float y = -15f * (1f - ease(t / 0.4f));
            h.ground(0f, 11.4f + y, 15.4f, 24f, 1.6f, 9f, 0f, 0xFF1E1A24, false);
            h.ground(1.6f, 11.8f + y, 24f, 20.8f, 3f, 9f, 0f, 0xFF1E1A24, false);
            h.ground(4.6f, 11.8f + y, 31f, 14f, 3f, 6f, 0f, 0xFF1E1A24, false);
            h.ground(1.6f, 13.4f + y, 24f, 19f, 0.3f, 8f, 0f, 0xFFB98A4A, false);
            for (int i = 0; i < 6; i++) h.ground(-6f + 3f * i, 13.7f + y, 24f, 0.3f, 0.2f, 8f, 0f, 0xFFF2D58A, true);
            h.ground(5f, 5.3f + y, 32f, 1.6f, 10.6f, 1.6f, 0f, 0xFF1E1A24, false);
            h.ground(0f, 13.6f + y, 18.6f, 24f, 1.2f, 1f, 0f, 0xFF2F2838, false);
            for (int i = -1; i < 2; i += 2) h.ground(11f * i, 5.3f + y, 11.8f, 1.6f, 10.6f, 1.6f, 0f, 0xFF1E1A24, false);
            for (int i = 0; i < 14; i++) h.ground(-10.1f + 1.56f * i, 12.5f + y - 0.3f * Math.max(0f, sin(t * 9f + i * 2.1f)), 13.2f, 1.4f, 0.7f, 4.4f, 0f, 0xFFFFFDF8, false);
            for (int i = 0; i < 13; i++) if (i % 7 != 2 && i % 7 != 6) h.ground(-9.35f + 1.56f * i, 13.1f + y, 14.3f, 0.8f, 0.6f, 2.4f, 0f, 0xFF17141D, false);
            h.ground(0f, 15.6f + y, 18.2f, 6f, 3.4f, 0.3f, 0f, 0xFFFFF8E8, false);
            for (int i = 0; i < 3; i++) h.ground(0f, 14.7f + 0.9f * i + y, 18f, 4.6f, 0.25f, 0.2f, 0f, 0xFF6B6472, false);
            h.ground(0f, 5.4f + y, 0f, 11f, 1.8f, 7f, 0f, 0xFF8E1F3F, false);
            for (int i = 0; i < 4; i++) h.ground(i % 2 == 0 ? -4.4f : 4.4f, 2.3f + y, i < 2 ? -2.4f : 2.4f, 1f, 4.6f, 1f, 0f, 0xFF1E1A24, false);
        }
    },
    MONEY("Geldregen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // A thick stack in one hand, and the other flicks the notes over the crowd.
            float in = ease(t / 0.35f), p = t % 0.5f, flick = 1f - ease(p / 0.3f), s = sin(t * 2f * PI);
            r.freeLegs = true;
            r.side = 0.5f * s * in;
            r.lean = -0.1f * in;
            r.tilt = 0.06f * s * in;
            r.headX = (-0.16f + 0.06f * flick) * in;
            r.headY = 0.35f * sin(t * 1.1f) * in;
            r.headZ = 0.1f * s * in;
            r.left(-1.45f * in, 0.25f * in, 0f);
            r.right((-1.75f - 0.12f * flick) * in, (-0.45f + 0.75f * (1f - flick) * (p < 0.3f ? 1f : 1f - ease((p - 0.3f) / 0.2f))) * in, 0f);
        }
        @Override void props(Props h, float t) {
            h.left(-1.4f, -1.4f, 1.4f, 4f, 7f, 2f, 0.1f, 0xFF6FBF73, false);
            h.left(-1.4f, -1.4f, 1.4f, 4.3f, 1.8f, 2.3f, 0.1f, 0xFFFFF3C4, false);
            h.left(-1.4f, -1.4f, 2.5f, 2f, 3.6f, 0.2f, 0.1f, 0xFFB8EBB4, false);
            for (int i = 0; i < 9; i++) {
                float a = (t / 2.25f + i / 9f) % 1f;
                if (t < a * 2.25f) continue;
                float side = sin(i * 2.4f) * 11f * a, y = 24f + 24f * a - 47f * a * a, sway = sin(a * 14f + i);
                h.ground(side + 1.5f * sway, Math.max(0.3f, y), 9f + 15f * a + 2f * sin(i * 1.7f), 4.4f, 0.35f, 2.4f, 0.55f * sway, 0xFF7ED082, false);
                h.ground(side + 1.5f * sway, Math.max(0.5f, y + 0.15f), 9f + 15f * a + 2f * sin(i * 1.7f), 1.5f, 0.35f, 1.5f, 0.55f * sway, 0xFFD9F7D2, false);
            }
            h.head(0f, 4.4f, 4.4f, 8.6f, 0.7f, 0.5f, 0f, 0xFF17141D, false);
            for (int i = -1; i < 2; i += 2) h.head(2f * i, 3.7f, 4.5f, 3.3f, 1.9f, 0.5f, 0f, 0xFF17141D, false);
            h.head(-2.6f, 4.2f, 4.8f, 1f, 0.5f, 0.1f, 0.5f, 0xFFFFFFFF, true);
        }
    },
    DETECTIVE("Detektiv", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Bent over the trail, left, right; then the finger goes up: of course!
            float in = ease(t / 0.4f), p = t % 7f, got = snap((p - 4.9f) / 0.25f) * (1f - ease((p - 6.5f) / 0.4f)), look = (1f - got) * in, s = sin(t * 1.5f);
            r.freeLegs = true;
            r.lean = (0.52f * look) - 0.06f * got;
            r.turn = 0.3f * s * look;
            r.up = 1.2f * jab((p - 4.9f) / 0.35f);
            r.headX = 0.1f * look - 0.14f * got;
            r.headY = 0.25f * s * look;
            r.headZ = 0.12f * sin(t * 2.3f) * look;
            r.right(-2.02f * look - 0.5f * got, (-0.42f + 0.1f * s) * look - 0.5f * got, 0f);
            r.left(0.75f * look - 2.55f * got, -0.3f * look, 0.15f * look + 0.1f * got);
        }
        @Override void props(Props h, float t) {
            h.right(0f, 0f, 1f, 1.1f, 1.1f, 4.6f, 0f, 0xFF6B3A20, false);
            for (int i = 0; i < 8; i++) { float a = i * PI / 4f; h.right(2.7f * sin(a), 0f, 6f + 2.7f * sin(a + PI / 2f), i % 2 == 0 ? 1.1f : 1.5f, 0.9f, i % 2 == 0 ? 1.1f : 1.5f, 0f, 0xFFD9A32C, false); }
            h.right(0f, 0f, 6f, 4.4f, 0.3f, 4.4f, 0f, 0xFFCDEFFF, false);
            h.head(0f, 8.5f, 0f, 9.2f, 1.6f, 9.2f, 0f, 0xFF8A6A48, false);
            h.head(0f, 10f, 0f, 7f, 2f, 7f, 0f, 0xFF9C7A55, false);
            for (int i = -1; i < 2; i += 2) {
                h.head(0f, 8.1f, 5.6f * i, 6.4f, 0.7f, 3f, 0f, 0xFF6F5337, false);
                h.head(4.7f * i, 8.8f, 0f, 0.6f, 2.8f, 5f, 0f, 0xFF6F5337, false);
            }
            h.head(0f, 11.3f, 0f, 2f, 0.8f, 2f, 0f, 0xFF6F5337, false);
            h.head(1.6f, 0.9f, 5.4f, 0.8f, 0.8f, 2.6f, 0f, 0xFF4A2A18, false);
            h.head(1.6f, 1.4f, 7f, 1.6f, 2f, 1.6f, 0f, 0xFF4A2A18, false);
        }
    },
    TOTEM("Totem", 3.8f, false) {
        @Override void pose(Rig r, float t) {
            // Hit, half a heart left, down on one knee, and back to life.
            float hit = snap(t / 0.16f) * (1f - ease((t - 0.35f) / 0.3f)), low = ease((t - 0.3f) / 0.35f) * (1f - ease((t - 1.15f) / 0.2f)), up = snap((t - 1.15f) / 0.3f), shake = up * (1f - ease((t - 1.9f) / 0.5f)) * sin(t * 45f);
            r.side = 0.18f * shake;
            r.up = 3.4f * jab((t - 1.15f) / 0.7f);
            r.lean = -0.35f * hit + 0.5f * low - 0.14f * up;
            r.turn = 0.35f * hit;
            r.headX = -0.3f * hit + 0.45f * low - 0.3f * up;
            r.right(-0.4f * hit - 0.9f * low + 0.15f * up, -0.4f * low, 0.5f * hit + 0.95f * up);
            r.left(-0.4f * hit - 0.3f * low - 2.95f * up, 0f, 0.3f * hit + 0.1f);
            r.rightLeg(1.25f * low - 0.2f * hit, 0.05f + 0.12f * up);
            r.leftLeg(-1.15f * low + 0.25f * hit, 0.05f + 0.12f * up);
        }
        @Override void props(Props h, float t) {
            float k = t > 1.15f ? 1f + 0.35f * jab((t - 1.15f) / 0.6f) : 0.8f;
            // With the arm down its front looks ahead, with the arm up it stands on its head: so turned over there.
            float s = t > 1.25f ? -1f : 1f, y = t > 1.25f ? -3.4f : -1.4f;
            h.left(0f, y, 1f, 3.4f * k, 3f * k, 2f * k, 0f, 0xFFF2C24E, true);
            h.left(0f, y + 2.9f * s * k, 1f, 4.2f * k, 3f * k, 2.4f * k, 0f, 0xFFFFDD7A, true);
            h.left(0f, y - 2.2f * s * k, 1f, 2f * k, 1.8f * k, 1.8f * k, 0f, 0xFFD9A32C, true);
            for (int i = -1; i < 2; i += 2) {
                h.left(2.6f * i * k, y + 0.6f * s * k, 1f, 2f * k, 1.3f * k, 1.4f * k, 0f, 0xFFD9A32C, true);
                h.left(1f * i * k, y + 3.1f * s * k, 1f - 1.25f * s * k, 0.9f * k, 0.9f * k, 0.3f, 0f, 0xFF2FA35A, true);
                h.left(1f * i * k, y + 3.1f * s * k, 1f + 1.25f * s * k, 0.9f * k, 0.9f * k, 0.3f, 0f, 0xFF2FA35A, true);
            }
        }
    },
    BONES("Knochenregen", 6.4f, false) {
        @Override void pose(Rig r, float t) {
            // A look up, then it rains bones: arms wide open, hopping for joy, and at the end an armful is hugged.
            float look = ease(t / 0.4f) * (1f - ease((t - 1f) / 0.3f)), joy = snap((t - 1f) / 0.3f) * (1f - ease((t - 4.3f) / 0.35f)), hug = ease((t - 4.5f) / 0.35f);
            float hop = joy * Math.abs(sin(t * 7f)), sway = hug * sin(t * 5f);
            r.up = 2.4f * hop;
            r.side = 1f * joy * sin(t * 3.5f) + 0.9f * sway;
            r.tilt = 0.07f * sway;
            r.turn = 0.25f * joy * sin(t * 3.5f);
            r.lean = -0.14f * look - 0.1f * joy + 0.08f * hug;
            r.headX = -0.55f * look - 0.4f * joy + 0.22f * hug;
            r.headZ = 0.12f * joy * sin(t * 7f) + 0.16f * sway;
            r.shoulders = 1f * hug;
            r.right(-2.1f * look - 2.75f * joy - 1.25f * hug, 0.25f * look - 0.55f * hug, 0.1f + (-0.45f + 0.2f * sin(t * 14f)) * joy);
            r.left(-0.1f * look - 2.75f * joy - 1.25f * hug, 0.55f * hug, 0.1f + (-0.45f - 0.2f * sin(t * 14f)) * joy);
            r.rightLeg(0.3f * hop, 0.05f + 0.06f * joy);
            r.leftLeg(-0.3f * hop, 0.05f + 0.06f * joy);
        }
        @Override void props(Props h, float t) {
            // Eighteen bones come down around the player, bounce once and stay as a heap; the last three are in the arms.
            float away = 1f - ease((t - 5.9f) / 0.4f);
            for (int i = 0; i < 21; i++) {
                float at = 0.75f + i * 0.17f, fall = (t - at) / 0.5f, a = i * 2.4f, far = 9f + 2.2f * (i % 5), k = i < 18 ? away : ease((t - 4.7f) / 0.25f) * away;
                if (k < 0.03f || i < 18 && fall <= 0f) continue;
                float x = sin(a) * far, z = sin(a + PI / 2f) * far, y = 1f + 0.5f * (i % 2) + (fall < 1f ? 46f * (1f - fall * fall) : 4f * jab((t - at - 0.5f) / 0.3f)), turn = fall < 1f ? i + t * 9f : 0.25f * (i % 3 - 1);
                if (i > 17) { x = 1.2f * (i - 19); y = 16.5f + 1.4f * (i - 19); z = 7.2f; turn = 0.5f * (i - 19) + 0.2f; }
                h.ground(x, y, z, 6f * k, 1.2f * k, 1.2f * k, turn, 0xFFEDE8D2, false);
                for (int e = -1; e < 2; e += 2) h.ground(x + 3.1f * e * k * sin(turn + PI / 2f), y + 3.1f * e * k * sin(turn), z, 1.3f * k, 2.5f * k, 1.6f * k, turn, 0xFFFAF7E8, false);
            }
        }
    },
    CRYSTAL("Kristall-Magie", 6f, false) {
        @Override void pose(Rig r, float t) {
            // The crystal wakes between the hands, floats up over the head and lights everything up.
            float hold = ease(t / 0.5f) * (1f - ease((t - 2.5f) / 0.45f)), lift = ease((t - 2.5f) / 0.6f) * (1f - ease((t - 5.4f) / 0.5f)), shine = ease((t - 3.4f) / 0.3f) * (1f - ease((t - 5f) / 0.4f));
            float breath = sin(t * 2.6f);
            r.up = 0.5f * hold * breath + (2.5f + 0.8f * breath) * lift;
            r.air = lift > 0.05f;
            r.lean = 0.08f * hold - 0.16f * lift;
            r.headX = 0.28f * hold - 0.5f * lift;
            r.headZ = 0.06f * breath * hold;
            r.right(-1.25f * hold - 2.75f * lift, -0.3f * hold + 0.1f * breath * hold, 0.02f - 0.34f * lift - 0.2f * shine);
            r.left(-1.25f * hold - 2.75f * lift, 0.3f * hold - 0.1f * breath * hold, 0.02f - 0.34f * lift - 0.2f * shine);
            r.rightLeg(0.12f * lift, 0.04f);
            r.leftLeg(-0.3f * lift, 0.04f);
        }
        @Override void props(Props h, float t) {
            float grow = snap((t - 0.35f) / 0.6f) * (1f - ease((t - 5.3f) / 0.35f)), up = ease((t - 2.5f) / 0.7f), shine = ease((t - 3.4f) / 0.3f) * (1f - ease((t - 5f) / 0.4f));
            if (grow < 0.03f) return;
            float y = 17f + 25f * up + 0.9f * sin(t * 2.6f), z = 11f * (1f - up), k = grow * (1f + 0.5f * up + 0.12f * shine * sin(t * 20f));
            // Glass round a pink heart, the glass turning against it.
            h.ground(0f, y, z, 2.6f * k, 2.6f * k, 2.6f * k, t * 2.4f, 0xFFFF5FC4, true);
            float out = 2.9f * k;
            for (int i = 0; i < 4; i++) {
                float a = -t * 1.5f + i * PI / 2f, x1 = out * sin(a), y1 = out * sin(a + PI / 2f);
                h.ground(x1, y + y1, z, 6f * k, 0.7f * k, 0.7f * k, -a, 0xFFD9C8FF, true);
            }
            for (int i = 0; i < 6; i++) {
                float a = i * PI / 3f + t * 2f, far = (5f + 6f * up) * grow;
                h.ground(far * sin(a), y + 1.5f * sin(t * 3f + i), z + far * sin(a + PI / 2f), 0.9f, 1.6f, 0.9f, 0.785f, i % 2 == 0 ? 0xFFFFA6E0 : 0xFFB59CFF, true);
            }
            if (shine > 0.03f) for (int i = 0; i < 8; i++) {
                float a = i * PI / 4f + t * 0.6f, far = 11f + 2f * sin(t * 6f + i);
                h.ground(far * sin(a), y + far * sin(a + PI / 2f), z, 0.6f, 9f * shine, 0.6f, -a, 0xFFFFD0F0, true);
            }
        }
    },
    HIMEDERE("Himedere", 6.6f, false) {
        @Override void pose(Rig r, float t) {
            // Chin up behind the fan, a laugh, then the finger: down on your knees. And a turn of the back.
            float fan = ease(t / 0.35f) * (1f - ease((t - 2.9f) / 0.3f)), laugh = t > 1f && t < 2.6f ? Math.abs(sin(t * 13f)) : 0f;
            float order = snap((t - 3.1f) / 0.25f) * (1f - ease((t - 4.9f) / 0.35f)), tap = order * jab((t - 3.7f) / 0.3f) + order * jab((t - 4.15f) / 0.3f), off = ease((t - 5.1f) / 0.4f);
            r.up = 0.7f * laugh;
            r.side = 0.9f * fan + 0.7f * off;
            r.lean = -0.13f * fan + 0.12f * order - 0.08f * off;
            r.turn = -0.3f * fan + 0.15f * order + 0.85f * off;
            r.shoulders = 0.6f * laugh;
            r.headX = -0.24f * fan + 0.2f * order - 0.24f * off - 0.1f * laugh;
            r.headY = 0.3f * fan - 0.15f * order - 0.25f * off;
            r.headZ = 0.09f * fan + 0.07f * off;
            // The fan hand comes up to the mouth, then points at the ground; the other one rests on the hip.
            r.right(-1.95f * fan - 0.85f * order - 0.3f * tap - 0.95f * off, -0.62f * fan - 0.6f * off, 0.05f);
            r.left(0.35f * (fan + order), 0f, 0.05f + 0.62f * (fan + order) + 0.1f * off);
            r.rightLeg(-0.14f * fan, 0.04f);
            r.leftLeg(0.14f * fan - 0.16f * order, 0.04f);
        }
        @Override void props(Props h, float t) {
            float in = ease(t / 0.3f) * (1f - ease((t - 6.2f) / 0.3f)), open = snap((t - 0.15f) / 0.3f) * (1f - ease((t - 2.8f) / 0.2f));
            // The crown, a little to one side.
            h.head(1f, 8.7f * in, 0f, 6f * in, 1.3f * in, 6f * in, 0.09f, 0xFFF5C842, true);
            for (int i = -1; i < 2; i++) {
                h.head(1f + 2.2f * i, 10.1f * in, 2.6f, 1f * in, 1.8f * in, 0.7f * in, 0.09f, 0xFFFFDA66, true);
                h.head(1f + 2.2f * i, 11.2f * in, 2.6f, 0.9f * in, 0.9f * in, 0.9f * in, 0.785f, i == 0 ? 0xFFFF4F9A : 0xFF7CE0FF, true);
            }
            // Held before the mouth; gone once the finger is needed.
            if (open > 0.03f) {
                for (int i = 0; i < 9; i++) {
                    float a = (i - 4f) * 0.29f * open;
                    h.head(3.6f * sin(a), -2.8f + 3.6f * sin(a + PI / 2f), 6f + 0.06f * i, 1.7f, 5f * open, 0.25f, -a, i % 2 == 0 ? 0xFFFF7FB6 : 0xFFFFE3EF, false);
                    h.head(6.1f * sin(a), -2.8f + 6.1f * sin(a + PI / 2f), 6.1f + 0.06f * i, 1.9f, 0.8f, 0.3f, -a, 0xFFF5C842, false);
                }
                h.head(0f, -2.9f, 6.3f, 1.5f, 1.5f, 1f, 0.785f, 0xFF7A2648, false);
            }
        }
    },
    MAID("Zu Diensten", 6f, false) {
        @Override void pose(Rig r, float t) {
            // The curtsy, then the tray with the cake comes round: one for you.
            float skirt = ease(t / 0.4f) * (1f - ease((t - 1.9f) / 0.35f)), dip = ease((t - 0.45f) / 0.45f) * (1f - ease((t - 1.45f) / 0.4f));
            float tray = ease((t - 2.2f) / 0.4f) * (1f - ease((t - 5.6f) / 0.35f)), give = ease((t - 3.3f) / 0.4f) * (1f - ease((t - 4.9f) / 0.4f)), sway = tray * sin(t * 3f);
            r.up = -1f * dip + 0.4f * Math.abs(sway);
            r.lean = 0.35f * dip + 0.22f * give;
            r.side = 0.6f * sway;
            r.turn = 0.2f * sway * (1f - give);
            r.headX = 0.3f * dip - 0.1f * give;
            r.headZ = 0.2f * give + 0.08f * sway;
            r.right(-0.15f * skirt - 1.35f * tray, -0.12f * tray, 0.05f + 0.55f * skirt);
            r.left(-0.15f * skirt - 1.1f * tray * give, 0.35f * give, 0.05f + 0.55f * skirt + 0.1f * tray);
            r.rightLeg(-0.35f * dip, 0.03f);
            r.leftLeg(0.65f * dip, 0.03f + 0.05f * dip);
        }
        @Override void props(Props h, float t) {
            float in = ease(t / 0.3f) * (1f - ease((t - 5.7f) / 0.25f));
            // The frilled headband.
            h.head(0f, 8.4f, 1.2f, 8.8f * in, 0.8f * in, 1.4f * in, 0f, 0xFF2B2630, false);
            for (int i = -2; i < 3; i++) h.head(1.8f * i, 9.3f - 0.18f * i * i, 1.2f, 1.7f * in, 1.5f * in, 1f * in, 0f, 0xFFFFFFFF, false);
            float k = snap((t - 2.1f) / 0.3f) * in;
            if (k < 0.03f) return;
            // With the arm straight ahead the hand's front looks up: the tray lies on it, the cake stands on the tray.
            h.right(0f, -2f, 1.8f, 8f * k, 8f * k, 0.5f * k, 0f, 0xFFD5D9E2, false);
            h.right(0f, -2f, 3.2f, 4.6f * k, 4.6f * k, 2.2f * k, 0f, 0xFFF6DDB4, false);
            h.right(0f, -2f, 4.6f, 4.8f * k, 4.8f * k, 0.8f * k, 0f, 0xFFFF9CC4, false);
            h.right(0f, -2f, 5.5f, 1.2f * k, 1.2f * k, 1.2f * k, 0f, 0xFFE0263C, false);
        }
    },
    BATH("Schaumbad", 8f, true) {
        @Override void pose(Rig r, float t) {
            // Leaning back in the tub, one foot out, and now and then the arm gets a scrub.
            float beat = t % 8f, scrub = ease((beat - 2.5f) / 0.4f) * (1f - ease((beat - 5f) / 0.4f)), rub = scrub * sin(t * 9f), calm = sin(t * 1.5f);
            r.up = -9.5f + 0.25f * calm;
            r.lean = -0.3f + 0.28f * scrub;
            r.headX = -0.18f + 0.3f * scrub;
            r.headZ = 0.1f * calm * (1f - scrub);
            r.headY = 0.3f * scrub;
            r.right(-0.5f - 0.85f * scrub + 0.22f * rub, -0.75f * scrub, 1.15f * (1f - scrub));
            r.left(-0.5f - 0.95f * scrub, 0.25f * scrub, 1.15f * (1f - scrub) + 0.1f);
            r.rightLeg(-1.5f, 0.06f);
            r.leftLeg(-1.85f - 0.07f * sin(t * 4f) * (1f - scrub), 0.1f);
        }
        @Override void props(Props h, float t) {
            float in = ease(t / 0.35f);
            // The tub on golden feet, water, foam, and the duck that goes round.
            for (int i = -1; i < 2; i += 2) {
                h.ground(9.2f * i, 6f * in, 4f, 1.2f, 9f * in, 27f, 0f, 0xFFF7F7FA, false);
                h.ground(9.4f * i, 10.8f * in, 4f, 1.9f, 1f, 28.5f, 0f, 0xFFFFFFFF, false);
                h.ground(0f, 6f * in, 4f + 13.5f * i, 18f, 9f * in, 1.2f, 0f, 0xFFF0F0F5, false);
                h.ground(0f, 10.8f * in, 4f + 13.8f * i, 20f, 1f, 1.9f, 0f, 0xFFFFFFFF, false);
                for (int j = -1; j < 2; j += 2) h.ground(7.5f * i, 0.9f, 4f + 11f * j, 1.8f, 1.8f, 1.8f, 0f, 0xFFE2B33C, false);
            }
            h.ground(0f, 8.4f * in, 4f, 17.4f, 0.6f, 26f, 0f, 0xFF7CCBF2, false);
            for (int i = 0; i < 16; i++) {
                float x = 7f * sin(i * 2.4f), z = 4f + 11f * sin(i * 1.7f + 1f), s = 2.6f + 0.9f * (i % 3) + 0.3f * sin(t * 2f + i);
                if (z > -5f) h.ground(x, (9f + 0.4f * (i % 2)) * in, z, s, s * 0.6f, s, 0f, i % 4 == 0 ? 0xFFFFE6F3 : 0xFFFFFFFF, false);
            }
            float a = t * 0.785f, x = 4.6f * sin(a), z = 11f + 3f * sin(a + PI / 2f), y = (10.4f + 0.3f * sin(t * 3f)) * in;
            h.ground(x, y, z, 2.8f, 1.8f, 3.4f, 0f, 0xFFFFD83A, false);
            h.ground(x, y + 1.9f, z + 0.8f, 1.9f, 1.9f, 1.9f, 0f, 0xFFFFE05A, false);
            h.ground(x, y + 1.6f, z + 2f, 1.1f, 0.5f, 0.9f, 0f, 0xFFFF8A2A, false);
            // A cap of foam.
            h.head(0f, 8.6f, 0f, 6f * in, 1.6f * in, 6f * in, 0f, 0xFFFFFFFF, false);
            h.head(0.6f, 10f, -0.4f, 3.6f * in, 1.8f * in, 3.6f * in, 0f, 0xFFFFF2F9, false);
        }
    },
    BOX("Nur ein Karton", 8f, true) {
        @Override void pose(Rig r, float t) {
            // Nobody here. Slowly the eyes come over the edge, look left, look right, and down again.
            float beat = t % 8f, peek = ease((beat - 1.6f) / 0.7f) * (1f - snap((beat - 5.4f) / 0.22f)), look = sin((beat - 2.6f) * 2.2f) * ease((beat - 2.5f) / 0.3f) * (1f - ease((beat - 5.1f) / 0.3f));
            r.up = -9.7f + 7.4f * peek;
            r.headY = 0.8f * look;
            r.headX = 0.3f * (1f - peek);
            r.right(-1.85f * peek - 0.9f * (1f - peek), 0.3f * peek - 0.35f * (1f - peek), 0.02f);
            r.left(-1.85f * peek - 0.9f * (1f - peek), 0.35f * (1f - peek) - 0.3f * peek, 0.02f);
            r.legs(-1.5f, -1.5f, 0.02f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 8f, in = snap(t / 0.35f), peek = ease((beat - 1.6f) / 0.7f) * (1f - snap((beat - 5.4f) / 0.22f));
            // It trembles a little once the coast was not clear after all.
            float shake = beat > 5.7f && beat < 6.7f ? 0.35f * sin(t * 45f) : 0f, tall = 23.5f * in;
            for (int i = -1; i < 2; i += 2) {
                h.ground(9f * i + shake, tall / 2f, 4.5f, 0.9f, tall, 21f, 0f, 0xFFB98A55, false);
                h.ground(shake, tall / 2f, 4.5f + 10.5f * i, 18.8f, tall, 0.9f, 0f, 0xFFC79862, false);
                // The flaps lie almost flat while nobody looks out.
                h.ground((9f + 3.6f * peek - 4f * (1f - peek)) * i + shake, tall + 0.4f - 1.5f * peek, 4.5f, 8f, 0.6f, 20.6f, -0.5f * peek * i, 0xFFD3A772, false);
            }
            h.ground(shake, tall * 0.62f, 15.6f, 2.6f, 3.2f, 0.4f, 0f, 0xFF7A5630, false);
            h.ground(shake, tall * 0.62f + 2.4f, 15.6f, 4.6f, 1f, 0.4f, 0f, 0xFF7A5630, false);
            h.ground(-5.5f + shake, tall * 0.2f, 15.6f, 4.5f, 3f, 0.4f, 0f, 0xFFF4EBDC, false);
            h.ground(-5.5f + shake, tall * 0.2f, 15.9f, 3f, 0.5f, 0.3f, 0f, 0xFFFF4F9A, false);
            // A sign when it is found out.
            float k = snap((beat - 5.75f) / 0.2f) * (1f - ease((beat - 6.9f) / 0.25f));
            if (k > 0.03f) {
                h.ground(0f, 34f, 3f, 1.8f * k, 5f * k, 1.8f * k, 0f, 0xFFFF3B4E, true);
                h.ground(0f, 29.6f, 3f, 1.8f * k, 1.8f * k, 1.8f * k, 0f, 0xFFFF3B4E, true);
            }
        }
    },
    TROMBONE("Traurige Posaune", 4.6f, false) {
        @Override void pose(Rig r, float t) {
            // Three steps down and a long, shaking last note; the whole figure sinks with it.
            float in = ease(t / 0.35f), slide = (ease((t - 1.05f) / 0.12f) + ease((t - 1.5f) / 0.12f) + ease((t - 1.95f) / 0.12f)) / 3f, sad = ease((t - 1.95f) / 1.2f), wob = sad * (1f - ease((t - 3.5f) / 0.3f)) * sin(t * 24f);
            r.lean = -0.14f * in + 0.42f * sad;
            r.headX = -0.16f * in + 0.2f * sad;
            r.headZ = 0.05f * wob;
            r.side = 0.3f * wob;
            r.shoulders = -0.9f * sad;
            r.right((-1.5f + 0.12f * slide) * in, (-0.52f + 0.3f * slide) * in, 0.04f);
            r.left(-1.75f * in, 0.5f * in, 0.04f);
            r.legs(0.05f * in, -0.05f * in, 0.07f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.3f), slide = (ease((t - 1.05f) / 0.12f) + ease((t - 1.5f) / 0.12f) + ease((t - 1.95f) / 0.12f)) / 3f + 0.03f * sin(t * 24f) * ease((t - 2f) / 0.3f);
            int gold = 0xFFF2BE3A;
            h.head(0f, 1.6f, 4.9f, 1.5f * k, 1.5f * k, 1.2f * k, 0f, 0xFFD9DEE8, false);
            for (int i = -1; i < 2; i += 2) h.head(0.9f * i, 1.6f, 8.5f + 3.5f * slide, 0.7f * k, 0.7f * k, (7f + 7f * slide) * k, 0f, gold, false);
            h.head(0f, 1.6f, 12f + 7f * slide, 2.5f * k, 0.8f * k, 0.8f * k, 0f, 0xFFD89E26, false);
            h.head(3f, 2.4f, 6f, 0.9f * k, 0.9f * k, 9f * k, 0f, gold, false);
            for (int i = 0; i < 4; i++) h.head(3f, 2.4f, 10.5f + i, (1.8f + 1.3f * i) * k, (1.8f + 1.3f * i) * k, 1.1f * k, 0f, i == 3 ? 0xFFFFDA70 : gold, false);
        }
    },
    AIRHORN("Airhorn", 3.4f, true) {
        @Override void pose(Rig r, float t) {
            // Arm up, three short ones and a long one.
            float beat = t % 3.4f, in = ease(t / 0.3f), blow = jab((beat - 0.5f) / 0.2f) + jab((beat - 0.75f) / 0.2f) + jab((beat - 1f) / 0.2f) + ease((beat - 1.25f) / 0.05f) * (1f - ease((beat - 2.2f) / 0.15f)), s = sin(t * 50f) * blow;
            r.up = 1.3f * blow;
            r.side = 0.25f * s;
            r.lean = -0.12f * blow;
            r.headX = -0.3f * blow;
            r.headZ = -0.14f * in + 0.05f * s;
            r.right(-2.85f * in, 0f, -0.22f * in + 0.05f * s);
            r.left(-2.3f * in * (0.55f + 0.45f * blow), 0.75f * in, 0.1f);
            r.legs(0f, 0f, 0.16f * in);
        }
        @Override void props(Props h, float t) {
            float beat = t % 3.4f, in = snap(t / 0.25f), blow = jab((beat - 0.5f) / 0.2f) + jab((beat - 0.75f) / 0.2f) + jab((beat - 1f) / 0.2f) + ease((beat - 1.25f) / 0.05f) * (1f - ease((beat - 2.2f) / 0.15f)), k = in * (1f + 0.1f * blow * sin(t * 50f));
            h.right(0f, -1f, 0.5f, 3f * in, 6f * in, 3f * in, 0f, 0xFFE5283C, false);
            h.right(0f, -1f, 0.5f, 3.2f * in, 1.6f * in, 3.2f * in, 0f, 0xFFFFFFFF, false);
            h.right(0f, -4.6f, 0.5f, 1.6f * in, 1.4f * in, 1.6f * in, 0f, 0xFFB9BEC9, false);
            // The horn looks at the viewer: an upright arm has its back in front.
            for (int i = 0; i < 4; i++) h.right(0f, -5.6f, -1f - 1.3f * i, (1.6f + 1.1f * i) * k, (1.6f + 1.1f * i) * k, 1.4f * k, 0f, i == 3 ? 0xFFFFFFFF : 0xFFF3F4F8, false);
            if (blow > 0.1f) for (int i = 0; i < 6; i++) {
                float a = i * PI / 3f + 0.3f, far = 5.5f + 2.2f * (t * 9f % 1f);
                h.right(far * sin(a), -5.6f + far * sin(a + PI / 2f), -6f, 0.8f, 2.6f * blow, 0.6f, -a, i % 2 == 0 ? 0xFFFFD84A : 0xFFFF5FA8, true);
            }
        }
    },
    FART("Pups", 4f, false) {
        @Override void pose(Rig r, float t) {
            // A look round, one leg up, and then a face of pure innocence.
            float look = ease(t / 0.25f) * (1f - ease((t - 1f) / 0.2f)), push = ease((t - 1f) / 0.3f) * (1f - ease((t - 2.35f) / 0.3f)), out = ease((t - 1.45f) / 0.08f) * (1f - ease((t - 2.2f) / 0.1f)), fan = ease((t - 2.7f) / 0.3f);
            r.lean = 0.48f * push;
            r.turn = 0.25f * push;
            r.side = 0.9f * push + 0.25f * out * sin(t * 60f);
            r.headX = -0.35f * push - 0.2f * fan;
            r.headY = 0.7f * look * sin(t * 6.3f) - 0.55f * fan;
            r.right((0.55f * push - 1.95f * fan) * 1f, -0.45f * fan + 0.25f * fan * sin(t * 17f), 0.25f * push + 0.05f);
            r.left(-0.7f * push + 0.35f * fan, 0.2f * push + 0.4f * fan, 0.06f);
            r.rightLeg(-0.2f * push, 0.1f + 0.5f * push);
            r.leftLeg(0.1f * push, 0.05f);
        }
        @Override void props(Props h, float t) {
            float age = t - 1.45f, gone = 1f - ease((t - 3.3f) / 0.6f);
            if (age <= 0f || gone < 0.04f) return;
            for (int i = 0; i < 9; i++) {
                float a = i * 2.4f, k = snap((age - i * 0.07f) / 0.35f) * gone, far = (2f + 0.7f * i) * ease(age / 1.4f);
                if (k > 0.03f) h.ground(-3f + far * sin(a), 11f + 1.2f * age + far * 0.7f * sin(a + PI / 2f), -7f - 3.5f * ease(age) - i * 0.5f, (3f + i % 3) * k, (2.6f + i % 2) * k, 3f * k, 0.2f * i, i % 3 == 0 ? 0xFFB9D65A : i % 3 == 1 ? 0xFF93B83C : 0xFFD3E88A, false);
            }
        }
    },
    BURP("Rülpser", 4.2f, false) {
        @Override void pose(Rig r, float t) {
            // The whole can in one go, a hand on the belly, and out it comes.
            float drink = ease(t / 0.35f) * (1f - ease((t - 1.5f) / 0.25f)), swell = ease((t - 1.6f) / 0.5f) * (1f - ease((t - 2.2f) / 0.1f)), out = ease((t - 2.2f) / 0.08f) * (1f - ease((t - 3f) / 0.15f)), ok = ease((t - 3.2f) / 0.2f) * (1f - ease((t - 3.9f) / 0.25f));
            r.lean = -0.16f * drink - 0.2f * swell + 0.3f * out;
            r.headX = -0.5f * drink - 0.25f * swell + 0.1f * out;
            r.headZ = 0.06f * out * sin(t * 45f);
            r.shoulders = 1.1f * swell;
            r.right(-2.15f * drink - 1.6f * ok - 0.2f * out, -0.5f * drink, 0.1f + 0.3f * swell);
            r.left(-0.85f * (swell + out + ok + 0.6f * drink), 0.85f * (swell + out + ok + 0.6f * drink), 0f);
            r.legs(-0.05f * out, 0.05f * out, 0.1f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.2f) * (1f - ease((t - 1.75f) / 0.15f)), age = t - 2.2f;
            h.right(0f, -1f, 2.6f, 3f * k, 3f * k, 5f * k, 0f, 0xFF35B8F0, false);
            h.right(0f, -1f, 2.6f, 3.2f * k, 3.2f * k, 1.4f * k, 0f, 0xFFFFE14F, false);
            h.right(0f, -1f, 5.2f, 2.6f * k, 2.6f * k, 0.4f * k, 0f, 0xFFD5DAE4, false);
            if (age > 0f && age < 1.3f) for (int i = 0; i < 6; i++) {
                float go = age * 1.6f - i * 0.13f, s = (1f + 2f * go) * (1f - ease((age - 0.8f) / 0.45f));
                if (go > 0f && s > 0.05f) h.head(1.6f * go * sin(i * 2.1f), 1.5f + go * sin(i * 1.7f), 5f + 9f * go, s, s, s, go * 2f, i % 2 == 0 ? 0xFFC9E86A : 0xFFE6F5B0, false);
            }
        }
    },
    GOAT("Schreiziege", 4f, true) {
        @Override void pose(Rig r, float t) {
            // Chews peacefully. Then it screams, for no reason at all.
            float beat = t % 4f, in = ease(t / 0.3f), cry = ease((beat - 1.5f) / 0.1f) * (1f - ease((beat - 2.6f) / 0.25f)), chew = (1f - cry) * sin(t * 8f);
            r.lean = (0.42f - 0.3f * cry) * in;
            r.up = 0.5f * cry;
            r.headX = (-0.3f - 0.5f * cry) * in + 0.05f * chew;
            r.headZ = 0.06f * chew + 0.05f * cry * sin(t * 47f);
            r.side = 0.25f * cry * sin(t * 47f);
            r.right((-0.55f - 0.35f * cry) * in, 0f, 0.04f + 0.3f * cry);
            r.left((-0.55f - 0.35f * cry) * in, 0f, 0.04f + 0.3f * cry);
            r.legs(0.12f * in, -0.12f * in, 0.05f + 0.06f * cry);
        }
        @Override void props(Props h, float t) {
            float beat = t % 4f, k = snap(t / 0.3f), cry = ease((beat - 1.5f) / 0.1f) * (1f - ease((beat - 2.6f) / 0.25f));
            for (int i = -1; i < 2; i += 2) {
                h.head(2.3f * i, 9.4f * k, 0.5f, 1.5f * k, 3.2f * k, 1.5f * k, 0f, 0xFF9C8F7C, false);
                h.head(2.5f * i, 11.4f * k, -0.9f, 1.1f * k, 1.6f * k, 2.4f * k, 0f, 0xFF7D725F, false);
                h.head(5.3f * i, 5.6f, 0f, 3.2f * k, 1.4f * k, 1f * k, -0.35f * i, 0xFFF1EBDD, false);
            }
            // Snout, an open mouth with a tongue, and the beard.
            h.head(0f, 2.6f, 5.4f, 4.6f * k, 2.4f * k, 3f * k, 0f, 0xFFF5F0E4, false);
            h.head(0f, 0.6f - 1.3f * cry, 5f, 4f * k, 1.2f * k, 2.4f * k, 0f, 0xFFE2DAC8, false);
            if (cry > 0.1f) h.head(0f, 0.9f - 0.6f * cry, 5.6f, 2.2f, 0.7f, 2.8f * cry, 0f, 0xFFF0697E, false);
            h.head(0f, -1.6f - 1.3f * cry, 5f, 1.6f * k, 3f * k, 1.2f * k, 0f, 0xFFFFFFFF, false);
        }
    },
    VILLAGER("Hmm", 4f, true) {
        @Override void pose(Rig r, float t) {
            // Arms in the sleeves. Hmm. A bad price. Hmm!
            float beat = t % 4f, in = ease(t / 0.3f), hm = jab((beat - 0.6f) / 0.7f), no = ease((beat - 2f) / 0.1f) * (1f - ease((beat - 3f) / 0.3f));
            r.lean = 0.05f * in + 0.07f * hm;
            r.up = 0.3f * hm;
            r.headX = 0.1f - 0.34f * hm;
            r.headZ = 0.12f * hm;
            r.headY = 0.36f * no * sin((beat - 2f) * 11f);
            r.shoulders = 0.6f * hm;
            r.right(-1.02f * in, -0.95f * in, 0f);
            r.left(-1.02f * in, 0.95f * in, 0f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.3f), beat = t % 4f, no = ease((beat - 2f) / 0.1f) * (1f - ease((beat - 3f) / 0.3f));
            h.head(0f, 1.9f, 5.2f, 2.2f * k, 4.4f * k, 2.4f * k, 0f, 0xFFB98668, false);
            h.head(0f, 5.5f - 0.5f * no, 4.4f, 6.4f * k, 1f * k, 0.7f * k, 0f, 0xFF3B2A20, false);
            h.ground(0f, 19f, 6.2f, 9.4f * k, 4.2f * k, 4.2f * k, 0f, 0xFF6B4A33, false);
            // What it is thinking of: an emerald, but not for that price.
            float s = jab((beat - 0.5f) / 1.5f);
            if (s > 0.05f) {
                h.head(0f, 13.5f, 0f, 2.6f * s, 4.4f * s, 1.4f, 0f, 0xFF25D46A, true);
                h.head(0f, 13.5f, 0f, 4f * s, 2.4f * s, 1.3f, 0f, 0xFF56F08F, true);
            }
            if (no > 0.05f) for (int i = -1; i < 2; i += 2) h.head(0f, 13.5f, 0f, 1.3f * no, 6f * no, 1.3f, 0.785f * i, 0xFFF23E4C, true);
        }
    },
    CREEPER("Creeper", 5f, false) {
        @Override void pose(Rig r, float t) {
            // Comes closer without any arms, hisses, swells ... and stands there, a little surprised.
            float walk = ease(t / 0.3f) * (1f - ease((t - 1.5f) / 0.2f)), hiss = ease((t - 1.6f) / 1.6f) * (1f - ease((t - 3.2f) / 0.05f)), bang = ease((t - 3.2f) / 0.06f) * (1f - ease((t - 3.5f) / 0.5f)), s = sin(t * 9f);
            r.up = 0.5f * walk * Math.abs(s) + 3f * jab((t - 3.2f) / 0.45f);
            r.side = 0.35f * hiss * sin(t * 48f);
            r.tilt = 0.05f * walk * s;
            r.lean = 0.05f * walk - 0.35f * bang;
            r.headX = -0.14f * hiss - 0.3f * bang;
            r.headY = ease((t - 3.9f) / 0.2f) * 0.5f * sin((t - 3.9f) * 5f);
            r.right(0.25f * walk + 0.25f * hiss - 0.9f * bang, 0f, 0.02f + 1.1f * bang);
            r.left(0.25f * walk + 0.25f * hiss - 0.9f * bang, 0f, 0.02f + 1.1f * bang);
            r.legs(-0.5f * walk * s - 0.2f * bang, 0.5f * walk * s + 0.15f * bang, 0.03f + 0.1f * bang);
        }
        @Override void props(Props h, float t) {
            if (t > 3.22f) return;
            float in = snap(t / 0.25f), swell = ease((t - 1.6f) / 1.6f), k = in * (1f + 0.34f * swell);
            boolean white = t > 1.6f && sin(t * (10f + 8f * swell)) > 0.2f;
            int green = white ? 0xFFF4FFF2 : 0xFF57B946;
            h.head(0f, 4f, 0f, 9.7f * k, 9.7f * k, 9.7f * k, 0f, green, white);
            h.ground(0f, 18f, 0f, 9.4f * k, 12.6f * k, 6.2f * k, 0f, white ? 0xFFF4FFF2 : 0xFF4AA53B, white);
            for (int i = -1; i < 2; i += 2) {
                h.head(2f * i * k, 4f + 1.5f * k, 4.95f * k, 2.2f * k, 2.2f * k, 0.3f, 0f, 0xFF0E140D, false);
                h.head(1.6f * i * k, 4f - 2.5f * k, 4.95f * k, 1.1f * k, 2.8f * k, 0.3f, 0f, 0xFF0E140D, false);
                h.head(2.6f * i * k, 4f + 3.4f * k, 4.95f * k, 1.6f * k, 1f * k, 0.3f, 0f, white ? 0xFFFFFFFF : 0xFF86D977, white);
            }
            h.head(0f, 4f - 1.2f * k, 4.95f * k, 2.2f * k, 2.6f * k, 0.3f, 0f, 0xFF0E140D, false);
        }
    },
    BRUH("Bruh", 4f, false) {
        @Override void pose(Rig r, float t) {
            // Hears it, stares straight ahead, and everything hangs.
            float hear = ease(t / 0.2f) * (1f - ease((t - 0.6f) / 0.5f)), dead = ease((t - 0.6f) / 0.5f), sag = ease((t - 1.5f) / 0.35f);
            r.turn = 0.35f * hear;
            r.headY = 0.5f * hear;
            r.lean = 0.16f * sag;
            r.headX = -0.1f * hear + 0.05f * dead + 0.14f * sag;
            r.headZ = 0.1f * sag;
            r.shoulders = 0.4f * dead * (1f - sag) - 1.7f * sag;
            r.right(-0.28f * sag, 0f, 0.02f);
            r.left(-0.28f * sag, 0f, 0.02f);
        }
        @Override void props(Props h, float t) {
            // Half-closed eyes, and three dots that say it all.
            float lid = ease((t - 0.8f) / 0.3f) * (1f - ease((t - 3.6f) / 0.25f));
            if (lid > 0.05f) for (int i = -1; i < 2; i += 2) {
                h.head(2f * i, 3.7f, 4.3f, 2.6f * lid, 2.2f * lid, 0.5f, 0f, 0xFFFFFFFF, false);
                h.head(2f * i, 3.2f, 4.5f, 1f * lid, 1.1f * lid, 0.4f, 0f, 0xFF1C191F, false);
                h.head(2f * i, 4.4f, 4.6f, 2.8f * lid, 1.2f * lid, 0.5f, 0f, 0xFF8F6A5A, false);
            }
            for (int i = 0; i < 3; i++) {
                float k = snap((t - 1.6f - 0.4f * i) / 0.18f) * lid;
                if (k > 0.03f) h.head(3.4f * (i - 1), 12.5f, 0f, 1.9f * k, 1.9f * k, 1.2f * k, 0f, 0xFFFFFFFF, true);
            }
        }
    },
    CRICKETS("Grillenzirpen", 8f, true) {
        @Override void pose(Rig r, float t) {
            // Nobody laughed. Rocking on the heels, a look left, a look right, a little cough.
            float beat = t % 8f, in = ease(t / 0.4f), rock = sin(t * 2.2f), look = sin(beat * PI / 2f) * (1f - ease((beat - 5.8f) / 0.3f)), cough = jab((beat - 6.3f) / 0.35f) + jab((beat - 6.75f) / 0.35f);
            r.lean = (0.06f * rock + 0.18f * cough) * in;
            r.headY = 0.65f * look * in;
            r.headX = 0.1f * in + 0.16f * cough;
            r.shoulders = 0.5f * in;
            r.right(0.42f * in - 2.3f * cough, 0.5f * in * (1f - cough) - 0.5f * cough, 0.08f);
            r.left(0.42f * in, -0.5f * in, 0.08f);
            r.legs(-0.05f * rock * in, -0.05f * rock * in, 0.04f);
        }
        @Override void props(Props h, float t) {
            // A tumbleweed comes by.
            float beat = t % 8f, go = (beat - 1f) / 4.6f;
            if (go < 0f || go > 1f) return;
            float k = ease(go * 8f) * ease((1f - go) * 8f), x = 34f - 68f * go, y = 4.6f + 4f * Math.abs(sin(go * 13f)), turn = go * 15f;
            for (int i = 0; i < 4; i++) {
                float a = turn + i * PI / 4f;
                h.ground(x, y, 12f, 8.4f * k, 1.1f * k, (7f - i) * k, a, i % 2 == 0 ? 0xFFB08A4E : 0xFF8E6B38, false);
                h.ground(x + 2.2f * sin(a * 2f), y + 2.2f * sin(a * 2f + PI / 2f), 12f, 4.6f * k, 1f * k, 6f * k, a + 0.8f, 0xFFC7A262, false);
            }
        }
    },
    RIMSHOT("Ba Dum Tss", 3.8f, false) {
        @Override void pose(Rig r, float t) {
            // Two on the drums, one on the cymbal, and both hands to the audience.
            float in = ease(t / 0.25f) * (1f - ease((t - 1.75f) / 0.25f)), one = jab((t - 0.4f) / 0.26f), two = jab((t - 0.62f) / 0.26f), three = jab((t - 1f) / 0.34f), show = snap((t - 1.9f) / 0.3f);
            r.up = -2.6f * in + 0.4f * show;
            r.lean = 0.16f * in + 0.08f * (one + two) - 0.14f * show;
            r.turn = 0.3f * three - 0.1f * one;
            r.headX = 0.12f * (one + two + three) - 0.12f * show;
            r.headZ = 0.22f * show;
            r.right((-1.5f + 0.55f * one) * in - 1.15f * show, -0.25f * in + 0.3f * show, 0.1f + 0.4f * show);
            r.left((-1.5f + 0.55f * two) * in - 0.75f * three - 1.15f * show, 0.25f * in - 0.4f * three - 0.3f * show, 0.1f + 0.4f * show);
            r.legs(-0.75f * in, -0.75f * in, 0.2f * in + 0.05f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.3f) * (1f - ease((t - 3.4f) / 0.3f)), one = jab((t - 0.48f) / 0.14f), two = jab((t - 0.7f) / 0.14f), ring = ease((t - 1.1f) / 0.05f) * (1f - ease((t - 1.1f) / 1.3f));
            for (int i = -1; i < 2; i += 2) {
                float hit = i < 0 ? one : two;
                h.ground(4.6f * i, 11.5f - 0.5f * hit, 12f, 7.4f * k, 4.4f * k, 7.4f * k, 0f, i < 0 ? 0xFFE8375C : 0xFF3E7BE8, false);
                h.ground(4.6f * i, 14f - 0.8f * hit, 12f, 7.8f * k, 0.7f * k, 7.8f * k, 0f, 0xFFF6F2EA, false);
                h.ground(4.6f * i, 5f, 12f, 0.9f * k, 9f * k, 0.9f * k, 0f, 0xFFB9BEC9, false);
            }
            h.ground(13f, 9f, 9f, 0.8f * k, 19f * k, 0.8f * k, 0f, 0xFFB9BEC9, false);
            h.ground(13f, 19f, 9f, 9.6f * k, 0.5f * k, 9.6f * k, 0.14f + 0.35f * ring * sin(t * 38f), 0xFFF6CF4C, ring > 0.3f);
            if (t < 2f) for (int i = -1; i < 2; i += 2) {
                if (i < 0) h.right(0f, -4f, 0.6f, 0.7f * k, 9f * k, 0.7f * k, 0f, 0xFFE3BE86, false);
                else h.left(0f, -4f, 0.6f, 0.7f * k, 9f * k, 0.7f * k, 0f, 0xFFE3BE86, false);
            }
        }
    },
    JUMPSCARE("Jumpscare", 4.2f, false) {
        @Override void pose(Rig r, float t) {
            // Stands there with a hanging head. Twitches. Then it is right in your face.
            float still = ease(t / 0.5f) * (1f - ease((t - 1.9f) / 0.06f)), twitch = still * (jab((t - 0.9f) / 0.14f) - jab((t - 1.35f) / 0.12f)), go = ease((t - 1.9f) / 0.08f) * (1f - ease((t - 3.3f) / 0.4f)), s = sin(t * 55f) * go, giggle = ease((t - 3.6f) / 0.2f) * Math.abs(sin(t * 15f));
            r.lean = 0.24f * still + 0.5f * go;
            r.up = 2.5f * jab((t - 1.88f) / 0.4f) + 0.5f * giggle;
            r.side = 0.5f * s;
            r.headX = 0.55f * still - 0.5f * go;
            r.headZ = 0.5f * twitch + 0.12f * s;
            r.headY = -0.3f * twitch;
            r.right(-0.1f * still - 2f * go, -0.1f * go, 0.03f + 0.28f * go + 0.1f * s);
            r.left(-0.1f * still - 2f * go, 0.1f * go, 0.03f + 0.28f * go - 0.1f * s);
            r.legs(0.3f * go, -0.4f * go, 0.03f + 0.1f * go);
        }
        @Override void props(Props h, float t) {
            float go = snap((t - 1.9f) / 0.1f) * (1f - ease((t - 3.2f) / 0.3f));
            if (go < 0.05f) return;
            float k = go * (1.15f + 0.05f * sin(t * 55f));
            h.head(0f, 4f, 0f, 9f * k, 9f * k, 9f * k, 0f, 0xFF17131C, false);
            for (int i = -1; i < 2; i += 2) {
                h.head(2.3f * i * k, 6f, 4.7f * k, 2.8f * k, 2.4f * k, 0.4f, 0.25f * i, 0xFFFFFFFF, true);
                h.head(2.2f * i * k, 5.9f, 5f * k, 1f * k, 1f * k, 0.4f, 0f, 0xFFFF2038, true);
            }
            h.head(0f, 1.6f, 4.7f * k, 6.8f * k, 3.8f * k, 0.3f, 0f, 0xFF5E0E1E, false);
            for (int i = 0; i < 6; i++) for (int j = 0; j < 2; j++) h.head((i - 2.5f) * 1.15f * k, (j == 0 ? 3f : 0.3f), 5f * k, 0.8f * k, 1.3f * k, 0.3f, 0.785f, 0xFFFFF6E0, false);
        }
    },
    SUS("Sus", 6f, true) {
        @Override void pose(Rig r, float t) {
            // Leans in, squints, points at you. Very suspicious.
            float beat = t % 6f, in = ease(t / 0.3f), lean = ease((beat - 1f) / 0.3f) * (1f - ease((beat - 5f) / 0.4f)), side = sin(beat * 2.4f), you = snap((beat - 3.3f) / 0.2f) * (1f - ease((beat - 4.8f) / 0.3f));
            r.lean = 0.08f * in + 0.28f * lean;
            r.turn = 0.3f * in * (1f - lean) * side + 0.25f * lean * (1f - you);
            r.headY = -0.3f * lean * (1f - you) + 0.3f * (1f - lean) * side;
            r.headZ = 0.24f * lean;
            r.headX = -0.14f * lean;
            r.side = 1f * lean;
            r.right(-1f * in * (1f - you) - 1.45f * you, -0.85f * in * (1f - you), 0.02f);
            r.left(-1.9f * lean * in - 0.9f * (1f - lean) * in, 0.5f * in, 0f);
            r.rightLeg(-0.25f * lean, 0.06f);
            r.leftLeg(0.2f * lean, 0.06f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 6f, k = snap(t / 0.25f), lean = ease((beat - 1f) / 0.3f) * (1f - ease((beat - 5f) / 0.4f)), look = sin(beat * 5f) * (1f - lean);
            for (int i = -1; i < 2; i += 2) {
                float high = (3.2f - 1.9f * lean) * k;
                h.head(2.1f * i, 4f, 4.4f, 3.2f * k, high, 0.6f, 0f, 0xFFFFFFFF, false);
                h.head(2.1f * i + 0.8f * look, 4f, 4.7f, 1.2f * k, Math.min(1.4f, high), 0.4f, 0f, 0xFF17141B, false);
                h.head(2.1f * i, 4.4f + high * 0.62f, 4.7f, 3.5f * k, 0.9f * k, 0.6f, (i < 0 ? 0.3f : -0.05f) * lean, 0xFF2A2026, false);
            }
            float q = snap((beat - 3.4f) / 0.2f) * (1f - ease((beat - 4.8f) / 0.25f));
            if (q > 0.03f) {
                h.head(0f, 16f, 0f, 1.8f * q, 4.6f * q, 1.4f * q, 0f, 0xFFFF3347, true);
                h.head(0f, 12f, 0f, 1.8f * q, 1.8f * q, 1.4f * q, 0f, 0xFFFF3347, true);
            }
        }
    },
    GRASS("Gras anfassen", 7f, false) {
        @Override void pose(Rig r, float t) {
            // Shades the eyes from the strange bright thing in the sky, kneels, and touches it. Wow.
            float sun = ease(t / 0.35f) * (1f - ease((t - 1.2f) / 0.3f)), knee = ease((t - 1.3f) / 0.5f) * (1f - ease((t - 6.3f) / 0.4f)), pat = knee * ease((t - 2f) / 0.3f) * (1f - ease((t - 4.8f) / 0.3f)), s = sin(t * 5.5f), wow = ease((t - 4.9f) / 0.3f) * (1f - ease((t - 6.3f) / 0.3f));
            r.lean = -0.1f * sun + 0.55f * knee - 0.5f * wow;
            r.headX = -0.2f * sun + 0.15f * knee - 0.45f * wow;
            r.headZ = 0.12f * pat * s;
            r.right(-2.15f * sun - (1.35f + 0.12f * s) * pat - 2.4f * wow, -0.55f * sun - 0.2f * pat + 0.16f * pat * sin(t * 2.7f), 0.05f - 0.35f * wow);
            r.left(-0.7f * knee * (1f - wow) - 2.4f * wow, 0.2f * knee, 0.05f - 0.35f * wow);
            r.rightLeg(1.25f * knee, 0.05f);
            r.leftLeg(-1.15f * knee, 0.08f);
        }
        @Override void props(Props h, float t) {
            float k = snap((t - 0.7f) / 0.35f) * (1f - ease((t - 6.5f) / 0.3f));
            if (k < 0.03f) return;
            h.ground(-3f, 2.6f * k, 14f, 9f * k, 5.2f * k, 9f * k, 0f, 0xFF8A5C3A, false);
            h.ground(-3f, 5.6f * k, 14f, 9.3f * k, 1.8f * k, 9.3f * k, 0f, 0xFF62B33E, false);
            for (int i = 0; i < 12; i++) {
                float sway = 0.22f * sin(t * 3f + i * 1.3f);
                h.ground(-6.2f + 2.1f * (i % 4), 7.4f * k, 11f + 3f * (i % 3), 0.6f * k, (2.4f + i % 3 * 0.7f) * k, 0.6f * k, sway, i % 2 == 0 ? 0xFF7FD04E : 0xFF4E9A30, false);
            }
            h.ground(-0.4f, 8.6f * k, 17f, 1.8f * k, 1.8f * k, 1.8f * k, 0.785f, 0xFFFFE25A, false);
        }
    },
    CLOWN("Clown", 4f, true) {
        @Override void pose(Rig r, float t) {
            // Honk honk. And a silly little dance.
            float beat = t % 4f, in = ease(t / 0.3f), nose = ease((beat - 0.5f) / 0.25f) * (1f - ease((beat - 1.7f) / 0.25f)), honk = jab((beat - 0.85f) / 0.25f) + jab((beat - 1.25f) / 0.25f), play = ease((beat - 1.9f) / 0.25f) * (1f - ease((beat - 3.8f) / 0.2f)), s = sin(t * 9f);
            r.side = 1.5f * play * s;
            r.up = 0.9f * play * Math.abs(s) + 0.6f * honk;
            r.tilt = 0.12f * play * s;
            r.lean = 0.1f * honk;
            r.headX = 0.14f * honk - 0.1f * play;
            r.headZ = -0.2f * play * s + 0.08f * nose;
            r.right(-1.98f * nose * in - 0.2f * play, -0.52f * nose, 0.08f + (1.7f + 0.5f * s) * play);
            r.left(-0.2f * play + 0.35f * nose, 0f, 0.08f + (1.7f - 0.5f * s) * play + 0.6f * nose);
            r.rightLeg(-0.5f * play * Math.max(0f, s), 0.1f + 0.25f * play);
            r.leftLeg(-0.5f * play * Math.max(0f, -s), 0.1f + 0.25f * play);
        }
        @Override void props(Props h, float t) {
            float beat = t % 4f, k = snap(t / 0.3f), honk = jab((beat - 0.85f) / 0.25f) + jab((beat - 1.25f) / 0.25f);
            h.head(0f, 3f, 5.2f, (2.5f + 0.9f * honk) * k, (2.5f - 0.9f * honk) * k, 2.3f * k, 0f, 0xFFF52438, honk > 0.3f);
            for (int i = -1; i < 2; i += 2) for (int j = 0; j < 3; j++) h.head((4.9f + 0.8f * (j % 2)) * i, 3.6f + 2.5f * j, -0.5f, 3.4f * k, 3f * k, 5.4f * k, 0.15f * i * j, j == 0 ? 0xFFFF4B5C : j == 1 ? 0xFFFFC93A : 0xFF3FA7F5, false);
            h.head(1.4f, 9.4f, 0.4f, 3.8f * k, 1.2f * k, 3.8f * k, -0.16f, 0xFF7A3FE0, false);
            h.head(1.9f, 11.2f, 0.4f, 2.4f * k, 3f * k, 2.4f * k, -0.16f, 0xFF8F55F2, false);
            h.head(2.3f, 13.2f, 0.4f, 1.5f * k, 1.5f * k, 1.5f * k, 0.785f, 0xFFFFE04A, false);
            for (int i = -1; i < 2; i += 2) h.head(1.7f * i, 1f, 4.3f, 1.6f * k, 0.8f * k, 0.4f, 0.35f * i, 0xFFFF6A7A, false);
            for (int i = -2; i < 3; i++) h.head(1.9f * i, -0.6f, 1.2f, 1.8f * k, 1.3f * k, (i % 2 == 0 ? 8f : 7f) * k, 0f, i % 2 == 0 ? 0xFFFFFFFF : 0xFFFF7FB0, false);
        }
    },
    LAG("Lag", 4f, true) {
        @Override void pose(Rig r, float t) {
            // Runs with three pictures a second, freezes, and catches up all at once.
            float beat = t % 4f, f = (beat < 2.2f ? beat : beat < 3.3f ? 2.2f : 2.2f + (beat - 3.3f) * 9f) * 4f, q = (int) f / 4f, s = sin(q * 8f), warp = beat > 3.3f ? 1f : 0f;
            r.lean = 0.16f + 0.12f * warp;
            r.up = 1.4f * Math.abs(s);
            r.side = (beat < 2.2f ? 1.6f * sin(q * 41f) : 0f) + 3f * warp * sin(q * 17f);
            r.turn = 0.12f * s;
            r.headY = beat > 2.2f && beat < 3.3f ? 0f : 0.25f * sin(q * 23f);
            r.right(0.95f * s, 0f, 0.07f);
            r.left(-0.95f * s, 0f, 0.07f);
            r.legs(-0.95f * s, 0.95f * s, 0.04f);
        }
        @Override void props(Props h, float t) {
            // The waiting ring over the head, and one red bar of four.
            float beat = t % 4f, k = ease(t / 0.2f), f = t * 10f;
            int now = (int) f;
            for (int i = 0; i < 8; i++) {
                float a = i * PI / 4f;
                boolean on = (now - i) % 8 == 0 || (now - i) % 8 == 1;
                h.ground(3.2f * sin(a), 41f + 3.2f * sin(a + PI / 2f), 0f, 1.5f * k, 1.5f * k, 0.8f, 0f, on ? 0xFFFFFFFF : 0xFF77808F, on);
            }
            for (int i = 0; i < 4; i++) h.ground(8f + 1.9f * i, 38.5f + 0.8f * i, 0f, 1.4f * k, (1.6f + 1.6f * i) * k, 0.8f, 0f, i == 0 ? sin(t * 12f) > 0f ? 0xFFFF3B4C : 0xFF8A2732 : 0xFF4B5160, i == 0);
            if (beat > 2.2f && beat < 3.3f) for (int i = 0; i < 5; i++) h.ground(7f * sin(i * 2.3f), 8f + 5f * i, 4f, 5f, 1f, 0.6f, 0f, i % 2 == 0 ? 0xFFFF4FD8 : 0xFF4FF0FF, true);
        }
    },
    NPC("NPC", 6f, true) {
        @Override void pose(Rig r, float t) {
            // The same three moves for ever, each of them a bit too exact.
            float beat = t % 6f, in = ease(t / 0.25f), wave = ease((beat - 0.4f) / 0.12f) * (1f - ease((beat - 2.2f) / 0.12f)), talk = ease((beat - 2.6f) / 0.12f) * (1f - ease((beat - 4.4f) / 0.12f)), turn = ease((beat - 4.7f) / 0.1f) * (1f - ease((beat - 5.5f) / 0.1f));
            float f = beat * 4f, step = (int) f % 2 == 0 ? 1f : -1f, idle = sin(t * 2f);
            r.up = 0.25f * idle * in;
            r.turn = 0.1f * talk * step;
            r.headY = 0.8f * turn;
            r.headZ = 0.12f * talk * step;
            r.headX = 0.1f * talk * step;
            r.right(-0.9f * talk * (step > 0f ? 1f : 0.55f), -0.3f * talk, 0.1f * in + (2.35f + 0.3f * step) * wave);
            r.left(-0.9f * talk * (step > 0f ? 0.55f : 1f), 0.3f * talk, 0.1f * in);
            r.legs(0f, 0f, 0.06f * in);
        }
        @Override void props(Props h, float t) {
            float beat = t % 6f, k = snap(t / 0.25f), y = 41f + 0.8f * sin(t * 3f), talk = ease((beat - 2.6f) / 0.12f) * (1f - ease((beat - 4.4f) / 0.12f));
            // The quest mark. While it talks, its box of text writes itself.
            if (talk < 0.5f) {
                h.ground(0f, y + 3f, 0f, 2.8f * k, 2f * k, 1.8f * k, 0f, 0xFFFFC928, true);
                h.ground(0f, y + 0.6f, 0f, 2.2f * k, 4f * k, 1.6f * k, 0f, 0xFFFFD84F, true);
                h.ground(0f, y - 3.2f, 0f, 2f * k, 2f * k, 1.6f * k, 0f, 0xFFFFC928, true);
                return;
            }
            h.ground(0f, 41f, -0.6f, 25f * talk, 9f * talk, 0.6f, 0f, 0xFFF7F2E4, false);
            h.ground(0f, 41f, -0.9f, 26.4f * talk, 10.4f * talk, 0.5f, 0f, 0xFF5D4A3A, false);
            for (int i = 0; i < 3; i++) {
                float w = (i == 2 ? 11f : 20f) * ease((beat - 2.8f - 0.45f * i) / 0.42f);
                if (w > 0.3f) h.ground(-10f + w / 2f, 43.4f - 2.5f * i, 0f, w, 1.1f, 0.5f, 0f, 0xFF4A4250, false);
            }
        }
    },
    BRAIN("Riesenhirn", 6.4f, false) {
        @Override void pose(Rig r, float t) {
            // Every thought makes it bigger, until it carries you off.
            float in = ease(t / 0.3f), think = in * (1f - ease((t - 3.5f) / 0.3f)), grow = jab((t - 0.8f) / 0.3f) + jab((t - 1.7f) / 0.3f) + jab((t - 2.6f) / 0.3f), sky = ease((t - 3.5f) / 0.7f) * (1f - ease((t - 5.8f) / 0.4f)), s = sin(t * 2.6f);
            r.air = sky > 0.05f;
            r.up = 0.7f * grow + (7f + 0.9f * s) * sky;
            r.lean = 0.1f * think - 0.14f * sky;
            r.headX = 0.16f * think - 0.22f * grow - 0.16f * sky;
            r.headZ = 0.08f * think * s;
            r.right(-2.2f * think - 0.35f * sky, -0.35f * think, 0.05f + 1.25f * sky);
            r.left(-2.2f * think - 0.35f * sky, 0.35f * think, 0.05f + 1.25f * sky);
            r.rightLeg(0.2f * sky, 0.05f);
            r.leftLeg(-0.5f * sky, 0.05f);
        }
        @Override void props(Props h, float t) {
            float big = 0.45f * snap((t - 0.2f) / 0.3f) + 0.3f * snap((t - 0.8f) / 0.3f) + 0.35f * snap((t - 1.7f) / 0.3f) + 0.45f * snap((t - 2.6f) / 0.3f), end = 1f - ease((t - 5.9f) / 0.35f), k = big * end * (1f + 0.03f * sin(t * 12f)), sky = ease((t - 3.5f) / 0.5f) * end;
            if (k < 0.03f) return;
            boolean glow = t > 2.6f;
            for (int i = -1; i < 2; i += 2) {
                h.head(2.5f * i * k, 8f + 2.6f * k, 0f, 4.7f * k, 5f * k, 8.6f * k, 0f, 0xFFFF9EBB, glow);
                h.head(2.3f * i * k, 8f + 5.4f * k, 0f, 3.4f * k, 1.2f * k, 6.4f * k, 0f, 0xFFFFB6CC, glow);
                h.head(5f * i * k, 8f + 2.2f * k, -0.4f * k, 0.9f * k, 3.2f * k, 6f * k, 0f, 0xFFF587A8, glow);
                for (int j = 0; j < 3; j++) h.head(2.5f * i * k, 8f + (1.3f + 1.5f * j) * k, 4.4f * k, (j == 1 ? 3.8f : 3f) * k, 0.5f * k, 0.4f * k, 0.2f * i * (j - 1), 0xFFD9668B, false);
            }
            if (sky > 0.05f) for (int i = 0; i < 10; i++) {
                float a = i * PI / 5f + t * 0.5f, far = (14f + 1.5f * sin(t * 7f + i)) * sky;
                h.head(far * sin(a), 12f + far * sin(a + PI / 2f), -3f, 0.9f, 5f * sky, 0.7f, -a, i % 2 == 0 ? 0xFF8FE4FF : 0xFFFFC7F0, true);
            }
        }
    },
    STONKS("Stonks", 6f, false) {
        @Override void pose(Rig r, float t) {
            // Arms folded in front of the chart. It only goes one way. Nods, thumb up.
            float in = ease(t / 0.35f), up = ease((t - 3.4f) / 0.25f), nod = up * jab((t - 3.9f) / 0.3f) + up * jab((t - 4.4f) / 0.3f);
            r.turn = -0.22f * in;
            r.lean = -0.09f * in;
            r.headX = -0.1f * in + 0.2f * nod;
            r.headY = 0.15f * in;
            r.headZ = 0.05f * in;
            r.right((-1.05f * (1f - up) - 1.5f * up) * in, (-0.9f * (1f - up) + 0.1f * up) * in, 0f);
            r.left(-1.1f * in, 0.95f * in, 0f);
            r.legs(0.05f * in, -0.05f * in, 0.1f * in);
        }
        @Override void props(Props h, float t) {
            float k = snap((t - 0.1f) / 0.35f) * (1f - ease((t - 5.6f) / 0.3f));
            if (k < 0.03f) return;
            h.ground(0f, 26f, -11f, 40f * k, 30f * k, 0.8f, 0f, 0xFF16264A, false);
            for (int i = 0; i < 4; i++) h.ground(0f, 16f + 6.5f * i, -10.5f, 38f * k, 0.3f, 0.3f, 0f, 0xFF35508A, false);
            // Down a bit, up a bit, then through the roof.
            float x = -17f, y = 16f;
            for (int i = 0; i < 6; i++) {
                float a = i % 2 == 0 ? 0.75f : -0.35f, long1 = i == 5 ? 0f : i == 4 ? 15f : 8f, part = ease((t - 0.7f - 0.45f * i) / 0.45f) * long1;
                if (i == 4) a = 0.95f;
                float ex = x + part * sin(a + PI / 2f), ey = y + part * sin(a);
                if (part > 0.1f) h.ground((x + ex) / 2f, (y + ey) / 2f, -9.9f, part + 1.4f, 1.9f, 1f, a, 0xFFFF8A2B, true);
                if (part > 0.1f && part < long1 || i == 4 && part > 0.1f) for (int j = -1; j < 2; j += 2) h.ground(ex - 1.8f * sin(a + 0.8f * j + PI / 2f), ey - 1.8f * sin(a + 0.8f * j), -9.8f, 5.4f, 1.9f, 1f, a + 0.8f * j, 0xFFFFA24D, true);
                x = x + long1 * sin(a + PI / 2f);
                y = y + long1 * sin(a);
            }
            float up = ease((t - 3.4f) / 0.25f) * k;
            if (up > 0.03f) h.right(0f, 0f, 2.6f, 1.3f * up, 1.3f * up, 2.8f * up, 0f, 0xFFE8B48E, false);
            // The tie.
            h.ground(0f, 19f, 2.7f, 1.6f * k, 7f * k, 0.5f, 0f, 0xFFD83A4A, false);
        }
    },
    DUCK("Quietscheente", 4f, true) {
        @Override void pose(Rig r, float t) {
            // Squeak. Squeak. Happy.
            float beat = t % 4f, in = ease(t / 0.3f), press = jab((beat - 0.6f) / 0.3f) + jab((beat - 1.1f) / 0.3f) + jab((beat - 2.4f) / 0.2f) + jab((beat - 2.65f) / 0.2f) + jab((beat - 2.9f) / 0.3f), s = sin(t * 3.2f);
            r.lean = 0.07f * in + 0.05f * press;
            r.up = 0.6f * press;
            r.side = 0.5f * s * in;
            r.tilt = 0.04f * s;
            r.headX = 0.26f * in - 0.12f * press;
            r.headZ = 0.16f * s * in;
            r.right(-1.22f * in, (-0.1f - 0.24f * press) * in, 0.03f);
            r.left(-1.22f * in, (0.1f + 0.24f * press) * in, 0.03f);
            r.legs(0f, 0f, 0.06f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 4f, k = snap(t / 0.3f), press = jab((beat - 0.6f) / 0.3f) + jab((beat - 1.1f) / 0.3f) + jab((beat - 2.4f) / 0.2f) + jab((beat - 2.65f) / 0.2f) + jab((beat - 2.9f) / 0.3f), w = k * (1f - 0.3f * press), g = k * (1f + 0.25f * press), y = 18f, x = 0.5f * sin(t * 3.2f);
            h.ground(x, y, 11.5f, 7.4f * w, 5.2f * g, 8.4f * k, 0f, 0xFFFFD630, false);
            h.ground(x, y + 4.8f * g, 13.4f, 5.4f * w, 5f * g, 5.2f * k, 0f, 0xFFFFE052, false);
            h.ground(x, y + 4.2f * g, 16.6f, 3.4f * w, 1.3f + 1.2f * press, 2.2f * k, 0f, 0xFFFF8524, false);
            h.ground(x, y + 1.6f * g, 6.8f, 3.4f * w, 2.4f * g, 2f * k, 0f, 0xFFF5C51E, false);
            for (int i = -1; i < 2; i += 2) {
                h.ground(x + 1.6f * i * w, y + 5.8f * g, 16.1f, 1f, press > 0.4f ? 0.3f : 1.3f, 0.4f, 0f, 0xFF1B1820, false);
                h.ground(x + 3.9f * i * w, y + 0.4f, 11f, 0.9f, 2.8f * g, 4.6f * k, 0.25f * i * press, 0xFFF5C51E, false);
            }
        }
    },
    BANANA("Bananenschale", 5.4f, false) {
        @Override void pose(Rig r, float t) {
            // Strolls along, whistles, and then there is that peel.
            float walk = ease(t / 0.2f) * (1f - ease((t - 1.4f) / 0.1f)), s = sin(t * 7f), k = Math.max(0f, Math.min(1f, (t - 1.45f) / 0.6f)), fall = k * k, over = ease(k * 1.25f), hop = jab((t - 1.45f) / 0.62f), flail = ease((t - 1.45f) / 0.1f) * (1f - ease((t - 2.1f) / 0.15f)), bump = t > 2.05f ? Math.abs(sin((t - 2.05f) * 12f)) * Math.max(0f, 1f - (t - 2.05f) * 2.4f) : 0f, daze = ease((t - 2.5f) / 0.4f);
            r.air = k > 0f;
            r.up = 0.5f * walk * Math.abs(s) + 9f * hop - 8.2f * fall + 1.3f * bump;
            r.lean = -0.04f * walk - 1.5f * over;
            r.tilt = 0.04f * walk * s;
            r.headX = -0.14f * walk - 0.1f * fall;
            r.headY = 0.4f * daze * sin(t * 4f);
            r.right(0.5f * walk * s - 2.2f * flail - 0.1f * fall, 0f, 0.06f + 0.9f * flail + 0.75f * fall);
            r.left(-0.5f * walk * s - 2.2f * flail - 0.1f * fall, 0f, 0.06f + 0.9f * flail + 0.75f * fall);
            r.rightLeg(-0.5f * walk * s - 1.5f * over - 0.5f * hop, 0.05f + 0.15f * fall);
            r.leftLeg(0.5f * walk * s - 1.5f * over - 0.2f * hop, 0.05f + 0.15f * fall);
        }
        @Override void props(Props h, float t) {
            // The peel waits, then flies off over the head.
            float fly = Math.max(0f, t - 1.45f), x = -1.9f - 10f * fly, y = Math.max(0.8f, 0.8f + 46f * fly - 42f * fly * fly), turn = y > 0.9f ? fly * 11f : 0f, in = ease(t / 0.2f);
            h.ground(x, y + 0.9f, 4f, 1.6f * in, 1.8f * in, 1.6f * in, turn, 0xFF9A7A2C, false);
            for (int i = -1; i < 2; i += 2) h.ground(x + 2f * i * sin(turn + PI / 2f), y + 2f * i * sin(turn), 4f, 4.6f * in, 0.8f * in, 1.8f * in, turn - 0.3f * i, 0xFFFFDE3C, false);
            h.ground(x, y, 4f, 1.8f * in, 0.8f * in, 6f * in, turn, 0xFFFFE968, false);
            float star = ease((t - 2.3f) / 0.3f) * (1f - ease((t - 5f) / 0.3f));
            if (star > 0.03f) for (int i = 0; i < 5; i++) {
                float a = t * 4.5f + i * 2f * PI / 5f;
                h.ground(7f * sin(a), 9f + 1.2f * sin(t * 6f + i), -17f + 6f * sin(a + PI / 2f), 2f * star, 2f * star, 1f, a, i % 2 == 0 ? 0xFFFFE24A : 0xFFFFFFFF, true);
            }
        }
    },
    TOILET("Stilles Örtchen", 9f, true) {
        @Override void pose(Rig r, float t) {
            // Reads the paper. Effort. Relief. Flush.
            float beat = t % 9f, in = ease(t / 0.4f), push = ease((beat - 3f) / 0.4f) * (1f - ease((beat - 5f) / 0.15f)), ah = ease((beat - 5.1f) / 0.3f) * (1f - ease((beat - 6.6f) / 0.3f)), pull = jab((beat - 6.7f) / 0.8f), read = in * (1f - pull);
            r.up = -3.6f * in;
            r.lean = (0.14f + 0.34f * push - 0.24f * ah) * in;
            r.side = 0.16f * push * sin(t * 50f);
            r.shoulders = 0.9f * push;
            r.headX = 0.2f * read - 0.1f * push - 0.5f * ah;
            r.headY = 0.16f * read * (1f - push - ah) * sin(t * 1.9f);
            r.right(-1.2f * read - 2.6f * pull, -0.2f * read, 0.06f + 0.15f * pull);
            r.left(-1.2f * in, 0.2f * in, 0.06f);
            r.legs(-1.45f * in, -1.45f * in, 0.14f * in);
        }
        @Override void props(Props h, float t) {
            float beat = t % 9f, k = snap(t / 0.35f), pull = jab((beat - 6.7f) / 0.8f);
            h.ground(0f, 2.4f * k, -1f, 5f * k, 4.8f * k, 6f * k, 0f, 0xFFE6EAF1, false);
            h.ground(0f, 5.4f * k, 0f, 8.6f * k, 2.4f * k, 10f * k, 0f, 0xFFF9FBFE, false);
            h.ground(0f, 6.9f * k, 0f, 9.4f * k, 0.8f * k, 10.8f * k, 0f, 0xFFD8A46A, false);
            h.ground(0f, 14f * k, -7.4f, 11f * k, 10f * k, 4f * k, 0f, 0xFFF1F4F9, false);
            h.ground(0f, 19.4f * k, -7.4f, 12f * k, 1f * k, 4.8f * k, 0f, 0xFFFFFFFF, false);
            h.ground(-7.4f, 24f - 4f * pull, -6.6f, 0.4f, 11f * k, 0.4f, 0f, 0xFFB7BCC8, false);
            h.ground(-7.4f, 18f - 4f * pull, -6.6f, 1.5f * k, 2f * k, 1.5f * k, 0f, 0xFF8C5A34, false);
            // The roll beside it.
            h.ground(10f, 11f, 2f, 1.6f * k, 3.4f * k, 3.4f * k, 0f, 0xFFFFFFFF, false);
            h.ground(10f, 7.6f, 3.6f, 1.4f * k, 5f * k, 0.3f, 0f, 0xFFF3F3F6, false);
            // The paper hides most of the face.
            float fold = 1f - ease((beat - 6.4f) / 0.2f) + ease((beat - 7.6f) / 0.3f);
            if (fold > 0.05f) {
                for (int i = -1; i < 2; i += 2) h.ground(3.6f * i * fold, 15.5f, 13f - 0.5f, 7f * k * fold, 9.5f * k, 0.5f, 0f, 0xFFF1EDE0, false);
                h.ground(0f, 18.8f, 13.1f, 11f * k * fold, 1.4f * k, 0.3f, 0f, 0xFF38343C, false);
                h.ground(-3.5f * fold, 14.6f, 13.1f, 4.6f * k * fold, 4.4f * k, 0.3f, 0f, 0xFF9AA0AC, false);
                for (int i = 0; i < 4; i++) h.ground(3.5f * fold, 16.4f - 1.4f * i, 13.1f, 5f * k * fold, 0.5f, 0.3f, 0f, 0xFF8B8790, false);
            }
        }
    },
    MEWING("Mewing", 5.6f, false) {
        @Override void pose(Rig r, float t) {
            // Shh. Can't talk. One finger along the jaw, and the profile for everyone.
            float shh = ease(t / 0.3f) * (1f - ease((t - 1.5f) / 0.25f)), jaw = ease((t - 1.6f) / 0.3f) * (1f - ease((t - 3.5f) / 0.3f)), run = ease((t - 2f) / 1.1f), show = ease((t - 3.4f) / 0.4f), nod = show * jab((t - 4f) / 0.35f);
            r.turn = -0.18f * shh + 0.5f * show;
            r.lean = 0.06f * shh - 0.12f * show;
            r.headX = 0.08f * shh - 0.24f * jaw - 0.16f * show - 0.12f * nod;
            r.headY = 0.18f * shh + 0.45f * jaw * run + 0.35f * show;
            r.headZ = 0.1f * jaw;
            r.right(-1.98f * shh - (2f + 0.1f * run) * jaw - 1f * show, -0.52f * shh - (0.5f - 0.5f * run) * jaw - 0.9f * show, 0.03f);
            r.left(-1f * show, 0.95f * show, 0.06f);
            r.legs(0.06f * show, -0.06f * show, 0.06f + 0.05f * show);
        }
        @Override void props(Props h, float t) {
            float run = ease((t - 2f) / 1.1f), gone = 1f - ease((t - 5.1f) / 0.3f);
            if (run < 0.03f || gone < 0.03f) return;
            // The line of light the finger draws, and the chin it leaves behind.
            h.head(-4.3f + 4.3f * run, 0.2f, 4.4f, 8.6f * run * gone, 1f * gone, 0.6f, 0f, 0xFFFFE9A8, true);
            for (int i = -1; i < 2; i += 2) h.head(4.3f * i, 1.1f, 2.4f, 0.6f, 1f * gone, 4f * run * gone, 0f, 0xFFFFE9A8, true);
            float shine = jab((t - 3.3f) / 0.8f) + jab((t - 4.3f) / 0.6f);
            if (shine > 0.05f) for (int i = 0; i < 2; i++) h.head(-4.8f, 0.9f, 4.8f, 0.9f * shine, 8f * shine, 0.6f, 0.785f + i * PI / 2f, 0xFFFFFFFF, true);
        }
    },
    CAT_VIBE("Vibende Katze", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Two beats a second, all of it in the neck.
            float in = ease(t / 0.3f), p = t * 2f * PI, s = sin(p), b = Math.abs(sin(p)), paw = sin(p / 2f);
            r.up = -0.5f * b * in;
            r.side = 0.7f * s * in;
            r.tilt = 0.05f * s * in;
            r.turn = 0.14f * paw * in;
            r.headZ = 0.3f * s * in;
            r.headX = (0.2f * b - 0.08f) * in;
            r.right((-1.55f - 0.28f * s) * in, -0.16f * in, 0.03f);
            r.left((-1.55f + 0.28f * s) * in, 0.16f * in, 0.03f);
            r.legs(-0.1f * b * in, -0.1f * b * in, 0.08f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.3f), s = sin(t * 2f * PI);
            for (int i = -1; i < 2; i += 2) {
                for (int j = 0; j < 3; j++) h.head((2.7f + 0.3f * j) * i, 8.7f + 1.1f * j, 0.6f, (3.2f - j) * k, 1.2f * k, 1.4f * k, 0f, 0xFFF4F2F5, false);
                h.head(2.8f * i, 9.1f, 1.4f, 1.3f * k, 1.6f * k, 0.3f, 0f, 0xFFFFA9C2, false);
                for (int j = 0; j < 2; j++) h.head(5.2f * i, 2.6f - 1.1f * j, 4.4f, 4f * k, 0.35f, 0.35f, 0.12f * i * (j == 0 ? 1f : -1f), 0xFFFFFFFF, false);
                // Headphones between the ears.
                h.head(4.9f * i, 4f, 0f, 1.8f * k, 4.2f * k, 4.2f * k, 0f, 0xFF2C2732, false);
                h.head(5.9f * i, 4f, 0f, 0.5f * k, 2.4f * k, 2.4f * k, 0f, 0xFFFF5FA8, true);
            }
            h.head(0f, 2.8f, 4.5f, 1.3f * k, 0.9f * k, 0.6f, 0f, 0xFFFF8FB0, false);
            h.head(0f, 8.7f, -0.8f, 9.6f * k, 1f * k, 1.6f * k, 0f, 0xFF2C2732, false);
            // The tail keeps time too.
            for (int i = 0; i < 6; i++) h.ground(s * 0.32f * i * i * 0.5f, 11f + 1.9f * i, -3.5f - 2.2f * sin(i * 0.55f), 1.9f * k, 2.4f * k, 1.9f * k, -0.14f * s * i, i == 5 ? 0xFFFFA9C2 : 0xFFF4F2F5, false);
        }
    },
    BONK("Bonk", 4f, false) {
        @Override void pose(Rig r, float t) {
            // That head over there is asking for it.
            float in = ease(t / 0.25f), wind = ease((t - 0.3f) / 0.5f) * (1f - ease((t - 1.15f) / 0.1f)), hit = ease((t - 1.15f) / 0.12f) * (1f - ease((t - 2.1f) / 0.4f)), proud = ease((t - 2.4f) / 0.35f);
            r.lean = -0.18f * wind + 0.34f * hit - 0.08f * proud;
            r.turn = -0.15f * wind + 0.1f * hit + 0.2f * proud;
            r.up = 1f * wind;
            r.headX = 0.12f * in * (1f - proud) - 0.16f * proud;
            r.headZ = 0.14f * proud;
            r.right((-0.4f * in * (1f - wind) * (1f - hit) - 2.9f * wind - 0.95f * hit) * (1f - proud) - 0.25f * proud, -0.18f * hit, 0.12f);
            r.left(-0.5f * wind - 0.2f * hit + 0.35f * proud, 0f, 0.12f + 0.3f * wind + 0.6f * proud);
            r.rightLeg(-0.28f * hit, 0.06f);
            r.leftLeg(0.25f * hit, 0.06f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.25f), hit = ease((t - 1.24f) / 0.06f), flat = hit * (0.5f + 0.5f * (1f - ease((t - 1.35f) / 0.5f))), gone = 1f - ease((t - 3.6f) / 0.3f), b = k * gone;
            for (int i = 0; i < 4; i++) h.right(0f, -2f - 3.4f * i, 0.5f, (1.4f + 0.55f * i) * b, 3.6f * b, (1.4f + 0.55f * i) * b, 0f, i == 0 ? 0xFF5A3A28 : 0xFFD59B5C, false);
            // A melon with a face on a post.
            float w = 8f * b * (1f + 0.22f * flat), g = 8f * b * (1f - 0.42f * flat), y = 7f + g / 2f;
            h.ground(-3.5f, 3.5f, 15f, 2.4f * b, 7f * b, 2.4f * b, 0f, 0xFF7E5A38, false);
            h.ground(-3.5f, y, 15f, w, g, w, 0f, 0xFF74A838, false);
            for (int i = -1; i < 2; i++) h.ground(-3.5f + 2.6f * i, y, 15f, 0.9f * b, g + 0.2f, w + 0.3f, 0f, 0xFF4C7A25, false);
            for (int i = -1; i < 2; i += 2) {
                h.ground(-3.5f + 1.8f * i, y + 0.8f, 15f + w / 2f, 1.8f * b, (hit > 0.5f ? 0.5f : 1.8f) * b, 0.5f, hit * 0.5f * i, 0xFF17141B, false);
            }
            h.ground(-3.5f, y - 1.8f, 15f + w / 2f, 2f * b, (hit > 0.5f ? 1.4f : 0.5f) * b, 0.5f, 0f, 0xFF17141B, false);
            float lump = snap((t - 1.5f) / 0.5f) * b;
            if (t > 1.5f) h.ground(-3.5f, y + g / 2f + 1.3f * lump, 15f, 2.6f * lump, 2.8f * lump, 2.6f * lump, 0f, 0xFFFF6F86, false);
            float star = ease((t - 1.24f) / 0.1f) * (1f - ease((t - 1.6f) / 0.3f));
            if (star > 0.04f) for (int i = 0; i < 8; i++) {
                float a = i * PI / 4f, far = 5f + 16f * (t - 1.24f);
                h.ground(-3.5f + far * sin(a), y + 3f + far * sin(a + PI / 2f), 16f, 1f * star, 4f * star, 0.8f, -a, i % 2 == 0 ? 0xFFFFE04A : 0xFFFFFFFF, true);
            }
        }
    },
    TABLE_FLIP("Tischwurf", 4.8f, false) {
        @Override void pose(Rig r, float t) {
            // Breathe in. Breathe out. No.
            float in = ease(t / 0.3f) * (1f - ease((t - 1.5f) / 0.1f)), boil = in * ease((t - 0.5f) / 0.9f), flip = ease((t - 1.5f) / 0.16f) * (1f - ease((t - 2.2f) / 0.35f)), huff = ease((t - 2.5f) / 0.35f), s = sin(t * 46f), pant = huff * sin(t * 7f);
            r.lean = 0.34f * in - 0.28f * flip + 0.2f * huff + 0.05f * pant;
            r.side = 0.3f * boil * s;
            r.up = 1.8f * jab((t - 1.5f) / 0.4f);
            r.shoulders = 0.9f * boil + 0.6f * pant;
            r.headX = 0.16f * in - 0.3f * flip + 0.05f * huff;
            r.headZ = 0.06f * boil * s;
            r.right(-0.98f * in - 2.75f * flip - 0.1f * huff, -0.08f * in, 0.08f - 0.35f * flip + 0.3f * huff);
            r.left(-0.98f * in - 2.75f * flip - 0.1f * huff, 0.08f * in, 0.08f - 0.35f * flip + 0.3f * huff);
            r.rightLeg(-0.2f * flip, 0.1f + 0.06f * huff);
            r.leftLeg(0.25f * flip, 0.1f + 0.06f * huff);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.3f) * (1f - ease((t - 4.3f) / 0.3f)), go = Math.max(0f, Math.min(1.05f, t - 1.53f)), x = 26f * go, y = 11f + 62f * go - 66f * go * go, turn = -go * 6.1f, z = 12f + 5f * go, c = sin(turn + PI / 2f), s = sin(turn);
            if (k < 0.03f) return;
            h.ground(x, y, z, 22f * k, 1.4f * k, 11f * k, turn, 0xFFA8713F, false);
            for (int i = -1; i < 2; i += 2) for (int j = -1; j < 2; j += 2) h.ground(x + 9.3f * i * c + 5.3f * s, y + 9.3f * i * s - 5.3f * c, z + 4.2f * j, 1.5f * k, 9.6f * k, 1.5f * k, turn, 0xFF7D5230, false);
            // Cup and plates take their own way.
            for (int i = 0; i < 3; i++) {
                float px = 6f * (i - 1) + (10f * i + 4f) * go, py = Math.max(0.8f, 13f + (70f + 14f * i) * go - (82f + 6f * i) * go * go);
                h.ground(px, py, z + 2f * i, (i == 1 ? 2.6f : 5f) * k, (i == 1 ? 3.2f : 0.7f) * k, (i == 1 ? 2.6f : 5f) * k, go * (7f + 3f * i), i == 1 ? 0xFFFF6FA5 : 0xFFF7F8FB, false);
            }
            float rage = ease((t - 0.6f) / 0.3f) * (1f - ease((t - 2.2f) / 0.2f));
            if (rage > 0.04f) for (int i = 0; i < 4; i++) h.head(5f + (i % 2 == 0 ? -1.3f : 1.3f), 9.5f + (i < 2 ? 1.3f : -1.3f), 2f, 1.8f * rage, 0.8f * rage, 0.7f, i == 0 || i == 3 ? 0.785f : -0.785f, 0xFFFF2F3F, true);
        }
    },
    DRAMA("Dun Dun Duuun", 5.4f, false) {
        @Override void pose(Rig r, float t) {
            // Left. Right. Front! And down onto one knee.
            float a = snap((t - 0.4f) / 0.12f) * (1f - ease((t - 1.05f) / 0.05f)), b = snap((t - 1.05f) / 0.12f) * (1f - ease((t - 1.7f) / 0.05f)), c = snap((t - 1.7f) / 0.14f), low = ease((t - 2.7f) / 0.5f), s = sin(t * 30f) * c * (1f - ease((t - 2.2f) / 0.4f));
            r.lean = -0.1f * (a + b) + 0.24f * c * (1f - low) - 0.16f * low;
            r.turn = 0.55f * a - 0.55f * b;
            r.side = 0.3f * s;
            r.headY = 0.5f * a - 0.5f * b + 0.3f * low;
            r.headX = -0.1f * (a + b + c) - 0.25f * low;
            r.headZ = 0.14f * low;
            r.right(-1f * a - 0.3f * b - 1.75f * c * (1f - low) - 2.2f * low, -0.6f * a - 0.3f * c * (1f - low) - 0.5f * low, 0.05f + 0.5f * b + 0.2f * c * (1f - low));
            r.left(-0.3f * a - 1f * b - 1.75f * c * (1f - low) - 0.35f * low, 0.6f * b + 0.3f * c * (1f - low), 0.05f + 0.5f * a + 0.2f * c * (1f - low) + 0.9f * low);
            r.rightLeg(1.25f * low - 0.2f * c * (1f - low), 0.08f);
            r.leftLeg(-1.15f * low + 0.2f * c * (1f - low), 0.08f);
        }
        @Override void props(Props h, float t) {
            float k = ease((t - 1.65f) / 0.1f) * (1f - ease((t - 5f) / 0.3f));
            if (k < 0.03f) return;
            // The spot finds its star; rays burst behind on the last note.
            h.ground(0f, 0.3f, 0f, 24f * k, 0.5f, 24f * k, 0f, 0xFFFFE9A0, true);
            h.ground(0f, 0.25f, 0f, 30f * k, 0.4f, 17f * k, 0f, 0xFFFFDC7A, true);
            h.ground(0f, 0.25f, 0f, 17f * k, 0.4f, 30f * k, 0f, 0xFFFFDC7A, true);
            float burst = k * (1f - ease((t - 2.5f) / 0.6f));
            if (burst > 0.03f) for (int i = 0; i < 14; i++) {
                float a = i * PI / 7f, far = 21f + 3f * (i % 2) + 2f * sin(t * 24f + i);
                h.ground(far * sin(a), 20f + far * sin(a + PI / 2f), -7f, 2f * burst, 13f * burst, 0.6f, -a, i % 2 == 0 ? 0xFFE8263C : 0xFFFFFFFF, true);
            }
        }
    },
    GHOST("Bettlaken-Geist", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Hovers. And every few seconds: boo!
            float beat = t % 5f, in = ease(t / 0.4f), boo = ease((beat - 2.6f) / 0.1f) * (1f - ease((beat - 3.6f) / 0.4f)), s = sin(t * 2.1f);
            r.air = true;
            r.up = (3f + 1.1f * s) * in + 2f * boo;
            r.side = 1.4f * sin(t * 1.3f) * in;
            r.tilt = 0.05f * sin(t * 1.3f) * in;
            r.lean = 0.08f * in + 0.16f * boo;
            r.headZ = 0.1f * sin(t * 1.7f) * in;
            r.headX = -0.15f * boo;
            r.right((-1.15f - 0.16f * s) * in - 1.1f * boo, 0.1f * in, 0.1f - 0.2f * boo + 0.06f * boo * sin(t * 30f));
            r.left((-1.15f + 0.16f * s) * in - 1.1f * boo, -0.1f * in, 0.1f - 0.2f * boo - 0.06f * boo * sin(t * 30f));
            r.legs(0.25f * in, 0.15f * in, 0.02f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 5f, k = snap(t / 0.3f), in = ease(t / 0.4f), boo = ease((beat - 2.6f) / 0.1f) * (1f - ease((beat - 3.6f) / 0.4f)), up = (3f + 1.1f * sin(t * 2.1f)) * in + 2f * boo, x = 1.4f * sin(t * 1.3f) * in;
            h.head(0f, 3.6f, 0f, 9.8f * k, 10.6f * k, 9.8f * k, 0f, 0xFFF6F7FC, false);
            h.head(0f, 9.2f, 0f, 7.4f * k, 1.2f * k, 7.4f * k, 0f, 0xFFFFFFFF, false);
            for (int i = -1; i < 2; i += 2) h.head(2f * i, 4.3f, 5f, 1.9f * k, (2.8f + 0.9f * boo) * k, 0.4f, 0f, 0xFF211D29, false);
            if (boo > 0.05f) h.head(0f, 1f, 5f, 2.4f * boo, 2.6f * boo, 0.4f, 0f, 0xFF211D29, false);
            h.right(0f, 4.6f, 0f, 5.2f * k, 13.4f * k, 5.2f * k, 0f, 0xFFF1F3F9, false);
            h.left(0f, 4.6f, 0f, 5.2f * k, 13.4f * k, 5.2f * k, 0f, 0xFFF1F3F9, false);
            h.ground(x, 18f + up, 0.4f, 9.6f * k, 13f * k, 7f * k, 0f, 0xFFF6F7FC, false);
            h.ground(x, 9f + up, 0f, 11f * k, 8f * k, 8.6f * k, 0f, 0xFFF1F3F9, false);
            // The hem swings behind.
            for (int i = 0; i < 5; i++) h.ground(x * 0.7f + 2.5f * (i - 2), 3.4f + up + 0.7f * sin(t * 4f + i * 1.9f), 0.3f * sin(t * 3f + i), 2.5f * k, (4.6f + i % 2 * 1.6f) * k, 9f * k, 0f, i % 2 == 0 ? 0xFFF6F7FC : 0xFFE6E9F4, false);
        }
    },
    ASCEND("Erleuchtung", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Arms out, eyes up, and slowly off the ground.
            float in = ease(t / 0.6f), rise = ease((t - 0.5f) / 2.5f), s = sin(t * 1.6f);
            r.air = true;
            r.up = (11f + 1.2f * s) * rise;
            r.lean = -0.08f * in;
            r.headX = -0.3f * in + 0.04f * s;
            r.right(0f, 0f, (1.5f + 0.05f * s) * in);
            r.left(0f, 0f, (1.5f + 0.05f * s) * in);
            r.rightLeg(0.1f * rise, 0.02f);
            r.leftLeg(0.2f * rise, 0.02f);
        }
        @Override void props(Props h, float t) {
            float k = snap((t - 0.4f) / 0.5f), rise = ease((t - 0.5f) / 2.5f), up = (11f + 1.2f * sin(t * 1.6f)) * rise;
            if (t < 0.4f) return;
            for (int i = 0; i < 10; i++) {
                float a = i * PI / 5f;
                h.head(4.6f * sin(a) * k, 11.6f, 4.6f * sin(a + PI / 2f) * k, 2.9f, 0.9f, 2.9f, 0f, 0xFFFFE27A, true);
            }
            // Rays turn slowly behind it, a soft light lies below.
            for (int i = 0; i < 12; i++) {
                float a = i * PI / 6f + t * 0.35f, far = 24f + 2f * sin(t * 2f + i * 2f);
                h.ground(far * sin(a), 22f + up + far * sin(a + PI / 2f), -7f, (i % 2 == 0 ? 2.2f : 1.1f) * rise, (i % 2 == 0 ? 17f : 11f) * rise, 0.5f, -a, i % 2 == 0 ? 0xFFFFF0B0 : 0xFFFFD86A, true);
            }
            h.ground(0f, 0.3f, 0f, 15f * rise, 0.4f, 15f * rise, 0f, 0xFFFFEEB4, true);
            for (int i = 0; i < 6; i++) {
                float go = (t * 0.35f + i / 6f) % 1f, a = i * 1.9f + t * 0.8f;
                h.ground(9f * sin(a), 42f * go, 9f * sin(a + PI / 2f), 0.9f * rise, 0.9f * rise, 0.9f, 0.785f, 0xFFFFFFFF, true);
            }
        }
    },
    POTATO("Heilige Kartoffel", 7f, false) {
        @Override void pose(Rig r, float t) {
            // Digs in the pocket, lifts it to the sky, and then it gets a cuddle.
            float dig = ease(t / 0.3f) * (1f - ease((t - 0.9f) / 0.25f)), lift = ease((t - 1f) / 0.45f) * (1f - ease((t - 4.4f) / 0.4f)), love = ease((t - 4.5f) / 0.4f), s = sin(t * 5f);
            r.lean = 0.24f * dig - 0.14f * lift + 0.08f * love;
            r.turn = -0.35f * dig;
            r.up = 0.5f * lift;
            r.side = 0.9f * love * s;
            r.tilt = 0.08f * love * s;
            r.headX = 0.25f * dig - 0.45f * lift + 0.3f * love;
            r.headZ = 0.2f * love;
            r.right(0.5f * dig - 2.7f * lift - 1.2f * love, 0.3f * dig - 0.5f * love, 0.1f - 0.34f * lift);
            r.left(-0.1f * dig - 2.7f * lift - 1.2f * love, 0.5f * love, 0.1f - 0.34f * lift);
            r.rightLeg(0.1f * lift, 0.07f);
            r.leftLeg(-0.1f * lift, 0.07f);
        }
        @Override void props(Props h, float t) {
            float k = snap((t - 1.1f) / 0.3f) * (1f - ease((t - 6.6f) / 0.3f)), lift = ease((t - 1f) / 0.45f) * (1f - ease((t - 4.4f) / 0.4f)), love = ease((t - 4.5f) / 0.4f), shine = ease((t - 1.5f) / 0.3f) * (1f - ease((t - 4.2f) / 0.3f));
            if (t < 1.1f || k < 0.03f) return;
            float y = 18f + 20f * lift, x = 0.9f * love * sin(t * 5f), z = 8f - 4f * lift, a = 0.25f * sin(t * 1.8f);
            h.ground(x, y, z, 6.6f * k, 4.6f * k, 4.4f * k, a, 0xFFC98F4C, false);
            h.ground(x, y, z, 7.8f * k, 3.2f * k, 3.4f * k, a, 0xFFD8A05C, false);
            h.ground(x, y, z, 5f * k, 5.4f * k, 3.6f * k, a, 0xFFD8A05C, false);
            for (int i = 0; i < 4; i++) h.ground(x - 2.4f + 1.9f * i, y + 1.1f - 1.5f * (i % 2), z + 2.1f * k, 0.7f * k, 0.5f * k, 0.4f, 0f, 0xFF8C5E2C, false);
            // Two blinking eyes. It likes you as well.
            boolean shut = t % 1.7f < 0.12f;
            for (int i = -1; i < 2; i += 2) h.ground(x + 1.2f * i * k, y + 0.6f, z + 2.4f * k, 0.9f * k, (shut ? 0.2f : 1.2f) * k, 0.4f, 0f, 0xFF1C181E, false);
            if (shine > 0.04f) for (int i = 0; i < 12; i++) {
                float b = i * PI / 6f + t * 0.7f, far = 11f + 1.5f * sin(t * 5f + i);
                h.ground(far * sin(b), y + far * sin(b + PI / 2f), z - 2f, (i % 2 == 0 ? 1.7f : 0.9f) * shine, 8f * shine, 0.5f, -b, i % 2 == 0 ? 0xFFFFE27A : 0xFFFFFFFF, true);
            }
        }
    },
    WORM("Der Wurm", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Flat on the floor; the wave runs from the chest to the toes.
            float in = ease(t / 0.45f), p = t * 7.5f, s = sin(p) * ease((t - 0.3f) / 0.4f), late = sin(p - 1.5f) * ease((t - 0.3f) / 0.4f);
            r.air = true;
            r.up = (-8.6f + 1.9f * late) * in;
            r.lean = (1.42f - 0.34f * s) * in;
            r.headX = (-0.75f + 0.25f * s) * in;
            r.right((-2.5f + 0.9f * s) * in, 0f, 0.3f * in);
            r.left((-2.5f + 0.9f * s) * in, 0f, 0.3f * in);
            r.legs((1.5f + 0.34f * late) * in, (1.5f + 0.34f * late) * in, 0.04f);
        }
    },
    SPEEN("Speeeen", 9f, true) {
        @Override void pose(Rig r, float t) {
            // Slowly at first. Then not.
            float beat = t % 9f, fast = Math.min(beat, 5f), way = fast * fast * 1.6f + Math.max(0f, Math.min(beat, 7f) - 5f) * 16f, slow = ease((beat - 7f) / 0.8f), power = ease(beat / 5f) * (1f - slow), dizzy = ease((beat - 7.3f) / 0.3f) * (1f - ease((beat - 8.7f) / 0.3f));
            r.air = power > 0.3f;
            r.spin = way * (1f - slow * 0f) % (2f * PI) * (1f - slow);
            r.up = 5f * power;
            r.side = 1.8f * dizzy * sin(t * 4f);
            r.tilt = 0.14f * dizzy * sin(t * 4f);
            r.headZ = 0.3f * dizzy * sin(t * 4f + 0.7f);
            r.headX = -0.2f * power + 0.1f * dizzy;
            r.right(0f, 0f, 0.1f + 1.45f * power + 0.5f * dizzy);
            r.left(0f, 0f, 0.1f + 1.45f * power + 0.5f * dizzy);
            r.legs(0f, 0f, 0.05f + 0.12f * dizzy);
        }
        @Override void props(Props h, float t) {
            float beat = t % 9f, wind = ease((beat - 2.2f) / 2f) * (1f - ease((beat - 7f) / 0.5f)), star = ease((beat - 7.3f) / 0.3f) * (1f - ease((beat - 8.6f) / 0.3f));
            if (wind > 0.04f) for (int i = 0; i < 16; i++) {
                float a = t * 15f + i * 0.9f, y = 1f + 2.1f * i, far = (7f + 0.55f * i) * (0.6f + 0.4f * wind);
                h.ground(far * sin(a), y, far * sin(a + PI / 2f), 3.4f * wind, 0.7f * wind, 1.6f * wind, 0f, i % 3 == 0 ? 0xFFFFC2E0 : i % 3 == 1 ? 0xFFFFFFFF : 0xFFC3E6FF, true);
            }
            if (star > 0.04f) for (int i = 0; i < 5; i++) {
                float a = t * 5f + i * 2f * PI / 5f;
                h.head(6.5f * sin(a), 9.6f, 6.5f * sin(a + PI / 2f), 1.8f * star, 1.8f * star, 1f, 0.785f, i % 2 == 0 ? 0xFFFFE24A : 0xFFFFFFFF, true);
            }
        }
    },
    RAINCLOUD("Privatregen", 7f, true) {
        @Override void pose(Rig r, float t) {
            // It only rains here. Of course it does.
            float beat = t % 7f, in = ease(t / 0.5f), zap = ease((beat - 4.6f) / 0.04f) * (1f - ease((beat - 5f) / 0.15f)), look = ease((beat - 1.5f) / 0.4f) * (1f - ease((beat - 2.9f) / 0.4f)), s = sin(t * 1.4f);
            r.lean = 0.2f * in - 0.15f * look - 0.2f * zap;
            r.side = 0.5f * s * in + 0.5f * zap * sin(t * 60f);
            r.up = 1.6f * zap;
            r.shoulders = -1.3f * in + 2.2f * zap;
            r.headX = 0.42f * in - 0.95f * look - 0.4f * zap;
            r.headZ = 0.1f * s * in;
            r.right(-0.15f * in, 0f, 0.03f + 1.2f * zap);
            r.left(-0.15f * in, 0f, 0.03f + 1.2f * zap);
            r.legs(0f, 0f, 0.02f + 0.3f * zap);
        }
        @Override void props(Props h, float t) {
            float beat = t % 7f, k = snap(t / 0.4f), x = 0.9f * sin(t * 0.9f), zap = beat > 4.6f && beat < 5f ? 1f : 0f, glow = zap > 0f && sin(t * 50f) > -0.3f ? 1f : 0f;
            int light = glow > 0f ? 0xFFF4F6FF : 0xFF8C93A6, dark = glow > 0f ? 0xFFDDE4FF : 0xFF6B7184;
            h.ground(x, 46f, 0f, 19f * k, 5f * k, 11f * k, 0f, dark, glow > 0f);
            h.ground(x - 4f, 49f, 0f, 8.5f * k, 5.4f * k, 8f * k, 0f, light, glow > 0f);
            h.ground(x + 3.4f, 50f, -0.6f, 10f * k, 7.4f * k, 8.6f * k, 0f, light, glow > 0f);
            h.ground(x + 8f, 47f, 0.4f, 7f * k, 4.6f * k, 7.4f * k, 0f, light, glow > 0f);
            for (int i = 0; i < 18; i++) {
                float go = (t * 1.9f + i * 0.377f) % 1f;
                h.ground(x - 8f + 16f * ((i * 0.618f) % 1f), 43f - 42f * go, -4.5f + 9f * ((i * 0.377f + 0.2f) % 1f), 0.45f * k, 2.6f * k, 0.45f * k, 0f, 0xFF7CC0F5, false);
            }
            h.ground(0f, 0.3f, 0f, 13f * ease(t / 3f), 0.4f, 10f * ease(t / 3f), 0f, 0xFF5B9FDB, false);
            if (zap > 0f) for (int i = 0; i < 4; i++) h.ground(x + (i % 2 == 0 ? -1.1f : 1.1f), 42.5f - 2.9f * i, 1f, 1.1f, 4.2f, 1f, i % 2 == 0 ? 0.7f : -0.7f, 0xFFFFF36A, true);
        }
    },
    COPIUM("Copium", 6f, true) {
        @Override void pose(Rig r, float t) {
            // It was the lag. Deep breath. Definitely the lag.
            float beat = t % 3f, in = ease(t / 0.35f), air = ease(beat / 1.1f) * (1f - ease((beat - 1.4f) / 1.1f));
            r.lean = (0.14f - 0.24f * air) * in;
            r.up = 0.7f * air;
            r.shoulders = (1.5f * air - 0.5f) * in;
            r.headX = (0.2f - 0.44f * air) * in;
            r.headZ = 0.06f * sin(t * 1.1f) * in;
            r.right((-1.95f - 0.06f * air) * in, -0.52f * in, 0.05f);
            r.left(-0.45f * in, 0.1f * in, 0.3f * in);
            r.legs(0f, 0f, 0.08f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 3f, k = snap(t / 0.3f), air = ease(beat / 1.1f) * (1f - ease((beat - 1.4f) / 1.1f));
            h.head(0f, 1.9f, 5f, 4.8f * k, 4.2f * k, 2f * k, 0f, 0xFF49C97E, false);
            h.head(0f, 1.6f, 6.4f, 2.6f * k, 2.4f * k, 1.4f * k, 0f, 0xFF2C3038, false);
            for (int i = -1; i < 2; i += 2) h.head(4.3f * i, 2.2f, 1.4f, 0.5f, 0.9f * k, 6.4f * k, 0f, 0xFF2C3038, false);
            // The tank at the side, its gauge, and bubbles in the hose.
            h.ground(11f, 7f * k, 3f, 6f * k, 14f * k, 6f * k, 0f, 0xFF35B56A, false);
            h.ground(11f, 15f * k, 3f, 4.4f * k, 2.4f * k, 4.4f * k, 0f, 0xFF2A9555, false);
            h.ground(11f, 17f * k, 3f, 1.8f * k, 2.4f * k, 1.8f * k, 0f, 0xFFB9BEC9, false);
            h.ground(11f, 8f * k, 6.2f, 4.2f * k, 4.2f * k, 0.4f, 0f, 0xFFF4FFF6, false);
            h.ground(11f, 8f * k, 6.5f, 0.5f * k, 3.2f * k, 0.3f, 1.1f - 2.2f * air, 0xFFE83A4A, false);
            for (int i = 0; i < 9; i++) {
                float g = i / 8f, dip = sin(PI * g), flow = (t * 2f + 8f - i) % 3f < 1f && air > 0.2f ? 1f : 0f;
                h.ground(11f - 10.6f * g, 18f + 7.6f * g - 2.4f * dip, 3.4f + 4.4f * g + 2.6f * dip, (1.5f + 0.5f * flow) * k, (1.5f + 0.5f * flow) * k, 1.9f * k, 0.3f, flow > 0f ? 0xFF8CFFBE : 0xFF3A404B, flow > 0f);
            }
        }
    },
    SALT("Prise Salz", 5.4f, false) {
        @Override void pose(Rig r, float t) {
            // Dark glasses, the arm up high, and grain by grain with a lot of style.
            float in = ease(t / 0.35f) * (1f - ease((t - 4.3f) / 0.3f)), salt = ease((t - 0.9f) / 0.2f) * (1f - ease((t - 3.9f) / 0.2f)), s = sin(t * 11f) * salt, end = ease((t - 4.4f) / 0.3f);
            r.turn = -0.3f * in;
            r.lean = 0.12f * in - 0.08f * end;
            r.headX = 0.2f * in - 0.14f * end;
            r.headY = 0.12f * in;
            r.headZ = -0.12f * in;
            r.shoulders = 0.4f * in;
            r.right(-2.15f * in - 1.05f * end + 0.05f * s, 0.12f * in - 0.9f * end, 0.05f + 0.1f * s);
            r.left(0.3f * in - 1.1f * end, 0.95f * end, 0.12f + 0.35f * in);
            r.rightLeg(-0.15f * in, 0.07f);
            r.leftLeg(0.15f * in, 0.07f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.3f), gone = k * (1f - ease((t - 4.9f) / 0.3f)), salt = ease((t - 0.9f) / 0.2f) * (1f - ease((t - 3.9f) / 0.2f));
            for (int i = -1; i < 2; i += 2) h.head(2.1f * i, 4f, 4.5f, 3.2f * k, 2.3f * k, 0.6f, 0f, 0xFF15131A, false);
            h.head(0f, 4.7f, 4.5f, 8.6f * k, 0.6f * k, 0.5f, 0f, 0xFF15131A, false);
            // Board, steak, bone.
            h.ground(-3f, 8f, 15f, 15f * gone, 1.2f * gone, 9f * gone, 0f, 0xFF9C6A3C, false);
            for (int i = -1; i < 2; i += 2) h.ground(-3f + 6f * i, 3.8f, 15f, 1.3f * gone, 7.6f * gone, 1.3f * gone, 0f, 0xFF74502E, false);
            h.ground(-4f, 9.6f, 15f, 8f * gone, 2f * gone, 5.4f * gone, 0f, 0xFF8E3A2E, false);
            h.ground(-4f, 10f, 15f, 6.2f * gone, 1.7f * gone, 3.8f * gone, 0f, 0xFFB5503F, false);
            h.ground(2.4f, 9.6f, 15f, 5.4f * gone, 1.1f * gone, 1.3f * gone, 0f, 0xFFF4EEDC, false);
            if (salt > 0.05f) for (int i = 0; i < 20; i++) {
                float go = (t * 1.25f + i * 0.618f) % 1f, drift = (i * 0.377f) % 1f - 0.5f;
                h.ground(-5f + 2f * go + 6f * drift * go, 32f - 21f * go * (0.4f + 0.6f * go), 8f + 7f * go + 3f * drift * go, 0.55f * salt, 0.55f * salt, 0.55f, go * 6f, 0xFFFFFFFF, true);
            }
        }
    },
    CART("Einkaufswagen", 0f, true) {
        @Override void pose(Rig r, float t) {
            // No brakes.
            float in = ease(t / 0.3f), s = sin(t * 3f), rattle = sin(t * 31f);
            r.air = true;
            r.up = (-1.6f + 0.22f * rattle) * in;
            r.side = 0.6f * s * in;
            r.tilt = 0.1f * s * in;
            r.lean = -0.16f * in;
            r.headX = -0.14f * in + 0.05f * rattle;
            r.headZ = 0.12f * s;
            r.right((-2.75f + 0.25f * sin(t * 9f)) * in, 0f, -0.35f * in);
            r.left((-2.75f - 0.25f * sin(t * 9f)) * in, 0f, -0.35f * in);
            r.legs(-1.42f * in, -1.3f * in, 0.12f * in);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.3f), y = 0.25f * sin(t * 31f);
            int wire = 0xFFC6CCD8;
            h.ground(0f, 6f + y, 4f, 14f * k, 0.8f * k, 20f * k, 0f, 0xFF9AA1B0, false);
            for (int i = -1; i < 2; i += 2) {
                for (int j = 0; j < 3; j++) {
                    h.ground(7f * i, 8f + 2.7f * j + y, 4f, 0.5f * k, 0.5f * k, 20f * k, 0f, wire, false);
                    h.ground(0f, 8f + 2.7f * j + y, 4f + 10f * i, 14f * k, 0.5f * k, 0.5f * k, 0f, wire, false);
                }
                for (int j = 0; j < 5; j++) {
                    h.ground(7f * i, 10f + y, -5f + 4.5f * j, 0.5f * k, 8.4f * k, 0.5f * k, 0f, wire, false);
                    h.ground(-5.6f + 2.8f * j, 10f + y, 4f + 10f * i, 0.5f * k, 8.4f * k, 0.5f * k, 0f, wire, false);
                }
                h.ground(7f * i, 14.3f + y, 4f, 1f * k, 1f * k, 21f * k, 0f, 0xFFFF4F9A, false);
                for (int j = -1; j < 2; j += 2) {
                    h.ground(5.6f * i, 3.9f, 4f + 8f * j, 0.8f * k, 3.4f * k, 0.8f * k, 0f, 0xFF9AA1B0, false);
                    h.ground(5.6f * i, 1.4f, 4f + 8f * j, 1.3f * k, 2.8f * k, 2.8f * k, 0f, 0xFF25222B, false);
                }
            }
            h.ground(0f, 15.6f + y, -8f, 15f * k, 1.5f * k, 1.5f * k, 0f, 0xFFFF4F9A, false);
            // Something from the special offers.
            h.ground(4f, 9f + y, 11.4f, 3.6f * k, 4.6f * k, 3f * k, 0.1f, 0xFFFFD24A, false);
            h.ground(-4f, 8.6f + y, 11.4f, 3.6f * k, 3.6f * k, 3.6f * k, 0f, 0xFF4FB8F5, false);
        }
    },
    ROOMBA("Saugroboter", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Sits there like a king while it cleans. Bump. Turn. Go on.
            float beat = t % 4f, in = ease(t / 0.4f), turn = ease((beat - 2.4f) / 1.2f), bump = jab((beat - 2f) / 0.3f);
            r.air = true;
            r.up = -7.4f * in + 0.6f * bump;
            r.spin = ((t - beat) * PI / 4f + PI * turn) % (2f * PI) * in;
            r.side = 2.2f * sin(t * PI / 4f) * in;
            r.lean = (-0.04f + 0.18f * bump) * in;
            r.headX = -0.06f * in + 0.2f * bump;
            r.right(-1.02f * in, -0.95f * in, 0f);
            r.left(-1.02f * in, 0.95f * in, 0f);
            r.rightLeg(-1.45f * in, -0.3f * in);
            r.leftLeg(-1.45f * in, -0.3f * in);
        }
        @Override void props(Props h, float t) {
            float beat = t % 4f, k = snap(t / 0.3f), x = 2.2f * sin(t * PI / 4f), spin = (t - beat) * PI / 4f + PI * ease((beat - 2.4f) / 1.2f), c = sin(spin + PI / 2f), s = sin(spin);
            h.ground(x, 1.7f, 0f, 20f * k, 2.4f * k, 13f * k, 0f, 0xFF2B2833, false);
            h.ground(x, 1.7f, 0f, 13f * k, 2.4f * k, 20f * k, 0f, 0xFF2B2833, false);
            h.ground(x, 1.7f, 0f, 17.4f * k, 2.5f * k, 17.4f * k, 0f, 0xFF35313F, false);
            h.ground(x, 3f, 0f, 11f * k, 0.5f * k, 11f * k, 0f, 0xFF4A4557, false);
            // Its light looks the way it drives, and the dust is not safe.
            h.ground(x + 9f * s, 3.2f, 9f * c, 2f * k, 0.8f * k, 2f * k, 0f, sin(t * 5f) > 0f ? 0xFF58FF9A : 0xFF2FA867, true);
            for (int i = 0; i < 6; i++) {
                float go = (t * 0.9f + i / 6f) % 1f, a = spin + (i - 2.5f) * 0.3f, far = 22f - 12f * go, z = 1.5f * (1f - go) * k;
                h.ground(x + far * sin(a), 0.7f, far * sin(a + PI / 2f), z, z, z, go * 5f, 0xFFB5AC9C, false);
            }
        }
    },
    CACTUS("Kaktus-Umarmung", 6f, false) {
        @Override void pose(Rig r, float t) {
            // Everybody needs a hug. Everybody else.
            float open = ease(t / 0.4f) * (1f - ease((t - 1f) / 0.25f)), hug = ease((t - 1f) / 0.25f) * (1f - ease((t - 2f) / 0.06f)), ouch = ease((t - 2f) / 0.08f) * (1f - ease((t - 3.5f) / 0.3f)), sad = ease((t - 3.6f) / 0.4f), s = sin(t * 34f);
            r.up = 5.5f * jab((t - 2f) / 0.5f);
            r.lean = 0.1f * open + 0.26f * hug - 0.25f * ouch + 0.18f * sad;
            r.headX = -0.1f * open - 0.45f * ouch + 0.3f * sad;
            r.headZ = 0.28f * hug;
            r.headY = 0.2f * ouch * s + 0.2f * sad * sin(t * 3f);
            r.right(-1.35f * open - 1.5f * hug - 1.3f * ouch - 1.1f * sad, 0.75f * open - 0.1f * hug - 0.28f * sad, 0.05f + 0.35f * ouch * s);
            r.left(-1.35f * open - 1.5f * hug - 1.3f * ouch - 1.1f * sad, -0.75f * open + 0.1f * hug + 0.28f * sad, 0.05f - 0.35f * ouch * s);
            r.legs(-0.2f * ouch + 0.25f * ouch * s, -0.2f * ouch - 0.25f * ouch * s, 0.06f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.35f) * (1f - ease((t - 5.5f) / 0.3f)), jig = 0.1f * jab((t - 1.1f) / 0.3f);
            if (k < 0.03f) return;
            h.ground(0f, 3f * k, 13f, 9f * k, 6f * k, 9f * k, 0f, 0xFFC76B45, false);
            h.ground(0f, 6.2f * k, 13f, 10.4f * k, 1.8f * k, 10.4f * k, 0f, 0xFFDB7F55, false);
            h.ground(0f, 13f * k, 13f, 6.4f * k, 13f * k, 6.4f * k, jig, 0xFF4FA24B, false);
            for (int i = -1; i < 2; i += 2) {
                h.ground(5f * i, (11f + 1.5f * i) * k, 13f, 5f * k, 2.8f * k, 3f * k, jig, 0xFF459343, false);
                h.ground(6.6f * i, (13.6f + 1.5f * i) * k, 13f, 2.8f * k, 5.6f * k, 3f * k, jig, 0xFF4FA24B, false);
            }
            h.ground(0f, 20.2f * k, 13f, 3.6f * k, 1.8f * k, 3.6f * k, 0.3f, 0xFFFF6FB0, false);
            for (int i = 0; i < 12; i++) h.ground(2.4f * (i % 3 - 1), (8f + 0.95f * i) * k, 16.6f, 0.35f, 0.35f, 1.5f * k, 0f, 0xFFF7F3D8, false);
            // What stays in the arms afterwards.
            if (t > 2f) for (int i = 0; i < 5; i++) {
                float pain = 1f - ease((t - 4f - 0.2f * i) / 0.15f);
                if (pain > 0.05f) { h.right(0.9f * (i % 2) - 0.4f, 1.6f * i, 2.8f, 0.45f, 0.45f, 2.6f * pain, 0f, 0xFFF7F3D8, false); h.left(0.9f * (i % 2) - 0.4f, 1.6f * i, 2.8f, 0.45f, 0.45f, 2.6f * pain, 0f, 0xFFF7F3D8, false); }
            }
        }
    },
    MICROWAVE("Mikrowelle", 9f, true) {
        @Override void pose(Rig r, float t) {
            // Round and round at 800 watts. Ding.
            float beat = t % 9f, in = ease(t / 0.35f), on = ease((beat - 0.6f) / 0.3f) * (1f - ease((beat - 7f) / 0.1f)), turn = Math.max(0f, Math.min(6.4f, beat - 0.6f)) * 4f * PI / 6.4f, hot = ease((beat - 3.5f) / 2f) * (1f - ease((beat - 7.6f) / 0.5f));
            r.spin = turn % (2f * PI) * in;
            r.up = 1.2f * in + 1.4f * jab((beat - 7.1f) / 0.35f);
            r.side = 0.14f * on * sin(t * 50f);
            r.headX = 0.1f * in + 0.25f * hot;
            r.shoulders = -0.8f * hot;
            r.lean = 0.16f * hot;
            r.air = true;
            r.right((-0.9f - 0.2f * hot) * in, -0.75f * in, 0f);
            r.left((-0.9f - 0.2f * hot) * in, 0.75f * in, 0f);
            r.legs(0f, 0f, 0.02f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 9f, k = snap(t / 0.35f);
            boolean on = beat > 0.6f && beat < 7f, ding = beat > 7f && beat < 8.4f && sin(t * 18f) > 0f;
            h.ground(4f, 20f * k, -11f, 40f * k, 40f * k, 1.2f, 0f, on ? 0xFFFFE9A6 : 0xFF57535F, on);
            h.ground(0f, 0.6f, 0f, 14f * k, 1f, 14f * k, 0f, 0xFFCFE7F2, false);
            for (int i = -1; i < 2; i += 2) h.ground(4f, 20f + 20f * i * k, 0f, 41f * k, 1.6f, 22f * k, 0f, 0xFFD9DCE4, false);
            h.ground(-16f, 20f * k, 0f, 1.6f, 40f * k, 22f * k, 0f, 0xFFD9DCE4, false);
            h.ground(20f, 20f * k, 0f, 8f * k, 40f * k, 22f * k, 0f, 0xFFC6CAD5, false);
            // Clock, buttons, and the light on its way round.
            h.ground(20f, 34f * k, 11.3f, 6.4f * k, 3.6f * k, 0.4f, 0f, 0xFF16202A, false);
            for (int i = 0; i < 4; i++) if (on || ding) h.ground(17.9f + 1.4f * i, 34f * k, 11.6f, 0.9f, (t * 2f + i) % 2f < 1f ? 2.2f : 1.3f, 0.3f, 0f, ding ? 0xFFFF5C5C : 0xFF55FFA0, true);
            for (int i = 0; i < 9; i++) h.ground(18f + 2f * (i % 3), (27f - 2.4f * (float) (i / 3)) * k, 11.3f, 1.3f * k, 1.5f * k, 0.5f, 0f, 0xFFF6F7FA, false);
            h.ground(20f, 8f * k, 11.4f, 5.6f * k, 3.4f * k, 0.8f, 0f, ding ? 0xFF6CFF9C : 0xFFFF4F9A, ding);
            float steam = ease((beat - 4f) / 1.5f) * (1f - ease((beat - 8.4f) / 0.5f));
            if (steam > 0.05f) for (int i = 0; i < 6; i++) {
                float go = (t * 0.7f + i / 6f) % 1f, z = 2.6f * sin(PI * go) * steam;
                h.ground(7f * sin(i * 2.2f) + 1.2f * sin(t * 3f + i), 20f + 17f * go, 5f * sin(i * 1.3f), z, z, z, go * 2f, 0xFFFFFFFF, false);
            }
        }
    },
    ALARM("Fünf Minuten noch", 7f, true) {
        @Override void pose(Rig r, float t) {
            // Sleeps so well. It rings. Whack. Sleeps on.
            float beat = t % 7f, in = ease(t / 0.5f), breath = sin(t * 1.7f), ring = ease((beat - 2.6f) / 0.05f) * (1f - ease((beat - 4.2f) / 0.05f)), lift = ease((beat - 3.5f) / 0.35f) * (1f - ease((beat - 4.1f) / 0.1f)), whack = ease((beat - 4.1f) / 0.1f) * (1f - ease((beat - 4.9f) / 0.5f)), s = sin(t * 48f) * ring * (1f - lift);
            r.air = true;
            r.up = (-9.4f + 0.25f * breath) * in + 1.6f * jab((beat - 2.6f) / 0.35f);
            r.lean = (-1.38f + 0.1f * ring) * in;
            r.side = 0.25f * s;
            r.headX = (-0.2f + 0.3f * ring) * in;
            r.headZ = 0.12f * s - 0.3f * in * (1f - ring);
            r.right((-0.35f * (1f - lift - whack) - 1.5f * lift - 0.2f * whack) * in, 0f, 0.15f + (0.3f * lift + 1.5f * whack));
            r.left(-0.35f * in, 0f, 0.2f + 0.1f * s);
            r.legs(-1.5f * in, -1.5f * in, 0.06f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 7f, k = snap(t / 0.35f), ring = ease((beat - 2.6f) / 0.05f) * (1f - ease((beat - 4.2f) / 0.02f)), flat = ease((beat - 4.17f) / 0.05f) * (1f - ease((beat - 6f) / 0.5f)), s = ring * sin(t * 60f), y = (4.6f + 0.7f * Math.abs(s)) * (1f - 0.55f * flat);
            // Pillow and blanket, the clock within reach.
            h.ground(0f, 0.9f, -16f, 13f * k, 2f * k, 9f * k, 0f, 0xFFFFFFFF, false);
            h.ground(0f, 2.4f, 3f, 12f * k, 4.6f * k, 17f * k, 0f, 0xFFFF9CC4, false);
            h.ground(0f, 3f, -5f, 12.4f * k, 4f * k, 2.6f * k, 0f, 0xFFFFE6F1, false);
            float x = -16f + 0.4f * s, w = 1f + 0.35f * flat, g = 1f - 0.55f * flat;
            h.ground(x, y, -9f, 6.6f * k * w, 6.6f * k * g, 3f * k, 0.12f * s, 0xFFE8374E, ring > 0.5f);
            h.ground(x, y, -7.3f, 5f * k * w, 5f * k * g, 0.4f, 0.12f * s, 0xFFFFFFFF, false);
            h.ground(x, y + 0.9f * g, -7f, 0.5f, 2.2f * g, 0.3f, 0f, 0xFF1C181E, false);
            h.ground(x + 0.7f, y, -7f, 1.8f, 0.5f, 0.3f, 0f, 0xFF1C181E, false);
            for (int i = -1; i < 2; i += 2) h.ground(x + 2.3f * i, y + 4.2f * g, -9f, 2.6f * k, 1.9f * k * g, 2.6f * k, -0.4f * i, 0xFFFFC93A, false);
            if (ring > 0.3f) for (int i = -1; i < 2; i += 2) for (int j = 0; j < 2; j++) h.ground(x + (6f + 2f * j) * i, y + 4f + j, -9f, 0.8f, 3.4f + 1.4f * j, 0.6f, -0.5f * i, 0xFFFFE04A, true);
            if (ring < 0.1f) for (int i = 0; i < 3; i++) {
                float go = (t * 0.4f + i / 3f) % 1f, z = (1.2f + 2.6f * go) * sin(PI * go), px = 5f + 6f * go, py = 10f + 15f * go;
                if (z > 0.2f) { h.ground(px, py + z * 0.55f, -13f, z, 0.5f, 0.5f, 0f, 0xFFBFD8FF, true); h.ground(px, py, -13f, z * 1.2f, 0.5f, 0.5f, 0.8f, 0xFFBFD8FF, true); h.ground(px, py - z * 0.55f, -13f, z, 0.5f, 0.5f, 0f, 0xFFBFD8FF, true); }
            }
        }
    },
    GOOSE("Böse Gans", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Waddles towards you with a plan. Honk.
            float beat = t % 4f, in = ease(t / 0.3f), s = sin(t * 8f), honk = jab((beat - 1.4f) / 0.35f) + jab((beat - 1.85f) / 0.35f) + jab((beat - 3.2f) / 0.3f);
            r.lean = (0.5f - 0.2f * honk) * in;
            r.tilt = 0.13f * s * in;
            r.side = 0.9f * s * in;
            r.up = 0.5f * Math.abs(s);
            r.headX = (-0.45f - 0.25f * honk) * in;
            r.headZ = -0.12f * s * in;
            r.right((0.75f + 0.3f * honk) * in, 0f, (0.25f + 0.85f * honk + 0.1f * s * honk) * in);
            r.left((0.75f + 0.3f * honk) * in, 0f, (0.25f + 0.85f * honk - 0.1f * s * honk) * in);
            r.legs(-0.45f * s * in, 0.45f * s * in, 0.1f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 4f, k = snap(t / 0.3f), honk = jab((beat - 1.4f) / 0.35f) + jab((beat - 1.85f) / 0.35f) + jab((beat - 3.2f) / 0.3f);
            h.head(0f, 4.3f, -0.1f, 9.8f * k, 9.6f * k, 9.8f * k, 0f, 0xFFF9F9FB, false);
            h.head(0f, 3.4f + 0.5f * honk, 6.6f, 4.4f * k, 1.5f * k, 5f * k, 0f, 0xFFFF9A2E, false);
            h.head(0f, 2f - 1.1f * honk, 6f, 3.8f * k, 1.1f * k, 4f * k, 0f, 0xFFF08218, false);
            if (honk > 0.15f) h.head(0f, 2.7f - 0.3f * honk, 6.2f, 2.2f, 0.5f, 3.4f * honk, 0f, 0xFFF0566C, false);
            // Small eyes under brows that mean it.
            for (int i = -1; i < 2; i += 2) {
                h.head(2.7f * i, 5.4f, 4.95f, 1.3f * k, 1.5f * k, 0.4f, 0f, 0xFF17141B, false);
                h.head(2.6f * i, 6.7f, 5f, 2.6f * k, 0.7f * k, 0.5f, 0.4f * i, 0xFF4A4450, false);
                h.ground(1.9f * i, 0.5f, 3.4f, 3.4f * k, 0.9f * k, 4.6f * k, 0f, 0xFFFF9A2E, false);
            }
            for (int i = 0; i < 3; i++) {
                h.right(-0.4f, 1.5f + 3f * i, -0.4f, 5f * k, 3.4f * k, 5f * k, 0f, i == 0 ? 0xFFE2E4EC : 0xFFF9F9FB, false);
                h.left(0.4f, 1.5f + 3f * i, -0.4f, 5f * k, 3.4f * k, 5f * k, 0f, i == 0 ? 0xFFE2E4EC : 0xFFF9F9FB, false);
            }
            if (honk > 0.15f) for (int i = -1; i < 2; i++) h.head(3.2f * i, 3f + 2.2f * (1 - i * i), 12f + 2f * honk, 0.8f, 2.6f * honk, 0.6f, -0.5f * i, 0xFFFFE04A, true);
        }
    },
    GG("GG", 5f, false) {
        @Override void pose(Rig r, float t) {
            // Pulls up the sign, then jumps with it from foot to foot.
            float in = ease(t / 0.35f), s = sin(t * 7f), hop = Math.abs(s);
            r.up = 1.8f * hop * in;
            r.side = 1f * s * in;
            r.tilt = 0.07f * s * in;
            r.headX = -0.12f * in;
            r.headZ = -0.1f * s * in;
            r.right((-2.95f + 0.08f * s) * in, 0f, 0.28f * in);
            r.left((-2.95f - 0.08f * s) * in, 0f, 0.28f * in);
            r.legs(0.3f * Math.max(0f, s) * in, 0.3f * Math.max(0f, -s) * in, 0.09f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.4f) * (1f - ease((t - 4.6f) / 0.4f)), s = sin(t * 7f), x = 1.6f * s, y = 42f + 1.8f * Math.abs(s);
            if (k < 0.05f) return;
            h.ground(x, y, 0f, 27f * k, 14f * k, 1.2f, 0f, 0xFFFF4F9A, false);
            h.ground(x, y, 0.5f, 25f * k, 12f * k, 1.2f, 0f, 0xFF1D1620, false);
            // Two letters of five by five dots.
            int[] rows = {14, 1, 13, 9, 14};
            for (int letter = 0; letter < 2; letter++) for (int row = 0; row < 5; row++) for (int col = 0; col < 5; col++) {
                if ((rows[row] >> col & 1) == 0) continue;
                h.ground(x + (-10f + 11f * letter + 2f * col) * k, y + (4f - 2f * row) * k, 1.3f, 2f * k, 2f * k, 0.6f, 0f, (t * 3f + letter) % 2f < 1f ? 0xFFFFFFFF : 0xFFFF9CC8, true);
            }
            int[] paper = {0xFFFF5C8A, 0xFFFFD84A, 0xFF5CC8FF, 0xFF7CF08A, 0xFFB98CFF};
            for (int i = 0; i < 16; i++) {
                float go = (t * 0.45f + i * 0.37f) % 1f, size = 1.5f * k * (1f - ease((go - 0.85f) / 0.15f));
                h.ground(17f * sin(i * 2.4f) + 2f * sin(t * 4f + i), 52f * (1f - go), 12f * sin(i * 1.7f), size, size * (0.4f + 0.6f * Math.abs(sin(t * 6f + i))), 0.4f, t * 3f + i, paper[i % 5], false);
            }
        }
    },
    UFO("Entführt", 8f, false) {
        @Override void pose(Rig r, float t) {
            // Looks up, loses the ground, kicks a little, and gets dropped again.
            float look = ease((t - 0.6f) / 0.4f), lift = ease((t - 1.8f) / 2.2f) * (1f - ease((t - 6.1f) / 0.35f)), fall = ease((t - 6.1f) / 0.3f) * (1f - ease((t - 7.1f) / 0.6f)), kick = sin(t * 9f) * lift;
            r.air = lift > 0.02f;
            r.up = 11f * lift - 3.5f * fall * (1f - lift);
            r.spin = lift * (t - 1.8f) * 1.1f * (1f - ease((t - 5.2f) / 0.9f));
            r.lean = -0.2f * lift + 0.45f * fall;
            r.tilt = 0.12f * sin(t * 2f) * lift;
            r.headX = -0.55f * look * (1f - fall) + 0.3f * fall;
            r.right(-0.3f * lift + 0.35f * kick - 0.5f * fall, 0f, 0.1f + 1.3f * lift + 0.5f * fall);
            r.left(-0.3f * lift - 0.35f * kick - 0.5f * fall, 0f, 0.1f + 1.3f * lift + 0.5f * fall);
            r.legs(0.5f * kick - 0.9f * fall, -0.5f * kick + 0.5f * fall, 0.08f + 0.12f * lift);
        }
        @Override void props(Props h, float t) {
            float come = ease(t / 1.1f), go = ease((t - 6.6f) / 0.9f), y = 54f + 50f * (1f - come) + 60f * go, x = 26f * (1f - come) - 34f * go + 1.2f * sin(t * 2f), k = come * (1f - ease((t - 7.4f) / 0.4f));
            if (k < 0.05f) return;
            h.ground(x, y, 0f, 30f * k, 2.4f * k, 30f * k, 0f, 0xFFB8BECC, false);
            h.ground(x, y - 1.8f * k, 0f, 21f * k, 2f * k, 21f * k, 0f, 0xFF8D94A6, false);
            h.ground(x, y + 1.8f * k, 0f, 20f * k, 1.8f * k, 20f * k, 0f, 0xFFD5DAE4, false);
            h.ground(x, y + 5f * k, 0f, 10f * k, 6f * k, 10f * k, 0f, 0xFF7CF0B4, true);
            for (int i = 0; i < 8; i++) {
                float a = i * PI / 4f + t * 1.5f;
                h.ground(x + 14f * k * sin(a), y - 0.4f, 14f * k * sin(a + PI / 2f), 2.2f * k, 1.6f * k, 2.2f * k, 0f, (i + (int) (t * 6f)) % 2 == 0 ? 0xFFFFE04A : 0xFFFF5C8A, true);
            }
            // The beam: rings that run upwards, so the one inside stays visible.
            float beam = ease((t - 1.4f) / 0.3f) * (1f - ease((t - 6f) / 0.15f));
            if (beam > 0.05f) for (int i = 0; i < 6; i++) {
                float up = (t * 0.7f + i / 6f) % 1f, w = (22f - 9f * up) * beam, at = 1f + 50f * up;
                for (int side = -1; side < 2; side += 2) {
                    h.ground(w / 2f * side, at, 0f, 0.7f, 0.7f, w, 0f, 0xFF9CFFD0, true);
                    h.ground(0f, at, w / 2f * side, w, 0.7f, 0.7f, 0f, 0xFF9CFFD0, true);
                }
            }
        }
    },
    MIME("Pantomime", 6f, true) {
        @Override void pose(Rig r, float t) {
            // Feels along a wall that isn't there, leans on it, and pushes.
            float beat = t % 6f, in = ease(t / 0.35f), push = ease((beat - 3.6f) / 0.4f) * (1f - ease((beat - 5.3f) / 0.5f)), feel = 1f - push, a = (float) Math.floor(beat / 0.6f) % 2f == 0f ? 1f : -1f, k = jab(beat % 0.6f / 0.6f), slip = push * 0.12f * sin(t * 14f);
            r.side = 1.6f * sin(beat * PI / 1.8f) * feel * in;
            r.lean = (0.06f + 0.5f * push + slip * 0.4f) * in;
            r.headX = 0.12f * push * in;
            r.headY = 0.35f * sin(beat * PI / 1.8f) * feel * in;
            r.right((-1.5f - (a > 0f ? 0.5f * k : -0.3f * k) * feel - 0.35f * push) * in, (-0.1f - 0.25f * sin(beat * 2f) * feel) * in, 0f);
            r.left((-1.5f - (a < 0f ? 0.5f * k : -0.3f * k) * feel - 0.35f * push) * in, (0.1f - 0.25f * sin(beat * 2f) * feel) * in, 0f);
            r.legs((0.55f * push + slip) * in, (-0.3f * push - slip) * in, 0.06f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 6f, k = snap(t / 0.3f), push = ease((beat - 3.6f) / 0.4f) * (1f - ease((beat - 5.3f) / 0.5f));
            h.head(0.8f, 8.6f, -0.3f, 10f * k, 1.8f * k, 10f * k, 0.1f, 0xFF1E1B22, false);
            h.head(0.8f, 9.9f, -0.3f, 1.2f * k, 1f * k, 1.2f * k, 0f, 0xFF1E1B22, false);
            for (int i = -1; i < 2; i += 2) {
                h.head(2f * i, 2f, 4.2f, 0.6f * k, 1.4f * k, 0.3f, 0f, 0xFF1E1B22, false);
                h.head(2.8f * i, 1.7f, 4.15f, 1.4f * k, 1f * k, 0.25f, 0f, 0xFFFF7C9C, false);
            }
            // The wall shows for a moment where it is touched.
            float glow = Math.max(push, jab(beat % 0.6f / 0.6f) * (1f - push));
            if (glow > 0.15f) for (int side = -1; side < 2; side += 2) {
                float w = (push > 0.5f ? 8f : 5f) * glow;
                float px = 5f * side, py = 23f + 2f * sin(beat * 3f + side), pz = 12.5f + 3f * push;
                for (int e = -1; e < 2; e += 2) {
                    h.ground(px, py + w / 2f * e, pz, w, 0.45f, 0.3f, 0f, 0xFFD6F4FF, true);
                    h.ground(px + w / 2f * e, py, pz, 0.45f, w, 0.3f, 0f, 0xFFD6F4FF, true);
                }
            }
        }
    },
    STAIRS("Unsichtbare Treppe", 7f, true) {
        @Override void pose(Rig r, float t) {
            // Gets smaller behind the counter step by step, a breather, and up again by lift.
            float beat = t % 7f, in = ease(t / 0.3f), steps = Math.max(0f, Math.min(6f, (beat - 0.5f) / 0.45f)), down = ((float) Math.floor(steps) + ease(steps % 1f)) / 6f, lift = ease((beat - 4.4f) / 1.9f), walk = steps > 0f && steps < 6f ? sin(steps * PI) : 0f, low = down * (1f - lift) * in, knee = 1.45f * (float) Math.sqrt(low);
            r.lean = 0.7f * low;
            r.turn = 0.5f * ease((beat - 0.2f) / 0.3f) * (1f - ease((beat - 4.2f) / 0.3f)) * in;
            r.headY = -0.25f * r.turn;
            r.headX = 0.05f + 0.1f * Math.abs(walk) - 0.35f * low;
            r.up = 0.3f * Math.abs(walk);
            r.right(0.55f * walk * in, 0f, 0.1f);
            r.left(-0.55f * walk * in, 0f, 0.1f);
            r.legs(knee - 0.3f * walk * (1f - low), knee + 0.3f * walk * (1f - low), 0.03f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 7f, k = snap(t / 0.3f);
            h.ground(0f, 10f * k, 14f, 34f * k, 20f * k, 5f * k, 0f, 0xFF8A5A3C, false);
            h.ground(0f, 20.6f * k, 14f, 37f * k, 1.6f * k, 7.5f * k, 0f, 0xFFB98258, false);
            for (int i = -1; i < 2; i++) h.ground(11f * i, 10f * k, 16.7f, 8.6f * k, 14f * k, 0.5f, 0f, 0xFF74492F, false);
            h.ground(-12f, 22.6f * k, 14f, 3.4f * k, 2f * k, 3.4f * k, 0f, 0xFFF2C94C, false);
            if (beat > 4.2f && beat < 6.6f) {
                // The sign of the lift.
                h.ground(13f, 25f, 14f, 5f, 6f, 1f, 0f, 0xFF1D1620, false);
                float up = (t * 3f) % 1f;
                h.ground(12.2f, 24.6f + up, 14.7f, 2.2f, 0.7f, 0.4f, 0.7f, 0xFF7CFF9C, true);
                h.ground(13.8f, 24.6f + up, 14.7f, 2.2f, 0.7f, 0.4f, -0.7f, 0xFF7CFF9C, true);
            }
        }
    },
    CANNON("Menschliche Kanonenkugel", 6.4f, false) {
        @Override void pose(Rig r, float t) {
            // Climbs in, ducks, boom, somersaults and a landing with arms up.
            float in = ease(t / 0.5f), fly = Math.max(0f, Math.min(1f, (t - 2.6f) / 1.7f)), air = t > 2.6f && t < 4.3f ? 1f : 0f, duck = ease((t - 1.5f) / 0.4f), land = ease((t - 4.3f) / 0.1f) * (1f - ease((t - 4.7f) / 0.35f)), pride = ease((t - 4.8f) / 0.3f);
            r.air = t < 4.3f;
            r.up = t < 2.6f ? (8f - 8f * duck) * in : air * (100f * fly * (1f - fly) + 8f * (1f - fly)) - 3f * land;
            r.lean = air * 2f * PI * ease(fly) * 2f + 0.5f * land;
            r.headX = (t < 2.6f ? 0.2f * duck : 0f) - 0.2f * pride;
            float arms = air > 0f ? 2.9f : t < 2.6f ? 0.1f : 2.3f * pride + 0.7f * land;
            r.right(air > 0f ? 0f : -0.4f * land, 0f, arms);
            r.left(air > 0f ? 0f : -0.4f * land, 0f, arms);
            float fold = r.lean * air;
            r.legs(air > 0f ? fold : -0.8f * land, air > 0f ? fold : 0.4f * land, 0.05f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.35f) * (1f - ease((t - 3.4f) / 0.5f)), kick = jab((t - 2.6f) / 0.4f), burn = Math.max(0f, Math.min(1f, (t - 0.9f) / 1.7f));
            if (k > 0.05f) {
                // An upright barrel, open at the top: four walls.
                for (int i = -1; i < 2; i += 2) {
                    h.ground(7f * i * k, 11f * k - 2f * kick, 0f, 2.4f * k, 22f * k, 16f * k, 0f, 0xFF2D2A33, false);
                    h.ground(0f, 11f * k - 2f * kick, 7f * i * k, 11.6f * k, 22f * k, 2.4f * k, 0f, 0xFF35313D, false);
                    h.ground(8f * i * k, 21f * k - 2f * kick, 0f, 2.6f * k, 2.4f * k, 18.6f * k, 0f, 0xFFF2C94C, false);
                    h.ground(0f, 21f * k - 2f * kick, 8f * i * k, 13.4f * k, 2.4f * k, 2.6f * k, 0f, 0xFFF2C94C, false);
                    h.ground(10f * i * k, 4.6f * k, 0f, 2f * k, 9f * k, 9f * k, 0f, 0xFF7A4A2C, false);
                    h.ground(11.1f * i * k, 4.6f * k, 0f, 0.8f * k, 3f * k, 3f * k, 0f, 0xFFF2C94C, false);
                }
                h.ground(0f, 12f * k - 2f * kick, 8.4f * k, 5f * k, 5f * k, 0.6f, 0.785f, 0xFFFF4F9A, false);
                if (t < 2.6f) {
                    float left = 8f * (1f - burn);
                    h.ground(0f, 4f, 8.6f + left / 2f, 0.9f, 0.9f, left + 0.5f, 0f, 0xFFD9C7A0, false);
                    float z = 2f + 0.8f * sin(t * 40f);
                    if (t > 0.8f) h.ground(0f, 4f, 8.8f + left, z, z, z, t * 9f, 0xFFFFC23A, true);
                }
            }
            if (kick > 0.05f && t < 2.95f) {
                h.ground(0f, 26f + 8f * kick, 0f, 15f * kick, 13f * kick, 15f * kick, 0.4f, 0xFFFF9A2E, true);
                h.ground(0f, 27f + 10f * kick, 0f, 9f * kick, 17f * kick, 9f * kick, 0.9f, 0xFFFFF0A0, true);
            }
        }
    },
    TRAIN("Tschu Tschu", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Arms as coupling rods; now and then one goes up for the whistle.
            float in = ease(t / 0.3f), p = t * 9f, pull = jab((t % 4f - 2.6f) / 0.9f);
            r.lean = 0.12f * in;
            r.up = 0.5f * Math.abs(sin(p)) * in;
            r.side = 0.25f * sin(p * 0.5f);
            r.headX = -0.1f * in - 0.15f * pull;
            r.right((-0.75f + 0.5f * sin(p)) * in * (1f - pull) - 2.8f * pull, 0f, 0.12f);
            r.left((-0.75f - 0.5f * sin(p)) * in, 0f, 0.12f);
            r.legs(0.4f * sin(p) * in, -0.4f * sin(p) * in, 0.02f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.35f), p = t * 9f, shake = 0.3f * Math.abs(sin(p));
            for (int i = -1; i < 2; i += 2) {
                h.ground(8.6f * i * k, 11f + shake, 0f, 1.6f * k, 9f * k, 16f * k, 0f, 0xFFE0365A, false);
                h.ground(9.5f * i * k, 14f + shake, 0f, 0.6f * k, 1.2f * k, 16f * k, 0f, 0xFFF2C94C, false);
                for (int w = -1; w < 3; w++) {
                    h.ground(9.2f * i * k, 3.6f, 7f * w, 1.6f * k, 6.6f * k, 6.6f * k, 0f, 0xFF26222B, false);
                    h.ground(10.2f * i * k, 3.6f + 1.6f * sin(p), 7f * w + 1.6f * sin(p + PI / 2f), 0.6f * k, 1.4f * k, 1.4f * k, 0f, 0xFFF2C94C, false);
                }
                h.ground(10.5f * i * k, 3.6f + 1.6f * sin(p), 3.5f + 1.6f * sin(p + PI / 2f), 0.5f, 1.1f * k, 22f * k, 0f, 0xFFD5DAE4, false);
            }
            h.ground(0f, 11f + shake, -8.6f, 18f * k, 9f * k, 1.6f * k, 0f, 0xFFE0365A, false);
            h.ground(0f, 11.5f + shake, 14f, 12f * k, 11f * k, 13f * k, 0f, 0xFF35313D, false);
            h.ground(0f, 11.5f + shake, 20.8f, 9f * k, 9f * k, 1f, 0f, 0xFFF2C94C, false);
            h.ground(0f, 11.5f + shake, 21.4f, 4f * k, 4f * k, 1f, 0f, 0xFFFFF6C8, true);
            h.ground(0f, 20f + shake, 16f, 4f * k, 7f * k, 4f * k, 0f, 0xFF26222B, false);
            h.ground(0f, 24f + shake, 16f, 6f * k, 2f * k, 6f * k, 0f, 0xFFE0365A, false);
            for (int i = -2; i < 3; i++) h.ground(2.8f * i, 2.6f - 0.3f * Math.abs(i), 21f - 1.3f * Math.abs(i), 1.6f * k, 4f * k, 2f * k, 0.25f * i, 0xFFF2C94C, false);
            for (int i = 0; i < 6; i++) {
                float go = (t * 0.9f + i / 6f) % 1f, z = (2f + 5f * go) * (1f - ease((go - 0.7f) / 0.3f)) * k;
                h.ground(1.5f * sin(i * 2f + t), 26f + 15f * go, 16f - 20f * go, z, z, z, go * 2f + i, 0xFFF1F2F6, false);
            }
        }
    },
    JETPACK("Jetpack", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Hangs in the air, never quite still.
            float in = ease(t / 0.6f), drift = sin(t * 1.7f), bob = sin(t * 3.1f);
            r.air = true;
            r.up = (9f + 1.6f * bob + 0.4f * sin(t * 23f)) * in;
            r.side = 2.4f * drift * in;
            r.tilt = 0.14f * sin(t * 1.7f + 0.8f) * in;
            r.lean = (0.22f + 0.05f * bob) * in;
            r.headX = -0.3f * in;
            r.right((-0.65f + 0.06f * bob) * in, 0.15f * in, 0.32f * in);
            r.left((-0.65f - 0.06f * bob) * in, -0.15f * in, 0.32f * in);
            r.legs((0.35f + 0.15f * sin(t * 2.3f)) * in, (0.2f - 0.15f * sin(t * 2.3f)) * in, 0.1f);
        }
        @Override void props(Props h, float t) {
            float in = ease(t / 0.6f), k = snap(t / 0.3f), x = 2.4f * sin(t * 1.7f) * in, up = (9f + 1.6f * sin(t * 3.1f) + 0.4f * sin(t * 23f)) * in, tilt = 0.14f * sin(t * 1.7f + 0.8f) * in;
            for (int i = -1; i < 2; i += 2) {
                float px = x + 3.5f * i - 6f * tilt, y = 18f + up;
                h.ground(px, y, -4.6f, 5.4f * k, 11f * k, 4.4f * k, -tilt, 0xFFD5DAE4, false);
                h.ground(px, y + 5.8f * k, -4.4f, 3f * k, 2.2f * k, 3f * k, -tilt, 0xFFFF4F9A, false);
                h.ground(px, y + 1f, -6.9f, 4.5f * k, 1.4f * k, 0.4f, -tilt, 0xFFFF4F9A, false);
                h.ground(px, y - 5.8f * k, -4.8f, 3f * k, 2f * k, 3f * k, -tilt, 0xFF4A4654, false);
                float fire = (6.5f + 2f * sin(t * 31f + i) + 1.2f * sin(t * 47f)) * in * k;
                if (fire > 0.3f) {
                    h.ground(px, y - 6.6f - fire / 2f, -4.8f, 3.2f, fire, 3.2f, -tilt, 0xFFFF7A1E, true);
                    h.ground(px, y - 6.6f - fire * 0.32f, -4.8f, 2f, fire * 0.62f, 3.6f, -tilt, 0xFFFFE36A, true);
                }
            }
            h.ground(x - 6f * tilt, 19f + up, -5f, 2f * k, 3f * k, 2f * k, -tilt, 0xFF4A4654, false);
        }
    },
    LOOTBOX("Lootbox", 7f, false) {
        @Override void pose(Rig r, float t) {
            // Bends over it, can't wait, is thrown back by the light, and holds up the prize.
            float in = ease(t / 0.4f), wait = in * (1f - ease((t - 2.8f) / 0.2f)), flash = ease((t - 2.8f) / 0.15f) * (1f - ease((t - 3.7f) / 0.5f)), win = ease((t - 4.3f) / 0.4f) * (1f - ease((t - 6.7f) / 0.3f)), s = sin(t * 16f) * ease((t - 1f) / 1.5f) * wait;
            r.lean = 0.5f * wait - 0.3f * flash - 0.06f * win;
            r.up = 0.8f * Math.abs(s) + 2.6f * jab((t - 4.3f) / 0.4f);
            r.headX = 0.25f * wait - 0.1f * flash - 0.3f * win;
            r.right(-0.9f * wait - 1.9f * flash + 0.25f * s - 3f * win, -0.25f * wait - 0.5f * flash, 0.1f * win);
            r.left(-0.9f * wait - 1.9f * flash - 0.25f * s, 0.25f * wait + 0.5f * flash, 1f * win);
            r.legs(-0.3f * flash, 0.25f * flash, 0.07f + 0.08f * win);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.35f) * (1f - ease((t - 6.6f) / 0.35f)), open = ease((t - 2.8f) / 0.18f), shake = ease((t - 1f) / 1.7f) * (1f - open), s = shake * sin(t * 45f), z = 15f;
            if (k < 0.05f) return;
            // Runs through the colours of luck before it stops at gold.
            int[] luck = {0xFF9AA2B2, 0xFF5CC8FF, 0xFFB06CFF, 0xFFFF5C8A, 0xFFFFC93A};
            int color = luck[t > 2.3f ? 4 : (int) (t * (4f + 3f * t)) % 5];
            h.ground(0.6f * s, 4.5f * k, z, 15f * k, 9f * k, 10f * k, 0.04f * s, 0xFF3A2F4A, false);
            for (int i = -1; i < 2; i += 2) h.ground(5.6f * i + 0.6f * s, 4.5f * k, z, 1.6f * k, 9.3f * k, 10.5f * k, 0.04f * s, color, true);
            h.ground(0.6f * s, 10.6f * k + 2.5f * open + Math.abs(s), z - 5.5f * open, 15.6f * k, (3.4f + 6f * open) * k, (10.6f - 8f * open) * k, 0.04f * s, 0xFF4B3D60, false);
            if (open < 0.1f) h.ground(0.6f * s, 8.6f * k, z + 5.4f, 3f * k, 3.6f * k, 0.9f, 0f, color, true);
            float light = open * (1f - ease((t - 5.9f) / 0.6f));
            if (light > 0.05f) {
                for (int i = 0; i < 6; i++) {
                    float a = i * PI / 3f + t * 0.8f, y = 24f + 2f * sin(t * 5f + i);
                    h.ground(5f * sin(a), y, z + 3.4f * sin(a + PI / 2f), 0.8f * light, 30f * light, 0.8f * light, 0.25f * sin(a), 0xFFFFE680, true);
                }
                h.ground(0f, 9f, z, 12f, 0.8f, 7.6f, 0f, 0xFFFFF3B8, true);
            }
            // The prize: a star, first above the box, then in the hand.
            float rise = ease((t - 3f) / 0.9f), take = ease((t - 4.1f) / 0.35f);
            if (rise > 0.05f) for (int i = 0; i < 4; i++) h.ground(-5f * sin(PI / 2f * take), 12f + 15f * rise + 12f * take, z * (1f - take), 8f * rise * k, 2.2f * rise * k, 2.2f * rise * k, i * PI / 4f + t * 2f, i % 2 == 0 ? 0xFFFFD84A : 0xFFFFF0A0, true);
        }
    },
    PUPPET("Marionette", 0f, true) {
        @Override void pose(Rig r, float t) {
            // Every limb hangs on a thread and comes up a moment too late.
            float in = ease(t / 0.4f), a = snap((t * 0.9f) % 1f / 0.25f) * (1f - ease(((t * 0.9f) % 1f - 0.45f) / 0.2f)), b = snap((t * 0.9f + 0.5f) % 1f / 0.25f) * (1f - ease(((t * 0.9f + 0.5f) % 1f - 0.45f) / 0.2f));
            r.up = (1.2f * Math.max(a, b) - 0.8f) * in;
            r.tilt = 0.16f * (a - b) * in;
            r.side = 1.4f * (b - a) * in;
            r.lean = 0.12f * in;
            r.headX = 0.3f * in - 0.25f * Math.max(a, b);
            r.headZ = (0.3f * (b - a) + 0.06f * sin(t * 11f)) * in;
            r.right((-0.2f - 1.5f * a) * in, 0f, (0.15f + 0.9f * a + 0.06f * sin(t * 13f)) * in);
            r.left((-0.2f - 1.5f * b) * in, 0f, (0.15f + 0.9f * b - 0.06f * sin(t * 13f)) * in);
            r.legs(-1.05f * b * in, -1.05f * a * in, 0.06f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.4f), a = snap((t * 0.9f) % 1f / 0.25f) * (1f - ease(((t * 0.9f) % 1f - 0.45f) / 0.2f)), b = snap((t * 0.9f + 0.5f) % 1f / 0.25f) * (1f - ease(((t * 0.9f + 0.5f) % 1f - 0.45f) / 0.2f)), y = 52f, tip = 0.16f * (b - a);
            h.ground(0f, y, 0f, 26f * k, 1.6f * k, 2.4f * k, tip, 0xFF9A6238, false);
            h.ground(0f, y, 0f, 2.4f * k, 1.8f * k, 18f * k, 0f, 0xFF7E4D2A, false);
            for (int i = -1; i < 2; i += 2) {
                // Where the hand of that arm is, from the pose above.
                float lift = i < 0 ? a : b, ax = 0.2f + 1.5f * lift, az = 0.15f + 0.9f * lift, down = 10f * sin(ax + PI / 2f);
                float hx = 1.4f * (b - a) + 1.6f * (a - b) + i * (5f + down * sin(az)), hy = 21.2f + 1.2f * Math.max(a, b) - down * sin(az + PI / 2f), hz = 1.2f + 10f * sin(ax), top = y + 12f * i * sin(tip);
                // A box only tips to the side, so a thread runs in short pieces from hand to cross.
                for (int s = 0; s < 8; s++) {
                    float m = (s + 0.5f) / 8f, x0 = i * 12f;
                    h.ground(lerp(hx, x0, m), lerp(hy, top, m), hz * (1f - m), 0.35f, (top - hy) / 8f + 0.2f, 0.35f, 0f, 0xFFF4F4F8, false);
                }
                h.head(3f * i, 1.2f, 4.1f, 1.2f * k, 1.2f * k, 0.3f, 0f, 0xFFFF7C9C, false);
            }
            h.ground(0f, (33f + y) / 2f, 0f, 0.35f, y - 33f, 0.35f, 0f, 0xFFF4F4F8, false);
        }
    },
    PEARL("Enderperle", 5f, false) {
        @Override void pose(Rig r, float t) {
            // Throws one, is over there, throws the next, is back.
            float beat = t % 2.5f, back = t < 2.5f ? 1f : -1f, wind = ease(beat / 0.45f) * (1f - ease((beat - 0.5f) / 0.15f)), hurl = ease((beat - 0.5f) / 0.15f) * (1f - ease((beat - 0.95f) / 0.35f)), land = beat > 1.35f ? 1f - ease((beat - 1.35f) / 0.5f) : 0f, there = t < 1.35f || t >= 3.85f ? 0f : 1f;
            r.side = 22f * there;
            r.turn = 0.75f * back * Math.max(wind, hurl);
            r.headY = 0.35f * back * Math.max(wind, hurl);
            r.up = -2.4f * land;
            r.lean = -0.12f * wind + 0.25f * hurl + 0.45f * land;
            r.headX = 0.2f * land;
            r.right(-2.6f * wind - 1.1f * hurl - 0.5f * land, 0f, 0.1f + 0.5f * wind + 0.6f * land);
            r.left(0.3f * wind - 0.4f * hurl - 0.5f * land, 0f, 0.1f + 0.3f * wind + 0.6f * land);
            r.legs(0.25f * hurl - 0.8f * land, -0.25f * hurl + 0.4f * land, 0.06f);
        }
        @Override void props(Props h, float t) {
            float beat = t % 2.5f, back = t < 2.5f ? 1f : -1f, from = t < 2.5f ? 0f : 22f;
            if (beat < 0.58f) {
                float k = snap(beat / 0.25f);
                h.right(0f, -2f, 0f, 3.4f * k, 3.4f * k, 3.4f * k, 0f, 0xFF12564A, false);
                h.right(0f, -2f, 0f, 2.2f * k, 2.2f * k, 3.9f * k, 0f, 0xFF3CE0B4, true);
            }
            float go = (beat - 0.58f) / 0.77f;
            if (go > 0f && go < 1f) {
                float x = from + back * (4f + 18f * go), y = 30f + 34f * go * (1f - go) - 28f * go * go;
                h.ground(x, y, 2f, 3.4f, 3.4f, 3.4f, t * 12f, 0xFF12564A, false);
                h.ground(x, y, 2f, 2.2f, 2.2f, 4f, t * 12f, 0xFF3CE0B4, true);
                for (int i = 1; i < 5; i++) h.ground(x - back * 2.2f * i, y + 0.8f * i * (go - 0.3f), 2f, 1.5f - 0.25f * i, 1.5f - 0.25f * i, 1f, i, 0xFFB45CFF, true);
            }
            // A ring where it arrives.
            float ring = (beat - 1.35f) / 0.5f, at = t < 2.5f ? 22f : 0f;
            if (ring > 0f && ring < 1f) for (int i = 0; i < 12; i++) {
                float a = i * PI / 6f, z = 2f * (1f - ring);
                h.ground(at + (5f + 11f * ring) * sin(a), 1f + 5f * ring * (1f - ring), (5f + 11f * ring) * sin(a + PI / 2f), z, z, z, a, i % 2 == 0 ? 0xFFB45CFF : 0xFF3CE0B4, true);
            }
        }
    },
    SLIME("Schleimblock", 6f, true) {
        @Override void pose(Rig r, float t) {
            // Four jumps, the last with a somersault.
            float p = t % 1.2f / 1.2f, in = ease(t / 0.3f), hop = 4f * p * (1f - p), squash = p < 0.12f ? 1f - p / 0.12f : p > 0.9f ? (p - 0.9f) / 0.1f : 0f;
            boolean big = t % 6f >= 4.8f;
            r.air = true;
            r.up = (11f + (big ? 20f : 13f) * hop - 3f * squash) * in;
            float flip = big ? 2f * PI * ease((p - 0.15f) / 0.7f) : 0f;
            r.lean = flip + 0.25f * squash;
            r.headX = -0.15f * hop;
            r.right(-0.3f * squash, 0f, (0.3f + 2f * hop) * in);
            r.left(-0.3f * squash, 0f, (0.3f + 2f * hop) * in);
            r.legs(flip - 0.5f * squash + (big ? -1f : 0.35f) * hop, flip - 0.5f * squash + (big ? -1f : -0.35f) * hop, 0.1f + 0.15f * hop);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.3f), p = t % 1.2f / 1.2f, squash = p < 0.3f ? (1f - p / 0.3f) * (float) Math.cos(p * 32f) : p > 0.92f ? (p - 0.92f) / 0.08f : 0f, high = (11f - 3f * squash) * k, wide = (16f + 2.4f * squash) * k;
            // See-through like the block: an edge frame around a core.
            h.ground(0f, high / 2f, 0f, wide * 0.55f, high * 0.55f, wide * 0.55f, 0f, 0xFF5FB04A, false);
            for (int i = -1; i < 2; i += 2) for (int j = -1; j < 2; j += 2) {
                h.ground(wide / 2f * i, high / 2f, wide / 2f * j, 1.4f, high, 1.4f, 0f, 0xFF8FE07A, false);
                h.ground(wide / 2f * i, high / 2f + high / 2f * j, 0f, 1.4f, 1.4f, wide, 0f, 0xFF8FE07A, false);
                h.ground(0f, high / 2f + high / 2f * j, wide / 2f * i, wide, 1.4f, 1.4f, 0f, 0xFF8FE07A, false);
                h.ground(2.6f * i, high * 0.58f, wide * 0.28f, 1.8f * k, 2.2f * k, 0.5f, 0f, 0xFF1F3A1A, false);
            }
            h.ground(0.6f, high * 0.36f, wide * 0.28f, 2.4f * k, 1f * k, 0.5f, 0f, 0xFF1F3A1A, false);
        }
    },
    PHOENIX("Phönix", 7.4f, false) {
        @Override void pose(Rig r, float t) {
            // Burns, curls up in an egg of ashes, and breaks out of it with wings.
            float burn = ease((t - 0.3f) / 1.2f) * (1f - ease((t - 3.2f) / 0.25f)), rise = ease((t - 3.2f) / 0.8f) * (1f - ease((t - 6.6f) / 0.6f)), flap = sin(t * 5f);
            r.air = rise > 0.02f;
            r.up = (11f + 1.5f * flap) * rise;
            r.lean = 0.35f * burn - 0.18f * rise;
            r.headX = 0.35f * burn - 0.35f * rise;
            r.right(-0.7f * burn, -0.5f * burn, 0.1f + (1.5f + 0.2f * flap) * rise);
            r.left(-0.7f * burn, 0.5f * burn, 0.1f + (1.5f + 0.2f * flap) * rise);
            r.legs(1.45f * burn + 0.3f * rise, 1.45f * burn + 0.15f * rise, 0.05f);
        }
        @Override void props(Props h, float t) {
            float fire = ease((t - 0.2f) / 0.6f) * (1f - ease((t - 1.9f) / 0.5f)), ash = snap((t - 1.3f) / 0.5f) * (1f - ease((t - 3.2f) / 0.08f)), rise = ease((t - 3.2f) / 0.5f) * (1f - ease((t - 6.6f) / 0.6f)), flap = sin(t * 5f);
            int[] hot = {0xFFFF5A1E, 0xFFFF9A2E, 0xFFFFD84A};
            if (fire > 0.05f) for (int i = 0; i < 12; i++) {
                float a = i * PI / 6f, high = (10f + 5f * sin(t * 13f + i * 2f)) * fire;
                h.ground(7f * sin(a), high / 2f, 7f * sin(a + PI / 2f), 3f * fire, high, 3f * fire, 0.15f * sin(t * 9f + i), hot[i % 3], true);
            }
            if (ash > 0.05f) {
                float glow = ease((t - 2.1f) / 0.9f) * (0.75f + 0.25f * sin(t * 18f)), shake = 0.5f * ease((t - 2.1f) / 0.9f) * sin(t * 50f);
                h.ground(shake, 7f * ash, 1f, 24f * ash, 14f * ash, 31f * ash, 0f, 0xFF4B4652, false);
                h.ground(shake, 12f * ash, 2f, 21f * ash, 24f * ash, 27f * ash, 0f, 0xFF5B5662, false);
                h.ground(shake, 14f * ash, 2f, 15f * ash, 28f * ash, 21f * ash, 0f, 0xFF6C6674, false);
                // Cracks that the fire shines through.
                if (glow > 0.05f) for (int i = 0; i < 6; i++) h.ground(shake + 2.6f * (i - 2.5f), 7f + 2.4f * i, 16.6f, 1f * glow, 5f * glow, 0.5f, i % 2 == 0 ? 0.7f : -0.5f, hot[1 + i % 2], true);
            }
            float pop = (t - 3.2f) / 0.6f;
            if (pop > 0f && pop < 1f) for (int i = 0; i < 10; i++) {
                float a = i * PI / 5f, z = 5f * (1f - pop);
                h.ground((9f + 16f * pop) * sin(a), 10f + 5f * sin(i * 2f) + 26f * pop * (1f - pop), (9f + 16f * pop) * sin(a + PI / 2f), z, z, z, a + 4f * pop, 0xFF5B5662, false);
            }
            if (rise > 0.05f) {
                float y = 25f + (11f + 1.5f * flap) * rise;
                for (int i = -1; i < 2; i += 2) for (int f = 0; f < 7; f++) {
                    // Feathers, each further out, longer, and hanging lower.
                    float out = (4f + 3.6f * f) * rise, arch = (7f * sin(f * 0.45f) + flap * f * 0.9f) * rise, high = (8f + 2.2f * f - 0.28f * f * f) * rise;
                    h.ground(out * i, y + arch - high * 0.35f, -4.5f - 0.3f * f, 3.4f * rise, high, 1.2f, 0.16f * f * i, hot[f % 3], true);
                }
                for (int i = -1; i < 2; i++) h.ground(2.4f * i, y - 17f, -5f, 2f * rise, 13f * rise, 1f, 0.22f * i + 0.06f * flap, hot[1 + i * i], true);
                for (int i = -1; i < 2; i++) h.head(1.6f * i, 9.6f - 0.8f * i * i, 0f, 1.3f * rise, 4f * rise, 1.3f * rise, -0.3f * i, hot[2 - i * i], true);
            }
        }
    },
    ANGEL("Engel und Teufel", 8f, true) {
        @Override void pose(Rig r, float t) {
            // Listens to one shoulder, then to the other, and cannot decide.
            float b = t % 8f, devil = ease((b - 0.4f) / 0.4f) * (1f - ease((b - 2.4f) / 0.4f)), angel = ease((b - 2.8f) / 0.4f) * (1f - ease((b - 4.8f) / 0.4f)), torn = ease((b - 5.2f) / 0.35f) * (1f - ease((b - 7.4f) / 0.4f)), grin = devil * sin(t * 7f) * 0.05f;
            r.headY = 0.6f * (devil - angel) + 0.5f * torn * sin(t * 8f);
            r.headZ = 0.22f * (angel - devil);
            r.headX = 0.12f * (angel + devil) + 0.1f * torn + grin;
            r.tilt = 0.06f * (angel - devil);
            r.shoulders = 0.8f * torn;
            r.right(-2.2f * torn - 1.7f * angel, 0.5f * torn - 0.6f * angel, 0.08f + 0.45f * torn);
            r.left(-2.2f * torn - 1.7f * devil, -0.5f * torn + 0.6f * devil, 0.08f + 0.45f * torn);
            r.legs(0.04f, -0.04f, 0.06f);
        }
        @Override void props(Props h, float t) {
            float b = t % 8f, k = snap(t / 0.35f), devil = ease((b - 0.4f) / 0.4f) * (1f - ease((b - 2.4f) / 0.4f)), angel = ease((b - 2.8f) / 0.4f) * (1f - ease((b - 4.8f) / 0.4f)), both = ease((b - 5.2f) / 0.35f) * (1f - ease((b - 7.4f) / 0.4f));
            for (int i = -1; i < 2; i += 2) {
                // The devil at the right ear, the angel at the left one.
                float talk = i < 0 ? Math.max(devil, both) : Math.max(angel, both), x = (13.5f - 1.5f * talk) * i, y = 27f + 0.7f * sin(t * 2.6f + i) + 1.2f * talk * Math.abs(sin(t * 9f)), flap = 0.35f * sin(t * (i < 0 ? 9f : 7f));
                int robe = i < 0 ? 0xFFC9182B : 0xFFF6F4FF, skin = i < 0 ? 0xFFE8434A : 0xFFFFD9BE, wing = i < 0 ? 0xFF3A0D14 : 0xFFFFFFFF;
                h.ground(x, y, 0f, 3.4f * k, 4.4f * k, 2.6f * k, 0f, robe, false);
                h.ground(x, y - 2.4f * k, 0f, 4.4f * k, 1.4f * k, 3.4f * k, 0f, robe, false);
                h.ground(x, y + 4.1f * k, 0f, 4.2f * k, 4f * k, 4f * k, 0.12f * talk * sin(t * 9f), skin, false);
                for (int j = -1; j < 2; j += 2) {
                    h.ground(x + 1f * j * k, y + 4.3f * k, 2.1f * k, 0.7f * k, 1f * k, 0.3f, 0f, 0xFF20161C, false);
                    h.ground(x + (3.2f + flap) * j * k, y + 1f * k, -1.6f, 3.6f * k, 3f * k, 0.6f, (0.5f + flap) * j, wing, false);
                    h.ground(x + 5f * j * k, y + 2.4f * k, -1.7f, 2f * k, 2.2f * k, 0.6f, (0.9f + flap) * j, wing, false);
                    if (i < 0) h.ground(x + 1.5f * j * k, y + 6.9f * k, 0f, 0.8f * k, 1.8f * k, 0.8f * k, -0.3f * j, 0xFF2A0A10, false);
                    else for (int s = 0; s < 2; s++) h.ground(x + (s == 0 ? 1.9f * j : 0f) * k, y + 7.6f * k, (s == 0 ? 0f : 1.9f * j) * k, (s == 0 ? 0.7f : 3.4f) * k, 0.6f * k, (s == 0 ? 3.4f : 0.7f) * k, 0f, 0xFFFFE066, true);
                }
                h.ground(x, y + (2.9f - 0.3f * talk) * k, 2.1f * k, 1.4f * k, (0.3f + 0.7f * talk * Math.abs(sin(t * 9f))) * k, 0.3f, 0f, 0xFF4A1018, false);
                if (i < 0) {
                    // His fork.
                    float fx = x - 3.3f, fy = y + 1.5f + 1.5f * talk * Math.abs(sin(t * 9f));
                    h.ground(fx, fy, 1.4f, 0.6f * k, 9f * k, 0.6f * k, 0f, 0xFF5A1A20, false);
                    h.ground(fx, fy + 4.4f * k, 1.4f, 3f * k, 0.6f * k, 0.6f * k, 0f, 0xFFFF7A2E, true);
                    for (int j = -1; j < 2; j++) h.ground(fx + 1.2f * j * k, fy + 5.4f * k, 1.4f, 0.6f * k, 1.8f * k, 0.6f * k, 0f, 0xFFFF7A2E, true);
                }
            }
        }
    },
    VENDING("Getränkeautomat", 9.5f, false) {
        @Override void pose(Rig r, float t) {
            // Chooses, waits, loses patience, gets the can and drinks it.
            float at = ease((t - 0.2f) / 0.4f) * (1f - ease((t - 5.6f) / 0.5f)), press = jab((t - 0.7f) / 0.45f) + jab((t - 1.2f) / 0.45f), wait = ease((t - 1.9f) / 0.3f) * (1f - ease((t - 3.1f) / 0.25f)), kick = jab((t - 3.3f) / 0.5f) + jab((t - 4f) / 0.5f), grab = ease((t - 4.9f) / 0.35f) * (1f - ease((t - 5.6f) / 0.4f)), drink = ease((t - 6.5f) / 0.4f) * (1f - ease((t - 8.3f) / 0.4f)), have = ease((t - 5.5f) / 0.4f);
            r.side = 5f * at;
            r.turn = 0.95f * at;
            r.spin = 0.35f * at;
            r.headY = 0.15f * at;
            r.headX = 0.25f * wait + 0.45f * grab - 0.45f * drink;
            r.lean = 0.9f * grab - 0.16f * kick - 0.12f * drink;
            r.tilt = 0.08f * wait;
            r.right(-1.45f * Math.min(1f, press) - 1.1f * grab - 0.7f * have * (1f - drink) * (1f - grab) - 2.25f * drink, -0.35f * drink, 0.06f);
            r.left(-0.5f * wait, 0.7f * wait, 0.08f + 0.5f * wait + 0.7f * kick);
            r.rightLeg(-1.25f * kick + 0.12f * wait * Math.abs(sin(t * 9f)) - 0.3f * grab, 0.05f);
            r.leftLeg(0.15f * kick + 0.35f * grab, 0.05f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.4f) * (1f - ease((t - 8.9f) / 0.5f)), hit = t > 3.5f && t < 3.9f || t > 4.2f && t < 4.7f ? sin(t * 60f) * 0.8f : 0f, x = -21f + hit, lean = hit * 0.03f;
            if (k > 0.02f) {
                h.ground(x, 17f * k, 1f, 19f * k, 34f * k, 13f * k, lean, 0xFFD8365E, false);
                h.ground(x, 33f * k, 1.2f, 19.6f * k, 3f * k, 13.4f * k, lean, 0xFFFFF3F7, false);
                h.ground(x + 2.6f * k, 20.5f * k, 7.6f * k, 11.6f * k, 20f * k, 0.5f, lean, 0xFF1B2B45, false);
                h.ground(x - 6.6f * k, 22f * k, 7.7f * k, 3.2f * k, 6f * k, 0.5f, lean, 0xFF39324A, false);
                h.ground(x - 6.6f * k, 24f * k, 8f * k, 2.4f * k, 1.2f * k, 0.4f, lean, t > 0.9f && t < 4.6f ? 0xFFFFB02E : 0xFF6CFF9A, true);
                h.ground(x + 1f * k, 5.5f * k, 7.7f * k, 12f * k, 4.5f * k, 0.5f, lean, 0xFF20141C, false);
                int[] can = {0xFF4FC3FF, 0xFFFFC93C, 0xFF8BE05A, 0xFFFF7AB6};
                for (int i = 0; i < 3; i++) for (int j = 0; j < 4; j++) {
                    // The one in the middle sticks, comes loose and falls.
                    boolean it = i == 1 && j == 2;
                    float stuck = it ? ease((t - 1.5f) / 0.3f) : 0f, drop = it ? ease((t - 4.35f) / 0.25f) : 0f;
                    if (it && t > 5.3f) continue;
                    h.ground(x + (-1.5f + 2.8f * j) * k, (27f - 6f * i - 1.3f * stuck - 13.5f * drop) * k, 8f * k, 1.9f * k, 3.6f * k, 0.9f * k, lean + 0.6f * stuck + 1f * drop, can[(i + j) % 4], false);
                }
                for (int i = 0; i < 3; i++) h.ground(x + 2.6f * k, (24.6f - 6f * i) * k, 8f * k, 11.6f * k, 0.5f * k, 0.9f * k, lean, 0xFFB9C4DA, false);
            }
            float have = snap((t - 5.3f) / 0.2f) * (1f - ease((t - 8.7f) / 0.3f));
            if (have > 0.02f) {
                h.right(0f, -0.6f, 1.6f, 2.8f * have, 2.8f * have, 4.6f * have, 0f, 0xFFFF7AB6, false);
                h.right(0f, -0.6f, 1.6f, 2.9f * have, 2.9f * have, 1.2f * have, 0f, 0xFFFFF3F7, false);
                h.right(0f, -0.6f, 4f, 2.2f * have, 2.2f * have, 0.4f * have, 0f, 0xFFC9CFDB, false);
            }
        }
    },
    TREASURE("Schatzkiste", 8f, false) {
        @Override void pose(Rig r, float t) {
            float kneel = ease((t - 0.2f) / 0.5f) * (1f - ease((t - 2.9f) / 0.4f)), heave = ease((t - 1.3f) / 0.9f) * (1f - ease((t - 2.5f) / 0.3f)), dazzle = ease((t - 2.5f) / 0.25f) * (1f - ease((t - 3.9f) / 0.4f)), joy = ease((t - 4.1f) / 0.35f) * (1f - ease((t - 7.5f) / 0.4f)), hop = Math.abs(sin((t - 4.1f) * 5.2f)) * joy, shake = heave * sin(t * 34f) * 0.03f;
            r.up = -5f * kneel + 3.4f * hop;
            r.air = hop > 0.02f;
            r.lean = 0.5f * kneel - 0.3f * heave - 0.25f * dazzle;
            r.headX = 0.2f * kneel - 0.1f * dazzle;
            r.tilt = shake;
            r.right(-1.1f * kneel - 0.55f * heave - 2f * dazzle - 2.8f * joy, -0.5f * dazzle, 0.06f + 0.35f * joy + 0.15f * joy * sin(t * 10.4f));
            r.left(-1.1f * kneel - 0.55f * heave - 1.2f * dazzle - 2.8f * joy, 0.3f * dazzle, 0.06f + 0.35f * joy - 0.15f * joy * sin(t * 10.4f));
            r.legs(-1f * kneel - 0.5f * hop, 0.9f * kneel + 0.25f * hop, 0.06f);
        }
        @Override void props(Props h, float t) {
            float k = snap(t / 0.4f) * (1f - ease((t - 7.5f) / 0.45f)), open = snap((t - 2.4f) / 0.35f), rattle = t > 1.3f && t < 2.4f ? 0.35f * sin(t * 40f) : 0f, z = 17f;
            if (k < 0.02f) return;
            int wood = 0xFF8A5526, dark = 0xFF5E3715, gold = 0xFFFFC93C;
            h.ground(rattle, 4f * k, z, 17f * k, 8f * k, 11f * k, 0f, wood, false);
            h.ground(rattle, 0.8f * k, z, 17.6f * k, 1.6f * k, 11.6f * k, 0f, dark, false);
            for (int i = -1; i < 2; i += 2) h.ground(rattle + 7f * i * k, 4.1f * k, z, 2f * k, 8.3f * k, 11.8f * k, 0f, gold, false);
            // The lid: on top while it is shut, upright at the back once it is open.
            float lift = Math.max(0f, open);
            h.ground(rattle, (9.6f + 1.9f * lift) * k, z - 6f * lift, 17.4f * k, (3.4f + 4f * lift) * k, (11.4f - 8.4f * lift) * k, 0f, wood, false);
            for (int i = -1; i < 2; i += 2) h.ground(rattle + 7f * i * k, (9.7f + 1.9f * lift) * k, z - 6f * lift, 2f * k, (3.8f + 4.2f * lift) * k, (11.8f - 8.4f * lift) * k, 0f, gold, false);
            if (lift < 0.5f) h.ground(rattle, 8f * k, z + 5.9f * k, 3f * k, 3.4f * k, 1f * k, 0f, gold, false);
            if (lift > 0.05f) {
                h.ground(0f, 8.2f * k, z + 0.4f, 14.6f * k, 1.4f * k, 8.6f * k, 0f, 0xFFFFE27A, true);
                int[] gem = {0xFF4DE0FF, 0xFFFF4D6A, 0xFF5CF08A, 0xFFFFD23C, 0xFFB46CFF};
                for (int i = 0; i < 6; i++) h.ground((-5.5f + 2.2f * i) * k, (9.4f + (i % 3) * 0.5f) * k, z - 2f + (i % 2) * 2.6f, 2f * k, 2f * k, 2f * k, 0.5f * i, gem[i % 5], i % 2 == 0);
                // Rays of light, and what leaps out with them.
                for (int i = -2; i < 3; i++) h.ground(5.4f * i * lift, (14f + 3f * lift - 1.6f * Math.abs(i)) * k, z - 1f, 0.7f * k, (11f + 3f * sin(t * 5f + i)) * lift * k, 1f, -0.28f * i, i % 2 == 0 ? 0xFFFFE98A : 0xFFFFC93C, true);
                for (int i = 0; i < 12; i++) {
                    float p = (t - 2.5f - 0.09f * i) / 1.5f;
                    if (p <= 0f || p >= 1f) continue;
                    float a = i * 2.4f, out = (5f + (i % 4) * 4f) * p;
                    h.ground(out * sin(a), 9f + 62f * p * (1f - p) + (i % 3) * 5f * p - 8f * p * p, z + 0.6f * out * sin(a + PI / 2f), 2f, 2f, 2f, t * 7f + i, i % 2 == 0 ? 0xFFFFD23C : gem[i % 5], true);
                }
            }
            // A crown for the finder.
            float crown = snap((t - 4f) / 0.4f) * (1f - ease((t - 7.5f) / 0.4f));
            if (crown > 0.05f) {
                h.head(0f, 8.9f, 0f, 9f * crown, 1.8f * crown, 9f * crown, 0f, gold, false);
                for (int i = -1; i < 2; i++) for (int j = -1; j < 2; j += 2) h.head(3.4f * i * crown, 10.8f, 4f * j * crown, 1.7f * crown, 2.6f * crown, 1f * crown, 0f, gold, false);
                for (int i = -1; i < 2; i++) h.head(3.4f * i * crown, 9f, 4.7f * crown, 1.2f * crown, 1.2f * crown, 0.5f, 0f, i == 0 ? 0xFFFF4D6A : 0xFF4DE0FF, true);
            }
        }
    },
    SNOWMAN("Schneemann bauen", 9f, false) {
        @Override void pose(Rig r, float t) {
            // Rolls the big ball over, lifts the other two on top, gives it a hat and a nose, and waves with it.
            float roll = ease((t - 0.1f) / 0.3f) * (1f - ease((t - 1.9f) / 0.3f)), lift = jab((t - 2.2f) / 1f) + jab((t - 3.3f) / 1f), hat = jab((t - 4.5f) / 0.8f), nose = jab((t - 5.4f) / 0.7f), wave = ease((t - 6.4f) / 0.35f) * (1f - ease((t - 8.5f) / 0.4f)), step = sin(t * 11f) * roll;
            float to = ease((t - 0.2f) / 0.3f) * (1f - ease((t - 6.1f) / 0.3f));
            r.side = -7f * ease((t - 0.1f) / 1.8f) * (1f - ease((t - 8.5f) / 0.45f));
            r.turn = -0.85f * to;
            r.spin = -0.35f * to;
            r.lean = 0.75f * roll + 0.15f * lift;
            r.headX = -0.25f * roll - 0.3f * hat;
            r.headZ = 0.15f * wave * sin(t * 6f);
            r.right(-1.4f * roll - 1.9f * lift - 2.5f * hat - 1.5f * nose - 0.1f * wave, 0f, 0.08f);
            r.left(-1.4f * roll - 1.9f * lift, 0f, 0.08f + wave * (2.5f + 0.35f * sin(t * 9f)));
            r.legs(0.7f * step, -0.7f * step, 0.05f);
        }
        @Override void props(Props h, float t) {
            float gone = 1f - ease((t - 8.5f) / 0.45f), go = ease((t - 0.2f) / 1.7f), x = 9f + 7f * go, z = 6f - 4f * go, big = (4f + 9f * go) * gone;
            int snow = 0xFFF7FBFF, shade = 0xFFDDE9F6;
            h.ball(x, big / 2f, z, big, t < 2f ? -t * 5f : 0f, snow, shade);
            float a = ease((t - 2.3f) / 0.7f), b = ease((t - 3.4f) / 0.7f), bob = gone * 0.5f * sin(t * 9f) * ease((t - 6.5f) / 0.3f);
            if (t > 2.2f) h.ball(x - 8f * (1f - a), (3f + 13.5f * a + 9f * a * (1f - a)) * gone, z, 9.6f * gone, 0f, snow, shade);
            if (t > 3.3f) h.ball(x - 8f * (1f - b) + 0.4f * bob, (3f + 21.4f * b + 9f * b * (1f - b)) * gone, z, 7.4f * gone, 0.08f * bob, snow, shade);
            float face = snap((t - 4.1f) / 0.25f) * gone;
            if (t > 4.1f) {
                for (int i = -1; i < 2; i += 2) h.ground(x + 1.6f * i, 25.6f * gone, z + 4f * gone, 1.1f * face, 1.3f * face, 0.6f, 0f, 0xFF1D1A22, false);
                for (int i = -2; i < 3; i++) h.ground(x + 0.9f * i, (22.3f + 0.35f * i * i) * gone, z + 4f * gone, 0.7f * face, 0.7f * face, 0.5f, 0f, 0xFF1D1A22, false);
                for (int i = 0; i < 2; i++) h.ground(x, (18.4f - 3.4f * i) * gone, z + 5.1f * gone, 1.2f * face, 1.2f * face, 0.6f, 0f, 0xFF1D1A22, false);
                // Arms of wood; the near one waves later.
                float wave = ease((t - 6.5f) / 0.3f) * sin(t * 9f) * 0.3f;
                h.ground(x + 7.6f * gone, 19.4f * gone, z, 7f * face, 0.9f * face, 0.9f * face, 0.55f + wave, 0xFF6A4526, false);
                h.ground(x - 7.2f * gone, 18f * gone, z, 6f * face, 0.9f * face, 0.9f * face, 0.35f, 0xFF6A4526, false);
                h.ground(x, 20.7f * gone, z, 8.4f * face, 1.7f * face, 8.4f * face, 0f, 0xFFE0366B, false);
                h.ground(x + 2.4f, 18.4f * gone, z + 4.4f * gone, 2f * face, 4f * face, 0.9f, 0.1f, 0xFFE0366B, false);
            }
            float hat = ease((t - 4.7f) / 0.35f);
            if (t > 4.6f) {
                float y = (28.5f + 5f * (1f - hat)) * gone;
                h.ground(x + 0.4f * bob, y, z, 9.6f * gone, 1f * gone, 9.6f * gone, 0.08f * bob, 0xFF2A2433, false);
                h.ground(x + 0.4f * bob, y + 3.2f * gone, z, 6f * gone, 5.6f * gone, 6f * gone, 0.08f * bob, 0xFF2A2433, false);
                h.ground(x + 0.4f * bob, y + 1.3f * gone, z, 6.3f * gone, 1.4f * gone, 6.3f * gone, 0.08f * bob, 0xFFFF7AB6, false);
            }
            float nose = snap((t - 5.7f) / 0.2f) * gone;
            if (nose > 0.02f) for (int i = 0; i < 3; i++) h.ground(x, 24.2f * gone, z + (4.2f + 1.4f * i) * gone, (1.5f - 0.4f * i) * nose, (1.5f - 0.4f * i) * nose, 1.5f * nose, 0f, 0xFFFF8A2E, false);
        }
    },
    REVERSE("Zurück an dich", 5.5f, false) {
        @Override void pose(Rig r, float t) {
            // Takes a hit, grins, and holds up the card.
            float hit = ease((t - 0.3f) / 0.1f) * (1f - ease((t - 0.7f) / 0.5f)), reach = ease((t - 1.1f) / 0.3f) * (1f - ease((t - 1.6f) / 0.2f)), show = ease((t - 1.6f) / 0.18f) * (1f - ease((t - 5f) / 0.4f)), push = jab((t - 2.3f) / 0.5f);
            r.lean = -0.35f * hit - 0.08f * show + 0.2f * push;
            r.headX = -0.3f * hit + 0.14f * show;
            r.headZ = 0.12f * show;
            r.turn = 0.3f * reach + 0.45f * show;
            r.headY = -0.3f * reach - 0.45f * show;
            r.right(0.5f * reach - (1.55f + 0.1f * push) * show + 0.5f * hit, -0.45f * show, 0.08f + 0.6f * hit);
            r.left(0.4f * hit + 0.25f * show, 0f, 0.08f + 0.6f * hit + 0.55f * show);
            r.legs(-0.25f * hit - 0.18f * show, 0.25f * hit + 0.2f * show, 0.1f);
        }
        @Override void props(Props h, float t) {
            // What was thrown at the player comes flying, and goes back faster.
            float in = (t + 0.1f) / 0.45f, back = (t - 2.5f) / 0.5f;
            if (in > 0f && in < 1f) h.ground(0f, 19f, 42f - 37f * in, 4f, 4f, 4f, t * 9f, 0xFFFF5A3C, true);
            float k = snap((t - 1.6f) / 0.3f) * (1f - ease((t - 4.9f) / 0.35f)), turn = PI * 2f * ease((t - 1.6f) / 0.5f), pulse = 1f + 0.05f * sin(t * 9f);
            if (k > 0.02f) {
                float x = -9f, y = 17f + 0.5f * sin(t * 3f), z = 13f, s = 0.85f * k * pulse, wide = Math.max(0.12f, Math.abs((float) Math.cos(turn)));
                h.ground(x, y, z, 14f * s * wide, 20f * s, 0.8f, 0f, 0xFFFFFFFF, false);
                h.ground(x, y, z + 0.3f, 12.4f * s * wide, 18.4f * s, 0.8f, 0f, 0xFFFF3D8B, true);
                if (wide > 0.85f) {
                    // Two arrows, one up and one down.
                    for (int i = -1; i < 2; i += 2) {
                        h.ground(x + 2.4f * i * s, y - 0.6f * i * s, z + 0.8f, 1.9f * s, 7f * s, 0.6f, 0f, 0xFFFFFFFF, true);
                        for (int j = -1; j < 2; j += 2) h.ground(x + (2.4f * i + 1.3f * j) * s, y + 3f * i * s, z + 0.8f, 1.7f * s, 4.2f * s, 0.6f, 0.75f * j * i, 0xFFFFFFFF, true);
                        h.ground(x + 4.4f * i * s, y - 7f * i * s, z + 0.8f, 1.5f * s, 1.5f * s, 0.6f, PI / 4f, 0xFFFFFFFF, true);
                    }
                }
                for (int i = 0; i < 8; i++) {
                    float a = i * PI / 4f + t * 1.6f;
                    h.ground(x + 13f * s * sin(a), y + 13.5f * s * sin(a + PI / 2f), z - 0.8f, 1.3f * k, 3.4f * k, 0.6f, -a, i % 2 == 0 ? 0xFFFF8FC2 : 0xFFFFD1E6, true);
                }
            }
            if (back > 0f && back < 1f) for (int i = 0; i < 4; i++) h.ground(-9f, 18f, 17f + 46f * back - 4.5f * i, 5f - i, 5f - i, 5f - i, t * 14f, i == 0 ? 0xFFFF3D8B : 0xFFFF8FC2, true);
        }
    },
    BLACK_HOLE("Schwarzes Loch", 7.5f, false) {
        @Override void pose(Rig r, float t) {
            float raise = ease((t - 0.2f) / 0.6f) * (1f - ease((t - 6.3f) / 0.3f)), pull = ease((t - 2.6f) / 1.6f) * (1f - ease((t - 6.1f) / 0.15f)), drop = ease((t - 6.1f) / 0.2f) * (1f - ease((t - 6.9f) / 0.4f));
            r.air = pull > 0.02f;
            r.up = 5f * pull + 0.8f * pull * sin(t * 17f) - 3f * drop;
            r.lean = 0.35f * drop;
            r.headX = -0.45f * raise + 0.3f * drop;
            r.spin = 0.5f * pull * sin(t * 2.3f);
            r.right(-2.75f * raise - 0.5f * drop, 0f, 0.1f + 0.28f * raise + 0.08f * pull * sin(t * 21f) + 0.5f * drop);
            r.left(-2.75f * raise - 0.5f * drop, 0f, 0.1f + 0.28f * raise - 0.08f * pull * sin(t * 21f) + 0.5f * drop);
            r.legs(0.45f * pull * sin(t * 9f) - 0.5f * drop, -0.45f * pull * sin(t * 9f) + 0.3f * drop, 0.1f + 0.08f * pull);
        }
        @Override void props(Props h, float t) {
            float grow = snap((t - 0.6f) / 0.7f), pull = ease((t - 2.6f) / 1.6f), shut = ease((t - 5.9f) / 0.2f), s = (4.5f + 3.5f * pull) * grow * (1f - shut) * (1f + 0.04f * sin(t * 23f)), y = 41f + 5f * pull;
            if (s > 0.05f) {
                // Black inside, a burning edge, and a flat ring around it.
                h.ground(0f, y, 0f, s * 1.18f, s * 0.8f, s * 0.8f, t * 2f, 0xFFFF9A3C, true);
                h.ground(0f, y, 0f, s * 0.8f, s * 1.18f, s * 0.8f, t * 2f, 0xFFFF6A2E, true);
                h.ground(0f, y, 0f, s, s, s * 1.3f, t * 2f, 0xFF050308, false);
                h.ground(0f, y, 0f, s, s, s * 1.3f, t * 2f + PI / 4f, 0xFF050308, false);
                for (int i = 0; i < 18; i++) {
                    float a = i * PI / 9f + t * 3.4f, far = s * (1.35f + 0.12f * (i % 3));
                    h.ground(far * sin(a), y + 0.22f * far * sin(a), far * sin(a + PI / 2f), s * 0.34f, s * 0.09f, s * 0.34f, 0.2f, i % 3 == 0 ? 0xFFFFE9B0 : i % 3 == 1 ? 0xFFFFB04A : 0xFFFF7A3C, true);
                }
            }
            // Bits of the ground, flowers and a poor sheep go round and in.
            int[] stuff = {0xFF6FAE45, 0xFF8A6239, 0xFF9A9AA2, 0xFFFF8FC2, 0xFF6FAE45, 0xFF7A5230};
            for (int i = 0; i < 20; i++) {
                float p = (t - 1.3f - 0.21f * i) / 1.7f;
                if (p <= 0f || p >= 1f || t > 5.95f) continue;
                float q = p * p * (3f - 2f * p), a = i * 2.4f + 7f * p * p, far = 25f * (1f - q) + 2f, z = 3.4f * (1f - 0.75f * p);
                h.ground(far * sin(a), 1f + (y - 1f) * q, far * sin(a + PI / 2f), z, z * (1f + p), z, a * 2f, stuff[i % 6], false);
            }
            float sheep = (t - 3.4f) / 2.2f;
            if (sheep > 0f && sheep < 1f) {
                float q = sheep * sheep * (3f - 2f * sheep), a = 1f + 6f * sheep, far = 24f * (1f - q), x = far * sin(a), yy = 5f + (y - 5f) * q, z = far * sin(a + PI / 2f), k = 1f - 0.8f * q * q;
                h.ground(x, yy, z, 11f * k, 7f * k, 7f * k, 5f * sheep, 0xFFF4F1EA, false);
                h.ground(x + 6.6f * k * sin(5f * sheep + PI / 2f), yy + 6.6f * k * sin(5f * sheep) + k, z, 4f * k, 4f * k, 4f * k, 5f * sheep, 0xFFD9B79A, false);
            }
            float pop = (t - 6.05f) / 0.55f;
            if (pop > 0f && pop < 1f) for (int i = 0; i < 20; i++) {
                float a = i * PI / 10f, far = 3f + 32f * ease(pop), z = 3f * (1f - pop);
                h.ground(far * sin(a), y, far * sin(a + PI / 2f), z * 1.6f, z * 0.5f, z * 1.6f, 0f, i % 2 == 0 ? 0xFFFFE9B0 : 0xFFB06CFF, true);
            }
        }
    },
    SHARK("Hai-Alarm", 8f, true) {
        @Override void pose(Rig r, float t) {
            // Stands on a tiny island and turns after the fin. Then it jumps.
            float b = t % 8f, fear = ease((b - 1f) / 1f) * (1f - ease((b - 7.5f) / 0.4f)), duck = ease((b - 5.3f) / 0.25f) * (1f - ease((b - 6.9f) / 0.4f)), a = b * PI / 2.2f, look = b < 5.2f ? sin(a) : 0f;
            r.headY = -0.9f * look * (1f - duck);
            r.turn = -0.35f * look * (1f - duck);
            r.headX = 0.25f * (1f - duck) * ease(b / 0.5f) + 0.3f * duck;
            r.up = -7f * duck;
            r.lean = 0.6f * duck;
            r.shoulders = 0.9f * fear;
            r.tilt = 0.02f * fear * sin(t * 40f);
            r.right(-1.25f * fear - 1.7f * duck, -0.7f * fear, 0.05f + 0.2f * duck);
            r.left(-1.25f * fear - 1.7f * duck, 0.7f * fear, 0.05f + 0.2f * duck);
            r.legs(-1.05f * duck + 0.05f * fear * sin(t * 31f), -1.05f * duck - 0.05f * fear * sin(t * 31f), 0.03f);
        }
        @Override void props(Props h, float t) {
            float b = t % 8f, k = snap(t / 0.4f), jump = (b - 5.3f) / 1.5f;
            int sea = 0xFF2E86D8, foam = 0xFFCDEBFF, grey = 0xFF6C7D92, white = 0xFFEFF4F8;
            h.ground(0f, 0.5f, 0f, 15f * k, 1f, 15f * k, 0f, 0xFFF1DFA4, false);
            h.ground(0f, 0.35f, 0f, 19f * k, 0.5f, 11f * k, 0f, 0xFFE3CC88, false);
            h.ground(0f, 0.35f, 0f, 11f * k, 0.5f, 19f * k, 0f, 0xFFE3CC88, false);
            for (int i = 0; i < 16; i++) {
                float a = i * PI / 8f, far = (21f + 1.5f * sin(t * 2f + i)) * k;
                h.ground(far * sin(a), 0.35f + 0.25f * sin(t * 3f + i * 2f), far * sin(a + PI / 2f), 9f * k, 0.6f, 9f * k, 0f, i % 2 == 0 ? sea : 0xFF3D97E6, false);
            }
            if (b < 5.2f) {
                // Only the fin, with a wake behind it.
                float a = b * PI / 2.2f, in = ease(b / 0.4f) * (1f - ease((b - 4.8f) / 0.35f));
                for (int i = 0; i < 4; i++) h.ground(21f * sin(a - 0.05f * i), (1.2f + 1.5f * (3 - i) - 2f * (1f - in)) * k, 21f * sin(a - 0.05f * i + PI / 2f), 2.2f, 1.7f * in, 2.2f, 0f, grey, false);
                for (int i = 1; i < 7; i++) h.ground((21f + 0.5f * (i % 2 == 0 ? i : -i)) * sin(a - 0.1f - 0.08f * i), 0.9f, (21f + 0.5f * (i % 2 == 0 ? i : -i)) * sin(a - 0.1f - 0.08f * i + PI / 2f), (2f - 0.2f * i) * in, 0.5f, (2f - 0.2f * i) * in, 0f, foam, false);
            }
            if (jump > 0f && jump < 1f) {
                // Over the player's head in an arc, mouth open.
                float x = 27f - 54f * jump, y = 160f * jump * (1f - jump) - 2f, turn = PI - (float) Math.atan2(160f * (1f - 2f * jump), 54f), bite = 0.25f + 0.25f * sin(t * 16f);
                h.piece(x, y, turn, 0f, 0f, 19f, 7.5f, 7.5f, turn, grey);
                h.piece(x, y, turn, 1f, 2.6f, 16f, 3f, 7.8f, turn, white);
                h.piece(x, y, turn, 11.5f, -1.4f, 7f, 3.6f, 6f, turn + 0.1f, grey);
                h.piece(x, y, turn, 10.5f, 3.4f + bite, 5.5f, 1.8f, 5.4f, turn + 0.2f + bite, white);
                h.piece(x, y, turn, 9.5f, 1.4f, 5f, 2f, 5f, turn, 0xFF9A2338);
                for (int i = 0; i < 3; i++) h.piece(x, y, turn, 10f + 1.7f * i, 0.8f, 0.9f, 1.2f, 5.6f, turn, 0xFFFFFFFF);
                h.piece(x, y, turn, 9.4f, -1.6f, 1.2f, 1.2f, 6.4f, turn, 0xFF11151C);
                h.piece(x, y, turn, -0.5f, -5.4f, 4.5f, 4.5f, 1.2f, turn + 0.5f, grey);
                h.piece(x, y, turn, 1f, 1.6f, 4f, 1.2f, 15f, turn - 0.3f, grey);
                h.piece(x, y, turn, -11f, 0f, 5f, 4f, 3.6f, turn, grey);
                h.piece(x, y, turn, -14.5f, -2.6f, 2.4f, 6.5f, 1.2f, turn + 0.5f, grey);
                h.piece(x, y, turn, -14.2f, 2.2f, 2.2f, 4.5f, 1.2f, turn - 0.5f, grey);
            }
            for (int n = 0; n < 2; n++) {
                float p = (b - 5.3f - 1.5f * n) / 0.6f;
                if (p > 0f && p < 1f) for (int i = 0; i < 9; i++) {
                    float a = i * PI / 4.5f, z = 2.6f * (1f - p);
                    h.ground((n == 0 ? 25f : -25f) + 8f * p * sin(a), 1f + 40f * p * (1f - p), 8f * p * sin(a + PI / 2f), z, z, z, a, i % 2 == 0 ? foam : sea, false);
                }
            }
        }
    },
    TORNADO("Wirbelsturm", 7f, true) {
        @Override void pose(Rig r, float t) {
            float b = t % 7f, in = ease((b - 0.5f) / 1.5f) * (1f - ease((b - 5.6f) / 0.7f)), dizzy = ease((b - 5.9f) / 0.3f) * (1f - ease((b - 6.7f) / 0.3f)), wind = ease(b / 0.3f) * (1f - ease((b - 0.5f) / 0.3f));
            // Whole turns only, so that it ends where it began.
            r.spin = -0.5f * wind + 20f * PI * (b < 0.5f ? 0f : ease((b - 0.5f) / 5.6f));
            r.air = in > 0.02f;
            r.up = (8f + 2f * sin(t * 4f)) * in;
            r.headX = -0.15f * in + 0.2f * dizzy;
            r.headZ = 0.35f * dizzy * sin(t * 9f);
            r.tilt = 0.1f * in * sin(t * 3f) + 0.15f * dizzy * sin(t * 9f + 1f);
            r.right(-0.2f * dizzy, 0f, 0.1f + 1.45f * in + 0.5f * dizzy);
            r.left(-0.2f * dizzy, 0f, 0.1f + 1.45f * in + 0.5f * dizzy);
            r.legs(0.12f * in, -0.12f * in, 0.04f);
        }
        @Override void props(Props h, float t) {
            float b = t % 7f, in = ease((b - 0.4f) / 1.5f) * (1f - ease((b - 5.5f) / 0.7f));
            if (in < 0.02f) {
                // Little birds round the head afterwards.
                float d = ease((b - 6f) / 0.2f) * (1f - ease((b - 6.8f) / 0.2f));
                if (d > 0.02f) for (int i = 0; i < 3; i++) { float a = t * 5f + i * 2.1f; h.head(7f * sin(a), 10f + 0.6f * sin(t * 8f + i), 7f * sin(a + PI / 2f), 2f * d, 1.6f * d, 2f * d, 0f, 0xFFFFE066, false); }
                return;
            }
            for (int i = 0; i < 12; i++) {
                // Rings, wider and slower towards the top, swaying like a rope.
                float high = i / 11f, far = (5f + 19f * high * high + 3f * high) * in, y = 1f + 50f * high * in, sx = 3.4f * sin(t * 2.2f + high * 4f) * high * in, sz = 3.4f * sin(t * 1.8f + high * 3f) * high * in;
                for (int j = 0; j < 4; j++) {
                    float a = j * PI / 2f + t * (13f - 6f * high) + i * 0.8f, wide = far * 0.5f;
                    h.ground(sx + far * sin(a), y, sz + far * sin(a + PI / 2f), wide, 1.3f * in, wide, 0.1f * sin(a), (i + j) % 3 == 0 ? 0xFFFFFFFF : (i + j) % 3 == 1 ? 0xFFC3D2E6 : 0xFFA4B6CE, false);
                }
            }
            int[] stuff = {0xFF8A6239, 0xFF6FAE45, 0xFFFF8FC2, 0xFF9A9AA2, 0xFFB98A4E};
            for (int i = 0; i < 11; i++) {
                float high = (i * 0.37f + t * 0.16f) % 1f, far = (9f + 20f * high * high) * in, a = t * (8f - 3f * high) + i * 2.4f, z = (2.2f + (i % 3) * 0.8f) * in;
                h.ground(far * sin(a), 3f + 48f * high, far * sin(a + PI / 2f), z, z, z, t * 6f + i, stuff[i % 5], false);
            }
        }
    };

    private static final float PI = (float) Math.PI;
    /** How long it moves in and out of the pose, in seconds. */
    private static final float EASE = 0.22f;
    private static final Rig RIG = new Rig();
    private static final Set<Emote> MOVING = EnumSet.of(TRAIN, JETPACK, PUPPET, LAG, CART, GOOSE, CAT_VIBE, GHOST, RAMEN, BUBBLE_TEA, MONEY, DETECTIVE, IDOL_FAN, TOAST, PIZZA, BOOMBOX, CARPET, READ, YOYO, SPARKLER, COFFEE, POPCORN, PHONE, KARAOKE, AURA, UMBRELLA, TIPTOE, SKIP, SWAGGER, STAGGER, TREX, CONGA, SLOWMO, ROCKET, NINJA, MOONWALK, ZOMBIE, PENGUIN, PLANE, MONKEY, CRAB, RIDER, CHICKEN,
            ROBOT, SKATE, CATWALK, GRIDDY, SHUFFLE, SURF);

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
        return MOVING.contains(this);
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
        /** Round enough out of three boxes. */
        void ball(float x, float y, float z, float s, float turn, int light, int shade) {
            ground(x, y, z, s, s * 0.72f, s * 0.72f, turn, light, false);
            ground(x, y, z, s * 0.72f, s, s * 0.72f, turn, shade, false);
            ground(x, y, z, s * 0.74f, s * 0.74f, s, turn, light, false);
        }
        /** A piece of a body at x, y that is turned: so far ahead of its middle and below it. */
        void piece(float x, float y, float turn, float ahead, float down, float w, float h, float d, float own, int color) {
            float c = (float) Math.cos(turn), s = sin(turn);
            ground(x + ahead * c - down * s, y + ahead * s + down * c, 0f, w, h, d, own, color, false);
        }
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
