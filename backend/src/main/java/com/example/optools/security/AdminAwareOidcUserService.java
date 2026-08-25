package com.example.optools.security;

import com.example.optools.config.AdminProperties;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

@Service
public class AdminAwareOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    public static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

    private final OidcUserService delegate = new OidcUserService();
    private final AdminDirectory adminDirectory;

    public AdminAwareOidcUserService(AdminProperties adminProperties) {
        this.adminDirectory = new AdminDirectory(adminProperties.admins());
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) {
        OidcUser oidcUser = delegate.loadUser(userRequest);
        if (!adminDirectory.isAdmin(oidcUser.getPreferredUsername())) {
            return oidcUser;
        }
        Set<GrantedAuthority> authorities = new HashSet<>(oidcUser.getAuthorities());
        authorities.add(new SimpleGrantedAuthority(ADMIN_AUTHORITY));
        return new DefaultOidcUser(authorities, oidcUser.getIdToken(), oidcUser.getUserInfo());
    }
}
