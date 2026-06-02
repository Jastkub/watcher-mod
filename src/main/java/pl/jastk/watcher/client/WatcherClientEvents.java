package pl.jastk.watcher.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import pl.jastk.watcher.WatcherMod;
import pl.jastk.watcher.entity.WatcherEntity;

@Mod.EventBusSubscriber(modid = WatcherMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class WatcherClientEvents {
    private static int jumpscareTicks;
    private static int jumpscareCooldown;
    private static float chargePulse;
    private static float screenShake;
    private static float overlayFade;
    private static float cinematicBars;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ClientHorrorState.clientTick();
            if (!ClientHorrorState.huntActive && ClientHorrorState.huntTicks <= 0) {
                jumpscareTicks = Math.max(0, jumpscareTicks - 1);
                chargePulse = Mth.lerp(0.1F, chargePulse, 0.0F);
                screenShake *= 0.8F;
            }
        }
    }

    @SubscribeEvent
    public static void renderWatcherTerror(RenderGuiOverlayEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.options.hideGui) {
            return;
        }

        WatcherEntity nearest = null;
        double nearestDistance = 48.0D;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof WatcherEntity watcher && !watcher.isIllusion()) {
                double distance = minecraft.player.distanceTo(watcher);
                if (distance < nearestDistance) {
                    nearest = watcher;
                    nearestDistance = distance;
                }
            }
        }

        if (jumpscareCooldown > 0) {
            jumpscareCooldown--;
        }

        if (nearest != null) {
            int syncedJumpscare = nearest.getJumpscareTicks();
            if (syncedJumpscare > jumpscareTicks) {
                jumpscareTicks = syncedJumpscare;
                jumpscareCooldown = 40;
                screenShake = 1.0F;
            }

            if (nearest.isChargingVisual()) {
                chargePulse = Mth.lerp(0.25F, chargePulse, 1.0F);
                screenShake = Math.max(screenShake, 0.65F);
            } else {
                chargePulse = Mth.lerp(0.1F, chargePulse, 0.0F);
            }

            if (nearestDistance < 5.0D && jumpscareCooldown <= 0 && jumpscareTicks <= 0 && minecraft.player.tickCount % 100 == 0) {
                jumpscareTicks = 14;
                jumpscareCooldown = 220;
            }
        } else {
            chargePulse = Mth.lerp(0.12F, chargePulse, 0.0F);
        }

        if (ClientHorrorState.huntActive) {
            screenShake = Math.max(screenShake, 0.35F);
        }

        float targetFade = ClientHorrorState.huntActive ? 1.0F : 0.0F;
        overlayFade = Mth.lerp(0.08F, overlayFade, targetFade);
        float targetBars = ClientHorrorState.huntActive ? 1.0F : 0.0F;
        cinematicBars = Mth.lerp(0.07F, cinematicBars, targetBars);

        if (jumpscareTicks > 0) {
            jumpscareTicks--;
        }
        screenShake *= 0.88F;

        float proximity = nearest == null ? 0.0F : 1.0F - (float) (nearestDistance / 48.0D);
        float fearFactor = 0.0F;  // Fear system disabled
        float pulse = (Mth.sin((minecraft.player.tickCount + event.getPartialTick()) * 0.38F) + 1.0F) * 0.5F;
        int flashAlpha = (int) Mth.clamp(proximity * 4.0F + pulse * proximity * 6.0F + chargePulse * 12.0F, 0.0F, 20.0F);
        int vignetteAlpha = (int) Mth.clamp(proximity * 35.0F + chargePulse * 18.0F, 0.0F, 70.0F);
        vignetteAlpha = (int) Math.min(100, vignetteAlpha + (ClientHorrorState.worldMute * 30.0F) + overlayFade * 15.0F);

        GuiGraphics graphics = event.getGuiGraphics();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();

        int shakeX = (int) (screenShake * (minecraft.player.tickCount % 2 == 0 ? 3 : -3));
        int shakeY = (int) (screenShake * (minecraft.player.tickCount % 3 == 0 ? 2 : -2));
        graphics.pose().pushPose();
        graphics.pose().translate(shakeX, shakeY, 0.0F);

        RenderSystem.enableBlend();
        graphics.fill(0, 0, width, height, flashAlpha << 24 | 0x2b0006);
        graphics.fill(0, 0, width, 14, vignetteAlpha << 24);
        graphics.fill(0, height - 14, width, height, vignetteAlpha << 24);
        graphics.fill(0, 0, 14, height, vignetteAlpha << 24);
        graphics.fill(width - 14, 0, width, height, vignetteAlpha << 24);
        if (ClientHorrorState.huntActive) {
            int barH = (int) (8 + cinematicBars * 16);
            graphics.fill(0, 0, width, barH, 0xCC000000);
            graphics.fill(0, height - barH, width, height, 0xCC000000);
        }

        if (ClientHorrorState.anomalyFlashTicks > 0) {
            int anomalyAlpha = ClientHorrorState.anomalyFlashTicks * 6;
            graphics.fill(0, 0, width, height, anomalyAlpha << 24 | 0x110008);
        }

        renderHuntTimer(graphics, width, height);

        if (jumpscareTicks > 0) {
            renderJumpscare(graphics, width, height, jumpscareTicks, nearest != null && nearest.isChargingVisual());
        }

        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    private static void renderHuntTimer(GuiGraphics graphics, int width, int height) {
        if (!ClientHorrorState.huntActive && ClientHorrorState.huntTicks <= 0) {
            return;
        }
        int seconds = Math.max(0, ClientHorrorState.huntTicks / 20);
        String text = "HUNT: " + seconds + "s";
        int color = seconds <= 10 ? 0xFFFF3333 : 0xFFFFCCCC;
        int textWidth = Minecraft.getInstance().font.width(text);
        graphics.drawString(Minecraft.getInstance().font, text, width / 2 - textWidth / 2, height / 2 - 40, color, true);
        int barWidth = 120;
        int filled = (int) (barWidth * (ClientHorrorState.huntTicks / 600.0F));
        int cx = width / 2;
        int y = height / 2 - 28;
        graphics.fill(cx - barWidth / 2, y, cx + barWidth / 2, y + 6, 0x88000000);
        graphics.fill(cx - barWidth / 2, y, cx - barWidth / 2 + filled, y + 6, 0xAA880000);
    }


    private static void renderJumpscare(GuiGraphics graphics, int width, int height, int ticksLeft, boolean chargeHit) {
        int intensity = chargeHit ? 12 : 0;
        int alpha = Mth.clamp(30 + ticksLeft * 5 + intensity, 0, 100);
        int eyeAlpha = Mth.clamp(60 + ticksLeft * 8 + intensity, 0, 180);
        int centerX = width / 2;
        int centerY = height / 2;
        int eyeWidth = chargeHit ? 48 : 40;

        graphics.fill(0, 0, width, height, alpha << 24);
        graphics.fill(centerX - eyeWidth, centerY - 18, centerX - 12, centerY - 2, eyeAlpha << 24 | 0xff0018);
        graphics.fill(centerX + 12, centerY - 18, centerX + eyeWidth, centerY - 2, eyeAlpha << 24 | 0xff0018);
        graphics.fill(centerX - 6, centerY + 6, centerX + 6, centerY + 40, (eyeAlpha / 2) << 24 | 0x090909);
    }
}
