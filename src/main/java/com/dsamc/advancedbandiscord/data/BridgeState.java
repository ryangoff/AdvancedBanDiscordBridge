package com.dsamc.advancedbandiscord.data;

import java.util.LinkedHashSet;
import java.util.Set;

public final class BridgeState {
    private final LinkedHashSet<String> sentPunishments = new LinkedHashSet<>();

    public Set<String> getSentPunishments() {
        return sentPunishments;
    }
}
