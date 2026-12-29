package indoorlight;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

public class IndoorLight implements ClientModInitializer {
    private static final int ROOF_HEIGHT = 32; // how far up to look for a roof
    private static final int DELAY = 15;       // ticks, stops flickering in doorways

    private boolean enabled = true;
    private int count = 0;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("indoorlight", "main"));
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.indoorlight.toggle", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_B, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            while (toggle.consumeClick()) {
                enabled = !enabled;
                count = 0;
                if (!enabled) setSmooth(client, false);
                client.player.sendOverlayMessage(Component.literal(
                        "Indoor smooth lighting: " + (enabled ? "ON" : "OFF")));
            }
            if (!enabled) return;

            boolean inside = underRoof(client);
            if (inside == client.options.ambientOcclusion().get()) {
                count = 0;
            } else if (++count >= DELAY) {
                setSmooth(client, inside);
                count = 0;
            }
        });
    }

    private static void setSmooth(Minecraft client, boolean on) {
        if (client.options.ambientOcclusion().get() != on) {
            client.options.ambientOcclusion().set(on);
        }
    }

    private static boolean underRoof(Minecraft client) {
        BlockPos head = BlockPos.containing(client.player.getEyePosition());
        for (int y = 1; y <= ROOF_HEIGHT; y++) {
            BlockPos pos = head.above(y);
            BlockState state = client.level.getBlockState(pos);
            if (!state.is(BlockTags.LEAVES)
                    && !state.getCollisionShape(client.level, pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
