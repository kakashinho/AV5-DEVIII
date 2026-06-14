package com.autobots.empresaservice.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import com.autobots.empresaservice.entidade.Telefone;

public interface RepositorioTelefone extends JpaRepository<Telefone, Long> {
}
