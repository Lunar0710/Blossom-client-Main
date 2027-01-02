package dev.crystal.client.module.hud;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.KeybindSetting;
import org.lwjgl.glfw.GLFW;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.NowPlaying;

import java.util.List;
import java.util.function.Consumer;

/**
 * What is playing on the PC, whichever player it comes from (Spotify,
 * SoundCloud, a YouTube video in the browser): a small card with the cover,
 * the title, the artist and how far in you are. No login needed; see NowPlaying.
 * Drawn by MediaCard, with the lyrics running along under it.
 */
public class MediaPlayer extends HudModule {

    private boolean hideWhenPaused = false;
    private boolean showProgress = true;
    private boolean lyrics = true, lightWords = true, before = true, coverColors = true;
    private float after = 2f, shift = 0f;

    public boolean showLyrics() { return lyrics; }
    public boolean lightWords() { return lightWords; }
    public boolean showBefore() { return before; }
    public boolean coverColors() { return coverColors; }
    public int rowsAfter() { return Math.round(after); }
    /** For players that report their place a little late or early. */
    public long lyricsShift() { return Math.round(shift * 1000); }

    /** Keys that control the player from inside the game; none by default. */
    private int keyPlayPause = GLFW.GLFW_KEY_UNKNOWN, keyNext = GLFW.GLFW_KEY_UNKNOWN, keyPrevious = GLFW.GLFW_KEY_UNKNOWN;
    private final boolean[] wasDown = new boolean[3];
    private final Consumer<TickEvent> tickListener = this::onTick;

    @Override
    public void onEnable() {
        super.onEnable();
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
    }

    private void onTick(TickEvent event) {
        var mc = event.getClient();
        // Only while playing, not while typing in chat or a menu.
        boolean free = mc.player != null && mc.screen == null;
        int[] keys = {keyPlayPause, keyNext, keyPrevious};
        NowPlaying.Control[] actions = {NowPlaying.Control.PLAY_PAUSE, NowPlaying.Control.NEXT, NowPlaying.Control.PREVIOUS};
        for (int i = 0; i < 3; i++) {
            boolean down = free && keys[i] != GLFW.GLFW_KEY_UNKNOWN && dev.crystal.client.util.Keys.down(mc, keys[i]);
            if (down && !wasDown[i]) NowPlaying.control(actions[i]);
            wasDown[i] = down;
        }
    }

    public MediaPlayer() {
        super("MediaPlayer", "Zeigt, was gerade läuft, mit Songtext: Spotify, SoundCloud, YouTube im Browser und mehr", 4, 150);
    }

    /** The song to show, or null when there is none (or it is paused and paused songs are hidden). */
    public NowPlaying.Track track() {
        NowPlaying.Track t = NowPlaying.current();
        if (t == null || (hideWhenPaused && !t.playing())) return null;
        return t;
    }

    public boolean showProgress() { return showProgress; }

    @Override
    public String getText() {
        NowPlaying.Track t = NowPlaying.current();
        return t == null ? "Media Player" : t.artist().isEmpty() ? t.title() : t.title() + " - " + t.artist();
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Songtext", () -> lyrics, v -> lyrics = v, true),
                new BooleanSetting("Wörter leuchten mit", () -> lightWords, v -> lightWords = v, true),
                new BooleanSetting("Vorige Zeile zeigen", () -> before, v -> before = v, true),
                new SliderSetting("Zeilen danach", () -> after, v -> after = v, 1f, 5f, 1f, 0),
                new SliderSetting("Songtext früher/später (s)", () -> shift, v -> shift = v, -3f, 3f, 0.1f, 1),
                new BooleanSetting("Farben vom Cover", () -> coverColors, v -> coverColors = v, true),
                new BooleanSetting("Fortschritt zeigen", () -> showProgress, v -> showProgress = v, true),
                new BooleanSetting("Pausiert ausblenden", () -> hideWhenPaused, v -> hideWhenPaused = v, false),
                new KeybindSetting("Taste: Play/Pause", () -> keyPlayPause, v -> keyPlayPause = v),
                new KeybindSetting("Taste: Nächster Song", () -> keyNext, v -> keyNext = v),
                new KeybindSetting("Taste: Voriger Song", () -> keyPrevious, v -> keyPrevious = v));
    }

    @Override
    protected boolean isLine() { return false; }
}
