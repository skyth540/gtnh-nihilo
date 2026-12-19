package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizons.modularui.common.widget.ProgressBar;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.SluiceTier;

import gregtech.api.enums.GTValues;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.recipe.RecipeMapFrontend;
import gregtech.api.recipe.maps.ScrollableOutputFrontend;
import gregtech.nei.RecipeDisplayInfo;

/**
 * GT recipe maps used only for NEI pages: GT's NEI plugin turns every recipe map into a handler, so our Stone Age
 * blocks get native GT-style pages (chances, fluids, catalysts) with no NEI code of our own. The blocks themselves
 * read the registries in this package; these maps are filled from the same data in postInit so they never disagree.
 */
public final class SkyRecipeMaps {

    private SkyRecipeMaps() {}

    /** Our machines' pages: GT's own layout without the GT logo. */
    @ParametersAreNonnullByDefault
    public static class NoLogoFrontend extends RecipeMapFrontend {

        public NoLogoFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        public void addGregTechLogo(com.gtnewhorizons.modularui.api.screen.ModularWindow.Builder builder,
            com.gtnewhorizons.modularui.api.math.Pos2d pos) {}

        /** The page's side notes ({@link #notes}) go on the tooltip of every item and fluid on it. */
        @Override
        public java.util.List<String> handleNEIItemTooltip(ItemStack stack, java.util.List<String> tooltip,
            gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe recipe) {
            tooltip = super.handleNEIItemTooltip(stack, tooltip, recipe);
            String[] n = recipe == null ? null : NOTES.get(recipe.mRecipe);
            if (n != null) for (String line : n) tooltip.add(net.minecraft.util.EnumChatFormatting.GRAY + line);
            return tooltip;
        }
    }

    /**
     * Side notes of NEI pages, shown on the tooltips of the page's items instead of under the slots: a page only has
     * room for 4 lines on small screens ({@link NeiLayoutSelfTest}).
     */
    public static final java.util.Map<gregtech.api.util.GTRecipe, String[]> NOTES = new java.util.IdentityHashMap<>();

    /** Adds side notes to the recipes just added. */
    public static void notes(java.util.Collection<gregtech.api.util.GTRecipe> added, String... lines) {
        String[] wrapped = nei(
            java.util.Arrays.stream(lines)
                .filter(l -> l != null && !l.isEmpty())
                .toArray(String[]::new));
        for (gregtech.api.util.GTRecipe r : added) NOTES.put(r, wrapped);
    }

    /** Primitive blocks: no EU line, no GT logo. */
    @ParametersAreNonnullByDefault
    public static class PrimitiveFrontend extends NoLogoFrontend {

        public PrimitiveFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        protected void drawEnergyInfo(RecipeDisplayInfo recipeInfo) {}
    }

    /** Hand work (pebbling, hand sieve): no EU or time line, just the description. */
    @ParametersAreNonnullByDefault
    public static class HandFrontend extends PrimitiveFrontend {

        public HandFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        protected void drawDurationInfo(RecipeDisplayInfo recipeInfo) {}
    }

    /** Crucible Heat: heat source, arrow, lava in one row, like a GT single-block machine. */
    public static class HeatFrontend extends HandFrontend {

        public HeatFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getItemInputPositions(int count) {
            return java.util.Collections.singletonList(new com.gtnewhorizons.modularui.api.math.Pos2d(52, 24));
        }

        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getFluidOutputPositions(int count) {
            return java.util.Collections.singletonList(new com.gtnewhorizons.modularui.api.math.Pos2d(106, 24));
        }
    }

    /**
     * Biome Shrine ritual, seen from above: a 5x5 grid with the Token of Travel in the middle, the 8 catalysts around
     * it
     * (they float around the token on the shrine) and the 5x5 ring of the biome's two blocks on the outside, half of
     * each. The shrine block is drawn large beside it. The recipe holds token, catalysts, block, block; NEI shows the
     * 25 stacks of {@link #ritual}. (The Biome Changer, without Thaumcraft, shows only its catalyst.)
     */
    public static class ShrineFrontend extends HandFrontend {

        /** Top-left of the grid's first slot; NEI item positions are one in from the slot's corner. */
        private static final int GRID_X = 12, GRID_Y = 3, SHRINE_X = 118, SHRINE_Y = 22;
        public static final int SLOTS = 25;

        public ShrineFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        /** Grid cells in stack order: middle, the 8 around it, then the outer ring clockwise from the top left. */
        private static final int[][] CELLS = cells();

        private static int[][] cells() {
            java.util.List<int[]> l = new java.util.ArrayList<>();
            l.add(new int[] { 2, 2 });
            int[][] inner = { { 1, 1 }, { 2, 1 }, { 3, 1 }, { 3, 2 }, { 3, 3 }, { 2, 3 }, { 1, 3 }, { 1, 2 } };
            java.util.Collections.addAll(l, inner);
            for (int x = 0; x < 4; x++) l.add(new int[] { x, 0 });
            for (int y = 0; y < 4; y++) l.add(new int[] { 4, y });
            for (int x = 4; x > 0; x--) l.add(new int[] { x, 4 });
            for (int y = 4; y > 0; y--) l.add(new int[] { 0, y });
            return l.toArray(new int[0][]);
        }

