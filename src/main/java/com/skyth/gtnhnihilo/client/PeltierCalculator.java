package com.skyth.gtnhnihilo.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.skyth.gtnhnihilo.peltier.MTEPeltierArray;
import com.skyth.gtnhnihilo.peltier.PeltierHeat;
import com.skyth.gtnhnihilo.peltier.PeltierWorlds;

/**
 * The row under the Dimensional Peltier Array's NEI structure page: pick where each end stands, and it shows what the
 * pair makes with the parts set on the sliders above. Each slot opens a list of every world and biome, hottest first.
 * Coordinates are the recipe page's own, the same as the sliders'.
 */
public final class PeltierCalculator {

    private static final int SLOT = 18, ROW = 14, VISIBLE = 8, WIDTH = 163, HALF = 62;
    private static final int TEXT = 0xFFFFFF, GREY = 0xA0A0A0;

    /** The two ends' places (indexes into {@link PeltierWorlds#all()}). */
    private static final int[] picked = { -1, -1 };
    /** Which slot's list is open, -1 for none; and how far it is scrolled. */
    private static int open = -1, scroll;
    /** Where the row was last drawn. */
    private static int top = -1;
    private static int mouseX, mouseY;
    private static final List<String> tooltip = new ArrayList<>();

    private static final RenderItem ITEMS = new RenderItem();
    private static final net.minecraft.client.renderer.RenderBlocks BLOCKS = new net.minecraft.client.renderer.RenderBlocks();

    private PeltierCalculator() {}

    private static List<PeltierWorlds.Place> places() {
        if (picked[0] < 0) {
            picked[0] = PeltierWorlds.indexOf("Nether");
            picked[1] = PeltierWorlds.indexOf("The End");
        }
        return PeltierWorlds.all();
    }

    /** True when the page shows the Peltier Array. */
    public static boolean active(Object controller) {
        return controller instanceof MTEPeltierArray;
    }

    /** The core's slot in NEI's parts list, holding every core: shows the next one each second. */
    public static codechicken.nei.PositionedStack coreSlot;

    /** Draws the row under the lowest button, and the open list. */
    public static void draw(Object controller, List<? extends GuiButton> buttons, int mx, int my) {
        if (coreSlot != null && coreSlot.items.length > 1)
            coreSlot.setPermutationToRender((int) (System.currentTimeMillis() / 1000 % coreSlot.items.length));
        if (!active(controller)) {
            open = -1;
            top = -1;
            return;
        }
        MTEPeltierArray a = MTEPeltierArray.lastPreview != null ? MTEPeltierArray.lastPreview
            : (MTEPeltierArray) controller;
        mouseX = mx;
        mouseY = my;
        tooltip.clear();
        hideTier(buttons);
        // sits under the sliders and buttons, at the bottom of the page
        int y = 136;
        for (GuiButton b : buttons) if (b.visible) y = Math.max(y, b.yPosition + b.height);
        top = y + 2;
        List<PeltierWorlds.Place> l = places();
        FontRenderer f = Minecraft.getMinecraft().fontRenderer;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_DEPTH_TEST);

