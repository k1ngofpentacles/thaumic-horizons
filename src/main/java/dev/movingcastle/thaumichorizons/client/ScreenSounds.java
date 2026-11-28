package dev.movingcastle.thaumichorizons.client;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/** Client-local button click of the original's machine GUIs ({@code thaumcraft:hhoff}, host event played by reference). */
final class ScreenSounds {
    private ScreenSounds() {
    }

    static void hhoff(Minecraft mc) {
        if (mc == null || mc.player == null || mc.level == null) {
            return;
        }
        mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), TTSounds.HHOFF.get(), SoundSource.BLOCKS, 0.2F,
                1.0F + mc.level.random.nextFloat() * 0.1F, false);
    }
}
