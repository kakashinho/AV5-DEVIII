package com.autobots.empresaservice.servico;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.autobots.empresaservice.dto.EmpresaRequest;
import com.autobots.empresaservice.dto.EmpresaResponse;
import com.autobots.empresaservice.dto.EmpresaUpdateRequest;
import com.autobots.empresaservice.dto.EnderecoRequest;
import com.autobots.empresaservice.entidade.Empresa;
import com.autobots.empresaservice.entidade.Endereco;
import com.autobots.empresaservice.entidade.Telefone;
import com.autobots.empresaservice.excecao.ResourceNotFoundException;
import com.autobots.empresaservice.excecao.ServicoIndisponivelException;
import com.autobots.empresaservice.repositorio.RepositorioEmpresa;
import com.autobots.empresaservice.repositorio.RepositorioEndereco;
import com.autobots.empresaservice.repositorio.RepositorioTelefone;

@Service
public class EmpresaService {

    private static final Logger log = LoggerFactory.getLogger(EmpresaService.class);

    private final RepositorioEmpresa repositorio;
    private final RepositorioTelefone repositorioTelefone;
    private final RepositorioEndereco repositorioEndereco;
    private final RestTemplate restTemplate;

    @Value("${servico.usuario.url:http://localhost:8081}")
    private String usuarioUrl;

    @Value("${servico.catalogo.url:http://localhost:8083}")
    private String catalogoUrl;

    @Value("${servico.venda.url:http://localhost:8086}")
    private String vendaUrl;

    public EmpresaService(RepositorioEmpresa repositorio,
                          RepositorioTelefone repositorioTelefone,
                          RepositorioEndereco repositorioEndereco,
                          RestTemplate restTemplate) {
        this.repositorio = repositorio;
        this.repositorioTelefone = repositorioTelefone;
        this.repositorioEndereco = repositorioEndereco;
        this.restTemplate = restTemplate;
    }

    public List<EmpresaResponse> listar() {
        return repositorio.findAll().stream()
                .map(e -> toResponse(e, false))
                .collect(Collectors.toList());
    }

