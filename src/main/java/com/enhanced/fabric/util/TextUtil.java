package com.enhanced.fabric.util;

import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for text formatting and color code translation.
 */
public class TextUtil {
    private static final Pattern COLOR_PATTERN = Pattern.compile("&([0-9a-fk-or])");

    /**
     * Translates color codes from & to Minecraft formatting codes.
     *
     * @param message The message with & color codes
     * @return Formatted Text component
     */
    public static Text colorize(String message) {
        if (message == null || message.isEmpty()) {
            return Text.empty();
        }

        MutableText result = Text.empty();
        Matcher matcher = COLOR_PATTERN.matcher(message);
        int lastEnd = 0;

        while (matcher.find()) {
            // Add text before the color code
            if (matcher.start() > lastEnd) {
                result.append(Text.literal(message.substring(lastEnd, matcher.start())));
            }

            // Apply the formatting
            String code = matcher.group(1);
            Formatting formatting = getFormattingFromCode(code);
            if (formatting != null) {
                int nextIndex = matcher.end();
                int nextMatch = message.indexOf("&", nextIndex);
                String coloredText = nextMatch != -1 ?
                    message.substring(nextIndex, nextMatch) :
                    message.substring(nextIndex);

                if (!coloredText.isEmpty()) {
                    result.append(Text.literal(coloredText).setStyle(Style.EMPTY.withFormatting(formatting)));
                }

                lastEnd = nextIndex + coloredText.length();
            } else {
                lastEnd = matcher.end();
            }
        }

        // Add remaining text
        if (lastEnd < message.length()) {
            result.append(Text.literal(message.substring(lastEnd)));
        }

        return result;
    }

    /**
     * Converts a color code character to Minecraft Formatting.
     */
    private static Formatting getFormattingFromCode(String code) {
        return switch (code.toLowerCase()) {
            case "0" -> Formatting.BLACK;
            case "1" -> Formatting.DARK_BLUE;
            case "2" -> Formatting.DARK_GREEN;
            case "3" -> Formatting.DARK_AQUA;
            case "4" -> Formatting.DARK_RED;
            case "5" -> Formatting.DARK_PURPLE;
            case "6" -> Formatting.GOLD;
            case "7" -> Formatting.GRAY;
            case "8" -> Formatting.DARK_GRAY;
            case "9" -> Formatting.BLUE;
            case "a" -> Formatting.GREEN;
            case "b" -> Formatting.AQUA;
            case "c" -> Formatting.RED;
            case "d" -> Formatting.LIGHT_PURPLE;
            case "e" -> Formatting.YELLOW;
            case "f" -> Formatting.WHITE;
            case "k" -> Formatting.OBFUSCATED;
            case "l" -> Formatting.BOLD;
            case "m" -> Formatting.STRIKETHROUGH;
            case "n" -> Formatting.UNDERLINE;
            case "o" -> Formatting.ITALIC;
            case "r" -> Formatting.RESET;
            default -> null;
        };
    }

    /**
     * Strips color codes from a message.
     */
    public static String stripColors(String message) {
        if (message == null) return "";
        return message.replaceAll("&[0-9a-fk-or]", "");
    }

    /**
     * Replaces placeholders in a message.
     */
    public static String replacePlaceholders(String message, String... replacements) {
        String result = message;
        for (int i = 0; i < replacements.length; i += 2) {
            if (i + 1 < replacements.length) {
                result = result.replace(replacements[i], replacements[i + 1]);
            }
        }
        return result;
    }
}
