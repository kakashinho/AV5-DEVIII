package com.autobots.empresaservice.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import com.autobots.empresaservice.entidade.Endereco;

public interface RepositorioEndereco extends JpaRepository<Endereco, Long> {
}
