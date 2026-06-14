package com.autobots.authservice.seguranca;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.autobots.authservice.dto.CredencialCodigoBarraDTO;

@Service
public class UserDetailsServiceCodigoBarraImpl {

    private final RestTemplate restTemplate;

    @Value("${servico.usuario.url}")
    private String usuarioUrl;

    public UserDetailsServiceCodigoBarraImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public UserDetailsCodigoBarraImpl loadUserByCodigo(long codigo) {
        try {
            CredencialCodigoBarraDTO dto = restTemplate.getForObject(
                    usuarioUrl + "/interno/auth/por-codigo?codigo={codigo}",
                    CredencialCodigoBarraDTO.class, codigo);
            if (dto == null) {
                throw new UsernameNotFoundException("Usuário não encontrado para código: " + codigo);
            }
            return new UserDetailsCodigoBarraImpl(dto.getUsuarioId(), dto.getCredencialId(), dto.getCodigo(),
                    dto.getPerfis(), dto.isInativo());
        } catch (HttpClientErrorException.NotFound e) {
            throw new UsernameNotFoundException("Usuário não encontrado para código: " + codigo);
        }
    }
}
