package com.autobots.usuarioservice;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.autobots.usuarioservice.entidade.CredencialCodigoBarra;
import com.autobots.usuarioservice.entidade.CredencialUsuarioSenha;
import com.autobots.usuarioservice.entidade.Email;
import com.autobots.usuarioservice.entidade.Usuario;
import com.autobots.usuarioservice.enumeracao.PerfilUsuario;
import com.autobots.usuarioservice.repositorio.RepositorioCredencial;
import com.autobots.usuarioservice.repositorio.RepositorioEmail;
import com.autobots.usuarioservice.repositorio.RepositorioUsuario;

@SpringBootApplication
public class UsuarioServiceApplication implements CommandLineRunner {

    @Autowired private RepositorioUsuario repositorioUsuario;
    @Autowired private RepositorioCredencial repositorioCredencial;
    @Autowired private RepositorioEmail repositorioEmail;
    @Autowired private PasswordEncoder passwordEncoder;

    public static void main(String[] args) {
        SpringApplication.run(UsuarioServiceApplication.class, args);
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (repositorioUsuario.count() > 0) return;

        criarUsuario("Administrador", PerfilUsuario.ROLE_ADMIN, "admin", passwordEncoder.encode("123456"), null, null, 1L);
        criarUsuario("Gerente", PerfilUsuario.ROLE_GERENTE, "gerente", passwordEncoder.encode("123456"), null, null, 1L);
        criarUsuario("Pedro Alcântara", PerfilUsuario.ROLE_VENDEDOR, "vendedor", passwordEncoder.encode("123456"), "Dom Pedro", "a@a.com", 1L);
        criarUsuario("Cliente", PerfilUsuario.ROLE_CLIENTE, "cliente", passwordEncoder.encode("123456"), null, "cliente@exemplo.com", 1L);
        criarUsuarioCodigoBarra("Cliente Barra", PerfilUsuario.ROLE_CLIENTE, 12345678L, 1L);
    }

    private void criarUsuarioCodigoBarra(String nome, PerfilUsuario perfil, long codigo, Long empresaId) {
        CredencialCodigoBarra cred = new CredencialCodigoBarra();
        cred.setCodigo(codigo);
        cred.setCriacao(LocalDateTime.now());
        cred.setInativo(false);
        cred = (CredencialCodigoBarra) repositorioCredencial.save(cred);

        Usuario u = new Usuario();
        u.setNome(nome);
        u.getPerfis().add(perfil);
        u.getCredenciais().add(cred);
        u.setEmpresaId(empresaId);
        repositorioUsuario.save(u);
    }

    private void criarUsuario(String nome, PerfilUsuario perfil, String login, String senhaHash,
                               String nomeSocial, String emailEndereco, Long empresaId) {
        CredencialUsuarioSenha cred = new CredencialUsuarioSenha();
        cred.setNomeUsuario(login);
        cred.setSenha(senhaHash);
        cred.setCriacao(LocalDateTime.now());
        cred.setInativo(false);
        cred = (CredencialUsuarioSenha) repositorioCredencial.save(cred);

        Usuario u = new Usuario();
        u.setNome(nome);
        u.setNomeSocial(nomeSocial);
        u.getPerfis().add(perfil);
        u.getCredenciais().add(cred);
        u.setEmpresaId(empresaId);

        if (emailEndereco != null) {
            Email email = new Email();
            email.setEndereco(emailEndereco);
            email = repositorioEmail.save(email);
            u.getEmails().add(email);
        }

        repositorioUsuario.save(u);
    }
}
