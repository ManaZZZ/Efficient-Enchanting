package efficient.enchanting.client;

import net.minecraft.client.resources.language.I18n;

/** All wording lives in assets/efficient-enchanting/lang, so that a resource pack or a language file can translate it. */
public final class EeText {
    private static final String PREFIX = "efficient-enchanting.";
    private EeText() {}
    public static String tr(String key, Object... args) { return I18n.get(PREFIX + key, args); }
}
