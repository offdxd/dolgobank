
package ru.dazz.dolgobank.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.dazz.dolgobank.Dolgobank;

@Mod.EventBusSubscriber(modid = Dolgobank.MODID, value = Dist.CLIENT)
public class HudOverlay {
    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;

        GuiGraphics g = event.getGuiGraphics();
        int x = 8, y = 8, w = 258, h = 78;
        g.fill(x, y, x + w, y + h, 0xD91B1B1B);
        g.fill(x, y, x + w, y + 2, 0xFFD4B45E);
        g.fill(x, y + h - 2, x + w, y + h, 0xFFD4B45E);
        g.fill(x, y, x + 2, y + h, 0xFFD4B45E);
        g.fill(x + w - 2, y, x + w, y + h, 0xFFD4B45E);
        g.fill(x + 2, y + 2, x + w - 2, y + 15, 0xFF21477D);

        g.drawString(mc.font, "Долгобанк", x + 7, y + 4, 0xFFFFD35B, false);
        long day = mc.level.getDayTime() / 24000L + 1L;
        long dayTicks = Math.floorMod(mc.level.getDayTime(), 24000L);
        int hours = (int)((dayTicks / 1000L + 6L) % 24L);
        int minutes = (int)((dayTicks % 1000L) * 60L / 1000L);
        String clock = String.format("%02d:%02d", hours, minutes);
        g.drawString(mc.font, "День " + day + " · " + clock, x + 126, y + 4, 0xFFFFFFFF, false);

        long balance = Dolgobank.balance(mc.player);
        long debt = Dolgobank.debt(mc.player);
        g.drawString(mc.font, "Баланс:", x + 7, y + 20, 0xFFE6E6E6, false);
        g.drawString(mc.font, format(balance), x + 151, y + 20, 0xFF38D65C, false);
        g.drawString(mc.font, "Долг:", x + 7, y + 34, 0xFFE6E6E6, false);
        g.drawString(mc.font, format(debt), x + 151, y + 34, 0xFFFF5555, false);
        g.drawString(mc.font, "Платёж сегодня:", x + 7, y + 48, 0xFFE6E6E6, false);
        g.drawString(mc.font, debt > 0 ? "Не оплачен" : "—", x + 151, y + 48,
                debt > 0 ? 0xFFFF5555 : 0xFFBDBDBD, false);
        g.drawString(mc.font, "☎ Телефон", x + 7, y + 62, 0xFF83C9F5, false);
    }

    private static String format(long value) {
        return String.format("%,d ₽", value).replace(',', ' ');
    }
}
