package com.autobots.catalogoservice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.Transactional;

import com.autobots.catalogoservice.entidade.Mercadoria;
import com.autobots.catalogoservice.entidade.Servico;
import com.autobots.catalogoservice.repositorio.RepositorioMercadoria;
import com.autobots.catalogoservice.repositorio.RepositorioServico;

@SpringBootApplication
public class CatalogoServiceApplication implements CommandLineRunner {

    @Autowired private RepositorioMercadoria repositorioMercadoria;
    @Autowired private RepositorioServico repositorioServico;

    public static void main(String[] args) {
        SpringApplication.run(CatalogoServiceApplication.class, args);
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (repositorioMercadoria.count() > 0) return;

        Mercadoria roda1 = new Mercadoria();
        roda1.setEmpresaId(1L);
        roda1.setNome("Roda Toyota Aro 17");
        roda1.setDescricao("Original");
        roda1.setValor(new BigDecimal("300.00"));
        roda1.setQuantidade(29);
        roda1.setValidade(LocalDate.now().plusYears(2));
        roda1.setFabricacao(LocalDate.now());
        roda1.setCadastro(LocalDateTime.now());
        repositorioMercadoria.save(roda1);

        Mercadoria roda2 = new Mercadoria();
        roda2.setEmpresaId(1L);
        roda2.setNome("Roda Genérica");
        roda2.setDescricao("Segunda linha");
        roda2.setValor(new BigDecimal("150.00"));
        roda2.setQuantidade(29);
        roda2.setValidade(LocalDate.now().plusYears(2));
        roda2.setFabricacao(LocalDate.now());
        roda2.setCadastro(LocalDateTime.now());
        repositorioMercadoria.save(roda2);

        Servico s1 = new Servico();
        s1.setEmpresaId(1L);
        s1.setNome("Troca de rodas");
        s1.setValor(new BigDecimal("50.00"));
        s1.setCadastro(LocalDateTime.now());
        repositorioServico.save(s1);

        Servico s2 = new Servico();
        s2.setEmpresaId(1L);
        s2.setNome("Alinhamento");
        s2.setValor(new BigDecimal("50.00"));
        s2.setCadastro(LocalDateTime.now());
        repositorioServico.save(s2);

        Servico s3 = new Servico();
        s3.setEmpresaId(1L);
        s3.setNome("Balanceamento");
        s3.setValor(new BigDecimal("30.00"));
        s3.setCadastro(LocalDateTime.now());
        repositorioServico.save(s3);
    }
}
