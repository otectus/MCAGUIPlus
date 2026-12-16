package com.otectus.mcaguiplus;

import com.otectus.mcaguiplus.client.compat.TownsteadCompat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TownsteadCompatTest {
    @Test
    void generatedCharacterPagesShareOneCatalogEntry() {
        assertTrue(TownsteadCompat.isCharacterPage("townstead_character"));
        assertTrue(TownsteadCompat.isCharacterPage("townstead_char:wings"));
        assertEquals("townstead_character", TownsteadCompat.catalogPage("townstead_char:wings"));
        assertFalse(TownsteadCompat.isCharacterPage("origins"));
        assertEquals("origins", TownsteadCompat.catalogPage("origins"));
    }

    @Test
    void invisFadeSuspendAndRestoreNoOpSafelyWithoutTownstead() {
        assertFalse(TownsteadCompat.loaded());
        assertNull(TownsteadCompat.suspendInvisFade(1));
        TownsteadCompat.restoreInvisFade(1, null);
    }
}