        /**
         * The 25 stacks NEI shows for a ritual (token, catalyst, block A, block B): one catalyst a cell, A and B in
         * turn.
         */
        public static ItemStack[] ritual(gregtech.api.util.GTRecipe r) {
            if (r.mInputs == null || r.mInputs.length < 4) return r.mInputs;
            ItemStack[] out = new ItemStack[SLOTS];
            out[0] = r.mInputs[0];
            for (int i = 1; i <= 8; i++) {
                out[i] = r.mInputs[1].copy();
                out[i].stackSize = 1;
            }
            for (int i = 9; i < SLOTS; i++) {
                out[i] = r.mInputs[(i - 9) % 2 == 0 ? 2 : 3].copy();
                out[i].stackSize = 1;
            }
            return out;
        }

        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getItemInputPositions(int count) {
            java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> l = new java.util.ArrayList<>();
            if (count < 4) { // Biome Changer: the catalyst alone, in the middle of where the grid would be
                l.add(new com.gtnewhorizons.modularui.api.math.Pos2d(GRID_X + 1 + 36, GRID_Y + 1 + 36));
                return l;
            }
            for (int i = 0; i < Math.min(count, CELLS.length); i++) l.add(
                new com.gtnewhorizons.modularui.api.math.Pos2d(
                    GRID_X + 1 + 18 * CELLS[i][0],
                    GRID_Y + 1 + 18 * CELLS[i][1]));
            return l;
        }

