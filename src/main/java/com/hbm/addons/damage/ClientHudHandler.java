package com.hbm.addons.damage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

public class ClientHudHandler {

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        if (mc.gameSettings.showDebugInfo) return;

        long now = System.currentTimeMillis();
        if (!DamageFeed.isActive(now)) return;

        int alpha = (int) (DamageFeed.getAlpha(now) * 255);
        if (alpha <= 0) {
            DamageFeed.reset(); // сессия кончилась — чистим, чтобы новая серия шла с нуля
            return;
        }

        int cx = e.resolution.getScaledWidth() / 2;
        int cy = e.resolution.getScaledHeight() / 2;

        // Фиксированная точка справа от прицела — без разброса
        int x = cx + 14;
        int y = cy - 8;

        String sumText = DamageFeed.format(DamageFeed.total);
        String lastText = DamageFeed.format(DamageFeed.lastDamage);

        // Большая сумма — в 1.5 раза крупнее обычного текста
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(1.5f, 1.5f, 1.0f);
        mc.fontRenderer.drawStringWithShadow(sumText, 0, 0, (alpha << 24) | 0xFF5555);
        GL11.glPopMatrix();

        // Последний удар — мелким шрифтом под суммой
        mc.fontRenderer.drawStringWithShadow(lastText, x, y + 16, (alpha << 24) | 0xAAAAAA);
    }
}