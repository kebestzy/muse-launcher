package com.seekstars.muselauncher;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 跨平台扩展插件清单（manifest.json），Android / Windows 共用同一份插件包结构。
 * 纯 Java 实现，便于在 JVM 单元测试中直接校验所有安全边界。
 */
public final class PluginManifest {

    public static final int SUPPORTED_BRIDGE_VERSION = 1;
    private static final Pattern ID_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{1,31}$");
    private static final Set<String> KNOWN_PERMISSIONS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("muse.fuel", "storage", "tts", "stt")));

    public final String id;
    public final String name;
    public final String nameEn;
    /** 可选印尼语插件名；为空时回退英文名。 */
    public final String nameId;
    public final String version;
    public final int bridgeVersion;
    public final String platform;
    public final String entry;
    public final String thumbnail;
    public final String description;
    public final String descriptionEn;
    /** 可选印尼语插件简介；为空时回退英文简介。 */
    public final String descriptionId;
    public final String author;
    public final List<String> permissions;

    private static final Pattern CJK_PATTERN = Pattern.compile("[\\u3400-\\u4dbf\\u4e00-\\u9fff\\uf900-\\ufaff]");

    public PluginManifest(
            String id,
            String name,
            String nameEn,
            String version,
            int bridgeVersion,
            String entry,
            String description,
            String descriptionEn,
            String author,
            List<String> permissions) {
        this(id, name, nameEn, "", version, bridgeVersion, "multi", entry, "",
                description, descriptionEn, "", author, permissions);
    }

    public PluginManifest(
            String id,
            String name,
            String nameEn,
            String version,
            int bridgeVersion,
            String platform,
            String entry,
            String thumbnail,
            String description,
            String descriptionEn,
            String author,
            List<String> permissions) {
        this(id, name, nameEn, "", version, bridgeVersion, platform, entry, thumbnail,
                description, descriptionEn, "", author, permissions);
    }

    public PluginManifest(
            String id,
            String name,
            String nameEn,
            String nameId,
            String version,
            int bridgeVersion,
            String platform,
            String entry,
            String thumbnail,
            String description,
            String descriptionEn,
            String descriptionId,
            String author,
            List<String> permissions) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.nameEn = nameEn == null ? "" : nameEn;
        this.nameId = nameId == null ? "" : nameId;
        this.version = version;
        this.bridgeVersion = bridgeVersion;
        this.platform = normalizePlatform(platform);
        this.entry = entry;
        this.thumbnail = thumbnail == null ? "" : thumbnail;
        this.description = description == null ? "" : description;
        this.descriptionEn = descriptionEn == null ? "" : descriptionEn;
        this.descriptionId = descriptionId == null ? "" : descriptionId;
        this.author = author == null ? "" : author;
        this.permissions = permissions == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(permissions));
    }

    public static String normalizePlatform(String raw) {
        if (raw == null) return "multi";
        String p = raw.trim().toLowerCase(Locale.ROOT);
        if ("mobile".equals(p) || "desktop".equals(p) || "multi".equals(p)) {
            return p;
        }
        return "multi";
    }

    public static boolean isSafeThumbnailPath(String path) {
        if (!isSafeRelativePath(path)) return false;
        String lower = path.trim().toLowerCase(Locale.ROOT);
        return lower.endsWith(".png") || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg") || lower.endsWith(".webp");
    }

    public static String formatPlatformLabel(String platform, boolean zh) {
        return formatPlatformLabel(platform, zh ? LocaleHelper.LANG_ZH : LocaleHelper.LANG_EN);
    }

    public static String formatPlatformLabel(String platform, String lang) {
        String p = normalizePlatform(platform);
        String norm = LocaleHelper.normalize(lang);
        boolean zh = LocaleHelper.LANG_ZH.equals(norm);
        boolean id = LocaleHelper.LANG_ID.equals(norm);
        if ("mobile".equals(p)) {
            return zh ? "仅手机" : (id ? "Hanya Ponsel" : "Mobile Only");
        }
        if ("desktop".equals(p)) {
            return zh ? "仅 PC" : (id ? "Hanya PC" : "PC Only");
        }
        return zh ? "PC / 手机" : (id ? "PC · Ponsel" : "PC · Mobile");
    }

    public boolean isMobileCompatible() {
        return !"desktop".equals(platform);
    }

    public String displayPlatformLabel(boolean zh) {
        return formatPlatformLabel(platform, zh);
    }

    public String displayPlatformLabel(String lang) {
        return formatPlatformLabel(platform, lang);
    }

    /** 是否包含 CJK 统一表意文字（用于识别未提供英文/印尼语译名的中文元数据）。 */
    public static boolean containsCjk(String text) {
        return text != null && CJK_PATTERN.matcher(text).find();
    }

    /** 将插件 slug 转为可读标题：night-watch → Night Watch。 */
    public static String humanizePluginId(String id) {
        if (id == null || id.trim().isEmpty()) return "";
        String[] parts = id.trim().split("[-_\\s]+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) sb.append(part.substring(1));
        }
        return sb.toString();
    }

    /**
     * 按语言挑选插件名：zh → 原名；id → nameId → nameEn → 无 CJK 原名 → slug 标题；
     * 其他 → nameEn → 无 CJK 原名 → slug 标题。避免非中文界面展示中文兜底文案。
     */
    public static String pickName(String lang, String id, String name, String nameEn, String nameId) {
        String norm = LocaleHelper.normalize(lang);
        if (LocaleHelper.LANG_ZH.equals(norm)) {
            if (!isBlank(name)) return name;
            if (!isBlank(nameEn)) return nameEn;
            String h = humanizePluginId(id);
            return !h.isEmpty() ? h : "";
        }
        // 非中文界面：nameId / nameEn 若错误地包含 CJK，同样视为无译文并继续回退。
        if (LocaleHelper.LANG_ID.equals(norm) && !isBlank(nameId) && !containsCjk(nameId)) {
            return nameId;
        }
        if (!isBlank(nameEn) && !containsCjk(nameEn)) return nameEn;
        if (!isBlank(name) && !containsCjk(name)) return name;
        String h = humanizePluginId(id);
        if (!h.isEmpty()) return h;
        return "";
    }

    /**
     * 按语言挑选插件简介：zh → 原简介；id → descriptionId → descriptionEn → 无 CJK 原简介 → 空串；
     * 其他 → descriptionEn → 无 CJK 原简介 → 空串。
     */
    public static String pickDescription(String lang, String description, String descriptionEn, String descriptionId) {
        String norm = LocaleHelper.normalize(lang);
        if (LocaleHelper.LANG_ZH.equals(norm)) {
            if (!isBlank(description)) return description;
            return isBlank(descriptionEn) ? "" : descriptionEn;
        }
        if (LocaleHelper.LANG_ID.equals(norm) && !isBlank(descriptionId) && !containsCjk(descriptionId)) {
            return descriptionId;
        }
        if (!isBlank(descriptionEn) && !containsCjk(descriptionEn)) return descriptionEn;
        if (!isBlank(description) && !containsCjk(description)) return description;
        return "";
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static boolean isValidId(String id) {
        return id != null && ID_PATTERN.matcher(id).matches();
    }

    /** 校验插件包内相对路径安全：禁止绝对路径、反斜杠、父目录穿越、空字节与非法控制字符。 */
    public static boolean isSafeRelativePath(String path) {
        if (path == null) return false;
        String p = path.trim();
        if (p.isEmpty() || p.length() > 240) return false;
        if (p.startsWith("/") || p.startsWith("\\") || p.contains("\\") || p.contains(":")) {
            return false;
        }
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c < 0x20 || c == 0x7F) return false;
        }
        String[] segments = p.split("/");
        if (segments.length == 0) return false;
        for (String seg : segments) {
            if (seg.isEmpty() || ".".equals(seg) || "..".equals(seg)) {
                return false;
            }
        }
        return true;
    }

    public static PluginManifest parse(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            throw new IllegalArgumentException("manifest.json is empty");
        }
        final JSONObject obj;
        try {
            obj = new JSONObject(rawJson);
        } catch (JSONException e) {
            throw new IllegalArgumentException("Invalid manifest.json syntax: " + e.getMessage(), e);
        }

        String id = obj.optString("id", "").trim();
        if (!isValidId(id)) {
            throw new IllegalArgumentException("Invalid plugin id: " + id);
        }

        String name = obj.optString("name", "").trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Missing plugin name");
        }
        String nameEn = obj.optString("nameEn", "").trim();
        String nameId = obj.optString("nameId", "").trim();

        String version = obj.optString("version", "").trim();
        if (version.isEmpty() || version.length() > 32) {
            throw new IllegalArgumentException("Invalid plugin version");
        }

        int bridgeVersion = obj.optInt("bridgeVersion", 1);
        if (bridgeVersion < 1 || bridgeVersion > SUPPORTED_BRIDGE_VERSION) {
            throw new IllegalArgumentException("Unsupported bridgeVersion: " + bridgeVersion);
        }

        String entry = obj.optString("entry", "index.html").trim();
        if (!isSafeRelativePath(entry) || !entry.toLowerCase(Locale.ROOT).endsWith(".html")) {
            throw new IllegalArgumentException("Invalid plugin entry: " + entry);
        }

        String platform = normalizePlatform(obj.optString("platform", "multi"));
        String rawThumb = obj.optString("thumbnail", "").trim();
        String thumbnail = isSafeThumbnailPath(rawThumb) ? rawThumb : "";

        String description = obj.optString("description", "").trim();
        String descriptionEn = obj.optString("descriptionEn", "").trim();
        String descriptionId = obj.optString("descriptionId", "").trim();
        String author = obj.optString("author", "").trim();

        List<String> perms = new ArrayList<>();
        JSONArray permArr = obj.optJSONArray("permissions");
        if (permArr != null) {
            for (int i = 0; i < permArr.length(); i++) {
                String p = permArr.optString(i, "").trim().toLowerCase(Locale.ROOT);
                if (!p.isEmpty() && KNOWN_PERMISSIONS.contains(p) && !perms.contains(p)) {
                    perms.add(p);
                }
            }
        }

        return new PluginManifest(
                id, name, nameEn, nameId, version, bridgeVersion, platform, entry, thumbnail,
                description, descriptionEn, descriptionId, author, perms);
    }

    public boolean hasPermission(String perm) {
        return perm != null && permissions.contains(perm.toLowerCase(Locale.ROOT));
    }

    public String displayName(boolean zh) {
        return displayName(zh ? LocaleHelper.LANG_ZH : LocaleHelper.LANG_EN);
    }

    public String displayName(String lang) {
        return pickName(lang, id, name, nameEn, nameId);
    }

    public String displayDescription(boolean zh) {
        return displayDescription(zh ? LocaleHelper.LANG_ZH : LocaleHelper.LANG_EN);
    }

    public String displayDescription(String lang) {
        return pickDescription(lang, description, descriptionEn, descriptionId);
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("nameEn", nameEn);
            if (!nameId.isEmpty()) o.put("nameId", nameId);
            o.put("version", version);
            o.put("bridgeVersion", bridgeVersion);
            o.put("platform", platform);
            o.put("entry", entry);
            if (!thumbnail.isEmpty()) o.put("thumbnail", thumbnail);
            o.put("description", description);
            o.put("descriptionEn", descriptionEn);
            if (!descriptionId.isEmpty()) o.put("descriptionId", descriptionId);
            o.put("author", author);
            JSONArray arr = new JSONArray();
            for (String p : permissions) arr.put(p);
            o.put("permissions", arr);
        } catch (JSONException ignored) {
        }
        return o;
    }
}
