package com.seekstars.muselauncher;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AutoApproveHelperTest {

    @Test
    public void buildSyncScript_levelsAreSafeAndIdempotent() {
        String stop = AutoApproveHelper.buildSyncScript(AutoApproveHelper.LEVEL_OFF);
        String fg = AutoApproveHelper.buildSyncScript(AutoApproveHelper.LEVEL_FOREGROUND);
        String multi = AutoApproveHelper.buildSyncScript(AutoApproveHelper.LEVEL_MULTI_ACCOUNT);
        String bg = AutoApproveHelper.buildSyncScript(AutoApproveHelper.LEVEL_FULL_BACKGROUND);

        assertTrue(stop.contains("window.__museAutoApprove.stop()"));
        assertFalse(stop.contains("window.__museAutoApprove.start("));

        assertTrue(fg.contains("window.__museAutoApprove.start(false);"));
        assertTrue(multi.contains("window.__museAutoApprove.start(true);"));
        assertTrue(bg.contains("window.__museAutoApprove.start(true);"));
        assertTrue(fg.contains("document.visibilityState === 'hidden'"));
        assertTrue(fg.contains("stateOf(surface)"));
        assertTrue(fg.contains("fallbackFirstSeen.get(surface)"));
        assertTrue(fg.contains("scanStyleCache"));
        assertTrue(fg.contains("onMutations"));
        assertTrue(fg.contains("RE_APPROVAL_ARIA"));
        assertTrue(fg.contains("RE_RECORD_ARIA"));
        assertFalse(fg.contains("new Worker"));
        assertFalse(fg.contains("innerText"));

        assertEquals(AutoApproveHelper.LEVEL_OFF, AutoApproveHelper.clampLevel(-3));
        assertEquals(AutoApproveHelper.LEVEL_FULL_BACKGROUND, AutoApproveHelper.clampLevel(99));
    }

    @Test
    public void levelShortName_defaultsToEnglishAndSupportsChineseAndIndonesian() {
        assertEquals("Active Tab", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_FOREGROUND));
        assertEquals("Active Tab", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_FOREGROUND, "en"));
        assertEquals("Active Tab", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_FOREGROUND, null));
        assertEquals("Active Tab", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_FOREGROUND, "fr"));
        assertEquals("仅当前页", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_FOREGROUND, "zh"));
        assertEquals("Tab Aktif", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_FOREGROUND, "id"));
        assertEquals("Tab Aktif", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_FOREGROUND, "id-ID"));
        assertEquals("Sinkronisasi Multiakun", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_MULTI_ACCOUNT, "id"));
        assertEquals("Latar Belakang Penuh", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_FULL_BACKGROUND, "id"));
        assertEquals("Mati", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_OFF, "id"));
        assertEquals("Off", AutoApproveHelper.levelShortName(AutoApproveHelper.LEVEL_OFF));
    }
}
