package com.autobots.veiculoservice.servico;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.autobots.veiculoservice.dto.VeiculoRequest;
import com.autobots.veiculoservice.dto.VeiculoResponse;
import com.autobots.veiculoservice.dto.VeiculoUpdateRequest;
import com.autobots.veiculoservice.entidade.Veiculo;
import com.autobots.veiculoservice.excecao.ResourceNotFoundException;
import com.autobots.veiculoservice.excecao.ServicoIndisponivelException;
import com.autobots.veiculoservice.repositorio.RepositorioVeiculo;

@Service
public class VeiculoService {

    private final RepositorioVeiculo repositorio;
    private final RestTemplate restTemplate;

    @Value("${servico.usuario.url:http://localhost:8081}")
    private String usuarioUrl;

    @Value("${servico.venda.url:http://localhost:8086}")
    private String vendaUrl;

    public VeiculoService(RepositorioVeiculo repositorio, RestTemplate restTemplate) {
        this.repositorio = repositorio;
        this.restTemplate = restTemplate;
    }

    public List<VeiculoResponse> listar() {
        return repositorio.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<VeiculoResponse> listarPorProprietario(Long proprietarioId) {
        return repositorio.findByProprietarioId(proprietarioId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public VeiculoResponse buscar(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public VeiculoResponse criar(VeiculoRequest req) {
        if (repositorio.existsByPlaca(req.getPlaca())) {
            throw new IllegalStateException("Já existe um veículo com a placa '" + req.getPlaca() + "'.");
        }

        if (req.getProprietarioId() != null) {
            validarProprietarioExiste(req.getProprietarioId());
        }

        Veiculo v = new Veiculo();
        v.setTipo(req.getTipo());
        v.setModelo(req.getModelo());
        v.setPlaca(req.getPlaca());
        v.setProprietarioId(req.getProprietarioId());
        return toResponse(repositorio.save(v));
    }

    @Transactional
    public VeiculoResponse atualizar(Long id, VeiculoUpdateRequest req) {
        Veiculo v = buscarEntidade(id);

        if (req.getPlaca() != null && !req.getPlaca().equals(v.getPlaca())) {
            if (repositorio.existsByPlacaAndIdNot(req.getPlaca(), id)) {
                throw new IllegalStateException("Já existe um veículo com a placa '" + req.getPlaca() + "'.");
            }
            if (temVendaAberta(id)) {
                throw new IllegalStateException(
                        "Veículo está em uma ou mais vendas abertas. Finalize as vendas antes de alterar a placa.");
            }
            v.setPlaca(req.getPlaca());
        }

        if (req.getTipo() != null) v.setTipo(req.getTipo());
        if (req.getModelo() != null) v.setModelo(req.getModelo());

        return toResponse(repositorio.save(v));
    }

    @Transactional
    public VeiculoResponse transferirProprietario(Long id, Long novoProprietarioId) {
        Veiculo v = buscarEntidade(id);

        if (novoProprietarioId.equals(v.getProprietarioId())) {
            return toResponse(v);
        }

        v.setProprietarioId(novoProprietarioId);
        return toResponse(repositorio.save(v));
    }

    @Transactional
    public VeiculoResponse removerProprietario(Long id) {
        Veiculo v = buscarEntidade(id);
        v.setProprietarioId(null);
        return toResponse(repositorio.save(v));
    }

    @Transactional
    public void removerProprietarioPorUsuario(Long usuarioId) {
        List<Veiculo> veiculos = repositorio.findByProprietarioId(usuarioId);
        for (Veiculo v : veiculos) {
            v.setProprietarioId(null);
        }
        repositorio.saveAll(veiculos);
    }

    @Transactional
    public void remover(Long id) {
        Veiculo v = buscarEntidade(id);

        if (v.getProprietarioId() != null) {
            throw new IllegalStateException(
                    "Veículo possui proprietário (usuário " + v.getProprietarioId()
                    + "). Remova o proprietário antes de excluir.");
        }

        if (temVenda(id)) {
            throw new IllegalStateException(
                    "Veículo possui vendas vinculadas e não pode ser removido.");
        }

        repositorio.delete(v);
    }

    private Veiculo buscarEntidade(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Veículo não encontrado: " + id));
    }

    private void validarProprietarioExiste(Long proprietarioId) {
        try {
            restTemplate.getForObject(usuarioUrl + "/api/usuarios/" + proprietarioId, Map.class);
        } catch (RestClientException e) {
            String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
            if (msg.contains("404") || msg.contains("not found")) {
                throw new IllegalArgumentException("Proprietário com id " + proprietarioId + " não encontrado.");
            }
            throw new ServicoIndisponivelException("Serviço de usuários indisponível. Tente novamente mais tarde.");
        }
    }

    private boolean temVenda(Long veiculoId) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/count?veiculoId=" + veiculoId, Map.class);
            if (r != null && r.containsKey("count")) {
                return ((Number) r.get("count")).longValue() > 0;
            }
            return false;
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException(
                    "Serviço de vendas indisponível. Não foi possível verificar vendas vinculadas.");
        }
    }

    private boolean temVendaAberta(Long veiculoId) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    vendaUrl + "/api/vendas/existe?veiculoId=" + veiculoId + "&status=ABERTA", Map.class);
            if (r != null) return Boolean.TRUE.equals(r.get("existe"));
            return false;
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException(
                    "Serviço de vendas indisponível. Não foi possível verificar vendas abertas.");
        }
    }

    private String buscarNomeProprietario(Long proprietarioId) {
        if (proprietarioId == null) return null;
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    usuarioUrl + "/api/usuarios/" + proprietarioId, Map.class);
            if (r != null && r.containsKey("nome")) return (String) r.get("nome");
        } catch (Exception ignored) {}
        return null;
    }

    public VeiculoResponse toResponse(Veiculo v) {
        VeiculoResponse r = new VeiculoResponse();
        r.setId(v.getId());
        r.setTipo(v.getTipo());
        r.setModelo(v.getModelo());
        r.setPlaca(v.getPlaca());
        r.setProprietarioId(v.getProprietarioId());
        r.setProprietarioNome(buscarNomeProprietario(v.getProprietarioId()));
        return r;
    }
}
