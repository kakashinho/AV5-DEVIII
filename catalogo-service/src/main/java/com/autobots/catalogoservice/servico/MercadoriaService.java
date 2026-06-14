package com.autobots.catalogoservice.servico;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.autobots.catalogoservice.dto.EstoqueRequest;
import com.autobots.catalogoservice.dto.MercadoriaRequest;
import com.autobots.catalogoservice.dto.MercadoriaResponse;
import com.autobots.catalogoservice.entidade.Mercadoria;
import com.autobots.catalogoservice.excecao.ResourceNotFoundException;
import com.autobots.catalogoservice.excecao.ServicoIndisponivelException;
import com.autobots.catalogoservice.repositorio.RepositorioMercadoria;

@Service
public class MercadoriaService {

    private final RepositorioMercadoria repositorio;
    private final RestTemplate restTemplate;

    @Value("${servico.venda.url:http://localhost:8086}")
    private String vendaUrl;

    public MercadoriaService(RepositorioMercadoria repositorio, RestTemplate restTemplate) {
        this.repositorio = repositorio;
        this.restTemplate = restTemplate;
    }

    public List<MercadoriaResponse> listar() {
        return repositorio.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<MercadoriaResponse> listarPorEmpresa(Long empresaId) {
        return repositorio.findByEmpresaId(empresaId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    public MercadoriaResponse buscar(Long id) {
        return toResponse(repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mercadoria não encontrada: " + id)));
    }

    @Transactional
    public MercadoriaResponse criar(MercadoriaRequest req) {
        if (req.getQuantidadeEstoque() < 0) {
            throw new IllegalArgumentException("Quantidade inicial não pode ser negativa.");
        }
        if (req.getValidade() != null && req.getFabricacao() != null
                && req.getValidade().isBefore(req.getFabricacao())) {
            throw new IllegalArgumentException("Data de validade não pode ser anterior à data de fabricação.");
        }

        Mercadoria m = new Mercadoria();
        m.setNome(req.getNome());
        m.setDescricao(req.getDescricao());
        m.setValor(req.getValor());
        m.setQuantidade(req.getQuantidadeEstoque());
        m.setValidade(req.getValidade());
        m.setFabricacao(req.getFabricacao());
        m.setEmpresaId(req.getEmpresaId());
        m.setCadastro(LocalDateTime.now());

        return toResponse(repositorio.save(m));
    }

    @Transactional
    public MercadoriaResponse atualizar(Long id, MercadoriaRequest req) {
        Mercadoria m = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mercadoria não encontrada: " + id));

        LocalDate validade = req.getValidade() != null ? req.getValidade() : m.getValidade();
        LocalDate fabricacao = req.getFabricacao() != null ? req.getFabricacao() : m.getFabricacao();
        if (validade != null && fabricacao != null && validade.isBefore(fabricacao)) {
            throw new IllegalArgumentException("Data de validade não pode ser anterior à data de fabricação.");
        }

        if (req.getNome() != null) m.setNome(req.getNome());
        if (req.getDescricao() != null) m.setDescricao(req.getDescricao());
        if (req.getValor() != null) m.setValor(req.getValor());
        if (req.getValidade() != null) m.setValidade(req.getValidade());
        if (req.getFabricacao() != null) m.setFabricacao(req.getFabricacao());

        return toResponse(repositorio.save(m));
    }

    @Transactional
    public MercadoriaResponse ajustarEstoque(Long id, EstoqueRequest body) {
        Mercadoria m = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mercadoria não encontrada: " + id));

        long quantidade = body.getQuantidade();
        String operacao = body.getOperacao();

        if ("CONSUMIR".equals(operacao)) {
            if (m.getQuantidade() < quantidade) {
                throw new IllegalStateException("Estoque insuficiente para a operação.");
            }
            m.setQuantidade(m.getQuantidade() - quantidade);
        } else if ("RESTAURAR".equals(operacao)) {
            m.setQuantidade(m.getQuantidade() + quantidade);
        } else {
            throw new IllegalArgumentException("Operação inválida: " + operacao);
        }

        return toResponse(repositorio.save(m));
    }

    @Transactional
    public void remover(Long id) {
        Mercadoria m = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mercadoria não encontrada: " + id));

        if (m.getEmpresaId() != null) {
            throw new IllegalStateException("Mercadoria está associada à empresa " + m.getEmpresaId()
                    + ". Desassocie primeiro via DELETE /api/empresas/" + m.getEmpresaId()
                    + "/mercadorias/" + id + ".");
        }

        try {
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> resp = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/interno/existe?mercadoriaId=" + id,
                    (Class<java.util.Map<String, Object>>) (Class<?>) java.util.Map.class);
            if (resp != null && Boolean.TRUE.equals(resp.get("existe"))) {
                throw new IllegalStateException("Mercadoria possui itens de venda e não pode ser removida.");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new ServicoIndisponivelException(
                    "Serviço de vendas indisponível. Não foi possível verificar se a mercadoria possui vendas.");
        }

        repositorio.delete(m);
    }

    @Transactional
    public MercadoriaResponse desassociarDeEmpresa(Long id) {
        Mercadoria m = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mercadoria não encontrada: " + id));
        try {
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> resp = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/interno/existe?mercadoriaId=" + id,
                    (Class<java.util.Map<String, Object>>) (Class<?>) java.util.Map.class);
            if (resp != null && Boolean.TRUE.equals(resp.get("existe"))) {
                throw new IllegalStateException("Mercadoria possui itens de venda e não pode ser desassociada da empresa.");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new ServicoIndisponivelException(
                    "Serviço de vendas indisponível. Não foi possível verificar se a mercadoria possui vendas.");
        }
        m.setEmpresaId(null);
        return toResponse(repositorio.save(m));
    }

    @Transactional
    public void desassociarEmpresa(Long empresaId) {
        List<Mercadoria> mercadorias = repositorio.findByEmpresaId(empresaId);
        for (Mercadoria m : mercadorias) {
            m.setEmpresaId(null);
        }
        repositorio.saveAll(mercadorias);
    }

    @Transactional
    public MercadoriaResponse atualizarEmpresa(Long id, Long empresaId) {
        Mercadoria m = repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mercadoria não encontrada: " + id));
        m.setEmpresaId(empresaId);
        return toResponse(repositorio.save(m));
    }

    public long contar(Long empresaId) {
        return repositorio.countByEmpresaId(empresaId);
    }

    public MercadoriaResponse toResponse(Mercadoria m) {
        MercadoriaResponse r = new MercadoriaResponse();
        r.setId(m.getId());
        r.setNome(m.getNome());
        r.setDescricao(m.getDescricao());
        r.setValor(m.getValor());
        r.setQuantidadeEstoque(m.getQuantidade());
        r.setDisponivel(m.isDisponivel());
        r.setValidade(m.getValidade());
        r.setFabricacao(m.getFabricacao());
        r.setCadastro(m.getCadastro());
        r.setEmpresaId(m.getEmpresaId());
        return r;
    }
}
