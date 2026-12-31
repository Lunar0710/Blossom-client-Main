package dev.crystal.client.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A search field over the key bindings: by the action's name or by the key it lies on. */
@Mixin(KeyBindsScreen.class)
public abstract class MixinKeyBindSearch extends Screen {

    @Shadow private KeyBindsList keyBindsList;

    @Unique private EditBox crystal$search;
    @Unique private List<KeyBindsList.Entry> crystal$all;

    private MixinKeyBindSearch(Component title) {
        super(title);
    }

    /** Room under the title for the field. */
    @Inject(method = "addContents", at = @At("HEAD"))
    private void crystal$room(CallbackInfo ci) {
        ((OptionsSubScreen) (Object) this).layout.setHeaderHeight(56);
    }

    @Inject(method = "addContents", at = @At("TAIL"))
    private void crystal$field(CallbackInfo ci) {
        String typed = crystal$search == null ? "" : crystal$search.getValue();
        crystal$all = new ArrayList<>(keyBindsList.children());
        Component hint = dev.crystal.client.util.Lang.literal("Name oder Taste suchen");
        crystal$search = new EditBox(font, 200, 18, hint);
        crystal$search.setHint(hint);
        crystal$search.setValue(typed);
        crystal$search.setResponder(this::crystal$filter);
        addRenderableWidget(crystal$search);
        if (!typed.isEmpty()) crystal$filter(typed);
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void crystal$place(CallbackInfo ci) {
        if (crystal$search != null) crystal$search.setPosition(width / 2 - 100, 35);
    }

    /** Keeps a category's heading over whatever of it is left. */
    @Unique
    private void crystal$filter(String typed) {
        String query = typed.trim().toLowerCase(Locale.ROOT);
        List<KeyBindsList.Entry> shown = new ArrayList<>();
        KeyBindsList.Entry heading = null;
        for (KeyBindsList.Entry entry : crystal$all) {
            if (!(entry instanceof KeyEntryAccessor row)) {
                heading = entry;
                if (query.isEmpty()) shown.add(entry);
                continue;
            }
            String key = row.crystal$key().getTranslatedKeyMessage().getString().toLowerCase(Locale.ROOT);
            // One letter means the key itself: "r" should not list every name with an r in it.
            boolean fits = query.isEmpty() || (query.length() == 1 ? key.equals(query)
                    : key.contains(query) || row.crystal$name().getString().toLowerCase(Locale.ROOT).contains(query));
            if (!fits) continue;
            if (heading != null && !query.isEmpty()) {
                shown.add(heading);
                heading = null;
            }
            shown.add(entry);
        }
        keyBindsList.replaceEntries(shown);
        keyBindsList.setScrollAmount(0);
        keyBindsList.refreshEntries();
    }
}
