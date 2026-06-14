package com.autobots.authservice.seguranca;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.autobots.authservice.dto.CredencialUsuarioSenhaDTO;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final RestTemplate restTemplate;

    @Value("${servico.usuario.url}")
    private String usuarioUrl;

    public UserDetailsServiceImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String nomeUsuario) throws UsernameNotFoundException {
        try {
            CredencialUsuarioSenhaDTO dto = restTemplate.getForObject(
                    usuarioUrl + "/interno/auth/por-username?nomeUsuario={nomeUsuario}",
                    CredencialUsuarioSenhaDTO.class, nomeUsuario);
            if (dto == null) {
                throw new UsernameNotFoundException("Usuário não encontrado: " + nomeUsuario);
            }
            return new UserDetailsImpl(dto.getUsuarioId(), dto.getCredencialId(), dto.getNomeUsuario(),
                    dto.getSenhaHash(), dto.getPerfis(), dto.isInativo());
        } catch (HttpClientErrorException.NotFound e) {
            throw new UsernameNotFoundException("Usuário não encontrado: " + nomeUsuario);
        }
    }
}
