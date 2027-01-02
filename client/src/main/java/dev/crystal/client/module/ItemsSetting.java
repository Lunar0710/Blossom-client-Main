package dev.crystal.client.module;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Items chosen from a list, saved as their ids with commas between them. */
public class ItemsSetting extends TextSetting {

    public ItemsSetting(String name, Supplier<String> getter, Consumer<String> setter) {
        super(name, getter, setter, "", Integer.MAX_VALUE);
    }

    /** "Ender Pearl, minecraft:mace" as {ender_pearl, mace}: it used to be typed by hand. */
    public static Set<String> ids(String text) {
        Set<String> ids = new LinkedHashSet<>();
        for (String s : text.toLowerCase(Locale.ROOT).split(",")) if (!s.isBlank()) ids.add(s.trim().replace("minecraft:", "").replace(' ', '_'));
        return ids;
    }

    public Set<String> ids() { return ids(getValue()); }
    public void setIds(Collection<String> ids) { setValue(String.join(",", ids)); }

    @Override public SettingType getType() { return SettingType.ITEMS; }

    @Override
    public String getDisplayValue() {
        int n = ids().size();
        return n == 0 ? "Auswählen" : n == 1 ? "1 Item" : n + " Items";
    }
}
