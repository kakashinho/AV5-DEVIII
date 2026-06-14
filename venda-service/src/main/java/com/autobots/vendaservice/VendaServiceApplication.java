package com.autobots.vendaservice;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.Transactional;

import com.autobots.vendaservice.entidade.ItemServico;
import com.autobots.vendaservice.entidade.ItemVenda;
import com.autobots.vendaservice.entidade.Venda;
import com.autobots.vendaservice.enumeracao.StatusVenda;
import com.autobots.vendaservice.repositorio.RepositorioVenda;

@SpringBootApplication
public class VendaServiceApplication implements CommandLineRunner {

    @Autowired private RepositorioVenda repositorioVenda;

    public static void main(String[] args) {
        SpringApplication.run(VendaServiceApplication.class, args);
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (repositorioVenda.count() > 0) return;
        
        Venda v1 = new Venda();
        v1.setCadastro(LocalDateTime.now());
        v1.setIdentificacao("123");
        v1.setStatus(StatusVenda.FECHADA);
        v1.setClienteId(4L);
        v1.setClienteNomeSnapshot("Cliente");
        v1.setFuncionarioId(3L);
        v1.setFuncionarioNomeSnapshot("Pedro Alcântara");
        v1.setVeiculoId(1L);
        v1.setVeiculoPlacaSnapshot("ABC-0000");
        v1.setEmpresaId(1L);

        ItemVenda iv1 = new ItemVenda();
        iv1.setVenda(v1);
        iv1.setMercadoriaId(1L);
        iv1.setMercadoriaNomeSnapshot("Roda Toyota Aro 17");
        iv1.setPrecoUnitarioSnapshot(new BigDecimal("300.00"));
        iv1.setQuantidade(1);
        iv1.setSubtotal(new BigDecimal("300.00"));
        v1.getItens().add(iv1);

        ItemServico is1 = new ItemServico();
        is1.setVenda(v1);
        is1.setServicoId(1L);
        is1.setServicoNomeSnapshot("Troca de rodas");
        is1.setPrecoSnapshot(new BigDecimal("50.00"));
        v1.getServicos().add(is1);

        ItemServico is2 = new ItemServico();
        is2.setVenda(v1);
        is2.setServicoId(2L);
        is2.setServicoNomeSnapshot("Alinhamento");
        is2.setPrecoSnapshot(new BigDecimal("50.00"));
        v1.getServicos().add(is2);

        v1.setValorTotal(new BigDecimal("400.00"));
        repositorioVenda.save(v1);
        
        Venda v2 = new Venda();
        v2.setCadastro(LocalDateTime.now());
        v2.setIdentificacao("456");
        v2.setStatus(StatusVenda.FECHADA);
        v2.setClienteId(4L);
        v2.setClienteNomeSnapshot("Cliente");
        v2.setFuncionarioId(3L);
        v2.setFuncionarioNomeSnapshot("Pedro Alcântara");
        v2.setVeiculoId(1L);
        v2.setVeiculoPlacaSnapshot("ABC-0000");
        v2.setEmpresaId(1L);

        ItemVenda iv2 = new ItemVenda();
        iv2.setVenda(v2);
        iv2.setMercadoriaId(2L);
        iv2.setMercadoriaNomeSnapshot("Roda genérica");
        iv2.setPrecoUnitarioSnapshot(new BigDecimal("150.00"));
        iv2.setQuantidade(1);
        iv2.setSubtotal(new BigDecimal("150.00"));
        v2.getItens().add(iv2);

        ItemServico is3 = new ItemServico();
        is3.setVenda(v2);
        is3.setServicoId(2L);
        is3.setServicoNomeSnapshot("Alinhamento");
        is3.setPrecoSnapshot(new BigDecimal("50.00"));
        v2.getServicos().add(is3);

        ItemServico is4 = new ItemServico();
        is4.setVenda(v2);
        is4.setServicoId(3L);
        is4.setServicoNomeSnapshot("Balanceamento");
        is4.setPrecoSnapshot(new BigDecimal("30.00"));
        v2.getServicos().add(is4);

        v2.setValorTotal(new BigDecimal("230.00"));
        repositorioVenda.save(v2);
    }
}
