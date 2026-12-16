package com.skyth.gtnhnihilo;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Checks the GuideNH pages shipped in the jar against the running game: every item a page shows, links or binds to
 * must exist (GT machines down to the meta), every research key must be registered, and every GTNH Nihilo NEI
 * handler a page opens must be a real recipe map. A wrong id would otherwise only show up as a broken icon in game.
 */
final class GuideSelfTest {

    private static final String ROOT = "assets/gtnhnihilo/guidenh/_en_us/";
    private static final Pattern TAG_ID = Pattern
        .compile("<(?:ItemLink|ItemImage|BlockImage|RecipeFor|RecipesFor)\\b([^>]*)>");
    private static final Pattern ATTR_ID = Pattern.compile("\\bid=\"([^\"]+)\"");
    private static final Pattern ATTR_META = Pattern.compile("\\bmeta=\"(\\d+)\"");
    private static final Pattern FRONT_ITEM = Pattern.compile("(?m)^\\s+(?:icon:|-)\\s+([A-Za-z]+:[^\\s{]+)\\s*$");
    private static final Pattern RESEARCH = Pattern
        .compile("(?:ResearchLink id=\"|type: \"thaumcraft\", id: \")([A-Z_]+)\"");
    private static final Pattern HANDLER = Pattern.compile("handlerId=(gtnhnihilo\\.recipe\\.[a-z_]+)");

    private GuideSelfTest() {}

    interface Check {

        void check(String name, boolean ok, String detail);
    }

    static void run(Check c) {
        Map<String, String> pages = readPages();
        c.check(
            "Guide: pages ship in the jar",
            pages.size() >= 40 && pages.containsKey("index.md"),
            pages.size() + " pages");
        List<String> badRaw = new ArrayList<>();
        List<String> badItems = new ArrayList<>(), badResearch = new ArrayList<>(), badHandlers = new ArrayList<>();
        int items = 0;
        for (Map.Entry<String, String> e : pages.entrySet()) {
            String page = e.getKey(), text = e.getValue();
            List<String> ids = new ArrayList<>();
            Matcher t = TAG_ID.matcher(text);
            while (t.find()) {
                Matcher id = ATTR_ID.matcher(t.group(1));
                if (!id.find()) continue;
                Matcher meta = ATTR_META.matcher(t.group(1));
                ids.add(meta.find() ? id.group(1) + ":" + meta.group(1) : id.group(1));
            }
            int end = text.indexOf("\n---", 3);
            Matcher f = FRONT_ITEM.matcher(end > 0 ? text.substring(0, end) : "");
            while (f.find()) if (!f.group(1)
                .startsWith("{")) ids.add(f.group(1));
            for (String id : ids) {
                items++;
                if (!resolves(id)) badItems.add(page + ": " + id);
                else if (id.startsWith("gregtech:gt.metaitem.03:5")) {
                    // raw ore icons are written by GT material id: the name must say Raw ... Ore
                    net.minecraft.item.ItemStack s = new net.minecraft.item.ItemStack(
                        GameRegistry.findItem("gregtech", "gt.metaitem.03"),
                        1,
                        Integer.parseInt(id.substring(id.lastIndexOf(':') + 1)));
                    String n = s.getDisplayName();
                    if (n == null || !n.startsWith("Raw ") || !n.endsWith(" Ore"))
                        badRaw.add(page + ": " + id + "=" + n);
                }
            }
            if (Loader.isModLoaded("Thaumcraft")) {
                Matcher r = RESEARCH.matcher(text);
                while (r.find()) if (thaumcraft.api.research.ResearchCategories.getResearch(r.group(1)) == null)
                    badResearch.add(page + ": " + r.group(1));
            }
            Matcher h = HANDLER.matcher(text);
            while (h.find()) if (!gregtech.api.recipe.RecipeMap.ALL_RECIPE_MAPS.containsKey(h.group(1)))
                badHandlers.add(page + ": " + h.group(1));
        }
        c.check("Guide: every item on a page exists", badItems.isEmpty(), items + " ids; " + badItems);
        c.check("Guide: every raw ore icon is a raw ore", badRaw.isEmpty(), badRaw.toString());
        c.check("Guide: every research key exists", badResearch.isEmpty(), badResearch.toString());
        c.check("Guide: every NEI handler a page opens exists", badHandlers.isEmpty(), badHandlers.toString());
    }

    /** modid:name[:meta|*] against the registries; GT machines also need a tile entity at that meta. */
    private static boolean resolves(String spec) {
        String[] p = spec.split(":");
        if (p.length < 2) return false;
        Item item = GameRegistry.findItem(p[0], p[1]);
        if (item == null) {
            Block b = GameRegistry.findBlock(p[0], p[1]);
            if (b != null) item = Item.getItemFromBlock(b);
        }
        if (item == null) return false;
        if (p.length > 2 && !"*".equals(p[2]) && "gregtech".equals(p[0]) && "gt.blockmachines".equals(p[1])) {
            int meta = Integer.parseInt(p[2]);
            return meta < gregtech.api.GregTechAPI.METATILEENTITIES.length
                && gregtech.api.GregTechAPI.METATILEENTITIES[meta] != null;
        }
        return true;
    }

    private static Map<String, String> readPages() {
        Map<String, String> out = new LinkedHashMap<>();
        try {
            URL loc = GuideSelfTest.class.getProtectionDomain()
                .getCodeSource()
                .getLocation();
            String path = java.net.URLDecoder.decode(loc.getPath(), "UTF-8");
            int bang = path.indexOf('!');
            if (bang >= 0) path = path.substring(0, bang);
            if (path.startsWith("file:")) path = path.substring(5);
            File f = new File(path);
            if (f.isFile()) {
                try (ZipFile zip = new ZipFile(f)) {
                    Enumeration<? extends ZipEntry> en = zip.entries();
                    while (en.hasMoreElements()) {
                        ZipEntry ze = en.nextElement();
                        if (!ze.getName()
                            .startsWith(ROOT)
                            || !ze.getName()
                                .endsWith(".md"))
                            continue;
                        try (InputStream in = zip.getInputStream(ze)) {
                            out.put(
                                ze.getName()
                                    .substring(ROOT.length()),
                                new String(readAll(in), StandardCharsets.UTF_8));
                        }
                    }
                }
            } else {
                File dir = new File(f, ROOT);
                Files.walk(dir.toPath())
                    .filter(
                        q -> q.toString()
                            .endsWith(".md"))
                    .forEach(q -> {
                        try {
                            out.put(
                                dir.toPath()
                                    .relativize(q)
                                    .toString()
                                    .replace('\\', '/'),
                                new String(Files.readAllBytes(q), StandardCharsets.UTF_8));
                        } catch (java.io.IOException ignored) {}
                    });
            }
        } catch (Exception e) {
            GTNHNihilo.LOG.error("[selftest] could not read the guide pages", e);
        }
        return out;
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0;) b.write(buf, 0, n);
        return b.toByteArray();
    }
}
