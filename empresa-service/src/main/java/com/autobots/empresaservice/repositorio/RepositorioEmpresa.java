package com.autobots.empresaservice.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import com.autobots.empresaservice.entidade.Empresa;

public interface RepositorioEmpresa extends JpaRepository<Empresa, Long> {
}
