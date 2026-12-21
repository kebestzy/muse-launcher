package com.seekstars.muselauncher;

import android.content.Context;

/** Stable account-avatar palette shared by native tiles and launcher shortcuts. */
final class AvatarColors {
    static final String BLUE = "blue";

    private static final String[] IDS = {
            BLUE, "violet", "pink", "orange", "amber", "green", "teal", "red"
    };
    private static final int[] COLORS = {
            0xFF2F7CF6, 0xFF7C3AED, 0xFFDB2777, 0xFFC2410C,
            0xFFB45309, 0xFF15803D, 0xFF0F766E, 0xFFDC2626
    };
    private static final int[] LABELS = {
            R.string.avatar_color_blue, R.string.avatar_color_violet,
            R.string.avatar_color_pink, R.string.avatar_color_orange,
            R.string.avatar_color_amber, R.string.avatar_color_green,
            R.string.avatar_color_teal, R.string.avatar_color_red
    };

    private AvatarColors() { }

    static int size() { return IDS.length; }

    static String idAt(int index) {
        return index >= 0 && index < IDS.length ? IDS[index] : BLUE;
    }

    static int color(String id) {
        int index = indexOf(id);
        return COLORS[index < 0 ? 0 : index];
    }

    static int labelRes(String id) {
        int index = indexOf(id);
        return LABELS[index < 0 ? 0 : index];
    }

    static String normalize(String id) {
        int index = indexOf(id);
        return IDS[index < 0 ? 0 : index];
    }

    static String contentDescription(Context context, String id, boolean selected) {
        return context.getString(selected ? R.string.avatar_color_option_selected
                        : R.string.avatar_color_option,
                context.getString(labelRes(id)));
    }

    private static int indexOf(String id) {
        if (id == null) return -1;
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(id)) return i;
        }
        return -1;
    }
}
