package com.xbank.harness.security;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PiiMaskerFilter {

    private static final Pattern EMAIL = Pattern.compile(
            "\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern UAE_IBAN = Pattern.compile("\\bAE\\d{21}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern UAE_MOBILE = Pattern.compile("(?<!\\d)(?:\\+971|00971|0)?5\\d{8}(?!\\d)");
    private static final Pattern CARD_PAN = Pattern.compile("\\b(?:\\d[ -]?){13,19}\\b");

    public String mask(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }

        String masked = EMAIL.matcher(input).replaceAll("[MASKED_EMAIL]");
        masked = UAE_IBAN.matcher(masked).replaceAll("[MASKED_IBAN]");
        masked = UAE_MOBILE.matcher(masked).replaceAll("[MASKED_PHONE]");
        return maskCardNumbers(masked);
    }

    private String maskCardNumbers(String input) {
        Matcher matcher = CARD_PAN.matcher(input);
        StringBuffer masked = new StringBuffer();
        while (matcher.find()) {
            String candidate = matcher.group();
            String digits = candidate.replaceAll("\\D", "");
            if (digits.length() < 13 || digits.length() > 19) {
                matcher.appendReplacement(masked, Matcher.quoteReplacement(candidate));
                continue;
            }
            String lastFour = digits.substring(digits.length() - 4);
            matcher.appendReplacement(masked, Matcher.quoteReplacement("[MASKED_PAN:" + lastFour + "]"));
        }
        matcher.appendTail(masked);
        return masked.toString();
    }
}
