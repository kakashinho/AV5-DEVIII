package com.autobots.usuarioservice.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.autobots.usuarioservice.entidade.Credencial;

public interface RepositorioCredencial extends JpaRepository<Credencial, Long> {

    @Query("SELECT COUNT(u) FROM Usuario u JOIN u.credenciais c WHERE c.id = :credencialId")
    long countUsuariosComCredencial(@Param("credencialId") Long credencialId);

    @Query("""
        SELECT COUNT(c) > 0 FROM Credencial c
        WHERE TYPE(c) = com.autobots.usuarioservice.entidade.CredencialUsuarioSenha
        AND TREAT(c AS com.autobots.usuarioservice.entidade.CredencialUsuarioSenha).nomeUsuario = :nomeUsuario
    """)
    boolean existsByNomeUsuario(@Param("nomeUsuario") String nomeUsuario);

    @Query("SELECT COUNT(u) > 0 FROM Usuario u JOIN u.credenciais c WHERE c.id = :credencialId AND u.id <> :usuarioId")
    boolean existeAssociadoAOutroUsuario(@Param("credencialId") Long credencialId, @Param("usuarioId") Long usuarioId);
}