    public EmpresaResponse buscar(Long id) {
        Empresa empresa = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + id));
        return toResponse(empresa, true);
    }

    @Transactional
    public EmpresaResponse criar(EmpresaRequest req) {
        Empresa empresa = new Empresa();
        empresa.setRazaoSocial(req.getRazaoSocial());
        empresa.setNomeFantasia(req.getNomeFantasia());
        empresa.setCadastro(LocalDateTime.now());

        if (req.getEndereco() != null) {
            Endereco end = new Endereco();
            end.setEstado(req.getEndereco().getEstado());
            end.setCidade(req.getEndereco().getCidade());
            end.setBairro(req.getEndereco().getBairro());
            end.setRua(req.getEndereco().getRua());
            end.setNumero(req.getEndereco().getNumero());
            end.setCodigoPostal(req.getEndereco().getCodigoPostal());
            end.setInformacoesAdicionais(req.getEndereco().getInformacoesAdicionais());
            empresa.setEndereco(repositorioEndereco.save(end));
        }

        if (req.getTelefones() != null) {
            req.getTelefones().forEach(t -> {
                Telefone tel = new Telefone();
                tel.setDdd(t.getDdd());
                tel.setNumero(t.getNumero());
                empresa.getTelefones().add(repositorioTelefone.save(tel));
            });
        }

        return toResponse(repositorio.save(empresa), false);
    }

    @Transactional
    public EmpresaResponse atualizar(Long id, EmpresaUpdateRequest req) {
        Empresa empresa = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + id));
        if (req.getRazaoSocial() != null) empresa.setRazaoSocial(req.getRazaoSocial());
        if (req.getNomeFantasia() != null) empresa.setNomeFantasia(req.getNomeFantasia());
        return toResponse(repositorio.save(empresa), false);
    }

    @Transactional
    public void remover(Long id) {
        Empresa empresa = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + id));

        long totalVendas = contarVendas(id);
        if (totalVendas > 0) {
            throw new IllegalStateException("Empresa possui " + totalVendas + " vendas registradas e não pode ser removida.");
        }

        desassociarUsuarios(id);
        desassociarMercadorias(id);
        desassociarServicos(id);

        empresa.getTelefones().clear();
        empresa.setEndereco(null);
        repositorio.save(empresa);

        repositorio.delete(empresa);
    }

    @Transactional
    public EmpresaResponse definirEndereco(Long empresaId, EnderecoRequest req) {
        Empresa empresa = repositorio.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + empresaId));
        Endereco end = new Endereco();
        end.setEstado(req.getEstado());
        end.setCidade(req.getCidade());
        end.setBairro(req.getBairro());
        end.setRua(req.getRua());
        end.setNumero(req.getNumero());
        end.setCodigoPostal(req.getCodigoPostal());
        end.setInformacoesAdicionais(req.getInformacoesAdicionais());
        end = repositorioEndereco.save(end);
        empresa.setEndereco(end);
        return toResponse(repositorio.save(empresa), false);
    }

    @Transactional
    public void associarTelefone(Long empresaId, Long telefoneId) {
        Empresa empresa = repositorio.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + empresaId));
        Telefone telefone = repositorioTelefone.findById(telefoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Telefone não encontrado: " + telefoneId));
        boolean jaVinculado = empresa.getTelefones().stream()
                .anyMatch(t -> t.getId().equals(telefoneId));
        if (jaVinculado) {
            throw new IllegalStateException(
                    "Telefone " + telefoneId + " já está vinculado à empresa " + empresaId + ".");
        }
        empresa.getTelefones().add(telefone);
        repositorio.save(empresa);
    }

    @Transactional
    public void removerTelefone(Long empresaId, Long telefoneId) {
        Empresa empresa = repositorio.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + empresaId));
        empresa.getTelefones().removeIf(t -> t.getId().equals(telefoneId));
        repositorio.save(empresa);
    }

    @Transactional
    public void removerEndereco(Long empresaId) {
        Empresa empresa = repositorio.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + empresaId));
        empresa.setEndereco(null);
        repositorio.save(empresa);
    }

    @Transactional
    public void associarUsuario(Long empresaId, Long usuarioId) {
        repositorio.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + empresaId));

        try {
            Map<?, ?> usuario = restTemplate.getForObject(
                    usuarioUrl + "/api/usuarios/" + usuarioId, Map.class);
            if (usuario != null) {
                Object empresaAtual = usuario.get("empresaId");
                if (empresaAtual != null && !empresaAtual.toString().equals(empresaId.toString())) {
                    throw new IllegalStateException(
                            "Usuário " + usuarioId + " já pertence à empresa " + empresaAtual + ".");
                }
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Não foi possível verificar o vínculo do usuário (serviço indisponível): " + e.getMessage());
        }

        try {
            restTemplate.put(usuarioUrl + "/api/usuarios/" + usuarioId + "/empresa/" + empresaId, null);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível associar o usuário: " + e.getMessage());
        }
    }

    @Transactional
    public void desassociarUsuario(Long empresaId, Long usuarioId) {
        repositorio.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + empresaId));
        try {
            restTemplate.delete(usuarioUrl + "/api/usuarios/" + usuarioId + "/empresa");
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível desassociar o usuário: " + e.getMessage());
        }
    }

    public List<Map<String, Object>> listarUsuarios(Long empresaId, String perfil) {
        repositorio.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada: " + empresaId));
        String url = usuarioUrl + "/api/empresas/" + empresaId + "/usuarios";
        if (perfil != null && !perfil.isBlank()) {
            url += "?perfil=" + perfil;
        }
        try {
            ResponseEntity<Object> resp = restTemplate.exchange(url, HttpMethod.GET, null, Object.class);
            return extrairListaUsuarios(resp.getBody());
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível listar os usuários da empresa: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extrairListaUsuarios(Object body) {
        if (body instanceof List<?> list) {
            return (List<Map<String, Object>>) (List<?>) list;
        }
        if (body instanceof Map<?, ?> map) {
            Object embedded = map.get("_embedded");
            if (embedded instanceof Map<?, ?> emb) {
                for (Object valor : emb.values()) {
                    if (valor instanceof List<?> lista) {
                        return (List<Map<String, Object>>) (List<?>) lista;
                    }
                }
            }
        }
        return List.of();
    }

    private long contarVendas(Long empresaId) {
        try {
            Map<?, ?> resp = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/count?empresaId=" + empresaId, Map.class);
            if (resp != null && resp.containsKey("count")) {
                return ((Number) resp.get("count")).longValue();
            }
        } catch (Exception e) {
            throw new ServicoIndisponivelException(
                "Não foi possível verificar as vendas da empresa. Tente novamente mais tarde.");
        }
        return 0;
    }

    private void desassociarUsuarios(Long empresaId) {
        try {
            restTemplate.postForObject(
                    usuarioUrl + "/api/empresas/" + empresaId + "/usuarios/desassociar", null, Void.class);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Não foi possível desassociar os usuários da empresa " + empresaId
                    + ". A remoção foi abortada: " + e.getMessage());
        }
    }

    private void desassociarMercadorias(Long empresaId) {
        try {
            restTemplate.patchForObject(
                    catalogoUrl + "/api/empresas/" + empresaId + "/mercadorias/desassociar", null, Void.class);
        } catch (Exception e) {
            log.warn("Falha ao desassociar mercadorias da empresa {}: {}", empresaId, e.getMessage());
        }
    }

    private void desassociarServicos(Long empresaId) {
        try {
            restTemplate.patchForObject(
                    catalogoUrl + "/api/empresas/" + empresaId + "/servicos/desassociar", null, Void.class);
        } catch (Exception e) {
            log.warn("Falha ao desassociar serviços da empresa {}: {}", empresaId, e.getMessage());
        }
    }

    private EmpresaResponse toResponse(Empresa e, boolean comContagens) {
        EmpresaResponse r = new EmpresaResponse();
        r.setId(e.getId());
        r.setRazaoSocial(e.getRazaoSocial());
        r.setNomeFantasia(e.getNomeFantasia());
        r.setCadastro(e.getCadastro());

        if (comContagens) {
            r.setTotalUsuarios(buscarCount(usuarioUrl + "/api/empresas/" + e.getId() + "/usuarios/count", "count"));
            r.setTotalMercadorias(buscarCount(catalogoUrl + "/api/mercadorias/count?empresaId=" + e.getId(), "total"));
            r.setTotalServicos(buscarCount(catalogoUrl + "/api/servicos/count?empresaId=" + e.getId(), "total"));
            r.setTotalVendas(buscarCount(vendaUrl + "/api/vendas/count?empresaId=" + e.getId(), "count"));
        }
        return r;
    }

    private long buscarCount(String url, String chave) {
        try {
            Map<?, ?> resp = restTemplate.getForObject(url, Map.class);
            if (resp != null && resp.containsKey(chave)) {
                return ((Number) resp.get(chave)).longValue();
            }
        } catch (Exception ignored) {}
        return 0;
    }
}
