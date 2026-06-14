package com.autobots.usuarioservice.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.autobots.usuarioservice.entidade.Email;

public interface RepositorioEmail extends JpaRepository<Email, Long> {

    boolean existsByEnderecoAndIdNot(String endereco, Long id);

    @Query("SELECT COUNT(u) FROM Usuario u JOIN u.emails e WHERE e.id = :emailId")
    long countUsuariosComEmail(@Param("emailId") Long emailId);

    @Query("SELECT COUNT(u) > 0 FROM Usuario u JOIN u.emails e WHERE e.id = :emailId AND u.id <> :usuarioId")
    boolean existeAssociadoAOutroUsuario(@Param("emailId") Long emailId, @Param("usuarioId") Long usuarioId);
}
