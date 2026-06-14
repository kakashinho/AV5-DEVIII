package com.autobots.veiculoservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.Transactional;

import com.autobots.veiculoservice.entidade.Veiculo;
import com.autobots.veiculoservice.enumeracao.TipoVeiculo;
import com.autobots.veiculoservice.repositorio.RepositorioVeiculo;

@SpringBootApplication
public class VeiculoServiceApplication implements CommandLineRunner {

    @Autowired private RepositorioVeiculo repositorioVeiculo;

    public static void main(String[] args) {
        SpringApplication.run(VeiculoServiceApplication.class, args);
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (repositorioVeiculo.count() > 0) return;

        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca("ABC-0000");
        veiculo.setModelo("Corolla Cross");
        veiculo.setTipo(TipoVeiculo.SUV);
        veiculo.setProprietarioId(4L);
        repositorioVeiculo.save(veiculo);
    }
}
