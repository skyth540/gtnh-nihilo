package com.skyth.gtnhnihilo.recipe;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapFrontend;
import gregtech.api.util.GTRecipe;

/**
 * Every GTNH Nihilo NEI page has to fit on small screens. NEI's recipe area is the screen height (in GUI pixels) less
 * about 80, so at auto GUI scale on a 720p, 1440p or 2160p screen (240 GUI pixels high) a page with GT's standard
 * 82-pixel slot area has room for 4 text lines under the slots. Text past that is cut off.
 */
public final class NeiLayoutSelfTest {

    private NeiLayoutSelfTest() {}

    /** Text lines under GT's standard 82-pixel slot area that fit at 240 GUI pixels high. */
    public static final int MAX_LINES = 4;
    private static final int STANDARD_HEIGHT = 82, LINE = 10;

    public interface Check {

        void check(String name, boolean ok, String detail);
    }

    public static void run(Check c) {
        java.util.Map<String, int[]> bad = new java.util.TreeMap<>(); // map -> {pages too long, most lines, room}
        java.util.Map<String, String> example = new java.util.HashMap<>();
        int pages = 0;
        for (RecipeMap<?> map : RecipeMap.ALL_RECIPE_MAPS.values()) {
            if (!map.unlocalizedName.startsWith("gtnhnihilo.")) continue;
            RecipeMapFrontend f = map.getFrontend();
            // the sluice and bone meal pages draw no text under their grid
            if (f instanceof SkyRecipeMaps.SieveFrontend) continue;
            int slots = f.getNEIProperties().recipeBackgroundSize.height
                + f.getNEIProperties().recipeBackgroundOffset.y;
            int room = MAX_LINES + (STANDARD_HEIGHT - slots) / LINE;
            for (GTRecipe r : map.getAllRecipes()) {
                pages++;
                int lines = r.getNeiDesc() == null ? 0 : r.getNeiDesc().length;
                if (!(f instanceof SkyRecipeMaps.HandFrontend) && r.mDuration > 0) lines++; // "Time:"
                if (!(f instanceof SkyRecipeMaps.PrimitiveFrontend) && r.mEUt > 0) lines += 2; // "Total:", "Usage:
                                                                                               // (MV)"
                if (lines <= room) continue;
                int[] b = bad.computeIfAbsent(map.unlocalizedName, k -> new int[] { 0, 0, room });
                b[0]++;
                if (lines > b[1]) {
                    b[1] = lines;
                    example.put(
                        map.unlocalizedName,
                        r.getNeiDesc() != null && r.getNeiDesc().length > 0 ? String.join(" / ", r.getNeiDesc())
                            : "no text");
                }
            }
        }
        StringBuilder d = new StringBuilder();
        int total = 0;
        for (java.util.Map.Entry<String, int[]> e : bad.entrySet()) {
            int[] b = e.getValue();
            total += b[0];
            d.append(e.getKey())
                .append(": ")
                .append(b[0])
                .append(" pages, up to ")
                .append(b[1])
                .append(" lines for ")
                .append(b[2])
                .append(" [")
                .append(example.get(e.getKey()))
                .append("] | ");
        }
        c.check(
            "nei: every GTNH Nihilo NEI page fits at 240 GUI pixels high (" + pages + " pages)",
            bad.isEmpty(),
            total + " too long: " + d);
    }
}
