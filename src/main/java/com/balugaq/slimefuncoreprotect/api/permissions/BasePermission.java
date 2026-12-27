package com.balugaq.slimefuncoreprotect.api.permissions;

import org.jetbrains.annotations.NotNull;

/**
 * The base permission required to use a subcommand.
 */
public enum BasePermission {
    /**
     * Only operators (and the console) are allowed.
     */
    OP,
    /**
     * No base permission is required.
     */
    NONE;

    public static @NotNull BasePermission of(@NotNull String value) {
        if ("op".equalsIgnoreCase(value.trim())) {
            return OP;
        }
        if ("none".equalsIgnoreCase(value.trim())) {
            return NONE;
        }
        throw new IllegalArgumentException("Unknown basePermission: " + value);
    }
}
