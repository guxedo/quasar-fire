package quasar;

import java.util.ArrayList;
import java.util.List;

public final class Message {
    private Message() {}

    /** Rebuilds the original message from the partial copy each satellite got. */
    @SafeVarargs
    public static String getMessage(List<String>... messages) {
        List<List<String>> copies = List.of(messages);
        int size = copies.stream().mapToInt(List::size).min().orElse(0);
        if (size == 0) {
            throw new UndeterminedException("every satellite must report a message");
        }

        // The lag adds blanks at the start, so the copies line up at the end.
        for (List<String> copy : copies) {
            if (!copy.subList(0, copy.size() - size).stream().allMatch(String::isBlank)) {
                throw new UndeterminedException("the messages have incompatible lengths");
            }
        }

        List<String> words = new ArrayList<>();
        for (int fromEnd = size; fromEnd > 0; fromEnd--) {
            String word = wordAt(fromEnd, copies);
            // Leading positions nobody heard are lag shared by every satellite.
            if (word.isEmpty() && words.isEmpty()) {
                continue;
            }
            words.add(word);
        }
        if (words.isEmpty() || words.contains("")) {
            throw new UndeterminedException("the message has words no satellite received");
        }
        return String.join(" ", words);
    }

    /** Returns the only word heard at a position, or "" if nobody heard it. */
    private static String wordAt(int fromEnd, List<List<String>> copies) {
        List<String> heard = copies.stream()
                .map(copy -> copy.get(copy.size() - fromEnd).strip())
                .filter(word -> !word.isEmpty())
                .distinct()
                .toList();
        if (heard.size() > 1) {
            throw new UndeterminedException("the satellites received different words");
        }
        return heard.isEmpty() ? "" : heard.getFirst();
    }
}
