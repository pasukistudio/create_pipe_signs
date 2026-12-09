package de.pasuki.create.pipe_signs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Dev-only: creates a fresh world, waits for the demo scene to render, saves a screenshot and quits. */
public class SelfTestClient {
    private int ticks;
    private boolean creating;

    @SubscribeEvent
    public void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (mc.screen instanceof AccessibilityOnboardingScreen) {
                mc.options.onboardAccessibility = false;
                mc.setScreen(new TitleScreen());
                return;
            }
            if (!creating && mc.screen instanceof TitleScreen) {
                creating = true;
                String name = "demo" + System.currentTimeMillis();
                mc.createWorldOpenFlows().createFreshLevel(name,
                        new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(12345L, false, false), WorldPresets::createNormalWorldDimensions, mc.screen);
            }
            return;
        }
        ticks++;
        if (ticks == 1)
            mc.options.hideGui = true;
        if (ticks == 220)
            Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), c -> {});
        if (ticks == 280)
            mc.stop();
    }
}
