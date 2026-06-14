package com.autobots.catalogoservice.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.autobots.catalogoservice.entidade.Servico;

public interface RepositorioServico extends JpaRepository<Servico, Long> {
    List<Servico> findByEmpresaId(Long empresaId);
    long countByEmpresaId(Long empresaId);
}
