package com.bbcinema.config;

import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class I18n {

    public static final Locale VIETNAMESE = Locale.forLanguageTag("vi");
    private static MessageSource messages;

    public I18n(MessageSource messageSource) {
        I18n.messages = messageSource;
    }

    public static String t(String key, String fallback, Object... args) {
        if (messages == null) {
            return fallback;
        }
        try {
            return messages.getMessage(key, args.length == 0 ? null : args, currentLocale());
        } catch (NoSuchMessageException e) {
            return fallback;
        }
    }

    public static String label(Enum<?> value, String vietnamese) {
        return t("enum." + value.getDeclaringClass().getSimpleName() + "." + value.name(), vietnamese);
    }

    public static boolean isEnglish() {
        return "en".equals(currentLocale().getLanguage());
    }

    public static Locale currentLocale() {
        return LocaleContextHolder.getLocaleContext() != null && LocaleContextHolder.getLocaleContext().getLocale() != null
                ? LocaleContextHolder.getLocaleContext().getLocale() : VIETNAMESE;
    }
}
