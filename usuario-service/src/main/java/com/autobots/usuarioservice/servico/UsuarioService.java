package com.autobots.usuarioservice.servico;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.autobots.usuarioservice.dto.AssociacaoCredencialRequest;
import com.autobots.usuarioservice.dto.AssociacaoDocumentoRequest;
import com.autobots.usuarioservice.dto.AssociacaoEmailRequest;
import com.autobots.usuarioservice.dto.AssociacaoTelefoneRequest;
import com.autobots.usuarioservice.dto.CredencialRequest;
import com.autobots.usuarioservice.dto.CredencialResponse;
import com.autobots.usuarioservice.dto.DocumentoRequest;
import com.autobots.usuarioservice.dto.DocumentoResponse;
import com.autobots.usuarioservice.dto.EmailRequest;
import com.autobots.usuarioservice.dto.EmailResponse;
import com.autobots.usuarioservice.dto.EnderecoRequest;
import com.autobots.usuarioservice.dto.EnderecoResponse;
import com.autobots.usuarioservice.dto.TelefoneRequest;
import com.autobots.usuarioservice.dto.TelefoneResponse;
import com.autobots.usuarioservice.dto.UsuarioRequest;
import com.autobots.usuarioservice.dto.UsuarioResponse;
import com.autobots.usuarioservice.dto.UsuarioUpdateRequest;
import com.autobots.usuarioservice.entidade.Credencial;
import com.autobots.usuarioservice.entidade.CredencialCodigoBarra;
import com.autobots.usuarioservice.entidade.CredencialUsuarioSenha;
import com.autobots.usuarioservice.entidade.Documento;
import com.autobots.usuarioservice.entidade.Email;
import com.autobots.usuarioservice.entidade.Endereco;
import com.autobots.usuarioservice.entidade.Telefone;
import com.autobots.usuarioservice.entidade.Usuario;
import com.autobots.usuarioservice.enumeracao.PerfilUsuario;
import com.autobots.usuarioservice.enumeracao.TipoDocumento;
import com.autobots.usuarioservice.excecao.ResourceNotFoundException;
import com.autobots.usuarioservice.repositorio.RepositorioCredencial;
import com.autobots.usuarioservice.repositorio.RepositorioDocumento;
import com.autobots.usuarioservice.repositorio.RepositorioEmail;
import com.autobots.usuarioservice.repositorio.RepositorioEndereco;
import com.autobots.usuarioservice.repositorio.RepositorioTelefone;
import com.autobots.usuarioservice.repositorio.RepositorioUsuario;
import com.autobots.usuarioservice.util.DocumentoUtil;

@Service
public class UsuarioService {

    private final RepositorioUsuario repositorio;
    private final RepositorioTelefone repositorioTelefone;
    private final RepositorioEmail repositorioEmail;
    private final RepositorioDocumento repositorioDocumento;
    private final RepositorioCredencial repositorioCredencial;
    private final RepositorioEndereco repositorioEndereco;
    private final RestTemplate restTemplate;
    private final PasswordEncoder encoder;

    @Value("${servico.venda.url:http://localhost:8086}")
    private String vendaUrl;

    @Value("${servico.veiculo.url:http://localhost:8084}")
    private String veiculoUrl;

    public UsuarioService(RepositorioUsuario repositorio,
                          RepositorioTelefone repositorioTelefone,
                          RepositorioEmail repositorioEmail,
                          RepositorioDocumento repositorioDocumento,
                          RepositorioCredencial repositorioCredencial,
                          RepositorioEndereco repositorioEndereco,
                          RestTemplate restTemplate,
                          PasswordEncoder encoder) {
        this.repositorio = repositorio;
        this.repositorioTelefone = repositorioTelefone;
        this.repositorioEmail = repositorioEmail;
        this.repositorioDocumento = repositorioDocumento;
        this.repositorioCredencial = repositorioCredencial;
        this.repositorioEndereco = repositorioEndereco;
        this.restTemplate = restTemplate;
        this.encoder = encoder;
    }

