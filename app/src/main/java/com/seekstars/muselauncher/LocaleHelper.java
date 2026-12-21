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
