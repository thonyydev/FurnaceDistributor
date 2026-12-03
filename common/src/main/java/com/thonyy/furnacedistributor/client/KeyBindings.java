package com.thonyy.furnacedistributor.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;

public final class KeyBindings {

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            net.minecraft.resources.Identifier.fromNamespaceAndPath("furnacedistributor", "main"));

    public static final KeyMapping DISTRIBUTE_KEY =
            new KeyMapping(
                    "key.furnacedistributor.distribute",
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_R,
                    CATEGORY
            );

    public static final KeyMapping COLLECT_KEY =
            new KeyMapping(
                    "key.furnacedistributor.collect",
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_C,
                    CATEGORY
            );

    public static final KeyMapping CANCEL_KEY =
            new KeyMapping(
                    "key.furnacedistributor.cancel",
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_X,
                    CATEGORY
            );

    public static final KeyMapping SETTINGS_KEY = new KeyMapping(
            "key.furnacedistributor.settings", InputConstants.Type.KEYBOARD,
            InputConstants.UNKNOWN.getValue(), CATEGORY);

    public static final KeyMapping BULK_KEY = new KeyMapping(
            "key.furnacedistributor.bulk", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY);

    public static final KeyMapping LINK_CHEST_KEY = new KeyMapping(
            "key.furnacedistributor.link_chest", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY);

    public static final KeyMapping SUPPLY_CHEST_KEY = new KeyMapping(
            "key.furnacedistributor.supply_chest", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY);

    public static final KeyMapping AREAS_KEY = new KeyMapping(
            "key.furnacedistributor.areas", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY);

    public static void register() {
        KeyMappingRegistry.register(DISTRIBUTE_KEY);
        KeyMappingRegistry.register(COLLECT_KEY);
        KeyMappingRegistry.register(CANCEL_KEY);
        KeyMappingRegistry.register(SETTINGS_KEY);
        KeyMappingRegistry.register(BULK_KEY);
        KeyMappingRegistry.register(LINK_CHEST_KEY);
        KeyMappingRegistry.register(AREAS_KEY);
        KeyMappingRegistry.register(SUPPLY_CHEST_KEY);
    }

    private KeyBindings() {
    }
}
