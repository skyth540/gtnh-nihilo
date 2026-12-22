package com.skyth.gtnhnihilo;

import static com.skyth.gtnhnihilo.SelfTest.*;

import java.io.File;
import java.nio.file.Files;

import org.apache.commons.io.FileUtils;

/** Quest book installing over a stock DefaultQuests in a scratch folder. */
final class QuestBookSelfTest {

    private QuestBookSelfTest() {}

    static void testQuestBook() {
        boolean was = Config.questBook;
        File dir = new File(System.getProperty("java.io.tmpdir"), "gtnhnihilo-qb-test");
        try {
            FileUtils.deleteDirectory(dir);
            File stock = new File(dir, "betterquesting/DefaultQuests/stock.txt");
            stock.getParentFile()
                .mkdirs();
            Files.write(stock.toPath(), "stock".getBytes());
            Config.questBook = true;
            QuestBook.sync(dir);
            File dq = new File(dir, "betterquesting/DefaultQuests");
            check(
                "quest book installed",
                new File(dq, "QuestSettings.json").isFile() && new File(dq, "Quests").isDirectory()
                    && !new File(dq, "stock.txt").exists(),
                "");
            check(
                "quest book keeps the original",
                new File(dir, "betterquesting/DefaultQuests-original/stock.txt").isFile(),
                "");
            // a crash mid-install leaves a half-unpacked folder and no DefaultQuests: the original must survive
            FileUtils.deleteDirectory(dq);
            File half = new File(dir, "betterquesting/gtnhnihilo-unpacking/DefaultQuests/half.json");
            half.getParentFile()
                .mkdirs();
            Files.write(half.toPath(), new byte[0]);
            QuestBook.sync(dir);
            check(
                "quest book install cut short is redone, and the original is still there",
                new File(dq, "QuestSettings.json").isFile() && !new File(dq, "half.json").exists()
                    && !half.exists()
                    && new File(dir, "betterquesting/DefaultQuests-original/stock.txt").isFile(),
                "");
            // installed by 1.0.6: no stamp, and only the fingerprint in the marker
            Files.delete(new File(dq, ".gtnhnihilo").toPath());
            Files.write(new File(dir, "betterquesting/gtnhnihilo-questbook.txt").toPath(), "0".getBytes());
            QuestBook.sync(dir);
            check(
                "quest book updated from 1.0.6 keeps the original",
                new File(dir, "betterquesting/DefaultQuests-original/stock.txt").isFile(),
                "");
            Config.questBook = false;
            QuestBook.sync(dir);
            check(
                "quest book off restores the original",
                stock.isFile() && !new File(dq, "QuestSettings.json").exists()
                    && !new File(dir, "betterquesting/DefaultQuests-original").exists(),
                "");
            FileUtils.deleteDirectory(dir);
        } catch (Exception e) {
            check("quest book", false, e.toString());
        } finally {
            Config.questBook = was;
        }
    }
}
