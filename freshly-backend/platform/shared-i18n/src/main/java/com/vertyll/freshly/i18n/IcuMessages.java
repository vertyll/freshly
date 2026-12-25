package com.vertyll.freshly.i18n;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import com.ibm.icu.text.MessageFormat;
import com.ibm.icu.text.MessagePattern;
import com.ibm.icu.text.PluralRules;

/**
 * Checks ICU message patterns. The client renders them.
 *
 * <p>
 * ICU rather than {@code java.text.MessageFormat} because of plurals. Polish needs
 * {@code one}, {@code few} and {@code many}, selected by a rule on the last digits —
 * "1 stacja", "2 stacje", "5 stacji", "22 stacje". The JDK's {@code ChoiceFormat} picks a
 * branch by numeric threshold, so writing that rule out by hand is both unreadable and
 * wrong for 22. ICU carries the CLDR rules for every language it knows.
 *
 * <p>
 * Two further differences matter in practice. Arguments can be named, so a translator
 * sees <code>{min}</code> and <code>{max}</code> rather than <code>{0}</code> and
 * <code>{1}</code> and does not have to guess which is which. And an apostrophe only
 * escapes when it precedes a brace, so {@code "don't"} survives — under the JDK formatter
 * it silently renders as {@code "dont"}, in exactly the languages that use apostrophes.
 *
 * <p>
 * Static because a pattern is checked in three places that share nothing else: a module
 * declaring its defaults, an administrator saving an override, and a spreadsheet import
 * reporting what it refused.
 */
public final class IcuMessages {
    private static final List<String> PLURAL_FORMS = List.of("zero", "one", "two", "few", "many", "other");

    private IcuMessages() {
    }

    /**
     * The reason this pattern will not compile, or empty when it will.
     *
     * <p>
     * Returns the reason rather than throwing because the import path shows it to whoever
     * uploaded the file, one row at a time, and has to keep going.
     */
    public static Optional<String> validate(String languageTag, String pattern) {
        try {
            new MessageFormat(pattern, localeOf(languageTag));
            return requiredPluralForms(languageTag, pattern)
                .map(forms -> "a plural in " + languageTag + " must have the forms " + forms);
        } catch (IllegalArgumentException malformed) {
            return Optional.of(reasonOf(malformed));
        }
    }

    /**
     * The placeholder names a pattern uses, positional ones included as {@code "0"}, {@code "1"}.
     *
     * @throws IllegalArgumentException for a pattern that does not compile. Callers validate
     *     first; reaching this with a malformed pattern is a caller that skipped
     *     {@link #validate}, and an empty set would pass it off as a pattern with no
     *     placeholders.
     */
    public static Set<String> argumentsOf(String languageTag, String pattern) {
        return Set.copyOf(new MessageFormat(pattern, localeOf(languageTag)).getArgumentNames());
    }

    /**
     * The forms a plural of the message must have, when it has others, such as {@code few} without {@code many} in
     * Polish; empty when every plural is right. A plural of {@code other} alone is right too: its wording does not
     * depend on the number.
     */
    private static Optional<String> requiredPluralForms(String languageTag, String message) {
        MessagePattern pattern = new MessagePattern(message);
        for (int index = 0; index < pattern.countParts(); index++) {
            MessagePattern.Part part = pattern.getPart(index);
            if (part.getType() == MessagePattern.Part.Type.ARG_START && part.getArgType().hasPluralStyle()) {
                Set<String> used = formsOf(pattern, index);
                List<String> required = formsIn(languageTag, part.getArgType());
                if (!used.equals(Set.of(PluralRules.KEYWORD_OTHER)) && !used.equals(Set.copyOf(required))) {
                    return Optional.of(String.join(", ", required));
                }
            }
        }
        return Optional.empty();
    }

    private static List<String> formsIn(String languageTag, MessagePattern.ArgType plural) {
        PluralRules.PluralType type = plural == MessagePattern.ArgType.SELECTORDINAL ? PluralRules.PluralType.ORDINAL
                : PluralRules.PluralType.CARDINAL;
        Set<String> forms = PluralRules.forLocale(Locale.forLanguageTag(languageTag), type).getKeywords();
        return PLURAL_FORMS.stream().filter(forms::contains).toList();
    }

    // The forms written out in the plural that starts at the part, without exact numbers such as =0.
    private static Set<String> formsOf(MessagePattern pattern, int start) {
        Set<String> forms = new HashSet<>();
        int limit = pattern.getLimitPartIndex(start);
        int index = start + 1;
        while (index < limit) {
            MessagePattern.Part part = pattern.getPart(index);
            if (part.getType() == MessagePattern.Part.Type.ARG_SELECTOR
                    && pattern.getSubstring(part).charAt(0) != '=') {
                forms.add(pattern.getSubstring(part));
            }
            boolean nested = part.getType() == MessagePattern.Part.Type.MSG_START;
            index = (nested ? pattern.getLimitPartIndex(index) : index) + 1;
        }
        return forms;
    }

    private static Locale localeOf(String languageTag) {
        return Locale.forLanguageTag(languageTag);
    }

    private static String reasonOf(IllegalArgumentException malformed) {
        String message = malformed.getMessage();
        return message == null ? malformed.toString() : message;
    }
}
