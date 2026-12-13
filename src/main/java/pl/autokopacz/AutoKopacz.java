package pl.autokopacz;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

public class AutoKopacz implements ClientModInitializer {
    public static boolean on = false;

    private static final double DISTANCE = 20;   // bloki
    private static final int PAUSE = 6;          // 6 tickow = 0.3 s
    private static final int CYCLES = 100;
    private static final String COMMAND = "heal";

    private double startX, startZ;
    private float yaw, pitch;
    private boolean goingRight;
    private int pauseLeft, cycles;

    @Override
    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("AutoKopacz start/stop", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "AutoKopacz"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) toggle(client);
            if (!on) return;
            if (client.player == null || client.world == null) {
                on = false;
                release(client);
                return;
            }
            mine(client);
            move(client);
        });
    }

    private void toggle(MinecraftClient client) {
        if (client.player == null) return;
        on = !on;
        if (on) {
            startX = client.player.getX();
            startZ = client.player.getZ();
            yaw = client.player.getYaw();
            pitch = client.player.getPitch();
            goingRight = true;
            pauseLeft = 0;
            cycles = 0;
            client.options.pauseOnLostFocus = false;
        } else {
            release(client);
            client.interactionManager.cancelBlockBreaking();
        }
        client.player.sendMessage(Text.literal("AutoKopacz: " + (on ? "ON" : "OFF")), true);
    }

    private void release(MinecraftClient client) {
        client.options.leftKey.setPressed(false);
        client.options.rightKey.setPressed(false);
    }

    // to samo co trzymanie lewego przycisku, dziala tez pod Esc
    private void mine(MinecraftClient client) {
        if (client.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK
                && !client.world.getBlockState(hit.getBlockPos()).isAir()) {
            if (client.interactionManager.updateBlockBreakingProgress(hit.getBlockPos(), hit.getSide())) {
                client.player.swingHand(Hand.MAIN_HAND);
            }
        } else {
            client.interactionManager.cancelBlockBreaking();
        }
    }

    private void move(MinecraftClient client) {
        client.player.setYaw(yaw);
        client.player.setPitch(pitch);
        release(client);

        if (pauseLeft > 0) {
            pauseLeft--;
            return;
        }

        // ile blokow w prawo od punktu startu
        double rad = Math.toRadians(yaw);
        double offset = -(client.player.getX() - startX) * Math.cos(rad)
                - (client.player.getZ() - startZ) * Math.sin(rad);

        if (goingRight) {
            if (offset >= DISTANCE) {
                goingRight = false;
                pauseLeft = PAUSE;
            } else {
                client.options.rightKey.setPressed(true);
            }
        } else if (offset <= 0) {
            goingRight = true;
            pauseLeft = PAUSE;
            if (++cycles >= CYCLES) {
                cycles = 0;
                client.player.networkHandler.sendChatCommand(COMMAND);
            }
        } else {
            client.options.leftKey.setPressed(true);
        }
    }
}
