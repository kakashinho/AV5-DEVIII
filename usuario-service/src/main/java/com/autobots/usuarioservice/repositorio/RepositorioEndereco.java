package com.autobots.usuarioservice.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.autobots.usuarioservice.entidade.Endereco;

public interface RepositorioEndereco extends JpaRepository<Endereco, Long> {

    @Query("SELECT COUNT(u) FROM Usuario u WHERE u.endereco.id = :enderecoId")
    long countUsuariosComEndereco(@Param("enderecoId") Long enderecoId);
}
