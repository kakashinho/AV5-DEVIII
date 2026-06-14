package com.autobots.veiculoservice.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.autobots.veiculoservice.entidade.Veiculo;

public interface RepositorioVeiculo extends JpaRepository<Veiculo, Long> {
    List<Veiculo> findByProprietarioId(Long proprietarioId);
    boolean existsByPlaca(String placa);
    boolean existsByPlacaAndIdNot(String placa, Long id);
}
