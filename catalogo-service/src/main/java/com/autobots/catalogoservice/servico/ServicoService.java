package com.autobots.catalogoservice.servico;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.autobots.catalogoservice.dto.ServicoRequest;
import com.autobots.catalogoservice.dto.ServicoResponse;
import com.autobots.catalogoservice.entidade.Servico;
import com.autobots.catalogoservice.excecao.ResourceNotFoundException;
import com.autobots.catalogoservice.excecao.ServicoIndisponivelException;
import com.autobots.catalogoservice.repositorio.RepositorioServico;

@Service
public class ServicoService {

    private final RepositorioServico repositorio;
    private final RestTemplate restTemplate;

    @Value("${servico.venda.url:http://localhost:8086}")
    private String vendaUrl;

    public ServicoService(RepositorioServico repositorio, RestTemplate restTemplate) {
        this.repositorio = repositorio;
        this.restTemplate = restTemplate;
    }

    public List<ServicoResponse> listar() {
        return repositorio.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ServicoResponse> listarPorEmpresa(Long empresaId) {
        return repositorio.findByEmpresaId(empresaId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    public ServicoResponse buscar(Long id) {
        return toResponse(repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado: " + id)));
    }

    @Transactional
    public ServicoResponse criar(ServicoRequest req) {
        Servico s = new Servico();
        s.setNome(req.getNome());
        s.setDescricao(req.getDescricao());
        s.setValor(req.getValor());
        s.setEmpresaId(req.getEmpresaId());
        s.setCadastro(LocalDateTime.now());
        return toResponse(repositorio.save(s));
    }

    @Transactional
    public ServicoResponse atualizar(Long id, ServicoRequest req) {
        Servico s = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado: " + id));
        if (req.getNome() != null) s.setNome(req.getNome());
        if (req.getDescricao() != null) s.setDescricao(req.getDescricao());
        if (req.getValor() != null) s.setValor(req.getValor());
        return toResponse(repositorio.save(s));
    }

    @Transactional
    public void remover(Long id) {
        Servico s = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado: " + id));
        if (s.getEmpresaId() != null) {
            throw new IllegalStateException("Serviço está associado à empresa " + s.getEmpresaId()
                    + ". Desassocie primeiro via DELETE /api/empresas/" + s.getEmpresaId()
                    + "/servicos/" + id + ".");
        }

        try {
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> resp = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/interno/existe?servicoId=" + id,
                    (Class<java.util.Map<String, Object>>) (Class<?>) java.util.Map.class);
            if (resp != null && Boolean.TRUE.equals(resp.get("existe"))) {
                throw new IllegalStateException("Serviço possui itens de venda e não pode ser removido.");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new ServicoIndisponivelException(
                    "Serviço de vendas indisponível. Não foi possível verificar se o serviço possui vendas.");
        }

        repositorio.delete(s);
    }

    @Transactional
    public ServicoResponse desassociarDeEmpresa(Long id) {
        Servico s = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado: " + id));
        try {
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> resp = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/interno/existe?servicoId=" + id,
                    (Class<java.util.Map<String, Object>>) (Class<?>) java.util.Map.class);
            if (resp != null && Boolean.TRUE.equals(resp.get("existe"))) {
                throw new IllegalStateException("Serviço possui itens de venda e não pode ser desassociado da empresa.");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new ServicoIndisponivelException(
                    "Serviço de vendas indisponível. Não foi possível verificar se o serviço possui vendas.");
        }
        s.setEmpresaId(null);
        return toResponse(repositorio.save(s));
    }

    @Transactional
    public void desassociarEmpresa(Long empresaId) {
        List<Servico> servicos = repositorio.findByEmpresaId(empresaId);
        for (Servico s : servicos) {
            s.setEmpresaId(null);
        }
        repositorio.saveAll(servicos);
    }

    @Transactional
    public ServicoResponse atualizarEmpresa(Long id, Long empresaId) {
        Servico s = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado: " + id));
        s.setEmpresaId(empresaId);
        return toResponse(repositorio.save(s));
    }

    public long contar(Long empresaId) {
        return repositorio.countByEmpresaId(empresaId);
    }

    public ServicoResponse toResponse(Servico s) {
        ServicoResponse r = new ServicoResponse();
        r.setId(s.getId());
        r.setNome(s.getNome());
        r.setDescricao(s.getDescricao());
        r.setValor(s.getValor());
        r.setCadastro(s.getCadastro());
        r.setEmpresaId(s.getEmpresaId());
        return r;
    }
}