    public List<UsuarioResponse> listar() {
        return repositorio.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarPorEmpresa(Long empresaId, PerfilUsuario perfil) {
        List<Usuario> lista = perfil != null
                ? repositorio.findByEmpresaIdAndPerfisContaining(empresaId, perfil)
                : repositorio.findByEmpresaId(empresaId);
        return lista.stream().map(this::toResponseDetalhado).collect(Collectors.toList());
    }

    private UsuarioResponse toResponseDetalhado(Usuario u) {
        UsuarioResponse r = toResponse(u);
        r.setTelefones(u.getTelefones().stream().map(this::toTelefoneResponse).collect(Collectors.toList()));
        r.setEmails(u.getEmails().stream().map(this::toEmailResponse).collect(Collectors.toList()));
        r.setDocumentos(u.getDocumentos().stream().map(this::toDocumentoResponse).collect(Collectors.toList()));
        r.setEndereco(u.getEndereco() != null ? toEnderecoResponse(u.getEndereco()) : null);
        return r;
    }

    public UsuarioResponse buscar(Long id) {
        verificarOwnership(id);
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest req) {
        if (req.getPerfis() != null) {
            validarHierarquiaPerfis(req.getPerfis());
        }
        Usuario u = new Usuario();
        u.setNome(req.getNome());
        u.setNomeSocial(req.getNomeSocial());
        if (req.getPerfis() != null) u.setPerfis(req.getPerfis());
        u.setEmpresaId(req.getEmpresaId());
        if (req.getEnderecoId() != null) {
            Endereco end = repositorioEndereco.findById(req.getEnderecoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado: " + req.getEnderecoId()));
            u.setEndereco(end);
        }
        return toResponse(repositorio.save(u));
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioRequest req) {
        Usuario u = buscarEntidade(id);

        Authentication authAtualizar = SecurityContextHolder.getContext().getAuthentication();
        if (authAtualizar != null) {
            boolean isVendedor = authAtualizar.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));
            boolean isAdminOuGerente = authAtualizar.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                            || a.getAuthority().equals("ROLE_GERENTE"));
            if (isVendedor && !isAdminOuGerente
                    && !u.getPerfis().contains(PerfilUsuario.ROLE_CLIENTE)) {
                throw new AccessDeniedException("VENDEDOR só pode atualizar usuários com perfil CLIENTE.");
            }
        }

        if (req.getPerfis() != null && !req.getPerfis().isEmpty()) {
            validarHierarquiaPerfis(req.getPerfis());
            Set<PerfilUsuario> atuais = u.getPerfis();
            if (atuais.contains(PerfilUsuario.ROLE_VENDEDOR)
                    && !req.getPerfis().contains(PerfilUsuario.ROLE_VENDEDOR)) {
                long vendas = existeVendaComoFuncionario(id);
                if (vendas > 0) {
                    throw new IllegalStateException(
                            "Usuário é funcionário responsável em " + vendas +
                            " vendas. Não é possível remover o perfil ROLE_VENDEDOR.");
                }
            }
            if (atuais.contains(PerfilUsuario.ROLE_CLIENTE)
                    && !req.getPerfis().contains(PerfilUsuario.ROLE_CLIENTE)) {
                long vendas = existeVendaComoCliente(id);
                if (vendas > 0) {
                    throw new IllegalStateException(
                            "Usuário é cliente em " + vendas +
                            " vendas. Não é possível remover o perfil ROLE_CLIENTE.");
                }
            }
            u.setPerfis(req.getPerfis());
        }

