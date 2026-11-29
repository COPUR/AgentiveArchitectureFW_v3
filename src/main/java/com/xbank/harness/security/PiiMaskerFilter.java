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
    private static final Pattern UAE_EMIRATES_ID = Pattern.compile("\\b784-\\d{4}-\\d{7}-\\d\\b");
    private static final Pattern CUSTOMER_ID = Pattern.compile("\\bCUST-[A-Za-z0-9-]+\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern LABELED_CARD_TOKEN = Pattern.compile(
            "((?:[\"']?card[_-]?token[\"']?)\\s*[:=]\\s*[\"']?)([0-9a-fA-F]{64})([\"']?)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern UAE_MOBILE = Pattern.compile("(?<!\\d)(?:\\+971|00971|0)?5\\d{8}(?!\\d)");
    private static final Pattern CARD_PAN = Pattern.compile("\\b(?:\\d[ -]?){13,19}\\b");

    public String mask(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }

        String masked = EMAIL.matcher(input).replaceAll("[MASKED_EMAIL]");
        masked = UAE_IBAN.matcher(masked).replaceAll("[MASKED_IBAN]");
        masked = UAE_EMIRATES_ID.matcher(masked).replaceAll("[MASKED_EMIRATES_ID]");
        masked = CUSTOMER_ID.matcher(masked).replaceAll("[MASKED_CUSTOMER_ID]");
        masked = LABELED_CARD_TOKEN.matcher(masked).replaceAll("$1[MASKED_CARD_TOKEN]$3");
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
