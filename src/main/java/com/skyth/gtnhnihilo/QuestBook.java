package com.skyth.gtnhnihilo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;

/**
 * Optional quest book rework. The jar carries the reworked BetterQuesting DefaultQuests folder (built from the pack's
 * quest folder). With {@link Config#questBook} on, it replaces config/betterquesting/DefaultQuests at startup and keeps
 * the original next to it; turning the option off puts the original back. New worlds pick the default quests up by
 * themselves; existing worlds need "/bq_admin default load".
 */
public final class QuestBook {

    private static final String ZIP = "/assets/gtnhnihilo/questbook.zip";
    private static final String MARKER = "gtnhnihilo-questbook.txt";
    private static final String BACKUP = "DefaultQuests-original";
    /** Written inside the installed folder: if it is gone, the folder is no longer ours (a pack update replaced it). */
    private static final String STAMP = ".gtnhnihilo";

    private QuestBook() {}

    /** Called in preInit, before BetterQuesting reads its default quests. */
    public static void sync(File configDir) {
        File bq = new File(configDir, "betterquesting");
        File target = new File(bq, "DefaultQuests");
        File backup = new File(bq, BACKUP);
        File marker = new File(bq, MARKER);
        try {
            if (!Config.questBook) {
                if (marker.isFile()) restore(target, backup, marker);
                return;
            }
            String version = fingerprint();
            if (version == null) {
                GTNHNihilo.LOG.warn("questBook is on, but this jar carries no quest book");
                return;
            }
            boolean ours = ours(target, marker);
            if (marker.isFile() && read(marker).startsWith(version) && ours) return;
            // unpack to the side first: an install cut short must not leave a half-written DefaultQuests behind
            File unpacked = new File(bq, "gtnhnihilo-unpacking");
            FileUtils.deleteDirectory(unpacked);
            extract(unpacked);
            File book = new File(unpacked, "DefaultQuests");
            Files.write(new File(book, STAMP).toPath(), version.getBytes(StandardCharsets.UTF_8));
            // keep the folder that is there now as the original, unless it is our own book
            if (target.isDirectory() && !ours) {
                FileUtils.deleteDirectory(backup);
                if (!target.renameTo(backup)) FileUtils.copyDirectory(target, backup);
            }
            FileUtils.deleteDirectory(target);
            if (!book.renameTo(target)) FileUtils.copyDirectory(book, target);
            FileUtils.deleteDirectory(unpacked);
            Files.write(marker.toPath(), (version + "\nstamped").getBytes(StandardCharsets.UTF_8));
            GTNHNihilo.LOG.info(
                "Installed the GTNH Nihilo quest book into {} (original kept in {}). New worlds use it; for an existing world run /bq_admin default load.",
                target,
                backup);
        } catch (IOException e) {
            GTNHNihilo.LOG.error("Could not install the GTNH Nihilo quest book", e);
        }
    }

    private static void restore(File target, File backup, File marker) throws IOException {
        boolean ours = ours(target, marker);
        if (backup.isDirectory() && (!target.isDirectory() || ours)) {
            FileUtils.deleteDirectory(target);
            if (!backup.renameTo(target)) {
                FileUtils.copyDirectory(backup, target);
                FileUtils.deleteDirectory(backup);
            }
            GTNHNihilo.LOG.info("questBook is off: put the original default quests back.");
        } else if (target.isDirectory() && ours) {
            // there was no original: take our book out, but never a folder something else put there since
            FileUtils.deleteDirectory(target);
            GTNHNihilo.LOG.info("questBook is off: removed the GTNH Nihilo quest book.");
        }
        Files.delete(marker.toPath());
    }

    /**
     * Whether DefaultQuests is our installed book: it has our stamp, or 1.0.6 or older installed it (no stamp, and a
     * marker without the "stamped" line). Taking those for the original would delete the player's real one.
     */
    private static boolean ours(File target, File marker) throws IOException {
        return new File(target, STAMP).isFile()
            || target.isDirectory() && marker.isFile() && !read(marker).endsWith("stamped");
    }

    private static void extract(File into) throws IOException {
        String root = into.getCanonicalPath() + File.separator;
        try (InputStream in = GTNHNihilo.class.getResourceAsStream(ZIP); ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry e;
            while ((e = zip.getNextEntry()) != null) {
                File out = new File(into, e.getName());
                if (!out.getCanonicalPath()
                    .startsWith(root)) continue; // never write outside the quest folder
                if (e.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                out.getParentFile()
                    .mkdirs();
                try (OutputStream os = new FileOutputStream(out)) {
                    IOUtils.copy(zip, os);
                }
            }
        }
    }

    /** CRC of the packed quest book, so a changed book is installed again; null if the jar has none. */
    private static String fingerprint() throws IOException {
        try (InputStream in = GTNHNihilo.class.getResourceAsStream(ZIP)) {
            if (in == null) return null;
            CRC32 crc = new CRC32();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0;) crc.update(buf, 0, n);
            return Long.toHexString(crc.getValue());
        }
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).trim();
    }
}
