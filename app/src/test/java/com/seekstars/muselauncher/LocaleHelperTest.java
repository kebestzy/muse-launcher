package com.seekstars.muselauncher;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LocaleHelperTest {

    private static final class MemoryStore implements KeyValueStore {
        private final Map<String, Object> data = new HashMap<>();

        @Override public String getString(String key, String def) {
            Object v = data.get(key);
            return v instanceof String ? (String) v : def;
        }
        @Override public long getLong(String key, long def) {
            Object v = data.get(key);
            return v instanceof Long ? (Long) v : def;
        }
        @Override public boolean getBoolean(String key, boolean def) {
            Object v = data.get(key);
            return v instanceof Boolean ? (Boolean) v : def;
        }
        @Override public void putString(String key, String val) { data.put(key, val); }
        @Override public void putLong(String key, long val) { data.put(key, val); }
        @Override public void putBoolean(String key, boolean val) { data.put(key, val); }
        @Override public void putAll(Map<String, Object> values) { data.putAll(values); }
        @Override public boolean commitAll(Map<String, Object> values) {
            data.putAll(values);
            return true;
        }
    }

    @Test
    public void normalizeHandlesVariantsAndFallbacks() {
        assertEquals(LocaleHelper.LANG_SYSTEM, LocaleHelper.normalize(null));
        assertEquals(LocaleHelper.LANG_SYSTEM, LocaleHelper.normalize(""));
        assertEquals(LocaleHelper.LANG_SYSTEM, LocaleHelper.normalize("  "));
        assertEquals(LocaleHelper.LANG_SYSTEM, LocaleHelper.normalize("system"));
        assertEquals(LocaleHelper.LANG_SYSTEM, LocaleHelper.normalize("AUTO"));
        assertEquals(LocaleHelper.LANG_SYSTEM, LocaleHelper.normalize("fr-FR"));

        assertEquals(LocaleHelper.LANG_ZH, LocaleHelper.normalize("zh"));
        assertEquals(LocaleHelper.LANG_ZH, LocaleHelper.normalize("zh-CN"));
        assertEquals(LocaleHelper.LANG_ZH, LocaleHelper.normalize("zh_CN"));
        assertEquals(LocaleHelper.LANG_ZH, LocaleHelper.normalize("ZH-Hans"));

        assertEquals(LocaleHelper.LANG_EN, LocaleHelper.normalize("en"));
        assertEquals(LocaleHelper.LANG_EN, LocaleHelper.normalize("en-US"));
        assertEquals(LocaleHelper.LANG_EN, LocaleHelper.normalize("en_GB"));

        assertEquals(LocaleHelper.LANG_ID, LocaleHelper.normalize("id"));
        assertEquals(LocaleHelper.LANG_ID, LocaleHelper.normalize("id-ID"));
        assertEquals(LocaleHelper.LANG_ID, LocaleHelper.normalize("id_ID"));
    }

    @Test
    public void resolveEffectiveLanguageFollowsSystemOrExplicit() {
        assertEquals(LocaleHelper.LANG_ZH, LocaleHelper.resolveEffectiveLanguage("zh", "en-US"));
        assertEquals(LocaleHelper.LANG_EN, LocaleHelper.resolveEffectiveLanguage("en", "zh-CN"));
        assertEquals(LocaleHelper.LANG_ZH, LocaleHelper.resolveEffectiveLanguage("system", "zh-CN"));
        assertEquals(LocaleHelper.LANG_ZH, LocaleHelper.resolveEffectiveLanguage("system", "zh_TW"));
        assertEquals(LocaleHelper.LANG_EN, LocaleHelper.resolveEffectiveLanguage("system", "en-US"));
        assertEquals(LocaleHelper.LANG_EN, LocaleHelper.resolveEffectiveLanguage("system", "ja-JP"));
        assertEquals(LocaleHelper.LANG_ID, LocaleHelper.resolveEffectiveLanguage("system", "id-ID"));
        assertEquals(LocaleHelper.LANG_ID, LocaleHelper.resolveEffectiveLanguage("id", "en-US"));
        assertEquals(LocaleHelper.LANG_EN, LocaleHelper.resolveEffectiveLanguage("system", null));
    }

    @Test
    public void pickSelectsLocalizedCopyWithSafeFallbacks() {
        assertEquals("中文", LocaleHelper.pick("zh", "中文", "English", "Indonesia"));
        assertEquals("中文", LocaleHelper.pick("zh-CN", "中文", "English", "Indonesia"));
        assertEquals("English", LocaleHelper.pick("en", "中文", "English", "Indonesia"));
        assertEquals("English", LocaleHelper.pick("system", "中文", "English", "Indonesia"));
        assertEquals("English", LocaleHelper.pick(null, "中文", "English", "Indonesia"));
        assertEquals("English", LocaleHelper.pick("fr", "中文", "English", "Indonesia"));
        assertEquals("Indonesia", LocaleHelper.pick("id-ID", "中文", "English", "Indonesia"));
        assertEquals("Indonesia", LocaleHelper.pick("id_ID", "中文", "English", "Indonesia"));
        assertEquals("English", LocaleHelper.pick("id", "中文", "English", null));
        assertEquals("中文", LocaleHelper.pick("id", "中文", null, null));
        assertEquals("English", LocaleHelper.pick("zh", null, "English", "Indonesia"));
        assertEquals("", LocaleHelper.pick("en", null, null, null));

        assertTrue(LocaleHelper.isChinese("zh-TW"));
        assertTrue(LocaleHelper.isIndonesian("id"));
        assertFalse(LocaleHelper.isChinese("id"));
        assertFalse(LocaleHelper.isIndonesian("en"));
    }

    @Test
    public void accountsStorePersistsLanguagePreference() {
        MemoryStore kv = new MemoryStore();
        AccountsStore store = new AccountsStore(kv);
        assertEquals(LocaleHelper.LANG_SYSTEM, store.getLanguage());

        store.setLanguage("en-US");
        assertEquals(LocaleHelper.LANG_EN, store.getLanguage());

        store.setLanguage("zh_CN");
        assertEquals(LocaleHelper.LANG_ZH, store.getLanguage());

        store.setLanguage("id-ID");
        assertEquals(LocaleHelper.LANG_ID, store.getLanguage());

        store.setLanguage("unknown");
        assertEquals(LocaleHelper.LANG_SYSTEM, store.getLanguage());
    }

    @Test
    public void effectiveLanguageAndLocaleMappingCoverIndonesian() {
        // Pilihan eksplisit Indonesia harus selalu menang atas locale sistem apa pun
        assertEquals(LocaleHelper.LANG_ID,
                LocaleHelper.resolveEffectiveLanguage("id", "en-US"));
        assertEquals(LocaleHelper.LANG_ID,
                LocaleHelper.resolveEffectiveLanguage("id", "zh-CN"));
        assertEquals(LocaleHelper.LANG_ID,
                LocaleHelper.resolveEffectiveLanguage("system", "id-ID"));

        // Pemetaan ke Locale konkret untuk resource configuration
        assertEquals("id", LocaleHelper.toLocale("id").getLanguage());
        assertEquals("ID", LocaleHelper.toLocale("id").getCountry());
        assertEquals("en", LocaleHelper.toLocale("system").getLanguage());
        assertEquals("zh", LocaleHelper.toLocale("zh").getLanguage());

        // Daftar bahasa AppCompat untuk Indonesia tidak boleh kosong
        assertEquals("id", LocaleHelper.toLocaleListCompat("id").toLanguageTags());
        assertEquals("en", LocaleHelper.toLocaleListCompat("en").toLanguageTags());
        assertEquals("", LocaleHelper.toLocaleListCompat("system").toLanguageTags());
    }

    @Test
    public void indonesianStringsAreActuallyTranslated() throws Exception {
        File enFile = new File("src/main/res/values/strings.xml");
        File idFile = new File("src/main/res/values-b+id/strings.xml");
        Map<String, String> en = parseStrings(enFile);
        Map<String, String> id = parseStrings(idFile);
        // String kunci navigasi yang terlihat pengguna harus benar-benar bahasa Indonesia,
        // bukan salinan Inggris — inilah yang dilihat pengguna saat memilih Indonesia.
        assertEquals("Akun Muse", id.get("drawer_title"));
        assertEquals("Tambah Akun Muse", id.get("add_account"));
        assertEquals("Tindakan lainnya", id.get("cd_more_actions"));
        assertEquals("Muse Accounts", en.get("drawer_title"));
        // Mayoritas string harus diterjemahkan (bukan identik dengan Inggris)
        int differ = 0;
        for (String k : en.keySet()) {
            if (!en.get(k).equals(id.get(k))) differ++;
        }
        assertTrue("Indonesian coverage too low: " + differ + "/" + en.size(),
                differ > en.size() * 9 / 10);
    }

    @Test
    public void localizeErrorMessageTranslatesKnownMessages() {
        // Pesan persis dari throw new IOException(...) di store/helper
        assertEquals("Ruang kerja tidak ditemukan",
                LocaleHelper.localizeErrorMessage("id", "Workspace not found"));
        assertEquals("Ruang kerja tidak ditemukan: ws-42",
                LocaleHelper.localizeErrorMessage("id", "Workspace not found: ws-42"));
        assertEquals("File ZIP plugin tidak ditemukan",
                LocaleHelper.localizeErrorMessage("id", "Plugin zip file not found"));
        assertEquals("ID plugin tidak valid: bad id",
                LocaleHelper.localizeErrorMessage("id", "Invalid plugin id: bad id"));
        assertEquals("Tidak dapat membuat direktori handoff: /tmp/x",
                LocaleHelper.localizeErrorMessage("id", "Cannot create handoff dir: /tmp/x"));
        assertEquals("未找到工作区",
                LocaleHelper.localizeErrorMessage("zh", "Workspace not found"));
        // Bahasa Inggris/system: tidak diubah
        assertEquals("Workspace not found",
                LocaleHelper.localizeErrorMessage("en", "Workspace not found"));
        assertEquals("Workspace not found",
                LocaleHelper.localizeErrorMessage("system", "Workspace not found"));
        // Pesan tak dikenal (mis. dari framework/OS) diteruskan apa adanya
        assertEquals("Permission Denied",
                LocaleHelper.localizeErrorMessage("id", "Permission Denied"));
        assertEquals(null, LocaleHelper.localizeErrorMessage("id", null));
        assertEquals("", LocaleHelper.localizeErrorMessage("id", ""));
    }

    @Test
    public void stringResourcesHaveMatchingKeysAndPlaceholders() throws Exception {
        File enFile = new File("src/main/res/values/strings.xml");
        File zhFile = new File("src/main/res/values-zh/strings.xml");
        File idFile = new File("src/main/res/values-b+id/strings.xml");
        assertTrue("Expected values/strings.xml", enFile.exists());
        assertTrue("Expected values-zh/strings.xml", zhFile.exists());
        assertTrue("Expected values-b+id/strings.xml", idFile.exists());

        Map<String, String> en = parseStrings(enFile);
        Map<String, String> zh = parseStrings(zhFile);
        Map<String, String> id = parseStrings(idFile);

        Set<String> enKeys = new TreeSet<>(en.keySet());
        Set<String> zhKeys = new TreeSet<>(zh.keySet());
        Set<String> idKeys = new TreeSet<>(id.keySet());
        assertEquals("String resource keys must match between default (en) and zh", enKeys, zhKeys);
        assertEquals("String resource keys must match between default (en) and id", enKeys, idKeys);

        Pattern fmt = Pattern.compile("%(?:\\d+\\$)?[sd]");
        for (String key : enKeys) {
            List<String> enPh = extractPlaceholders(fmt, en.get(key));
            List<String> zhPh = extractPlaceholders(fmt, zh.get(key));
            List<String> idPh = extractPlaceholders(fmt, id.get(key));
            assertEquals("Format placeholders mismatch for key: " + key, enPh, zhPh);
            assertEquals("Format placeholders mismatch for Indonesian key: " + key, enPh, idPh);
        }
    }

    private static Map<String, String> parseStrings(File file) throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        NodeList nodes = doc.getElementsByTagName("string");
        Map<String, String> result = new HashMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element el = (Element) nodes.item(i);
            result.put(el.getAttribute("name"), el.getTextContent());
        }
        return result;
    }

    private static List<String> extractPlaceholders(Pattern p, String text) {
        List<String> out = new ArrayList<>();
        Matcher m = p.matcher(text == null ? "" : text);
        while (m.find()) out.add(m.group());
        return out;
    }
}
