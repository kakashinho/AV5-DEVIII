package com.autobots.empresaservice;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.Transactional;

import com.autobots.empresaservice.entidade.Empresa;
import com.autobots.empresaservice.entidade.Endereco;
import com.autobots.empresaservice.entidade.Telefone;
import com.autobots.empresaservice.repositorio.RepositorioEmpresa;

@SpringBootApplication
public class EmpresaServiceApplication implements CommandLineRunner {

    @Autowired private RepositorioEmpresa repositorioEmpresa;

    public static void main(String[] args) {
        SpringApplication.run(EmpresaServiceApplication.class, args);
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (repositorioEmpresa.count() > 0) return;

        Endereco endereco = new Endereco();
        endereco.setEstado("São Paulo");
        endereco.setCidade("São Paulo");
        endereco.setBairro("Centro");
        endereco.setRua("Av. São João");
        endereco.setNumero("00");
        endereco.setCodigoPostal("01035-000");

        Telefone telefone = new Telefone();
        telefone.setDdd("011");
        telefone.setNumero("986454527");

        Empresa empresa = new Empresa();
        empresa.setRazaoSocial("Car Service Toyota Ltda");
        empresa.setNomeFantasia("Toyota SP Centro");
        empresa.setCadastro(LocalDateTime.now());
        empresa.setEndereco(endereco);
        empresa.getTelefones().add(telefone);

        repositorioEmpresa.save(empresa);
    }
}
