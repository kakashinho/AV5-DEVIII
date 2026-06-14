package com.autobots.usuarioservice.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.autobots.usuarioservice.entidade.Telefone;

public interface RepositorioTelefone extends JpaRepository<Telefone, Long> {

    @Query("SELECT COUNT(u) FROM Usuario u JOIN u.telefones t WHERE t.id = :telefoneId")
    long countUsuariosComTelefone(@Param("telefoneId") Long telefoneId);
}
