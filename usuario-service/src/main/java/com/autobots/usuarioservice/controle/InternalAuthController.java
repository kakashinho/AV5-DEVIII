package com.autobots.usuarioservice.controle;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.autobots.usuarioservice.dto.AuthCredencialCodigoBarraDTO;
import com.autobots.usuarioservice.dto.AuthCredencialUsuarioSenhaDTO;
import com.autobots.usuarioservice.entidade.Credencial;
import com.autobots.usuarioservice.entidade.CredencialCodigoBarra;
import com.autobots.usuarioservice.entidade.CredencialUsuarioSenha;
import com.autobots.usuarioservice.entidade.Usuario;
import com.autobots.usuarioservice.excecao.ResourceNotFoundException;
import com.autobots.usuarioservice.repositorio.RepositorioCredencial;
import com.autobots.usuarioservice.repositorio.RepositorioUsuario;

@RestController
@RequestMapping("/interno/auth")
public class InternalAuthController {

    private final RepositorioUsuario repositorioUsuario;
    private final RepositorioCredencial repositorioCredencial;

    public InternalAuthController(RepositorioUsuario repositorioUsuario,
                                  RepositorioCredencial repositorioCredencial) {
        this.repositorioUsuario = repositorioUsuario;
        this.repositorioCredencial = repositorioCredencial;
    }

    @GetMapping("/por-username")
    @Transactional(readOnly = true)
    public ResponseEntity<AuthCredencialUsuarioSenhaDTO> porUsername(@RequestParam String nomeUsuario) {
        Usuario usuario = repositorioUsuario.findByCredencialNomeUsuario(nomeUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: " + nomeUsuario));

        CredencialUsuarioSenha credencial = usuario.getCredenciais().stream()
                .filter(c -> c instanceof CredencialUsuarioSenha)
                .map(c -> (CredencialUsuarioSenha) c)
                .filter(c -> nomeUsuario.equals(c.getNomeUsuario()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Credencial não encontrada: " + nomeUsuario));

        AuthCredencialUsuarioSenhaDTO dto = new AuthCredencialUsuarioSenhaDTO();
        dto.setUsuarioId(usuario.getId());
        dto.setPerfis(usuario.getPerfis().stream().map(Enum::name).collect(Collectors.toSet()));
        dto.setCredencialId(credencial.getId());
        dto.setNomeUsuario(credencial.getNomeUsuario());
        dto.setSenhaHash(credencial.getSenha());
        dto.setInativo(credencial.isInativo());
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/por-codigo")
    @Transactional(readOnly = true)
    public ResponseEntity<AuthCredencialCodigoBarraDTO> porCodigo(@RequestParam long codigo) {
        Usuario usuario = repositorioUsuario.findByCredencialCodigoBarra(codigo)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado para código: " + codigo));

        CredencialCodigoBarra credencial = usuario.getCredenciais().stream()
                .filter(c -> c instanceof CredencialCodigoBarra)
                .map(c -> (CredencialCodigoBarra) c)
                .filter(c -> c.getCodigo() == codigo)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Credencial não encontrada: " + codigo));

        AuthCredencialCodigoBarraDTO dto = new AuthCredencialCodigoBarraDTO();
        dto.setUsuarioId(usuario.getId());
        dto.setPerfis(usuario.getPerfis().stream().map(Enum::name).collect(Collectors.toSet()));
        dto.setCredencialId(credencial.getId());
        dto.setCodigo(credencial.getCodigo());
        dto.setInativo(credencial.isInativo());
        return ResponseEntity.ok(dto);
    }

    @PutMapping("/credenciais/{id}/ultimo-acesso")
    @Transactional
    public ResponseEntity<Void> registrarUltimoAcesso(@PathVariable Long id) {
        Credencial credencial = repositorioCredencial.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Credencial não encontrada: " + id));
        credencial.setUltimoAcesso(LocalDateTime.now());
        repositorioCredencial.save(credencial);
        return ResponseEntity.noContent().build();
    }
}
