package com.autobots.usuarioservice.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.autobots.usuarioservice.entidade.Usuario;
import com.autobots.usuarioservice.enumeracao.PerfilUsuario;

public interface RepositorioUsuario extends JpaRepository<Usuario, Long> {

    List<Usuario> findByEmpresaId(Long empresaId);

    List<Usuario> findByEmpresaIdAndPerfisContaining(Long empresaId, PerfilUsuario perfil);

    Optional<Usuario> findByIdAndEmpresaId(Long id, Long empresaId);

    long countByEmpresaId(Long empresaId);

    @Query("""
        SELECT u FROM Usuario u JOIN FETCH u.credenciais c
        WHERE TYPE(c) = com.autobots.usuarioservice.entidade.CredencialUsuarioSenha
        AND TREAT(c AS com.autobots.usuarioservice.entidade.CredencialUsuarioSenha).nomeUsuario = :nomeUsuario
    """)
    Optional<Usuario> findByCredencialNomeUsuario(@Param("nomeUsuario") String nomeUsuario);

    @Query("""
        SELECT u FROM Usuario u JOIN FETCH u.credenciais c
        WHERE TYPE(c) = com.autobots.usuarioservice.entidade.CredencialUsuarioSenha
        AND TREAT(c AS com.autobots.usuarioservice.entidade.CredencialUsuarioSenha).nomeUsuario = :nomeUsuario
    """)
    Optional<Usuario> findByCredenciaisNomeUsuario(@Param("nomeUsuario") String nomeUsuario);

    @Query("""
        SELECT u FROM Usuario u JOIN u.credenciais c
        WHERE TYPE(c) = com.autobots.usuarioservice.entidade.CredencialCodigoBarra
        AND TREAT(c AS com.autobots.usuarioservice.entidade.CredencialCodigoBarra).codigo = :codigo
    """)
    Optional<Usuario> findByCredencialCodigoBarra(@Param("codigo") long codigo);
}
