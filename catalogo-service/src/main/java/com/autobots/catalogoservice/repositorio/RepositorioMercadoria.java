package com.autobots.catalogoservice.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.autobots.catalogoservice.entidade.Mercadoria;

public interface RepositorioMercadoria extends JpaRepository<Mercadoria, Long> {
    List<Mercadoria> findByEmpresaId(Long empresaId);
    long countByEmpresaId(Long empresaId);
}
