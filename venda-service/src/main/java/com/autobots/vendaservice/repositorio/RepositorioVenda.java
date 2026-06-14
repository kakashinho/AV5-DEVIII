package com.autobots.vendaservice.repositorio;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.autobots.vendaservice.entidade.Venda;
import com.autobots.vendaservice.enumeracao.StatusVenda;

public interface RepositorioVenda extends JpaRepository<Venda, Long> {

    List<Venda> findByEmpresaId(Long empresaId);

    @Query("SELECT v FROM Venda v WHERE v.empresaId = :empresaId AND v.cadastro BETWEEN :inicio AND :fim")
    List<Venda> findByEmpresaIdAndPeriodo(@Param("empresaId") Long empresaId,
                                          @Param("inicio") LocalDateTime inicio,
                                          @Param("fim") LocalDateTime fim);

    @Query("SELECT DISTINCT v.veiculoId FROM Venda v WHERE v.empresaId = :empresaId AND v.veiculoId IS NOT NULL")
    List<Long> findDistinctVeiculoIdsByEmpresaId(@Param("empresaId") Long empresaId);

    long countByEmpresaId(Long empresaId);
    long countByClienteId(Long clienteId);
    long countByFuncionarioId(Long funcionarioId);
    long countByVeiculoId(Long veiculoId);

    boolean existsByClienteId(Long clienteId);
    boolean existsByFuncionarioId(Long funcionarioId);
    boolean existsByVeiculoId(Long veiculoId);
    boolean existsByEmpresaId(Long empresaId);

    @Query("SELECT COUNT(i) > 0 FROM Venda v JOIN v.itens i WHERE i.mercadoriaId = :mercadoriaId")
    boolean existsByItensMercadoriaId(@Param("mercadoriaId") Long mercadoriaId);

    @Query("SELECT COUNT(s) > 0 FROM Venda v JOIN v.servicos s WHERE s.servicoId = :servicoId")
    boolean existsByServicosServicoId(@Param("servicoId") Long servicoId);

    @Query("SELECT COUNT(i) FROM Venda v JOIN v.itens i WHERE i.mercadoriaId = :mercadoriaId")
    long countItensByMercadoriaId(@Param("mercadoriaId") Long mercadoriaId);

    @Query("SELECT COUNT(s) FROM Venda v JOIN v.servicos s WHERE s.servicoId = :servicoId")
    long countServicosByServicoId(@Param("servicoId") Long servicoId);

    boolean existsByVeiculoIdAndStatus(Long veiculoId, StatusVenda status);
}