        @Override
        public void drawNEIOverlays(gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe r) {
            super.drawNEIOverlays(r);
            if (r.mRecipe.mInputs.length < 4 || com.skyth.gtnhnihilo.living.SkyLiving.shrine == null) return;
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            ItemStack shrine = new ItemStack(com.skyth.gtnhnihilo.living.SkyLiving.shrine);
            org.lwjgl.opengl.GL11.glPushMatrix();
            org.lwjgl.opengl.GL11.glTranslatef(SHRINE_X, SHRINE_Y, 0);
            org.lwjgl.opengl.GL11.glScalef(3f, 3f, 1f);
            net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
            org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            new net.minecraft.client.renderer.entity.RenderItem()
                .renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), shrine, 0, 0);
            net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
            org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            org.lwjgl.opengl.GL11.glPopMatrix();
            // the name under it, centred; one word a line when it would run past the page's edge (x 166)
            String name = shrine.getDisplayName();
            int centre = SHRINE_X + 24, y = SHRINE_Y + 54;
            String[] lines = mc.fontRenderer.getStringWidth(name) / 2 > 166 - centre ? name.split(" ")
                : new String[] { name };
            for (String line : lines) {
                mc.fontRenderer.drawString(line, centre - mc.fontRenderer.getStringWidth(line) / 2, y, 0x404040);
                y += 10;
            }
        }
    }

    /** Long sieve pools: scrolling output grid, same layout as GT's Void Miner page. */
    @ParametersAreNonnullByDefault
    public static class SieveFrontend extends ScrollableOutputFrontend {

        /** Visible output rows: 5 leaves room under them for the one-line description (6 pushed it off the page). */
        public static final int ROWS = 5;

        private final int rows;

        public SieveFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            this(ui, nei, ROWS);
        }

        protected SieveFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei, int rows) {
            super(ui, nei, rows, 0);
            this.rows = rows;
        }

        @Override
        public void addGregTechLogo(com.gtnewhorizons.modularui.api.screen.ModularWindow.Builder builder,
            com.gtnewhorizons.modularui.api.math.Pos2d pos) {}

        /** Block and mesh side by side above the arrow (GT's version only has room for one). */
        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getItemInputPositions(int count) {
            java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> l = new java.util.ArrayList<>();
            int x = count >= 2 ? 58 : 76;
            for (int i = 0; i < count; i++) l.add(new com.gtnewhorizons.modularui.api.math.Pos2d(x + 18 * i, 8));
            return l;
        }

        /** The washing fluid, right of the inputs. */
        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getFluidInputPositions(int count) {
            java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> l = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) l.add(new com.gtnewhorizons.modularui.api.math.Pos2d(112 + 18 * i, 8));
            return l;
        }

        /** Slot backgrounds for the visible rows only; the rest of a long pool scrolls. */
        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getItemOutputPositions(int count) {
            return super.getItemOutputPositions(Math.min(count, rows * ITEM_COLUMNS));
        }

        @Override
        protected void drawEnergyInfo(RecipeDisplayInfo recipeInfo) {}

        @Override
        protected void drawDurationInfo(RecipeDisplayInfo recipeInfo) {}

        /**
         * Nothing under the grid: at large GUI scales NEI cuts the page off there. The note ("Bronze Sluice+", where a
         * pool works) goes on the tooltip of the inputs instead.
         */
        @Override
        public void drawDescription(RecipeDisplayInfo recipeInfo) {}

        @Override
        public java.util.List<String> handleNEIItemTooltip(ItemStack stack, java.util.List<String> tooltip,
            gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe recipe) {
            tooltip = super.handleNEIItemTooltip(stack, tooltip, recipe);
            String[] desc = recipe == null || recipe.mRecipe == null ? null : recipe.mRecipe.getNeiDesc();
            if (desc == null || stack == null || recipe.mRecipe.mInputs == null) return tooltip;
            for (ItemStack in : recipe.mRecipe.mInputs)
                if (in != null && in.getItem() == stack.getItem() && in.getItemDamage() == stack.getItemDamage()) {
                    for (String line : desc) tooltip.add(net.minecraft.util.EnumChatFormatting.YELLOW + line);
                    String[] n = NOTES.get(recipe.mRecipe);
                    if (n != null) for (String line : n) tooltip.add(net.minecraft.util.EnumChatFormatting.GRAY + line);
                    break;
                }
            return tooltip;
        }
    }

    /**
     * The "Required dimension:" line with the world's icon after it, centred on the page. NEI coordinates: GT draws a
     * slot given at (x, y) with its item at (x - 4, y - 10) (its window offset is -5, -11, plus the slot border), and
     * overlays straight at NEI coordinates, so the label is placed from the item's position.
     */
    public static final class DimensionRow {

        private DimensionRow() {}

        /** Centre of GT's 170-wide background in NEI coordinates. */
        private static final int CENTRE = 80, GAP = 4;

        static String label() {
            return StatCollector.translateToLocal("gtnhnihilo.nei.required_dimension")
                .trim();
        }

        static int labelWidth() {
            try {
                return net.minecraft.client.Minecraft.getMinecraft().fontRenderer.getStringWidth(label());
            } catch (Throwable t) {
                return 100;
            }
        }

        /** NEI x of the world's item. */
        public static int itemX() {
            int w = labelWidth();
            return CENTRE - (w + GAP + 16) / 2 + w + GAP;
        }

        /** GT slot position that puts the item at {@link #itemX()}, NEI y {@code itemY}. */
        public static com.gtnewhorizons.modularui.api.math.Pos2d slot(int itemY) {
            return new com.gtnewhorizons.modularui.api.math.Pos2d(itemX() + 4, itemY + 10);
        }

        /** The label, level with an item drawn at NEI y {@code itemY}. */
        public static void draw(int itemY) {
            net.minecraft.client.Minecraft.getMinecraft().fontRenderer
                .drawString(label(), itemX() - GAP - labelWidth(), itemY + 4, 0x404040);
        }
    }

    /**
     * Steam Stone Generator: inputs on the left, fluids under them, the output on the right, and for a stone that only
     * forms in one dimension the "Required dimension" line under them, like the Reclamation Bone Meal pages.
     */
    @ParametersAreNonnullByDefault
    public static class StoneFrontend extends NoLogoFrontend {

        /** NEI y of the world's icon: under the fluids, inside GT's 82-high background. */
        private static final int DIM_ITEM_Y = 44;

        public StoneFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getItemInputPositions(int count) {
            java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> l = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) l.add(new com.gtnewhorizons.modularui.api.math.Pos2d(40 + 18 * i, 8));
            return l;
        }

        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getFluidInputPositions(int count) {
            java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> l = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) l.add(new com.gtnewhorizons.modularui.api.math.Pos2d(40 + 18 * i, 26));
            return l;
        }

        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getItemOutputPositions(int count) {
            java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> l = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) l.add(new com.gtnewhorizons.modularui.api.math.Pos2d(112 + 18 * i, 17));
            return l;
        }

        private static ItemStack world(gregtech.api.util.GTRecipe r) {
            String where = r.getMetadata(com.skyth.gtnhnihilo.steam.SkySteam.WHERE);
            if (StoneGenTable.NETHER.equals(where)) return dimension("Ne");
            if (StoneGenTable.END.equals(where)) return dimension("ED");
            return null;
        }

        @Override
        public void prepareRecipe(gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe r) {
            super.prepareRecipe(r);
            // kept fluids: NEI's own "NC" mark, plus how much the hatches must hold where the amount usually goes
            for (codechicken.nei.PositionedStack ps : r.mInputs)
                if (ps instanceof gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack f && f.isFluid()
                    && f.isNotConsumed()) {
                        java.util.List<codechicken.nei.recipe.Badge> badges = new java.util.ArrayList<>();
                        badges.add(codechicken.nei.recipe.Badge.notConsumed());
                        badges.add(
                            new codechicken.nei.recipe.Badge(
                                com.skyth.gtnhnihilo.steam.SkySteam.KEPT_FLUID + "L",
                                "The input hatches must hold this much. None of it is used up.")
                                    .setAlignment(codechicken.nei.NEIClientUtils.Alignment.BottomLeft));
                        f.customBadge = badges;
                    }
            ItemStack w = world(r.mRecipe);
            if (w != null) r.mInputs.add(
                new gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack(
                    r,
                    w,
                    false,
                    DimensionRow.itemX(),
                    DIM_ITEM_Y));
        }

        @Override
        public void drawNEIOverlays(gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe r) {
            super.drawNEIOverlays(r);
            if (world(r.mRecipe) != null) DimensionRow.draw(DIM_ITEM_Y);
        }
    }

    /**
     * In-World Quenching: the two fluids, the arrow and the stone in one row, and for a stone of one dimension the
     * "Required dimension" line under them, like the other pages.
     */
    @ParametersAreNonnullByDefault
    public static class InWorldFrontend extends HandFrontend {

        private static final int DIM_ITEM_Y = 44;

        public InWorldFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getFluidInputPositions(int count) {
            java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> l = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++)
                l.add(new com.gtnewhorizons.modularui.api.math.Pos2d(52 - 18 * (count - 1 - i), 24));
            return l;
        }

        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getItemOutputPositions(int count) {
            return java.util.Collections.singletonList(new com.gtnewhorizons.modularui.api.math.Pos2d(106, 24));
        }

        /** True when the stone forms in one dimension only, shown by its icon instead of in words. */
        static boolean oneWorld(StoneGenTable.Row r) {
            return StoneGenTable.NETHER.equals(r.where) || StoneGenTable.END.equals(r.where) || r.body() != null;
        }

        static ItemStack world(gregtech.api.util.GTRecipe r) {
            String where = r.getMetadata(com.skyth.gtnhnihilo.steam.SkySteam.WHERE);
            if (where == null) return null;
            if (StoneGenTable.NETHER.equals(where)) return dimension("Ne");
            if (StoneGenTable.END.equals(where)) return dimension("ED");
            com.skyth.gtnhnihilo.world.PlanetStones.Body b = com.skyth.gtnhnihilo.world.PlanetStones.byName(where);
            return b == null ? null : com.skyth.gtnhnihilo.voidmine.VoidTables.display(b.dimName);
        }

        @Override
        public void prepareRecipe(gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe r) {
            super.prepareRecipe(r);
            ItemStack w = world(r.mRecipe);
            if (w != null) r.mInputs.add(
                new gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack(
                    r,
                    w,
                    false,
                    DimensionRow.itemX(),
                    DIM_ITEM_Y));
        }

        @Override
        public void drawNEIOverlays(gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe r) {
            super.drawNEIOverlays(r);
            if (world(r.mRecipe) != null) DimensionRow.draw(DIM_ITEM_Y);
        }
    }

    /**
     * Reclamation Bone Meal pages: bone meal, soils and world centred on top, no GT logo; the soil slot cycles through
     * every soil of the page (NEI lists them in its tooltip).
     */
    @ParametersAreNonnullByDefault
    public static class ReclamationFrontend extends SieveFrontend {

        /** Output rows: one fewer than the sluice's, for the "Required dimension" line under them. */
        public static final int ROWS = SieveFrontend.ROWS - 1;
        /** Output grid origin (GT's scrolling grid) and where the dimension line goes. */
        private static final int GRID_X = 13, GRID_Y = 44, DIM_Y = GRID_Y + ROWS * 18 + 6;

        public ReclamationFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei, ROWS);
        }

        /** Bone meal and soils centred on top; the world (the third input) on the bottom line. */
        @Override
        public java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> getItemInputPositions(int count) {
            java.util.List<com.gtnewhorizons.modularui.api.math.Pos2d> l = new java.util.ArrayList<>();
            int top = Math.min(count, 2);
            for (int i = 0; i < top; i++)
                l.add(new com.gtnewhorizons.modularui.api.math.Pos2d(85 - 9 * top + 18 * i, 8));
            for (int i = top; i < count; i++) l.add(DimensionRow.slot(DIM_Y - 10));
            return l;
        }

        @Override
        public void drawNEIOverlays(gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe r) {
            super.drawNEIOverlays(r);
            if (r.mRecipe.mInputs.length >= 3) DimensionRow.draw(DIM_Y - 10);
        }

        @Override
        public void prepareRecipe(gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe r) {
            super.prepareRecipe(r);
            List<ItemStack> soils = SOILS.get(r.mRecipe);
            if (soils == null || soils.size() < 2) return;
            for (int i = 0; i < r.mInputs.size(); i++) {
                codechicken.nei.PositionedStack ps = r.mInputs.get(i);
                if (ps.item == null || !ItemStack.areItemStacksEqual(ps.item, soils.get(0))) continue;
                r.mInputs.set(
                    i,
                    new gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack(r, soils, true, ps.relx, ps.rely));
                break;
            }
        }
    }

    public static final RecipeMap<RecipeMapBackend> PEBBLING = RecipeMapBuilder.of("gtnhnihilo.recipe.pebbling")
        .maxIO(1, 4, 0, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW, ProgressBar.Direction.RIGHT)
        .frontend(HandFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(Items.flint)))
        .build();

    /**
     * NEI order of the Sluice and Barrel pages: the order they were added in. GT sorts by EU/t, then duration; all of
     * these are 0 EU/t, so the finest meshes (shortest times) came first. Declared above the maps that read it.
     */
    private static final java.util.Map<gregtech.api.util.GTRecipe, Integer> NEI_ORDER = new java.util.IdentityHashMap<>();

    private static final java.util.Comparator<gregtech.api.util.GTRecipe> BY_ORDER = java.util.Comparator
        .comparingInt(r -> NEI_ORDER.getOrDefault(r, Integer.MAX_VALUE));

    /** Records the NEI order of the recipes just added; returns them. */
    private static java.util.Collection<gregtech.api.util.GTRecipe> ordered(
        java.util.Collection<gregtech.api.util.GTRecipe> added) {
        for (gregtech.api.util.GTRecipe r : added) NEI_ORDER.putIfAbsent(r, NEI_ORDER.size());
        return added;
    }

    public static final RecipeMap<RecipeMapBackend> SLUICE = RecipeMapBuilder.of("gtnhnihilo.recipe.sluice")
        .maxIO(2, 128, 1, 0)
        .minInputs(1, 0)
        .frontend(SieveFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(SkyContent.sluice)))
        .neiRecipeComparator(BY_ORDER)
        .build();

    /**
     * Reclamation Bone Meal: one page per world (and per soil pool), the bone meal, the blocks to use it on (one slot
     * cycling through them, {@link #SOILS}) and the world (the GT ore plugin's dimension icon) as inputs.
     */
    public static final RecipeMap<RecipeMapBackend> RECLAMATION = RecipeMapBuilder.of("gtnhnihilo.recipe.reclamation")
        .maxIO(3, 256, 0, 0)
        .dontUseProgressBar()
        .frontend(ReclamationFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(SkyContent.reclamationBoneMeal)))
        .build();

    /** The GT ore plugin's icon of a world ("Ow", "Ne", "TF"...), or null without it. */
    public static ItemStack dimension(String abbr) {
        return Stacks.resolve("gtneioreplugin:blockDimensionDisplay_" + abbr, 1);
    }

    public static final RecipeMap<RecipeMapBackend> BARREL = RecipeMapBuilder.of("gtnhnihilo.recipe.barrel")
        .maxIO(1, 1, 2, 1)
        .minInputs(0, 0)
        .progressBar(GTUITextures.PROGRESSBAR_MIXER, ProgressBar.Direction.CIRCULAR_CW)
        .frontend(PrimitiveFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(SkyContent.barrel)))
        .neiRecipeComparator(BY_ORDER)
        .build();

    /** In-world stone generators: flowing hot fluid meeting the place's signature fluid. */
    public static final RecipeMap<RecipeMapBackend> STONE_GEN = RecipeMapBuilder.of("gtnhnihilo.recipe.stonegen")
        .maxIO(0, 1, 2, 0)
        .minInputs(0, 1)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW, ProgressBar.Direction.RIGHT)
        .frontend(InWorldFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(worldIcon()))
        .build();

    /** Biomes O' Plenty's globe (its creative tab icon), or a grass block without it. */
    private static ItemStack worldIcon() {
        net.minecraft.item.Item earth = cpw.mods.fml.common.registry.GameRegistry.findItem("BiomesOPlenty", "food");
        return earth != null ? new ItemStack(earth, 1, 7) : new ItemStack(net.minecraft.init.Blocks.grass);
    }

    public static final RecipeMap<RecipeMapBackend> CRUCIBLE = RecipeMapBuilder.of("gtnhnihilo.recipe.crucible")
        .maxIO(1, 0, 0, 1)
        .minInputs(1, 0)
        .progressBar(GTUITextures.PROGRESSBAR_EXTRACT, ProgressBar.Direction.RIGHT)
        .frontend(PrimitiveFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(SkyContent.crucible, 1, 0)))
        .build();

    /** Fired Crucible: stone into lava over a torch or fire (the Wooden Crucible's page is {@link #CRUCIBLE}). */
    public static final RecipeMap<RecipeMapBackend> CRUCIBLE_FIRED = RecipeMapBuilder
        .of("gtnhnihilo.recipe.crucible_fired")
        .maxIO(1, 0, 0, 1)
        .minInputs(1, 0)
        .progressBar(GTUITextures.PROGRESSBAR_EXTRACT, ProgressBar.Direction.RIGHT)
        .frontend(PrimitiveFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(SkyContent.crucible, 1, 1)))
        .build();

    /** What goes under a Fired Crucible, and how fast each melts stone into lava. */
    public static final RecipeMap<RecipeMapBackend> CRUCIBLE_HEAT = RecipeMapBuilder
        .of("gtnhnihilo.recipe.crucible_heat")
        .maxIO(1, 0, 0, 1)
        .minInputs(1, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW, ProgressBar.Direction.RIGHT)
        .progressBarPos(78, 24)
        .frontend(HeatFrontend::new)
        .neiHandlerInfo(
            b -> b.setDisplayStack(
                net.minecraft.item.Item.getItemFromBlock(Blocks.fire) != null ? new ItemStack(Blocks.fire)
                    : new ItemStack(Items.flint_and_steel)))
        .build();

    public static final RecipeMap<RecipeMapBackend> IN_WATER = RecipeMapBuilder.of("gtnhnihilo.recipe.inwater")
        .maxIO(5, 1, 1, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW, ProgressBar.Direction.RIGHT)
        .frontend(HandFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(Items.water_bucket)))
        .build();

    /** Fills the NEI maps from the registries. Call after the registries' init(). */
    public static void populate() {
        addPool(PEBBLING, PebblingHandler.GRASS, "Sneak + right-click grass with an empty hand");
        addPool(PEBBLING, PebblingHandler.DIRT, "Sneak + right-click dirt with an empty hand");

        if (!InWaterCrafting.RECLAMATION.isEmpty()) {
            ItemStack[] ins = new ItemStack[InWaterCrafting.RECLAMATION.size()];
            for (int i = 0; i < ins.length; i++) ins[i] = InWaterCrafting.RECLAMATION.get(i).display.copy();
            GTValues.RA.stdBuilder()
                .itemInputs(ins)
                .itemOutputs(new ItemStack(SkyContent.reclamationBoneMeal))
                .fluidInputs(
                    new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 1000))
                .duration(20)
                .eut(0)
                .setNEIDesc("Drop one of each into water")
                .fake()
                .ignoreCollision()
                .addTo(IN_WATER);
        }

        for (DropTable t : SieveRegistry.all()) if (!SieveRegistry.filledLate(t)) addSluice(t); // the rest:
                                                                                                // loadComplete

        DropTable reclamation = new DropTable("reclamation", new ItemStack(SkyContent.reclamationBoneMeal));
        for (ReclamationPool.Entry e : ReclamationPool.entries()) reclamation.add(e.stack, ReclamationPool.chance(e));
        List<ItemStack> grass = soils(Blocks.grass, Blocks.mycelium);
        reclamation(reclamation, grass, dimension("Ow"), "Use on one of the soils: 1-2 plants.");
        DropTable twilight = new DropTable("reclamation_twilight", new ItemStack(SkyContent.reclamationBoneMeal));
        for (ReclamationPool.Entry e : ReclamationPool.twilightEntries())
            twilight.add(e.stack, ReclamationPool.chance(e));
        reclamation(twilight, grass, dimension("TF"), "Use on one of the soils: 1-2 plants.");
        if (!ReclamationPool.netherEntries()
            .isEmpty()) {
            DropTable nether = new DropTable("reclamation_nether", new ItemStack(SkyContent.reclamationBoneMeal));
            for (ReclamationPool.Entry e : ReclamationPool.netherEntries())
                nether.add(e.stack, ReclamationPool.chance(e));
            reclamation(
                nether,
                soils(Blocks.netherrack, Blocks.soul_sand),
                dimension("Ne"),
                "Use on one of the soils: 1-2 plants.");
        }
        for (ReclamationPool.SoilPool sp : ReclamationPool.soilPools()) {
            DropTable t = new DropTable("reclamation_" + sp.key, new ItemStack(SkyContent.reclamationBoneMeal));
            for (ReclamationPool.Entry e : sp.entries) t.add(e.stack, ReclamationPool.chance(e));
            List<ItemStack> l = new ArrayList<>();
            for (net.minecraft.block.Block bl : sp.soils) l.add(new ItemStack(bl));
            reclamation(t, l, dimension("Ow"), "Use on one of the soils: a plant on it.");
        }
        // the End before the far planets (all Reclamation pages tie in GT's sort, so they keep this order)
        if (com.skyth.gtnhnihilo.Config.stoneGeneration) addEndReclamation();
        for (ReclamationPool.PlanetPool p : ReclamationPool.planetPools()) {
            if (p.entries()
                .isEmpty()) continue;
            DropTable t = new DropTable("reclamation_" + p.key, new ItemStack(SkyContent.reclamationBoneMeal));
            for (ReclamationPool.Entry e : p.entries()) t.add(e.stack, ReclamationPool.chance(e));
            reclamation(
                t,
                soils(p.ground, Blocks.grass, Blocks.dirt),
                dimension(p.dim),
                "Use on one of the soils: the saplings",
                "of its own trees.");
        }

        // Barrel pages in NEI order: the first-day Wooden Barrel uses (rain, shown so players find it, then compost),
        // then the mixes, then stone generation
        ordered(
            GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(SkyContent.barrel))
                .fluidOutputs(new FluidStack(FluidRegistry.WATER, 1000))
                .duration(1000)
                .eut(0)
                .setNEIDesc("Rain fills a Wooden Barrel", "that can see the sky.")
                .fake()
                .addTo(BARREL));
        ItemStack[] compostExamples = { new ItemStack(Blocks.leaves, 8), new ItemStack(Blocks.sapling, 8),
            new ItemStack(Items.wheat_seeds, 13), new ItemStack(Items.apple, 10),
            new ItemStack(Items.rotten_flesh, 13) };
        ItemStack meat = Stacks.resolve("miscutils:item.BasicMetaFood@0", 12);
        if (meat != null) {
            compostExamples = java.util.Arrays.copyOf(compostExamples, compostExamples.length + 1);
            compostExamples[compostExamples.length - 1] = meat;
        }
        for (ItemStack ex : compostExamples) {
            ordered(
                GTValues.RA.stdBuilder()
                    .itemInputs(ex)
                    .itemOutputs(new ItemStack(Blocks.dirt))
                    .duration(BarrelRegistry.COMPOST_TICKS * (BarrelRegistry.compostSlow(ex) ? 2 : 1))
                    .eut(0)
                    .setNEIDesc("Compost: any leaves, saplings,", "seeds, crops or food.", "Wooden Barrel only")
                    .fake()
                    .ignoreCollision()
                    .addTo(BARREL));
        }
        for (BarrelRegistry.Mix m : BarrelRegistry.mixes()) {
            ordered(
                GTValues.RA.stdBuilder()
                    .itemInputs(m.input)
                    .fluidInputs(new FluidStack(m.fluid, m.amount))
                    .itemOutputs(m.output)
                    .duration(m.ticks)
                    .eut(0)
                    .setNEIDesc(m.stoneOnly ? "Stone Barrel only" : "Wooden or Stone Barrel")
                    .fake()
                    .addTo(BARREL));
        }
        if (com.skyth.gtnhnihilo.Config.stoneGeneration) addStoneGen();

        for (CrucibleRegistry.Melt m : CrucibleRegistry.all()) {
            if (m.fired) GTValues.RA.stdBuilder()
                .itemInputs(m.input)
                .fluidOutputs(new FluidStack(m.fluid, m.amount))
                .duration(m.amount * CrucibleRegistry.FIRE_TICKS / 1000) // time shown: over fire
                .eut(0)
                .setNEIDesc(nei("Needs fire or a torch below.", "Time is with fire. A torch is 6x slower."))
                .fake()
                .addTo(CRUCIBLE_FIRED);
            else GTValues.RA.stdBuilder()
                .itemInputs(m.input)
                .fluidOutputs(new FluidStack(m.fluid, m.amount))
                .duration(m.amount / 2)
                .eut(0)
                .setNEIDesc(nei("No heat needed."))
                .fake()
                .addTo(CRUCIBLE);
        }
        addCrucibleHeat();
    }

    /** The heat sources {@link CrucibleRegistry#heat} knows: how fast each melts and how much before it's used up. */
    private static void addCrucibleHeat() {
        addHeat(
            new ItemStack(Blocks.torch),
            CrucibleRegistry.TORCH_TICKS,
            "Torch under a Fired Crucible: a bucket in 6 minutes.",
            "Burns out after " + CrucibleRegistry.TORCH_BUDGET / 1000 + " buckets.");
        addHeat(
            net.minecraft.item.Item.getItemFromBlock(Blocks.fire) != null ? new ItemStack(Blocks.fire)
                : new ItemStack(Items.flint_and_steel),
            CrucibleRegistry.FIRE_TICKS,
            "Fire under a Fired Crucible (lit netherrack): a bucket a minute, then it goes out.");
    }

    private static void addHeat(ItemStack icon, int ticksPerBucket, String... desc) {
        GTValues.RA.stdBuilder()
            .itemInputs(icon)
            .fluidOutputs(new FluidStack(FluidRegistry.LAVA, 1000))
            .duration(ticksPerBucket)
            .eut(0)
            .setNEIDesc(nei(desc))
            .fake()
            .ignoreCollision()
            .addTo(CRUCIBLE_HEAT);
    }

    /** Widest NEI description line (font pixels) that stays inside the recipe panel, clear of NEI's side buttons. */
    public static final int NEI_WIDTH = 146;

    /** Width of a text in Minecraft's default font (pixels, the 1-pixel gap included), worked out without a client. */
    public static int textWidth(String s) {
        int w = 0;
        for (char ch : s.toCharArray()) w += switch (ch) {
            case 'i', '!', ',', '.', ':', ';', '|' -> 2;
            case 'l', '\'', '`' -> 3;
            case 't', 'I', ' ', '[', ']' -> 4;
            case 'f', 'k', '(', ')', '*', '<', '>', '{', '}', '"' -> 5;
            case '@', '~' -> 7;
            default -> 6;
        };
        return w;
    }

    /** "a" or "an" before this word. */
    public static String article(String word) {
        return !word.isEmpty() && "AEIOUaeiou".indexOf(word.charAt(0)) >= 0 ? "an" : "a";
    }

    /** Word-wraps the text to NEI's recipe panel; each argument starts a new line. */
    public static String[] nei(String... paragraphs) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String p : paragraphs) {
            StringBuilder line = new StringBuilder();
            for (String w : p.split(" ")) {
                if (line.length() > 0 && textWidth(line + " " + w) > NEI_WIDTH) {
                    out.add(line.toString());
                    line.setLength(0);
                }
                if (line.length() > 0) line.append(' ');
                line.append(w);
            }
            out.add(line.toString());
        }
        return out.toArray(new String[0]);
    }

    /**
     * Stone generation by dimension, from {@link StoneGenTable}: the in-world generator page and the
     * Stone Barrel page of every row. (The Reclamation Bone Meal's End page: {@link #addEndReclamation}.)
     */
    private static void addStoneGen() {
        for (StoneGenTable.Row r : StoneGenTable.rows()) {
            ItemStack out = r.output();
            java.util.List<net.minecraftforge.fluids.Fluid> cats = r.catalystFluids();
            net.minecraftforge.fluids.Fluid hot = r.hotFluid();
            if (out == null || cats.isEmpty() || hot == null || !r.formsInWorld() && !r.inBarrel()) continue;
            String catName = cats.get(0)
                .getLocalizedName(new FluidStack(cats.get(0), 1000));
            String hotName = hot.getLocalizedName(new FluidStack(hot, 1000));
            if (r.formsInWorld()) notes(
                GTValues.RA.stdBuilder()
                    .fluidInputs(new FluidStack(cats.get(0), 1000), new FluidStack(hot, 1000))
                    .itemOutputs(out)
                    .duration(20)
                    .eut(0)
                    .metadata(com.skyth.gtnhnihilo.steam.SkySteam.WHERE, r.where)
                    .setNEIDesc(
                        nei(
                            (InWorldFrontend.oneWorld(r) ? "Flowing " : capital(r.place()) + ": flowing ") + hotName
                                + " touching "
                                + article(catName)
                                + " "
                                + catName
                                + (r.cheap() ? " block." : " source block.")))
                    .fake()
                    .ignoreCollision()
                    .addTo(STONE_GEN),
                r.cheap() ? "The source block stays." : "A bucket makes ~" + r.perBucket + ".",
                r.sourceText() + ".");
            if (r.inBarrel()) for (net.minecraftforge.fluids.Fluid c : cats) notes(
                ordered(
                    GTValues.RA.stdBuilder()
                        .fluidInputs(
                            new FluidStack(c, r.barrelCatalyst()),
                            new FluidStack(hot, StoneGenTable.HOT_PER_BLOCK))
                        .itemOutputs(out)
                        .duration(r.barrelTicks())
                        .eut(0)
                        .setNEIDesc(nei("Stone Barrel, " + r.place() + " only."))
                        .fake()
                        .ignoreCollision()
                        .addTo(BARREL)),
                "The barrel holds " + hotName
                    + "; pour "
                    + c.getLocalizedName(new FluidStack(c, 1000))
                    + " on top"
                    + (r.gas() ? " from cells or a pipe (a gas: no bucket)." : "."),
                r.sourceText() + ".");
        }
    }

    /** The Reclamation Bone Meal's End page: a chorus flower (stone generation) or one time in four an Enderlotus. */
    private static void addEndReclamation() {
        ItemStack flower = com.skyth.gtnhnihilo.Config.stoneGeneration
            ? com.skyth.gtnhnihilo.content.ItemReclamationBoneMeal.chorusFlower()
            : null;
        ItemStack lotus = com.skyth.gtnhnihilo.content.ItemReclamationBoneMeal.enderlotus();
        List<ItemStack> endOuts = new ArrayList<>();
        List<Integer> endChances = new ArrayList<>();
        if (flower != null) {
            endOuts.add(flower);
            endChances.add(lotus == null ? 10000 : 7500);
        }
        if (lotus != null) {
            endOuts.add(lotus);
            endChances.add(flower == null ? 10000 : 2500);
        }
        if (!endOuts.isEmpty()) reclamation(
            endOuts.toArray(new ItemStack[0]),
            endChances.stream()
                .mapToInt(Integer::intValue)
                .toArray(),
            soils(Blocks.end_stone),
            dimension("ED"),
            flower != null && lotus != null ? "Use on one of the soils: a chorus flower or an Enderlotus."
                : flower != null ? "Use on one of the soils: a chorus flower."
                    : "Use on one of the soils: an Enderlotus.");
    }

    /** One page per mesh tier that finds anything: block + mesh (not used up) + fluid. */
    private static void addSluice(DropTable t) {
        boolean lava = t.fluid == FluidRegistry.LAVA;
        for (int tier = t.minTier(); tier <= ItemMesh.MAX_TIER; tier++) {
            if (ItemMesh.retired(tier)) continue;
            List<ItemStack> outs = new ArrayList<>();
            List<Integer> chances = new ArrayList<>();
            for (DropTable.Drop d : t.getDrops()) {
                float c = d.chanceAt(tier);
                if (c <= 0) continue;
                outs.add(d.stack);
                chances.add(Math.max(1, Math.min(10000, Math.round(c * 10000))));
            }
            if (outs.isEmpty()) continue;
            int[] ch = new int[chances.size()];
            for (int i = 0; i < ch.length; i++) ch[i] = chances.get(i);
            ItemStack meshStack = new ItemStack(SkyContent.mesh, 0, tier);
            // the lowest sluice this mesh fits in (lava: Bronze and up); one short line, the page is narrow
            SluiceTier st = SluiceTier
                .get(Math.max(SluiceTier.forMesh(tier), lava ? SluiceTier.BRONZE : SluiceTier.WOOD));
            String need = StatCollector.translateToLocal("tile.gtnhnihilo.sluice." + st.name + ".name");
            List<ItemStack[]> po = pages(outs.toArray(new ItemStack[0]));
            List<int[]> pc = pages(ch);
            for (ItemStack in : t.getInputs()) for (int pg = 0; pg < po.size(); pg++) {
                GTValues.RA.stdBuilder()
                    .itemInputs(in, meshStack)
                    .fluidInputs(new FluidStack(t.fluid, SieveRegistry.FLUID_PER_BLOCK))
                    .itemOutputs(po.get(pg))
                    .outputChances(pc.get(pg))
                    .duration(ItemMesh.ticks(st.ticks, tier))
                    .eut(0)
                    .setNEIDesc(
                        t.dimensionBound()
                            ? new String[] { st.tier == SluiceTier.MAX ? need : need + "+",
                                StatCollector.translateToLocalFormatted(
                                    "gtnhnihilo.sluice.only_in",
                                    StatCollector.translateToLocal(t.dimensionKey)) }
                            : new String[] { st.tier == SluiceTier.MAX ? need : need + "+" })
                    .fake()
                    .ignoreCollision()
                    .addTo(SLUICE)
                    .forEach(r -> NEI_ORDER.putIfAbsent(r, NEI_ORDER.size()));
            }
        }
    }

    /**
     * loadComplete: the pools filled from GT's ore tables (planet stone dusts, end stone dust) once bartworks built
     * them.
     */
    public static void populateOrePools() {
        for (DropTable t : SieveRegistry.addOreTables()) addSluice(t);
    }

    private static void addPool(RecipeMap<?> map, DropTable t, String... desc) {
        addPool(map, t, null, desc);
    }

    /** Outputs one NEI page shows; a longer list goes on more pages with the same inputs. */
    public static final int PAGE = SieveFrontend.ROWS * 8;

    /** {@code outs} cut into pages of {@link #PAGE}. */
    public static List<ItemStack[]> pages(ItemStack[] outs) {
        List<ItemStack[]> l = new ArrayList<>();
        for (int from = 0; from < outs.length; from += PAGE)
            l.add(java.util.Arrays.copyOfRange(outs, from, Math.min(outs.length, from + PAGE)));
        return l;
    }

    /** The chances that go with {@link #pages}. */
    public static List<int[]> pages(int[] chances) {
        List<int[]> l = new ArrayList<>();
        for (int from = 0; from < chances.length; from += PAGE)
            l.add(java.util.Arrays.copyOfRange(chances, from, Math.min(chances.length, from + PAGE)));
        return l;
    }

    /** The soils each Reclamation Bone Meal page's soil slot cycles through. */
    static final java.util.Map<gregtech.api.util.GTRecipe, List<ItemStack>> SOILS = new java.util.IdentityHashMap<>();

    /** A Reclamation Bone Meal page: the bone meal, the soils it's used on (one slot), the world. */
    private static void reclamation(DropTable t, List<ItemStack> soils, ItemStack world, String... desc) {
        List<DropTable.Drop> drops = t.getDrops();
        if (drops.isEmpty() || soils.isEmpty()) return;
        ItemStack[] outs = new ItemStack[drops.size()];
        int[] chances = new int[drops.size()];
        for (int i = 0; i < outs.length; i++) {
            outs[i] = drops.get(i).stack;
            chances[i] = Math.max(1, Math.min(10000, Math.round(drops.get(i).chance * 10000)));
        }
        reclamation(outs, chances, soils, world, desc);
    }

    private static void reclamation(ItemStack[] outs, int[] chances, List<ItemStack> soils, ItemStack world,
        String... desc) {
        int page = ReclamationFrontend.ROWS * 8;
        if (outs.length > page) {
            List<ItemStack[]> po = new ArrayList<>();
            List<int[]> pc = new ArrayList<>();
            for (int from = 0; from < outs.length; from += page) {
                int to = Math.min(outs.length, from + page);
                po.add(java.util.Arrays.copyOfRange(outs, from, to));
                pc.add(chances == null ? null : java.util.Arrays.copyOfRange(chances, from, to));
            }
            for (int i = 0; i < po.size(); i++) reclamation(po.get(i), pc.get(i), soils, world, desc);
            return;
        }
        ItemStack rbm = new ItemStack(SkyContent.reclamationBoneMeal);
        ItemStack[] ins = world == null ? new ItemStack[] { rbm, soils.get(0) }
            : new ItemStack[] { rbm, soils.get(0), world };
        gregtech.api.util.GTRecipeBuilder b = GTValues.RA.stdBuilder()
            .itemInputs(ins)
            .itemOutputs(outs);
        if (chances != null) b.outputChances(chances);
        for (gregtech.api.util.GTRecipe r : b.duration(20)
            .eut(0)
            .setNEIDesc(desc)
            .fake()
            .ignoreCollision()
            .addTo(RECLAMATION)) SOILS.put(r, soils);
    }

    /** Soil lists for the pages; null entries (a mod that isn't there) are skipped. */
    private static List<ItemStack> soils(Object... blocksOrSpecs) {
        List<ItemStack> l = new ArrayList<>();
        for (Object o : blocksOrSpecs) {
            ItemStack s = o instanceof net.minecraft.block.Block b ? new ItemStack(b)
                : o instanceof ItemStack st ? st : o instanceof String spec ? Stacks.resolve(spec, 1) : null;
            if (s != null && s.getItem() != null) l.add(s);
        }
        return l;
    }

    /** {@code world}: shown next to the input (the world it works in), or null. */
    private static void addPool(RecipeMap<?> map, DropTable t, ItemStack world, String... desc) {
        List<DropTable.Drop> drops = t.getDrops();
        if (drops.isEmpty() || t.getInputs()
            .isEmpty()) return;
        ItemStack[] outs = new ItemStack[drops.size()];
        int[] chances = new int[drops.size()];
        for (int i = 0; i < outs.length; i++) {
            outs[i] = drops.get(i).stack;
            chances[i] = Math.max(1, Math.min(10000, Math.round(drops.get(i).chance * 10000)));
        }
        for (ItemStack in : t.getInputs()) {
            GTValues.RA.stdBuilder()
                .itemInputs(world == null ? new ItemStack[] { in } : new ItemStack[] { in, world })
                .itemOutputs(outs)
                .outputChances(chances)
                .duration(20)
                .eut(0)
                .setNEIDesc(desc)
                .fake()
                .ignoreCollision()
                .addTo(map);
        }
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
