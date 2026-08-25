package com.example.optools.security;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** 純函式：preferred_username 是否在 Admin 清單內，比對前正規化為小寫。 */
public final class AdminDirectory {

    private final Set<String> adminsLowercase;

    public AdminDirectory(List<String> admins) {
        this.adminsLowercase = admins.stream()
                .map(admin -> admin.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean isAdmin(String preferredUsername) {
        if (preferredUsername == null) {
            return false;
        }
        return adminsLowercase.contains(preferredUsername.toLowerCase(Locale.ROOT));
    }
}
