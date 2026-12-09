package tgbotgpt.utils;

import java.util.ArrayList;
import java.util.List;

public final class TelegramUtils {

    public static final int MAX_MESSAGE_LENGTH = 4096;

    private TelegramUtils() {}

    /**
     * Splits text into chunks that fit Telegram's message limit.
     * Tries to split on newlines first, then on spaces, then hard-cuts.
     */
    public static List<String> splitMessage(String text) {
        List<String> parts = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return parts;
        }

        String remaining = text;
        boolean mustReopen = false;
        while (remaining.length() > MAX_MESSAGE_LENGTH) {
            int splitAt = chooseSplitPoint(remaining);
            String chunk = remaining.substring(0, splitAt);
            if (mustReopen) {
                chunk = "```\n" + chunk;
                mustReopen = false;
            }
            if (endsInsideCodeFence(chunk)) {
                chunk = chunk + "\n```";
                mustReopen = true;
            }
            parts.add(chunk);
            remaining = remaining.substring(splitAt).stripLeading();
        }

        if (mustReopen) {
            remaining = "```\n" + remaining;
        }
        if (!remaining.isEmpty()) {
            parts.add(remaining);
        }

        return parts;
    }

    private static int chooseSplitPoint(String text) {
        int splitAt = text.lastIndexOf('\n', MAX_MESSAGE_LENGTH);
        if (splitAt <= 0) {
            splitAt = text.lastIndexOf(' ', MAX_MESSAGE_LENGTH);
        }
        if (splitAt <= 0) {
            splitAt = safeCutPoint(text, MAX_MESSAGE_LENGTH);
        }
        return splitAt;
    }

    private static boolean endsInsideCodeFence(String text) {
        int fences = 0;
        for (String line : text.split("\n", -1)) {
            if (line.trim().startsWith("```")) {
                fences++;
            }
        }
        return fences % 2 == 1;
    }

    /**
     * Hard-truncates text to Telegram's per-message limit. Lossy by design —
     * use only for live-edit previews where the final message is later split
     * via {@link #splitMessage(String)}.
     */
    public static String truncateForEdit(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (text.length() <= MAX_MESSAGE_LENGTH) {
            return text;
        }
        return text.substring(0, safeCutPoint(text, MAX_MESSAGE_LENGTH));
    }

    /**
     * Returns a cut index at or before {@code limit} that never lands inside a
     * surrogate pair, so the resulting substring is always valid UTF-16.
     */
    private static int safeCutPoint(String text, int limit) {
        int end = Math.min(limit, text.length());
        if (end > 0 && end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return end;
    }
}
