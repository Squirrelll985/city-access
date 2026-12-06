package com.material.platform.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Getter
public class SecurityUser extends User {
    private final Long userId;
    private final List<String> roleCodes;
    private final List<String> permissionCodes;

    public SecurityUser(Long userId, String username, String password,
                        Collection<String> roleCodes, Collection<String> permissionCodes) {
        super(username, password, buildAuthorities(roleCodes, permissionCodes));
        this.userId = userId;
        this.roleCodes = List.copyOf(roleCodes);
        this.permissionCodes = permissionCodes == null ? List.of() : List.copyOf(permissionCodes);
    }

    private static List<GrantedAuthority> buildAuthorities(Collection<String> roleCodes, Collection<String> permissionCodes) {
        List<GrantedAuthority> list = new ArrayList<>();
        if (roleCodes != null) {
            roleCodes.forEach(r -> list.add(new SimpleGrantedAuthority("ROLE_" + r)));
        }
        if (permissionCodes != null) {
            permissionCodes.stream().distinct().forEach(p -> list.add(new SimpleGrantedAuthority(p)));
        }
        return list;
    }
}
