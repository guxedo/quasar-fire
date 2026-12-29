package quasar;

import java.util.List;

/** What a satellite received: its distance to the ship and its copy of the message. */
public record Reading(double distance, List<String> message) {
    public Reading {
        message = List.copyOf(message);
    }
}
