package dev.behemoon.paliers.compat;

import dev.behemoon.paliers.Paliers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 1.10.1 - The book was cut again in 1.10.0 (one chapter per mod). Unzipped over the previous one, the chapters that no longer exist
 * stay in the folder and every quest is there twice. They are put aside before FTB Quests reads the folder, never deleted.
 */
public final class OldChapters {

    private static final String[] OLD = {"v_table", "v_maison", "v_compagnons", "v_village", "v_mers", "e_voyage", "e_nether", "e_mondes",
            "e_cavernes", "e_end", "c_combat", "c_equip", "c_boss", "c_lunes", "c_reliques", "c_dragons", "m_occulte", "m_nature", "m_goety",
            "a_logi", "r_monstres"};
    /** A chapter that only the new book has. */
    private static final String NEW = "soif.snbt";

    private OldChapters() {
    }

    /** @param ftb config/ftbquests; @return how many files were put aside */
    public static int putAside(Path ftb) {
        Path chapters = ftb.resolve("quests").resolve("chapters");
        if (!Files.isRegularFile(chapters.resolve(NEW))) {
            return 0;
        }
        int moved = 0;
        for (String name : OLD) {
            Path file = chapters.resolve(name + ".snbt");
            if (!Files.isRegularFile(file)) {
                continue;
            }
            try {
                Path away = ftb.resolve("anciens_chapitres");
                Files.createDirectories(away);
                Files.move(file, away.resolve(name + ".snbt"), StandardCopyOption.REPLACE_EXISTING);
                moved++;
            } catch (IOException e) {
                Paliers.LOGGER.warn("[Paliers] The old quest chapter {} could not be put aside: {}", file, e.toString());
            }
        }
        if (moved > 0) {
            Paliers.LOGGER.info("[Paliers] {} chapters of the previous quest book put aside in config/ftbquests/anciens_chapitres", moved);
        }
        return moved;
    }
}
