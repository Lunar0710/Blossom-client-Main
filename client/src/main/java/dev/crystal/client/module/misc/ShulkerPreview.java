package dev.crystal.client.module.misc;

import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;

/** What is in a shulker box, as a small inventory in its tooltip (ContainerTooltip). */
public class ShulkerPreview extends Module {
    public ShulkerPreview() {
        super("ShulkerPreview", "Zeigt den Inhalt einer Shulkerkiste, wenn du mit der Maus darauf zeigst", ModuleCategory.MISC);
    }
}