        // the result
        int hA = l.get(picked[0]).heat, hB = l.get(picked[1]).heat;
        double space = com.skyth.gtnhnihilo.peltier.PeltierSpace
            .bonus(PeltierWorlds.dimension(l.get(picked[0])), PeltierWorlds.dimension(l.get(picked[1])));
        int diff = com.skyth.gtnhnihilo.peltier.PeltierHeat.difference(hA, hB, space), cap = a.cap(),
            slices = a.slices(), eff = a.efficiency();
        boolean known = cap > 0 && slices > 0 && eff > 0 && a.ceiling() > 0;
        long raw = known ? PeltierHeat.arrayOutput(diff, cap, slices, eff) : 0;
        long eut = Math.min(raw, known ? a.ceiling() : 0);
        // the solenoid is what holds it back: say so, or a better core or coil looks like it does nothing
        boolean capped = known && raw > eut;
        int rx = 2 * HALF;
        // the total in its voltage tier's colour, and under it the amps of that tier (1 to 4), as GT shows power
        String num = known ? String.format("%,d", eut) : "?";
        String amps = "";
        String color = "";
        if (known && eut > 0) {
            int t = 0;
            while (t + 1 < gregtech.api.enums.GTValues.V.length && gregtech.api.enums.GTValues.V[t + 1] <= eut) t++;
            double a2 = (double) eut / gregtech.api.enums.GTValues.V[t];
            color = gregtech.api.enums.GTValues.TIER_COLORS[t];
            double tenths = Math.floor(a2 * 10) / 10; // round down: never more than it makes
            amps = (tenths == Math.floor(tenths) ? String.valueOf((long) tenths) : String.format("%.1f", tenths)) + "A "
                + gregtech.api.enums.GTValues.VN[t];
        }
        // "24,000 EU/t" in the top right corner, the amps under it beside the heats
        int right = WIDTH + 3;
        String unit = " EU/t";
        int numX = right - f.getStringWidth(num + unit);
        // a big total would cut the second name short: shorten it (356k), the tooltip has it in full
        int nameX = HALF + SLOT + 3, wants = Math.min(HALF - SLOT - 4, f.getStringWidth(l.get(picked[1]).name));
        if (known && numX - nameX - 3 < wants) {
            num = compact(eut);
            numX = right - f.getStringWidth(num + unit);
        }
        f.drawString(color + num, numX, top + 1, known ? 0x8A5A00 : 0x7F0000);
        f.drawString(unit, numX + f.getStringWidth(num), top + 1, 0x707070);
        if (!amps.isEmpty()) f.drawString(color + amps, right - f.getStringWidth(amps), top + 10, 0x707070);

