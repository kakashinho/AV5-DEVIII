package com.autobots.authservice.seguranca;

import java.util.Collection;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class UserDetailsCodigoBarraImpl implements UserDetails {

    private final Long usuarioId;
    private final Long credencialId;
    private final long codigo;
    private final Set<String> perfis;
    private final boolean inativo;

    public UserDetailsCodigoBarraImpl(Long usuarioId, Long credencialId, long codigo,
                                      Set<String> perfis, boolean inativo) {
        this.usuarioId = usuarioId;
        this.credencialId = credencialId;
        this.codigo = codigo;
        this.perfis = perfis;
        this.inativo = inativo;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return perfis.stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    public Long getUsuarioId() { return usuarioId; }
    public Long getCredencialId() { return credencialId; }

    @Override public String getPassword() { return null; }
    @Override public String getUsername() { return "CB:" + codigo; }
    @Override public boolean isEnabled() { return !inativo; }
    @Override public boolean isAccountNonExpired() { return !inativo; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
}
