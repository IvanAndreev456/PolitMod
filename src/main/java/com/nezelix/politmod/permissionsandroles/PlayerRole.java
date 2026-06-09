package com.nezelix.politmod.permissionsandroles;

import java.util.Set;

public enum PlayerRole {
    RULER(
            PlayerPermission.COUNTRY_DISBAND,
            PlayerPermission.COUNTRY_TRANSFER,
            PlayerPermission.COUNTRY_KICK,
            PlayerPermission.COUNTRY_REQUEST,
            PlayerPermission.COUNTRY_REQUESTS,
            PlayerPermission.COUNTRY_ROLE_MANAGE,
            PlayerPermission.COUNTRY_INVITE,
            PlayerPermission.COUNTRY_CLAIM,
            PlayerPermission.COUNTRY_UNCLAIM,
            PlayerPermission.COUNTRY_BORDERS_COLOR
    ),
    COUNSELOR(
            PlayerPermission.COUNTRY_REQUEST,
            PlayerPermission.COUNTRY_REQUESTS,
            PlayerPermission.COUNTRY_KICK,
            PlayerPermission.COUNTRY_INVITE
    ),
    MINISTER(
            PlayerPermission.COUNTRY_REQUEST,
            PlayerPermission.COUNTRY_REQUESTS
    ),
    OFFICER(
            PlayerPermission.COUNTRY_KICK,
            PlayerPermission.COUNTRY_INVITE
    ),
//    PARLIAMENT(),
//    MAYOR(),
    CITIZEN(
            PlayerPermission.COUNTRY_LEAVE
    );

    private final Set<PlayerPermission> permissions;

    PlayerRole(PlayerPermission... permissions) {
        this.permissions = Set.of(permissions);
    }

    public boolean hasPermission(PlayerPermission permission) {
        return permissions.contains(permission);
    }

}