        // the two ends: name on top, heat under it; the second name stops short of the total
        for (int i = 0; i < 2; i++) {
            int x = i * HALF;
            PeltierWorlds.Place p = l.get(picked[i]);
            slot(x, top, open == i || inside(x, top, SLOT, SLOT));
            item(p.icon(), x + 1, top + 1);
            arrow(x, top);
            int nameW = i == 0 ? HALF - SLOT - 4 : Math.min(HALF - SLOT - 4, numX - (x + SLOT + 3) - 3);
            f.drawString(f.trimStringToWidth(p.name, Math.max(0, nameW)), x + SLOT + 3, top + 1, 0x404040);
            f.drawString(heat(p.heat), x + SLOT + 3, top + 10, 0);
            if (inside(x, top, HALF - 4, SLOT)) {
                tooltip.add(p.name + EnumChatFormatting.GRAY + " (" + heat(p.heat) + EnumChatFormatting.GRAY + ")");
                tooltip
                    .add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("gtnhnihilo.peltier.calc.pick"));
            }
        }

        if (inside(rx, top, WIDTH - rx, SLOT)) {
            tooltip.add(StatCollector.translateToLocal("gtnhnihilo.peltier.calc.title"));
            tooltip.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.peltier.calc.difference")
                    + ": "
                    + EnumChatFormatting.YELLOW
                    + diff);
            if (space > 1) tooltip.add(
                EnumChatFormatting.GRAY + StatCollector
                    .translateToLocalFormatted("gtnhnihilo.peltier.calc.space", String.format("%.2f", space)));
            if (known) {
                tooltip.add(
                    EnumChatFormatting.GRAY
                        + StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.calc.slices", slices));
                tooltip.add(
                    EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                        "gtnhnihilo.peltier.calc.ceiling",
                        String.format("%,d", a.ceiling())));
                if (capped) tooltip.add(
                    EnumChatFormatting.RED + StatCollector
                        .translateToLocalFormatted("gtnhnihilo.peltier.calc.capped", String.format("%,d", raw)));
                tooltip.add(
                    EnumChatFormatting.GRAY
                        + StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.calc.core", eff));
                tooltip.add(
                    EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted(
                        "gtnhnihilo.peltier.calc.total",
                        String.format("%,d", eut),
                        String.format("%,d", eut / 2)));
            } else tooltip
                .add(EnumChatFormatting.RED + StatCollector.translateToLocal("gtnhnihilo.peltier.calc.unset_tip"));
        }

        if (open >= 0) list(f, l);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    /** The open list: above the row, over the preview, like a dropdown. */
    private static void list(FontRenderer f, List<PeltierWorlds.Place> l) {
        int rows = Math.min(VISIBLE, l.size()), h = rows * ROW + 4, y0 = top - 4 - h;
        scroll = Math.max(0, Math.min(scroll, l.size() - rows));
        GL11.glTranslatef(0, 0, 400);
        // GT tooltip look: dark purple, a lighter purple frame
        Gui.drawRect(0, y0, WIDTH, y0 + h, 0xF0100010);
        frame(0, y0, WIDTH, h, 0xFF5000FF, 0xFF28007F);
        for (int r = 0; r < rows; r++) {
            int i = scroll + r, y = y0 + 2 + r * ROW;
            PeltierWorlds.Place p = l.get(i);
            boolean hover = inside(1, y, WIDTH - 2, ROW);
            if (hover) Gui.drawRect(2, y, WIDTH - 5, y + ROW, 0x30FFFFFF);
            GL11.glPushMatrix();
            GL11.glTranslatef(4, y + 1, 0);
            GL11.glScalef(0.75f, 0.75f, 1);
            item(p.icon(), 0, 0);
            GL11.glPopMatrix();
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            f.drawStringWithShadow(
                f.trimStringToWidth(p.name, WIDTH - 60),
                19,
                y + 3,
                i == picked[open] ? 0xFFFF55 : TEXT);
            String h2 = heat(p.heat);
            f.drawStringWithShadow(h2, WIDTH - 8 - f.getStringWidth(h2), y + 3, TEXT);
            if (p.dimName == null && hover)
                tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.peltier.calc.biome"));
        }
        if (l.size() > rows) { // scroll bar
            int track = h - 4, bar = Math.max(8, track * rows / l.size());
            int by = y0 + 2 + (track - bar) * scroll / (l.size() - rows);
            Gui.drawRect(WIDTH - 4, y0 + 2, WIDTH - 2, y0 + 2 + track, 0x40FFFFFF);
            Gui.drawRect(WIDTH - 4, by, WIDTH - 2, by + bar, 0xC0A080FF);
        }
    }

    /** A click on the page: true if the row or the list took it. */
    public static boolean click(Object controller, int button) {
        if (!active(controller) || top < 0) return false;
        List<PeltierWorlds.Place> l = places();
        if (open >= 0) {
            int rows = Math.min(VISIBLE, l.size()), h = rows * ROW + 4, y0 = top - 4 - h;
            if (inside(0, y0, WIDTH, h)) {
                int r = (mouseY - y0 - 2) / ROW;
                if (r >= 0 && r < rows && button == 0) picked[open] = scroll + r;
                open = -1;
                return true;
            }
        }
        for (int i = 0; i < 2; i++) if (inside(i * HALF, top, HALF - 4, SLOT)) {
            open = open == i ? -1 : i;
            scroll = Math.max(0, picked[i] - VISIBLE / 2);
            return true;
        }
        if (open >= 0) {
            open = -1;
            return true;
        }
        return false;
    }

    /** The mouse wheel over the open list scrolls it. */
    public static boolean scroll(Object controller, int amount) {
        if (!active(controller) || open < 0) return false;
        scroll -= Integer.signum(amount);
        return true;
    }

    /** True while the mouse is over the open list (the preview shouldn't turn). */
    public static boolean covers(Object controller) {
        if (!active(controller) || open < 0) return false;
        int rows = Math.min(VISIBLE, places().size()), h = rows * ROW + 4;
        return inside(0, top - 4 - h, WIDTH, h + 4 + SLOT);
    }

    /** True while the place list is open: the sliders and buttons under it don't react. */
    public static boolean listOpen(Object controller) {
        return active(controller) && open >= 0;
    }

    public static List<String> tooltip(Object controller) {
        return active(controller) ? tooltip : java.util.Collections.emptyList();
    }

    // ---- drawing bits ----

    private static String heat(int h) {
        // °F: hot from 100, cold from freezing
        return (h >= 100 ? EnumChatFormatting.RED.toString()
            : h <= 32 ? EnumChatFormatting.DARK_AQUA.toString() : EnumChatFormatting.DARK_GRAY.toString()) + h
            + "\u00b0F";
    }

    private static boolean inside(int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** 356k, 1.2M: a total short enough to sit beside the second name. */
    static String compact(long eu) {
        if (eu < 10_000) return String.format("%,d", eu);
        if (eu < 1_000_000) return eu / 1000 + "k";
        double m = eu / 1_000_000.0;
        return (m < 10 ? String.format("%.1f", Math.floor(m * 10) / 10) : String.valueOf((long) m)) + "M";
    }

    /** A vanilla inventory slot; brighter while open or hovered. */
    private static void slot(int x, int y, boolean lit) {
        Gui.drawRect(x, y, x + SLOT, y + SLOT, 0xFF8B8B8B);
        Gui.drawRect(x, y, x + SLOT - 1, y + 1, 0xFF373737);
        Gui.drawRect(x, y, x + 1, y + SLOT - 1, 0xFF373737);
        Gui.drawRect(x + 1, y + SLOT - 1, x + SLOT, y + SLOT, 0xFFFFFFFF);
        Gui.drawRect(x + SLOT - 1, y + 1, x + SLOT, y + SLOT, 0xFFFFFFFF);
        if (lit) Gui.drawRect(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x80FFFFFF);
    }

    /**
     * The page's own Tier slider means nothing here (every part has its own slider): hide it and move the sliders
     * under it up a row. Safe to run every frame.
     */
    private static void hideTier(List<? extends GuiButton> buttons) {
        // The Array has no tiers: take the Tier slider off the page and move the wide sliders below it up a row.
        // BlockRenderer places each button from its index every frame, so the indexes are what has to change.
        String label = I18n.format("blockrenderer6343.nei.tier");
        GuiButton tier = null;
        for (GuiButton b : buttons)
            if (b instanceof blockrenderer6343.client.utils.GuiSlider sl && label.equals(sl.name)) tier = b;
        if (tier == null) return;
        int tierY = tier.yPosition;
        buttons.remove(tier);
        List<GuiButton> wide = new ArrayList<>();
        for (GuiButton b : buttons) if (b.width >= 100 && b.yPosition >= tierY) wide.add(b);
        wide.sort(Comparator.comparingInt(b -> b.yPosition));
        for (int i = 0; i < wide.size(); i++)
            if (wide.get(i) instanceof blockrenderer6343.client.utils.BRButton br) br.setIndex(i);
    }

    /** A small arrow in the slot's corner, over the icon: the slot opens a list. */
    private static void arrow(int x, int y) {
        int ax = x + SLOT - 7, ay = y + 2;
        for (int i = 0; i < 3; i++) Gui.drawRect(ax + i, ay + i, ax + 5 - i, ay + i + 1, 0xFF404040);
    }

    private static void frame(int x, int y, int w, int h, int top, int bottom) {
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + 2, top);
        Gui.drawRect(x + 1, y + h - 2, x + w - 1, y + h - 1, bottom);
        Gui.drawRect(x + 1, y + 2, x + 2, y + h - 2, top);
        Gui.drawRect(x + w - 2, y + 2, x + w - 1, y + h - 2, top);
    }

    private static void item(ItemStack s, int x, int y) {
        if (s == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glColor4f(1, 1, 1, 1);
        net.minecraft.block.Block block = net.minecraft.block.Block.getBlockFromItem(s.getItem());
        if (block != null && block != net.minecraft.init.Blocks.air) {
            // drawn as a plain block, as vanilla draws block items: the ore plugin's world icons add a tier label
            GL11.glTranslatef(x - 2, y + 3, -3);
            GL11.glScalef(10, 10, 10);
            GL11.glTranslatef(1, 0.5F, 1);
            GL11.glScalef(1, 1, -1);
            GL11.glRotatef(210, 1, 0, 0);
            GL11.glRotatef(45, 0, 1, 0);
            mc.getTextureManager()
                .bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
            BLOCKS.useInventoryTint = true;
            BLOCKS.renderBlockAsItem(block, s.getItemDamage(), 1);
        } else ITEMS.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), s, x, y);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glPopMatrix();
    }
}
