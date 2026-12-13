package com.amine.taskflow.realtime;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The only destinations of the broker. */
final class Destinations {

    static final String NOTIFICATIONS = "/queue/notifications";

    private static final Pattern BOARD = Pattern.compile("/topic/boards/(\\d{1,18})(/presence)?");

    private Destinations() {
    }

    static String board(Long boardId) {
        return "/topic/boards/" + boardId;
    }

    static String presence(Long boardId) {
        return board(boardId) + "/presence";
    }

    /** The board a destination belongs to, empty if it is not a board destination. */
    static Optional<Long> boardOf(String destination) {
        Matcher matcher = BOARD.matcher(destination == null ? "" : destination);
        return matcher.matches() ? Optional.of(Long.valueOf(matcher.group(1))) : Optional.empty();
    }

    static boolean isPresence(String destination) {
        return boardOf(destination).isPresent() && destination.endsWith("/presence");
    }
}
