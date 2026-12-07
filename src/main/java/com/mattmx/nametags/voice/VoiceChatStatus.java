package com.mattmx.nametags.voice;

/**
 * Voice chat states a player can be in, mirroring the states of the
 * standalone VoiceChatPlaceholders plugin (MIT, Copyright (c) 2025 Tommm).
 */
public enum VoiceChatStatus {
    TALKING("talking"),
    WHISPERING("whispering"),
    QUIET("quiet"),
    DISABLED("disabled"),
    NOT_INSTALLED("not_installed");

    public final String key;

    VoiceChatStatus(String key) {
        this.key = key;
    }
}
