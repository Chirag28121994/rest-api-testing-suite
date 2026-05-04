package com.api.framework.enums;

import lombok.Getter;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/** Supported API language / locale codes (IETF BCP-47). */
@Getter
public enum Language {
    ENGLISH("en", "en-US"),
    FRENCH("fr", "fr-FR"),
    GERMAN("de", "de-DE"),
    SPANISH("es", "es-ES"),
    PORTUGUESE("pt", "pt-BR"),
    JAPANESE("ja", "ja-JP"),
    CHINESE_SIMPLIFIED("zh", "zh-CN"),
    ARABIC("ar", "ar-SA"),
    HINDI("hi", "hi-IN");

    private final String code;
    private final String locale;

    Language(String code, String locale) {
        this.code = code;
        this.locale = locale;
    }

    @NotNull
    @Contract(pure = true)
    public String getAcceptLanguageHeader() { return locale + "," + code + ";q=0.9"; }

    @NotNull
    public static Language fromString(String value) {
        for (Language l : values()) {
            if (l.code.equalsIgnoreCase(value) || l.locale.equalsIgnoreCase(value)) return l;
        }
        return ENGLISH;
        //throw new IllegalArgumentException("Unknown language: " + value);
    }
}
