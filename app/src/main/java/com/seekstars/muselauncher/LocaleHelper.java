package com.seekstars.muselauncher;

import android.app.LocaleManager;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * 应用内多语言切换与规范化工具。
 *
 * <p>支持的偏好值：
 * <ul>
 *   <li>{@link #LANG_SYSTEM}：跟随系统（系统为中文时显示简体中文，系统为印尼语时显示印尼语，其余回退英文）</li>
 *   <li>{@link #LANG_ZH}：简体中文</li>
 *   <li>{@link #LANG_EN}：English</li>
 *   <li>{@link #LANG_ID}：Bahasa Indonesia</li>
 * </ul>
 * 后续扩展其他语言时，只需新增 {@code res/values-<lang>/strings.xml} 并在本类登记即可。
 */
public final class LocaleHelper {
    public static final String LANG_SYSTEM = "system";
    public static final String LANG_ZH = "zh";
    public static final String LANG_EN = "en";
    public static final String LANG_ID = "id";

    private LocaleHelper() {}

    /** 将存储或输入的语言代码规范化为 system / zh / en / id。 */
    public static String normalize(String raw) {
        if (raw == null) return LANG_SYSTEM;
        String s = raw.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (s.isEmpty() || LANG_SYSTEM.equals(s) || "auto".equals(s) || "default".equals(s)) {
            return LANG_SYSTEM;
        }
        if (s.equals(LANG_ZH) || s.startsWith("zh-")) {
            return LANG_ZH;
        }
        if (s.equals(LANG_EN) || s.startsWith("en-")) {
            return LANG_EN;
        }
        if (s.equals(LANG_ID) || s.startsWith("id-")) {
            return LANG_ID;
        }
        return LANG_SYSTEM;
    }

    /** 结合系统语言标签，解析最终生效的语言（zh、en 或 id）。 */
    public static String resolveEffectiveLanguage(String pref, String systemLanguageTag) {
        String norm = normalize(pref);
        if (LANG_ZH.equals(norm)) return LANG_ZH;
        if (LANG_EN.equals(norm)) return LANG_EN;
        if (LANG_ID.equals(norm)) return LANG_ID;
        if (systemLanguageTag != null) {
            String sys = systemLanguageTag.trim().toLowerCase(Locale.ROOT).replace('_', '-');
            if (sys.equals(LANG_ZH) || sys.startsWith("zh-")) {
                return LANG_ZH;
            }
            if (sys.equals(LANG_ID) || sys.startsWith("id-")) {
                return LANG_ID;
            }
        }
        return LANG_EN;
    }

    /**
     * 三语（中/英/印尼）内联文案选择器：中文返回 zh，印尼语返回 id，其余（含 system/未知）返回 en。
     * 目标语言为空时按 en -> zh -> id 顺序回退，均为空时返回空串。
     */
    public static String pick(String lang, String zh, String en, String id) {
        String norm = normalize(lang);
        if (LANG_ZH.equals(norm)) {
            if (zh != null) return zh;
            return en != null ? en : (id != null ? id : "");
        }
        if (LANG_ID.equals(norm)) {
            if (id != null) return id;
            return en != null ? en : (zh != null ? zh : "");
        }
        if (en != null) return en;
        return zh != null ? zh : (id != null ? id : "");
    }

    /** 判断规范化后的语言是否为简体中文。 */
    public static boolean isChinese(String lang) {
        return LANG_ZH.equals(normalize(lang));
    }

    /** 判断规范化后的语言是否为印尼语。 */
    public static boolean isIndonesian(String lang) {
        return LANG_ID.equals(normalize(lang));
    }

    /**
     * 将内部异常信息（英文技术文案）按当前语言翻译后展示给用户。
     * store/helper 中的 IOException 字面量是稳定的英文 key；这里按语言映射为
     * zh/en/id，未知信息原样返回，技术专有名词（HTTP 码、路径、id）保留不动。
     */
    public static String localizeErrorMessage(String lang, String message) {
        String norm = normalize(lang);
        if (message == null || message.isEmpty() || LANG_EN.equals(norm)) return message;
        String zh = null, id = null;
        switch (message) {
            case "Invalid plugin id": id = "ID plugin tidak valid"; zh = "插件 ID 无效"; break;
            case "Plugin zip file not found": id = "File ZIP plugin tidak ditemukan"; zh = "未找到插件 ZIP 文件"; break;
            case "Plugin SHA-256 mismatch": id = "Checksum SHA-256 plugin tidak cocok"; zh = "插件 SHA-256 校验不匹配"; break;
            case "Plugin archive is missing manifest.json": id = "Arsip plugin tidak memiliki manifest.json"; zh = "插件压缩包缺少 manifest.json"; break;
            case "manifest.json is too large": id = "Ukuran manifest.json terlalu besar"; zh = "manifest.json 过大"; break;
            case "Plugin zip exceeds size limit": id = "Ukuran ZIP plugin melebihi batas"; zh = "插件 ZIP 超出大小限制"; break;
            case "Plugin archive exceeds maximum size": id = "Arsip plugin melebihi ukuran maksimum"; zh = "插件压缩包超出最大尺寸"; break;
            case "Plugin archive contains too many files": id = "Arsip plugin berisi terlalu banyak file"; zh = "插件压缩包文件过多"; break;
            case "Plugin archive exceeds uncompressed size limit": id = "Ukuran arsip plugin setelah diekstrak melebihi batas"; zh = "插件压缩包解压后超出大小限制"; break;
            case "Entered entry file not found": id = "File entri plugin tidak ditemukan"; zh = "未找到插件入口文件"; break;
            case "Declared entry file not found": id = "File entri yang dideklarasikan tidak ditemukan"; zh = "未找到声明的入口文件"; break;
            case "Failed to install plugin files": id = "Gagal memasang file plugin"; zh = "安装插件文件失败"; break;
            case "Installed plugin verification failed": id = "Verifikasi plugin terpasang gagal"; zh = "已安装插件校验失败"; break;
            case "Failed to prepare plugin update": id = "Gagal menyiapkan pembaruan plugin"; zh = "准备插件更新失败"; break;
            case "Catalog URL must use HTTPS": id = "URL katalog harus memakai HTTPS"; zh = "目录 URL 必须使用 HTTPS"; break;
            case "Catalog response too large": id = "Respons katalog terlalu besar"; zh = "目录响应过大"; break;
            case "Thumbnail URL must use HTTPS": id = "URL thumbnail harus memakai HTTPS"; zh = "缩略图 URL 必须使用 HTTPS"; break;
            case "Thumbnail exceeds 512 KB limit": id = "Thumbnail melebihi batas 512 KB"; zh = "缩略图超出 512 KB 限制"; break;
            case "Plugin download URL must use HTTPS": id = "URL unduhan plugin harus memakai HTTPS"; zh = "插件下载 URL 必须使用 HTTPS"; break;
            case "Plugin zip file not found": id = "File ZIP plugin tidak ditemukan"; zh = "未找到插件 ZIP 文件"; break;
            case "Cannot create plugin staging directory": id = "Tidak dapat membuat direktori staging plugin"; zh = "无法创建插件暂存目录"; break;
            case "Cannot create extract directory": id = "Tidak dapat membuat direktori ekstraksi"; zh = "无法创建解压目录"; break;
            case "Cannot create download dir": id = "Tidak dapat membuat direktori unduhan"; zh = "无法创建下载目录"; break;
            case "Cannot create parent directory": id = "Tidak dapat membuat direktori induk"; zh = "无法创建父目录"; break;
            case "Failed to create directory": id = "Gagal membuat direktori"; zh = "创建目录失败"; break;
            case "File too large": id = "File terlalu besar"; zh = "文件过大"; break;
            case "Not a valid ZIP archive": id = "Bukan arsip ZIP yang valid"; zh = "不是有效的 ZIP 压缩包"; break;
            case "Null zip stream": id = "Stream ZIP kosong"; zh = "ZIP 流为空"; break;
            case "SHA-256 unavailable": id = "SHA-256 tidak tersedia"; zh = "SHA-256 不可用"; break;
            case "Workflow goal cannot be empty": id = "Tujuan alur kerja tidak boleh kosong"; zh = "工作流目标不能为空"; break;
            case "Workflow not initialized": id = "Alur kerja belum diinisialisasi"; zh = "工作流未初始化"; break;
            case "Workflow not found": id = "Alur kerja tidak ditemukan"; zh = "未找到工作流"; break;
            case "Invalid workflow.json": id = "workflow.json tidak valid"; zh = "workflow.json 无效"; break;
            case "Failed to serialize workflow.json": id = "Gagal menyimpan workflow.json"; zh = "序列化 workflow.json 失败"; break;
            case "Failed to save workflow.json": id = "Gagal menyimpan workflow.json"; zh = "保存 workflow.json 失败"; break;
            case "Missing verdict JSON block": id = "Blok JSON verdict tidak ditemukan"; zh = "缺少裁决 JSON 代码块"; break;
            case "No valid DAG JSON found": id = "Tidak ditemukan JSON DAG yang valid"; zh = "未找到有效的 DAG JSON"; break;
            case "Invalid DAG JSON": id = "JSON DAG tidak valid"; zh = "DAG JSON 无效"; break;
            case "DAG must contain at least 1 node": id = "DAG harus memiliki minimal 1 node"; zh = "DAG 至少需要 1 个节点"; break;
            case "DAG exceeds max node limit": id = "DAG melebihi batas jumlah node"; zh = "DAG 超出节点上限"; break;
            case "Workspace not found": id = "Ruang kerja tidak ditemukan"; zh = "未找到工作区"; break;
            case "Source file does not exist": id = "File sumber tidak ada"; zh = "源文件不存在"; break;
            case "Archive file does not exist": id = "File arsip tidak ada"; zh = "压缩包文件不存在"; break;
            case "Text content is empty": id = "Konten teks kosong"; zh = "文本内容为空"; break;
            case "Note exceeds size limit": id = "Catatan melebihi batas ukuran"; zh = "笔记超出大小限制"; break;
            case "No available files in shared workspace": id = "Tidak ada file yang tersedia di ruang kerja bersama"; zh = "共享工作区暂无可用文件"; break;
            case "Archive contains oversized file": id = "Arsip berisi file yang terlalu besar"; zh = "压缩包包含超大文件"; break;
            case "Archive total size exceeds safety limit": id = "Total ukuran arsip melebihi batas keamanan"; zh = "压缩包总大小超出安全上限"; break;
            case "Archive missing manifest.json": id = "Arsip tidak memiliki manifest.json"; zh = "压缩包缺少 manifest.json"; break;
            case "Extracted archive size exceeds safety limit": id = "Ukuran arsip hasil ekstraksi melebihi batas keamanan"; zh = "解压结果超出安全上限"; break;
            case "At least 1 participating account must be selected": id = "Minimal 1 akun peserta harus dipilih"; zh = "至少需选择 1 个参与账号"; break;
            case "At least 1 valid participating account must be selected": id = "Minimal 1 akun peserta yang valid harus dipilih"; zh = "至少需选择 1 个有效参与账号"; break;
            case "Failed to serialize workspace index": id = "Gagal menyimpan indeks ruang kerja"; zh = "工作区索引序列化失败"; break;
            case "Failed to serialize manifest": id = "Gagal menyimpan manifest"; zh = "清单序列化失败"; break;
            case "Invalid manifest.json": id = "manifest.json tidak valid"; zh = "manifest.json 无效"; break;
            case "Empty zip entry name": id = "Nama entri ZIP kosong"; zh = "ZIP 条目名为空"; break;
            case "Stream exceeds safety limit": id = "Stream melebihi batas keamanan"; zh = "流超出安全上限"; break;
            case "Unable to create directory": id = "Tidak dapat membuat direktori"; zh = "无法创建目录"; break;
            case "Release metadata too large": id = "Metadata rilis terlalu besar"; zh = "发行元数据过大"; break;
            case "Invalid release JSON": id = "JSON rilis tidak valid"; zh = "发行 JSON 无效"; break;
            case "Cannot create updates dir": id = "Tidak dapat membuat direktori pembaruan"; zh = "无法创建更新目录"; break;
            case "Downloaded file is not a valid APK": id = "File yang diunduh bukan APK yang valid"; zh = "下载的文件不是有效的 APK"; break;
            case "Failed to finalize APK file": id = "Gagal menyelesaikan file APK"; zh = "完成 APK 文件失败"; break;
            case "Checksum file too large": id = "File checksum terlalu besar"; zh = "校验文件过大"; break;
            case "Invalid checksum file": id = "File checksum tidak valid"; zh = "校验文件无效"; break;
            case "Redirect without Location": id = "Pengalihan tanpa header Location"; zh = "重定向缺少 Location 头"; break;
            case "Too many redirects": id = "Terlalu banyak pengalihan"; zh = "重定向次数过多"; break;
            case "Empty download response": id = "Respons unduhan kosong"; zh = "下载响应为空"; break;
            case "Cannot read selected file": id = "Tidak dapat membaca file yang dipilih"; zh = "无法读取所选文件"; break;
            case "Unable to open output stream": id = "Tidak dapat membuka stream output"; zh = "无法打开输出流"; break;
            case "Unable to open archive": id = "Tidak dapat membuka arsip"; zh = "无法打开压缩包"; break;
            case "Invalid data URL": id = "URL data tidak valid"; zh = "data URL 无效"; break;
            case "Avatar file too large or import cancelled": id = "File avatar terlalu besar atau impor dibatalkan"; zh = "头像文件过大或导入已取消"; break;
            case "Cannot create merged pool dir": id = "Tidak dapat membuat direktori grup gabungan"; zh = "无法创建合并组目录"; break;
            case "Cannot create handoff dir": id = "Tidak dapat membuat direktori handoff"; zh = "无法创建交接目录"; break;
            case "Failed to write merged_pools.json": id = "Gagal menulis merged_pools.json"; zh = "写入 merged_pools.json 失败"; break;
            case "Serialize merged_pools.json failed": id = "Gagal menyimpan merged_pools.json"; zh = "序列化 merged_pools.json 失败"; break;
            default:
                break;
        }
        if (LANG_ID.equals(norm) && id != null) return id;
        if (LANG_ZH.equals(norm) && zh != null) return zh;
        if (message.startsWith("Invalid plugin id: ")) {
            String rest = message.substring("Invalid plugin id: ".length());
            if (LANG_ID.equals(norm)) return "ID plugin tidak valid: " + rest;
            if (LANG_ZH.equals(norm)) return "插件 ID 无效：" + rest;
        }
        if (message.startsWith("Workspace not found: ")) {
            String rest = message.substring("Workspace not found: ".length());
            if (LANG_ID.equals(norm)) return "Ruang kerja tidak ditemukan: " + rest;
            if (LANG_ZH.equals(norm)) return "未找到工作区：" + rest;
        }
        if (message.startsWith("Declared entry file not found: ")) {
            String rest = message.substring("Declared entry file not found: ".length());
            if (LANG_ID.equals(norm)) return "File entri yang dideklarasikan tidak ditemukan: " + rest;
            if (LANG_ZH.equals(norm)) return "未找到声明的入口文件：" + rest;
        }
        if (message.startsWith("Cannot create merged pool dir: ")) {
            String rest = message.substring("Cannot create merged pool dir: ".length());
            if (LANG_ID.equals(norm)) return "Tidak dapat membuat direktori grup gabungan: " + rest;
            if (LANG_ZH.equals(norm)) return "无法创建合并组目录：" + rest;
        }
        if (message.startsWith("Cannot create handoff dir: ")) {
            String rest = message.substring("Cannot create handoff dir: ".length());
            if (LANG_ID.equals(norm)) return "Tidak dapat membuat direktori handoff: " + rest;
            if (LANG_ZH.equals(norm)) return "无法创建交接目录：" + rest;
        }
        if (message.startsWith("Unable to create directory: ")) {
            String rest = message.substring("Unable to create directory: ".length());
            if (LANG_ID.equals(norm)) return "Tidak dapat membuat direktori: " + rest;
            if (LANG_ZH.equals(norm)) return "无法创建目录：" + rest;
        }
        if (message.startsWith("Zip Slip blocked: ")) {
            String rest = message.substring("Zip Slip blocked: ".length());
            if (LANG_ID.equals(norm)) return "Zip Slip diblokir: " + rest;
            if (LANG_ZH.equals(norm)) return "已阻止 Zip Slip：" + rest;
        }
        if (message.startsWith("Plugin SHA-256 mismatch")) {
            if (LANG_ID.equals(norm)) return "Checksum SHA-256 plugin tidak cocok";
            if (LANG_ZH.equals(norm)) return "插件 SHA-256 校验不匹配";
        }
        if (message.startsWith("File too large: ")) {
            String rest = message.substring("File too large: ".length());
            if (LANG_ID.equals(norm)) return "File terlalu besar: " + rest;
            if (LANG_ZH.equals(norm)) return "文件过大：" + rest;
        }
        if (message.startsWith("Failed to create directory: ")) {
            String rest = message.substring("Failed to create directory: ".length());
            if (LANG_ID.equals(norm)) return "Gagal membuat direktori: " + rest;
            if (LANG_ZH.equals(norm)) return "创建目录失败：" + rest;
        }
        if (message.startsWith("Unsafe file entry: ")) {
            String rest = message.substring("Unsafe file entry: ".length());
            if (LANG_ID.equals(norm)) return "Entri file tidak aman: " + rest;
            if (LANG_ZH.equals(norm)) return "不安全的文件条目：" + rest;
        }
        if (message.startsWith("Unsafe zip entry path: ")) {
            String rest = message.substring("Unsafe zip entry path: ".length());
            if (LANG_ID.equals(norm)) return "Path entri ZIP tidak aman: " + rest;
            if (LANG_ZH.equals(norm)) return "不安全的 ZIP 路径：" + rest;
        }
        if (message.startsWith("Zip traversal detected: ")) {
            String rest = message.substring("Zip traversal detected: ".length());
            if (LANG_ID.equals(norm)) return "Zip traversal terdeteksi: " + rest;
            if (LANG_ZH.equals(norm)) return "检测到 ZIP 穿越：" + rest;
        }
        if (message.startsWith("Control char in zip entry: ")) {
            String rest = message.substring("Control char in zip entry: ".length());
            if (LANG_ID.equals(norm)) return "Karakter kontrol di entri ZIP: " + rest;
            if (LANG_ZH.equals(norm)) return "ZIP 条目含控制字符：" + rest;
        }
        if (message.startsWith("Missing archived file: ")) {
            String rest = message.substring("Missing archived file: ".length());
            if (LANG_ID.equals(norm)) return "File arsip hilang: " + rest;
            if (LANG_ZH.equals(norm)) return "缺少归档文件：" + rest;
        }
        if (message.startsWith("Invalid verdict: ")) {
            String rest = message.substring("Invalid verdict: ".length());
            if (LANG_ID.equals(norm)) return "Verdict tidak valid: " + rest;
            if (LANG_ZH.equals(norm)) return "裁决无效：" + rest;
        }
        if (message.startsWith("Invalid verdict JSON: ")) {
            String rest = message.substring("Invalid verdict JSON: ".length());
            if (LANG_ID.equals(norm)) return "JSON verdict tidak valid: " + rest;
            if (LANG_ZH.equals(norm)) return "裁决 JSON 无效：" + rest;
        }
        if (message.startsWith("Invalid DAG JSON: ")) {
            String rest = message.substring("Invalid DAG JSON: ".length());
            if (LANG_ID.equals(norm)) return "JSON DAG tidak valid: " + rest;
            if (LANG_ZH.equals(norm)) return "DAG JSON 无效：" + rest;
        }
        if (message.startsWith("Node not found: ")) {
            String rest = message.substring("Node not found: ".length());
            if (LANG_ID.equals(norm)) return "Node tidak ditemukan: " + rest;
            if (LANG_ZH.equals(norm)) return "未找到节点：" + rest;
        }
        if (message.startsWith("Cycle detected involving node ")) {
            String rest = message.substring("Cycle detected involving node ".length());
            if (LANG_ID.equals(norm)) return "Siklus terdeteksi melibatkan node " + rest;
            if (LANG_ZH.equals(norm)) return "检测到循环，涉及节点 " + rest;
        }
        if (message.startsWith("Missing dependency ")) {
            String rest = message.substring("Missing dependency ".length());
            if (LANG_ID.equals(norm)) return "Dependensi hilang " + rest;
            if (LANG_ZH.equals(norm)) return "缺失依赖 " + rest;
        }
        if (message.startsWith("Self dependency on ")) {
            String rest = message.substring("Self dependency on ".length());
            if (LANG_ID.equals(norm)) return "Dependensi ke diri sendiri pada " + rest;
            if (LANG_ZH.equals(norm)) return "自依赖于 " + rest;
        }
        if (message.startsWith("Duplicate node_id: ")) {
            String rest = message.substring("Duplicate node_id: ".length());
            if (LANG_ID.equals(norm)) return "node_id duplikat: " + rest;
            if (LANG_ZH.equals(norm)) return "重复 node_id：" + rest;
        }
        if (message.startsWith("Invalid workflow.json: ")) {
            String rest = message.substring("Invalid workflow.json: ".length());
            if (LANG_ID.equals(norm)) return "workflow.json tidak valid: " + rest;
            if (LANG_ZH.equals(norm)) return "workflow.json 无效：" + rest;
        }
        if (message.startsWith("Invalid manifest.json")) {
            int idx = message.indexOf(':');
            String rest = idx >= 0 ? message.substring(idx + 1).trim() : "";
            if (LANG_ID.equals(norm)) return rest.isEmpty() ? "manifest.json tidak valid" : "manifest.json tidak valid: " + rest;
            if (LANG_ZH.equals(norm)) return rest.isEmpty() ? "manifest.json 无效" : "manifest.json 无效：" + rest;
        }
        if (message.startsWith("Unsupported manifest schemaVersion: ")) {
            String rest = message.substring("Unsupported manifest schemaVersion: ".length());
            if (LANG_ID.equals(norm)) return "Versi skema manifest tidak didukung: " + rest;
            if (LANG_ZH.equals(norm)) return "不支持的清单 schemaVersion：" + rest;
        }
        if (message.startsWith("Unsafe storedName in manifest: ")) {
            String rest = message.substring("Unsafe storedName in manifest: ".length());
            if (LANG_ID.equals(norm)) return "storedName tidak aman di manifest: " + rest;
            if (LANG_ZH.equals(norm)) return "清单 storedName 不安全：" + rest;
        }
        if (message.startsWith("Reached max replan limit")) {
            if (LANG_ID.equals(norm)) return "Batas replan maksimum tercapai";
            if (LANG_ZH.equals(norm)) return "已达到最大重规划次数";
        }
        if (message.startsWith("Sub-DAG contains no new unfinished nodes")) {
            if (LANG_ID.equals(norm)) return "Sub-DAG tidak berisi node belum selesai yang baru";
            if (LANG_ZH.equals(norm)) return "子 DAG 无新的未完成节点";
        }
        if (message.startsWith("Merged DAG exceeds max node limit")) {
            if (LANG_ID.equals(norm)) return "DAG gabungan melebihi batas node";
            if (LANG_ZH.equals(norm)) return "合并后的 DAG 超出节点上限";
        }
        return message;
    }

    /** 转为 AppCompatDelegate.setApplicationLocales 使用的 LocaleListCompat。 */
    public static LocaleListCompat toLocaleListCompat(String pref) {
        String norm = normalize(pref);
        if (LANG_ZH.equals(norm)) {
            return LocaleListCompat.forLanguageTags("zh");
        }
        if (LANG_EN.equals(norm)) {
            return LocaleListCompat.forLanguageTags("en");
        }
        if (LANG_ID.equals(norm)) {
            return LocaleListCompat.forLanguageTags("id");
        }
        return LocaleListCompat.getEmptyLocaleList();
    }

    /** 将规范化后的语言映射为具体 Locale（用于资源配置与 LocaleList）。 */
    public static Locale toLocale(String lang) {
        String norm = normalize(lang);
        if (LANG_ZH.equals(norm)) return Locale.SIMPLIFIED_CHINESE;
        if (LANG_ID.equals(norm)) return new Locale("id", "ID");
        return Locale.ENGLISH;
    }

    /** 读取 Context 资源里的系统首选语言标签；异常时返回 null。 */
    private static String systemLanguageTag(Context context) {
        try {
            if (context == null || context.getResources() == null) return null;
            Configuration cfg = context.getResources().getConfiguration();
            if (cfg == null) return null;
            android.os.LocaleList locales = cfg.getLocales();
            if (locales == null || locales.isEmpty()) return null;
            Locale first = locales.get(0);
            return first != null ? first.toLanguageTag() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * 用已保存的界面语言包装 Context（供 Activity#attachBaseContext 调用，不做最终 attach）。
     * 调用方必须把返回值交给 super.attachBaseContext(...)（即 AppCompat 的 attachBaseContext2），
     * 让 AppCompat 在此基础上叠加自己的 override；直接 attach 包装后的 Context 会被
     * AppCompat 用应用级 configuration 覆盖回系统语言。
     * 同时设置进程默认 Locale，保证未走资源配置的代码路径也拿到目标语言。
     */
    public static Context wrapContextForAttach(Context base) {
        if (base == null) return null;
        try {
            String pref = AccountsStore.readStoredLanguage(base);
            String effective = resolveEffectiveLanguage(pref, systemLanguageTag(base));
            Locale locale = toLocale(effective);
            Locale.setDefault(locale);
            Configuration cfg = new Configuration(base.getResources().getConfiguration());
            cfg.setLocales(new android.os.LocaleList(locale));
            cfg.setLocale(locale);
            return base.createConfigurationContext(cfg);
        } catch (Exception ignored) {
            return base;
        }
    }

    /**
     * 用已保存的界面语言包装 Context（供 attachBaseContext 之外本地 inflate 使用）。
     * 这样 XML 资源在首次 inflate 时就是用户所选语言，不依赖系统/AppCompat 的异步切换。
     */
    public static Context wrapContext(Context base) {
        return wrapContextForAttach(base);
    }

    /**
     * 将给定 Configuration 的语言改为当前界面语言偏好指向的 Locale。
     * 供 themedContext() 等本地 configuration 叠加层使用，避免 drawer/dialog 始终回退系统语言。
     */
    public static void applyLocaleToConfiguration(Configuration cfg, String pref) {
        if (cfg == null) return;
        try {
            Locale locale = toLocale(resolveEffectiveLanguage(
                    pref, cfg.getLocales() != null && !cfg.getLocales().isEmpty()
                            ? cfg.getLocales().get(0).toLanguageTag() : null));
            Locale.setDefault(locale);
            cfg.setLocales(new android.os.LocaleList(locale));
            cfg.setLocale(locale);
        } catch (Exception ignored) {
            // 保持原 configuration 不变
        }
    }

    /** Android 13+ 读取框架 per-app locale；非 13+ 或异常返回 null。 */
    private static LocaleListCompat frameworkLocales(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && context != null) {
            try {
                LocaleManager lm = context.getSystemService(LocaleManager.class);
                if (lm != null) {
                    android.os.LocaleList cur = lm.getApplicationLocales();
                    return LocaleListCompat.forLanguageTags(
                            cur != null ? cur.toLanguageTags() : "");
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * 应用语言设置（带 Context 重载）。Android 13+ 直接调用框架 LocaleManager，
     * 避免 AppCompat 在首个 Activity 的 super.onCreate 之前找不到活动 delegate 而静默失效。
     * 必须在 super.onCreate() 之后调用；attachBaseContext 阶段的调用会被框架忽略。
     */
    public static boolean applyLanguage(Context context, String pref) {
        try { Locale.setDefault(toLocale(pref)); } catch (Exception ignored) {}
        LocaleListCompat target = toLocaleListCompat(pref);
        LocaleListCompat current = frameworkLocales(context);
        if (current == null) current = AppCompatDelegate.getApplicationLocales();
        if (target.toLanguageTags().equals(current.toLanguageTags())) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && context != null) {
            try {
                LocaleManager lm = context.getSystemService(LocaleManager.class);
                if (lm != null) {
                    lm.setApplicationLocales(
                            android.os.LocaleList.forLanguageTags(target.toLanguageTags()));
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        AppCompatDelegate.setApplicationLocales(target);
        return true;
    }

    /** 应用语言设置；仅在目标语言列表与当前不一致时触发切换，避免无谓重建。 */
    public static boolean applyLanguage(String pref) {
        LocaleListCompat target = toLocaleListCompat(pref);
        LocaleListCompat current = AppCompatDelegate.getApplicationLocales();
        if (target.toLanguageTags().equals(current.toLanguageTags())) {
            return false;
        }
        AppCompatDelegate.setApplicationLocales(target);
        return true;
    }
}