        if (req.getNome() != null) u.setNome(req.getNome());
        if (req.getNomeSocial() != null) u.setNomeSocial(req.getNomeSocial());
        if (req.getEmpresaId() != null) u.setEmpresaId(req.getEmpresaId());
        if (req.getEnderecoId() != null) {
            Endereco end = repositorioEndereco.findById(req.getEnderecoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado: " + req.getEnderecoId()));
            u.setEndereco(end);
        }
        return toResponse(repositorio.save(u));
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioUpdateRequest req) {
        Usuario u = buscarEntidade(id);

        Authentication authAtualizar = SecurityContextHolder.getContext().getAuthentication();
        if (authAtualizar != null) {
            boolean isVendedor = authAtualizar.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));
            boolean isAdminOuGerente = authAtualizar.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                            || a.getAuthority().equals("ROLE_GERENTE"));
            if (isVendedor && !isAdminOuGerente
                    && !u.getPerfis().contains(PerfilUsuario.ROLE_CLIENTE)) {
                throw new AccessDeniedException("VENDEDOR só pode atualizar usuários com perfil CLIENTE.");
            }
        }

        if (req.getPerfis() != null && !req.getPerfis().isEmpty()) {
            validarHierarquiaPerfis(req.getPerfis());
            Set<PerfilUsuario> atuais = u.getPerfis();
            if (atuais.contains(PerfilUsuario.ROLE_VENDEDOR)
                    && !req.getPerfis().contains(PerfilUsuario.ROLE_VENDEDOR)) {
                long vendas = existeVendaComoFuncionario(id);
                if (vendas > 0) {
                    throw new IllegalStateException(
                            "Usuário é funcionário responsável em " + vendas +
                            " vendas. Não é possível remover o perfil ROLE_VENDEDOR.");
                }
            }
            if (atuais.contains(PerfilUsuario.ROLE_CLIENTE)
                    && !req.getPerfis().contains(PerfilUsuario.ROLE_CLIENTE)) {
                long vendas = existeVendaComoCliente(id);
                if (vendas > 0) {
                    throw new IllegalStateException(
                            "Usuário é cliente em " + vendas +
                            " vendas. Não é possível remover o perfil ROLE_CLIENTE.");
                }
            }
            u.setPerfis(req.getPerfis());
        }

        if (req.getNome() != null) u.setNome(req.getNome());
        if (req.getNomeSocial() != null) u.setNomeSocial(req.getNomeSocial());
        if (req.getEmpresaId() != null) u.setEmpresaId(req.getEmpresaId());
        if (req.getEnderecoId() != null) {
            Endereco end = repositorioEndereco.findById(req.getEnderecoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado: " + req.getEnderecoId()));
            u.setEndereco(end);
        }
        return toResponse(repositorio.save(u));
    }

    @Transactional
    public void remover(Long id) {
        Usuario u = buscarEntidade(id);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            boolean isAdmin = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            if (!isAdmin) {
                boolean alvoEhAdminOuGerente = u.getPerfis().contains(PerfilUsuario.ROLE_ADMIN)
                        || u.getPerfis().contains(PerfilUsuario.ROLE_GERENTE);
                if (alvoEhAdminOuGerente) {
                    throw new AccessDeniedException(
                        "Apenas ADMIN pode remover usuários com perfil ADMIN ou GERENTE.");
                }
            }
        }

        if (temVendas(id)) {
            throw new IllegalStateException(
                    "Usuário está vinculado a vendas existentes e não pode ser removido.");
        }
        limparProprietarioVeiculos(id);

        u.getTelefones().clear();
        u.getEmails().clear();
        u.getDocumentos().clear();
        u.getCredenciais().clear();
        u.setEndereco(null);
        u.setEmpresaId(null);
        repositorio.save(u);
        repositorio.delete(u);
    }

    public List<TelefoneResponse> listarTelefones(Long usuarioId) {
        verificarOwnership(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        return u.getTelefones().stream().map(this::toTelefoneResponse).collect(Collectors.toList());
    }

    @Transactional
    public TelefoneResponse adicionarTelefone(Long usuarioId, AssociacaoTelefoneRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        Telefone t = repositorioTelefone.findById(req.getTelefoneId())
                .orElseThrow(() -> new ResourceNotFoundException("Telefone não encontrado: " + req.getTelefoneId()));
        u.getTelefones().add(t);
        repositorio.save(u);
        return toTelefoneResponse(t);
    }

    @Transactional
    public TelefoneResponse atualizarTelefone(Long usuarioId, Long telefoneId, TelefoneRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        buscarEntidade(usuarioId);
        Telefone t = repositorioTelefone.findById(telefoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Telefone não encontrado: " + telefoneId));
        if (req.getDdd() != null) t.setDdd(req.getDdd());
        if (req.getNumero() != null) t.setNumero(req.getNumero());
        return toTelefoneResponse(repositorioTelefone.save(t));
    }

    @Transactional
    public void removerTelefone(Long usuarioId, Long telefoneId) {
        verificarAlvoClienteSeVendedor(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        u.getTelefones().removeIf(t -> t.getId().equals(telefoneId));
        repositorio.save(u);
    }

    @Transactional
    public void removerTelefoneRegistro(Long telefoneId) {
        if (repositorioTelefone.countUsuariosComTelefone(telefoneId) > 0) {
            throw new IllegalStateException("Telefone ainda está associado a um ou mais usuários.");
        }
        repositorioTelefone.deleteById(telefoneId);
    }

    public List<EmailResponse> listarEmails(Long usuarioId) {
        verificarOwnership(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        return u.getEmails().stream().map(this::toEmailResponse).collect(Collectors.toList());
    }

    @Transactional
    public EmailResponse adicionarEmail(Long usuarioId, AssociacaoEmailRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        Email e = repositorioEmail.findById(req.getEmailId())
                .orElseThrow(() -> new ResourceNotFoundException("Email não encontrado: " + req.getEmailId()));
        if (repositorioEmail.existeAssociadoAOutroUsuario(req.getEmailId(), usuarioId)) {
            throw new IllegalStateException("Este email já está vinculado a outro usuário.");
        }
        String normalizado = e.getEndereco() != null ? e.getEndereco().trim().toLowerCase() : e.getEndereco();
        if (!normalizado.equals(e.getEndereco())) {
            e.setEndereco(normalizado);
            repositorioEmail.save(e);
        }
        u.getEmails().add(e);
        repositorio.save(u);
        return toEmailResponse(e);
    }

    @Transactional
    public EmailResponse atualizarEmail(Long usuarioId, Long emailId, EmailRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        buscarEntidade(usuarioId);
        Email e = repositorioEmail.findById(emailId)
                .orElseThrow(() -> new ResourceNotFoundException("Email não encontrado: " + emailId));
        String enderecoNormalizado = req.getEndereco() != null
                ? req.getEndereco().trim().toLowerCase()
                : e.getEndereco();
        if (repositorioEmail.existsByEnderecoAndIdNot(enderecoNormalizado, emailId)) {
            throw new IllegalStateException("Este endereço de email já está cadastrado.");
        }
        e.setEndereco(enderecoNormalizado);
        return toEmailResponse(repositorioEmail.save(e));
    }

    @Transactional
    public void removerEmail(Long usuarioId, Long emailId) {
        verificarAlvoClienteSeVendedor(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        u.getEmails().removeIf(e -> e.getId().equals(emailId));
        repositorio.save(u);
    }

    @Transactional
    public void removerEmailRegistro(Long emailId) {
        if (repositorioEmail.countUsuariosComEmail(emailId) > 0) {
            throw new IllegalStateException("Email ainda está associado a um ou mais usuários.");
        }
        repositorioEmail.deleteById(emailId);
    }

    public List<DocumentoResponse> listarDocumentos(Long usuarioId) {
        verificarOwnership(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        return u.getDocumentos().stream().map(this::toDocumentoResponse).collect(Collectors.toList());
    }

    @Transactional
    public DocumentoResponse adicionarDocumento(Long usuarioId, AssociacaoDocumentoRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        Documento d = repositorioDocumento.findById(req.getDocumentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Documento não encontrado: " + req.getDocumentoId()));
        if (repositorioDocumento.existeAssociadoAOutroUsuario(req.getDocumentoId(), usuarioId)) {
            throw new IllegalStateException("Este documento já está vinculado a outro usuário.");
        }
        if (d.getNumero() != null && d.getTipo() != null) {
            String normalizado = DocumentoUtil.normalizar(d.getNumero());
            DocumentoUtil.validarNumero(d.getTipo(), normalizado);
            if (!normalizado.equals(d.getNumero())) {
                d.setNumero(normalizado);
                repositorioDocumento.save(d);
            }
        }
        u.getDocumentos().add(d);
        repositorio.save(u);
        return toDocumentoResponse(d);
    }

    @Transactional
    public DocumentoResponse atualizarDocumento(Long usuarioId, Long documentoId, DocumentoRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        buscarEntidade(usuarioId);
        Documento d = repositorioDocumento.findById(documentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento não encontrado: " + documentoId));
        if (req.getTipo() != null && !req.getTipo().equals(d.getTipo())) {
            if (repositorioDocumento.countUsuariosComDocumento(documentoId) > 0) {
                throw new IllegalStateException(
                        "O tipo de documento não pode ser alterado enquanto estiver associado a um usuário. Desassocie primeiro.");
            }
            d.setTipo(req.getTipo());
        }
        if (req.getNumero() != null) {
            String normalizado = DocumentoUtil.normalizar(req.getNumero());
            TipoDocumento tipoEfetivo = req.getTipo() != null ? req.getTipo() : d.getTipo();
            DocumentoUtil.validarNumero(tipoEfetivo, normalizado);
            d.setNumero(normalizado);
        }
        if (req.getDataEmissao() != null) d.setDataEmissao(req.getDataEmissao());
        return toDocumentoResponse(repositorioDocumento.save(d));
    }

    @Transactional
    public void removerDocumento(Long usuarioId, Long documentoId) {
        verificarAlvoClienteSeVendedor(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        u.getDocumentos().removeIf(d -> d.getId().equals(documentoId));
        repositorio.save(u);
    }

    @Transactional
    public void removerDocumentoRegistro(Long documentoId) {
        if (repositorioDocumento.countUsuariosComDocumento(documentoId) > 0) {
            throw new IllegalStateException("Documento ainda está associado a um ou mais usuários.");
        }
        repositorioDocumento.deleteById(documentoId);
    }

    public List<CredencialResponse> listarCredenciais(Long usuarioId) {
        Usuario u = buscarEntidade(usuarioId);
        return u.getCredenciais().stream().map(this::toCredencialResponse).collect(Collectors.toList());
    }

    @Transactional
    public CredencialResponse adicionarCredencial(Long usuarioId, AssociacaoCredencialRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        Credencial c = repositorioCredencial.findById(req.getCredencialId())
                .orElseThrow(() -> new ResourceNotFoundException("Credencial não encontrada: " + req.getCredencialId()));
        if (repositorioCredencial.existeAssociadoAOutroUsuario(req.getCredencialId(), usuarioId)) {
            throw new IllegalStateException("Esta credencial já está vinculada a outro usuário.");
        }
        u.getCredenciais().add(c);
        repositorio.save(u);
        return toCredencialResponse(c);
    }

    @Transactional
    public CredencialResponse criarCredencial(CredencialRequest req) {
        if ("USUARIO_SENHA".equalsIgnoreCase(req.getTipo())) {
            if (req.getNomeUsuario() == null || req.getNomeUsuario().isBlank())
                throw new IllegalArgumentException("nomeUsuario é obrigatório para tipo USUARIO_SENHA.");
            if (req.getSenha() == null || req.getSenha().isBlank())
                throw new IllegalArgumentException("senha é obrigatória para tipo USUARIO_SENHA.");
        } else if ("CODIGO_BARRA".equalsIgnoreCase(req.getTipo())) {
            if (req.getCodigo() == null)
                throw new IllegalArgumentException("codigo é obrigatório para tipo CODIGO_BARRA.");
        } else {
            throw new IllegalArgumentException(
                "Tipo de credencial inválido: '" + req.getTipo() + "'. Use USUARIO_SENHA ou CODIGO_BARRA.");
        }
        Credencial c;
        if ("CODIGO_BARRA".equalsIgnoreCase(req.getTipo())) {
            CredencialCodigoBarra cb = new CredencialCodigoBarra();
            cb.setCodigo(java.util.Objects.requireNonNullElse(req.getCodigo(), 0L));
            cb.setCriacao(LocalDateTime.now());
            cb.setInativo(false);
            c = repositorioCredencial.save(cb);
        } else {
            CredencialUsuarioSenha cs = new CredencialUsuarioSenha();
            if (req.getNomeUsuario() != null && repositorioCredencial.existsByNomeUsuario(req.getNomeUsuario())) {
                throw new IllegalStateException("Nome de usuário '" + req.getNomeUsuario() + "' já está em uso.");
            }
            cs.setNomeUsuario(req.getNomeUsuario());
            cs.setSenha(encoder.encode(req.getSenha()));
            cs.setCriacao(LocalDateTime.now());
            cs.setInativo(false);
            c = repositorioCredencial.save(cs);
        }
        return toCredencialResponse(c);
    }

    @Transactional
    public CredencialResponse atualizarCredencial(Long usuarioId, Long credencialId, CredencialRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        buscarEntidade(usuarioId);
        Credencial c = repositorioCredencial.findById(credencialId)
                .orElseThrow(() -> new ResourceNotFoundException("Credencial não encontrada: " + credencialId));

        if (c instanceof CredencialUsuarioSenha cs) {
            if (req.getNomeUsuario() != null && !req.getNomeUsuario().equals(cs.getNomeUsuario())) {
                if (!cs.isInativo() && repositorioCredencial.countUsuariosComCredencial(credencialId) > 0) {
                    throw new IllegalStateException(
                            "Não é possível alterar o nome de usuário de uma credencial ativa. Desative a credencial antes de alterá-la.");
                }
                cs.setNomeUsuario(req.getNomeUsuario());
            }
            if (req.getSenha() != null) cs.setSenha(encoder.encode(req.getSenha()));
            if (req.getInativo() != null) cs.setInativo(req.getInativo());
        } else if (c instanceof CredencialCodigoBarra cb) {
            if (req.getCodigo() != null && !req.getCodigo().equals(cb.getCodigo())) {
                if (!cb.isInativo() && repositorioCredencial.countUsuariosComCredencial(credencialId) > 0) {
                    throw new IllegalStateException(
                            "Não é possível alterar o código de uma credencial ativa. Desative a credencial antes de alterá-la.");
                }
                cb.setCodigo(req.getCodigo());
            }
            if (req.getInativo() != null) cb.setInativo(req.getInativo());
        }

        return toCredencialResponse(repositorioCredencial.save(c));
    }

    @Transactional
    public void removerCredencial(Long usuarioId, Long credencialId) {
        Usuario u = buscarEntidade(usuarioId);
        u.getCredenciais().removeIf(c -> c.getId().equals(credencialId));
        repositorio.save(u);
    }

    @Transactional
    public void removerCredencialRegistro(Long credencialId) {
        if (repositorioCredencial.countUsuariosComCredencial(credencialId) > 0) {
            throw new IllegalStateException("Credencial ainda está associada a um usuário. Desassocie primeiro.");
        }
        repositorioCredencial.deleteById(credencialId);
    }

    public EnderecoResponse buscarEndereco(Long usuarioId) {
        verificarOwnership(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        if (u.getEndereco() == null) {
            throw new ResourceNotFoundException("Usuário não possui endereço cadastrado.");
        }
        return toEnderecoResponse(u.getEndereco());
    }

    @Transactional
    public EnderecoResponse definirEndereco(Long usuarioId, EnderecoRequest req) {
        verificarAlvoClienteSeVendedor(usuarioId);
        Usuario u = buscarEntidade(usuarioId);
        Endereco end = new Endereco();
        end.setEstado(req.getEstado());
        end.setCidade(req.getCidade());
        end.setBairro(req.getBairro());
        end.setRua(req.getRua());
        end.setNumero(req.getNumero());
        end.setCodigoPostal(req.getCodigoPostal());
        end.setInformacoesAdicionais(req.getInformacoesAdicionais());
        end = repositorioEndereco.save(end);
        u.setEndereco(end);
        repositorio.save(u);
        return toEnderecoResponse(end);
    }

    @Transactional
    public void removerEndereco(Long usuarioId) {
        Usuario u = buscarEntidade(usuarioId);
        if (u.getEndereco() == null) {
            throw new ResourceNotFoundException("Usuário " + usuarioId + " não possui endereço cadastrado.");
        }
        u.setEndereco(null);
        repositorio.save(u);
    }

    @Transactional
    public void removerEnderecoRegistro(Long enderecoId) {
        if (repositorioEndereco.countUsuariosComEndereco(enderecoId) > 0) {
            throw new IllegalStateException("Endereço ainda está vinculado a um usuário.");
        }
        repositorioEndereco.deleteById(enderecoId);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listarVeiculos(Long usuarioId) {
        verificarOwnership(usuarioId);
        buscarEntidade(usuarioId);
        try {
            List<Map<String, Object>> result = restTemplate.getForObject(
                    veiculoUrl + "/api/veiculos?proprietarioId=" + usuarioId, List.class);
            return result != null ? result : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    public long contarPorEmpresa(Long empresaId) {
        return repositorio.countByEmpresaId(empresaId);
    }

    @Transactional
    public void desassociarEmpresa(Long empresaId) {
        List<Usuario> lista = repositorio.findByEmpresaId(empresaId);
        for (Usuario u : lista) {
            u.setEmpresaId(null);
        }
        repositorio.saveAll(lista);
    }

    private void verificarOwnership(Long idAlvo) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return;

        boolean isCliente = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"));
        boolean isVendedor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));

        if (isCliente) {
            String nomeUsuario = auth.getName();
            Usuario autenticado = repositorio.findByCredenciaisNomeUsuario(nomeUsuario)
                    .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));
            if (!idAlvo.equals(autenticado.getId())) {
                throw new AccessDeniedException("Você só pode acessar o seu próprio cadastro.");
            }
        }

        if (isVendedor) {
            Usuario alvo = buscarEntidade(idAlvo);
            if (!alvo.getPerfis().contains(PerfilUsuario.ROLE_CLIENTE)) {
                throw new AccessDeniedException("Vendedor só pode acessar cadastros de clientes.");
            }
        }
    }

    private void verificarAlvoClienteSeVendedor(Long idAlvo) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return;
        boolean isVendedor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));
        if (isVendedor) {
            Usuario alvo = buscarEntidade(idAlvo);
            if (!alvo.getPerfis().contains(PerfilUsuario.ROLE_CLIENTE)) {
                throw new AccessDeniedException("Vendedor só pode gerenciar usuários com perfil CLIENTE.");
            }
        }
    }

    public UsuarioResponse buscarPorNomeUsuario(String nomeUsuario) {
        Usuario u = repositorio.findByCredenciaisNomeUsuario(nomeUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: " + nomeUsuario));
        return toResponse(u);
    }

    @Transactional
    public void definirEmpresa(Long id, Long empresaId) {
        Usuario u = buscarEntidade(id);
        u.setEmpresaId(empresaId);
        repositorio.save(u);
    }

    @Transactional
    public void associarVeiculo(Long usuarioId, Long veiculoId) {
        buscarEntidade(usuarioId);
        verificarAlvoClienteSeVendedor(usuarioId);

        Map<?, ?> veiculo;
        try {
            veiculo = restTemplate.getForObject(veiculoUrl + "/api/veiculos/" + veiculoId, Map.class);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível verificar o veículo: " + e.getMessage());
        }
        if (veiculo != null && veiculo.get("proprietarioId") != null) {
            Long proprietarioAtual = ((Number) veiculo.get("proprietarioId")).longValue();
            if (!proprietarioAtual.equals(usuarioId)) {
                throw new IllegalStateException(
                        "Veículo " + veiculoId + " já está vinculado ao usuário " + proprietarioAtual
                        + ". Desassocie o proprietário atual antes de associar a outro usuário.");
            }
            return;
        }

        try {
            restTemplate.put(veiculoUrl + "/api/veiculos/" + veiculoId
                    + "/proprietario/" + usuarioId, null);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível associar o veículo: " + e.getMessage());
        }
    }

    @Transactional
    public void desassociarVeiculo(Long usuarioId, Long veiculoId) {
        buscarEntidade(usuarioId);
        try {
            restTemplate.delete(veiculoUrl + "/api/veiculos/" + veiculoId + "/proprietario");
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível desassociar o veículo: " + e.getMessage());
        }
    }

    @Transactional
    public void associarVenda(Long usuarioId, Long vendaId) {
        buscarEntidade(usuarioId);
        try {
            restTemplate.put(vendaUrl + "/api/vendas/" + vendaId + "/usuario/" + usuarioId, null);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível associar a venda: " + e.getMessage());
        }
    }

    @Transactional
    public void desassociarVenda(Long usuarioId, Long vendaId) {
        buscarEntidade(usuarioId);
        try {
            restTemplate.delete(vendaUrl + "/api/vendas/" + vendaId + "/usuario/" + usuarioId);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível desassociar a venda: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listarVendas(Long usuarioId) {
        verificarOwnership(usuarioId);
        buscarEntidade(usuarioId);
        try {
            List<Map<String, Object>> comoCliente = restTemplate.getForObject(
                    vendaUrl + "/api/vendas?clienteId=" + usuarioId, List.class);
            List<Map<String, Object>> comoFuncionario = restTemplate.getForObject(
                    vendaUrl + "/api/vendas?funcionarioId=" + usuarioId, List.class);
            List<Map<String, Object>> result = new java.util.ArrayList<>();
            if (comoCliente != null) result.addAll(comoCliente);
            if (comoFuncionario != null) result.addAll(comoFuncionario);
            return result;
        } catch (Exception e) {
            return List.of();
        }
    }

    private void validarHierarquiaPerfis(Set<PerfilUsuario> perfisNovos) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return;

        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return;

        boolean isGerente = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_GERENTE"));
        if (isGerente) {
            if (perfisNovos.contains(PerfilUsuario.ROLE_ADMIN)) {
                throw new IllegalStateException("Gerente não pode atribuir o perfil ROLE_ADMIN.");
            }
            return;
        }

        boolean isVendedor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));
        if (isVendedor) {
            for (PerfilUsuario p : perfisNovos) {
                if (p != PerfilUsuario.ROLE_CLIENTE) {
                    throw new IllegalStateException("Vendedor só pode criar usuários com o perfil ROLE_CLIENTE.");
                }
            }
            return;
        }

        throw new AccessDeniedException("Perfil insuficiente para atribuir perfis a usuários.");
    }

    private Usuario buscarEntidade(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: " + id));
    }

    private boolean temVendas(Long usuarioId) {
        try {
            Map<?, ?> rc = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/existe?clienteId=" + usuarioId, Map.class);
            if (rc != null && Boolean.TRUE.equals(rc.get("existe"))) return true;
            Map<?, ?> rf = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/existe?funcionarioId=" + usuarioId, Map.class);
            if (rf != null && Boolean.TRUE.equals(rf.get("existe"))) return true;
        } catch (Exception e) {
            throw new IllegalStateException(
                "Não foi possível verificar as vendas do usuário. Tente novamente mais tarde.");
        }
        return false;
    }

    private long existeVendaComoFuncionario(Long usuarioId) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/count?funcionarioId=" + usuarioId, Map.class);
            if (r != null && r.containsKey("count")) return ((Number) r.get("count")).longValue();
        } catch (Exception ignored) {}
        return 0;
    }

    private long existeVendaComoCliente(Long usuarioId) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/count?clienteId=" + usuarioId, Map.class);
            if (r != null && r.containsKey("count")) return ((Number) r.get("count")).longValue();
        } catch (Exception ignored) {}
        return 0;
    }

    private void limparProprietarioVeiculos(Long usuarioId) {
        try {
            restTemplate.delete(veiculoUrl + "/api/veiculos/proprietario?usuarioId=" + usuarioId);
        } catch (Exception ignored) {}
    }

    public UsuarioResponse toResponse(Usuario u) {
        UsuarioResponse r = new UsuarioResponse();
        r.setId(u.getId());
        r.setNome(u.getNome());
        r.setNomeSocial(u.getNomeSocial());
        r.setPerfis(u.getPerfis());
        r.setEmpresaId(u.getEmpresaId());
        return r;
    }

    private TelefoneResponse toTelefoneResponse(Telefone t) {
        TelefoneResponse r = new TelefoneResponse();
        r.setId(t.getId());
        r.setDdd(t.getDdd());
        r.setNumero(t.getNumero());
        return r;
    }

    private EmailResponse toEmailResponse(Email e) {
        EmailResponse r = new EmailResponse();
        r.setId(e.getId());
        r.setEndereco(e.getEndereco());
        return r;
    }

    private DocumentoResponse toDocumentoResponse(Documento d) {
        DocumentoResponse r = new DocumentoResponse();
        r.setId(d.getId());
        r.setTipo(d.getTipo());
        r.setNumero(d.getNumero());
        r.setDataEmissao(d.getDataEmissao());
        return r;
    }

    private CredencialResponse toCredencialResponse(Credencial c) {
        CredencialResponse r = new CredencialResponse();
        r.setId(c.getId());
        r.setCriacao(c.getCriacao());
        r.setUltimoAcesso(c.getUltimoAcesso());
        r.setInativo(c.isInativo());
        if (c instanceof CredencialUsuarioSenha cs) {
            r.setTipo("USUARIO_SENHA");
            r.setNomeUsuario(cs.getNomeUsuario());
        } else {
            r.setTipo("CODIGO_BARRA");
        }
        return r;
    }

    private EnderecoResponse toEnderecoResponse(Endereco e) {
        EnderecoResponse r = new EnderecoResponse();
        r.setId(e.getId());
        r.setEstado(e.getEstado());
        r.setCidade(e.getCidade());
        r.setBairro(e.getBairro());
        r.setRua(e.getRua());
        r.setNumero(e.getNumero());
        r.setCodigoPostal(e.getCodigoPostal());
        r.setInformacoesAdicionais(e.getInformacoesAdicionais());
        return r;
    }
}
