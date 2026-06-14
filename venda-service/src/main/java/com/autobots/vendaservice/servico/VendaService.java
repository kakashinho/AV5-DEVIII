package com.autobots.vendaservice.servico;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.autobots.vendaservice.cliente.UsuarioInfo;
import com.autobots.vendaservice.dto.ItemServicoDto;
import com.autobots.vendaservice.dto.ItemVendaDto;
import com.autobots.vendaservice.dto.VendaRequest;
import com.autobots.vendaservice.dto.VendaResponse;
import com.autobots.vendaservice.entidade.ItemServico;
import com.autobots.vendaservice.entidade.ItemVenda;
import com.autobots.vendaservice.entidade.Venda;
import com.autobots.vendaservice.enumeracao.PerfilUsuario;
import com.autobots.vendaservice.enumeracao.StatusVenda;
import com.autobots.vendaservice.excecao.ErroDeCampo;
import com.autobots.vendaservice.excecao.ResourceNotFoundException;
import com.autobots.vendaservice.excecao.VendaNaoValidaException;
import com.autobots.vendaservice.repositorio.RepositorioVenda;

@Service
public class VendaService {

    private final RepositorioVenda repositorio;
    private final RestTemplate restTemplate;

    @Value("${servico.usuario.url:http://localhost:8081}")
    private String usuarioUrl;

    @Value("${servico.veiculo.url:http://localhost:8084}")
    private String veiculoUrl;

    @Value("${servico.catalogo.url:http://localhost:8083}")
    private String catalogoUrl;

    @Value("${internal.token}")
    private String internalToken;

    public VendaService(RepositorioVenda repositorio, RestTemplate restTemplate) {
        this.repositorio = repositorio;
        this.restTemplate = restTemplate;
    }

    public List<VendaResponse> listar(Long clienteId, Long funcionarioId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<Venda> todas = repositorio.findAll();

        if (auth != null) {
            boolean isCliente = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"));
            boolean isVendedor = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));

            if (isCliente || isVendedor) {
                Long meuId = buscarIdDoAutenticado(auth.getName());
                if (meuId == null) return List.of();
                if (isCliente) {
                    todas = todas.stream()
                            .filter(v -> meuId.equals(v.getClienteId()))
                            .collect(Collectors.toList());
                } else {
                    todas = todas.stream()
                            .filter(v -> meuId.equals(v.getFuncionarioId()))
                            .collect(Collectors.toList());
                }
            }
        }

        if (clienteId != null) {
            todas = todas.stream()
                    .filter(v -> clienteId.equals(v.getClienteId()))
                    .collect(Collectors.toList());
        }
        if (funcionarioId != null) {
            todas = todas.stream()
                    .filter(v -> funcionarioId.equals(v.getFuncionarioId()))
                    .collect(Collectors.toList());
        }

        return todas.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<VendaResponse> listarPorEmpresa(Long empresaId, LocalDate dataInicio, LocalDate dataFim) {
        List<Venda> vendas;
        if (dataInicio != null && dataFim != null) {
            vendas = repositorio.findByEmpresaIdAndPeriodo(
                    empresaId, dataInicio.atStartOfDay(), dataFim.atTime(LocalTime.MAX));
        } else {
            vendas = repositorio.findByEmpresaId(empresaId);
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            boolean isCliente = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"));
            boolean isVendedor = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));
            if (isCliente || isVendedor) {
                Long meuId = buscarIdDoAutenticado(auth.getName());
                if (meuId == null) return List.of();
                if (isCliente) {
                    final Long id = meuId;
                    vendas = vendas.stream().filter(v -> id.equals(v.getClienteId())).collect(Collectors.toList());
                } else {
                    final Long id = meuId;
                    vendas = vendas.stream().filter(v -> id.equals(v.getFuncionarioId())).collect(Collectors.toList());
                }
            }
        }

        return vendas.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public VendaResponse buscar(Long id) {
        Venda v = buscarEntidade(id);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            boolean isCliente = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"));
            boolean isVendedor = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));
            if (isCliente || isVendedor) {
                Long meuId = buscarIdDoAutenticado(auth.getName());
                if (isCliente && (meuId == null || !meuId.equals(v.getClienteId()))) {
                    throw new AccessDeniedException("Você não tem acesso a esta venda.");
                }
                if (isVendedor && (meuId == null || !meuId.equals(v.getFuncionarioId()))) {
                    throw new AccessDeniedException("Você não tem acesso a esta venda.");
                }
            }
        }
        return toResponse(v);
    }

    private Long buscarIdDoAutenticado(String nomeUsuario) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    usuarioUrl + "/api/usuarios/me?nomeUsuario=" + nomeUsuario, Map.class);
            if (r != null && r.containsKey("id")) return ((Number) r.get("id")).longValue();
        } catch (Exception ignored) {}
        return null;
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listarVeiculosPorEmpresa(Long empresaId) {
        List<Long> ids = repositorio.findDistinctVeiculoIdsByEmpresaId(empresaId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Long veiculoId : ids) {
            try {
                Map<String, Object> v = restTemplate.getForObject(
                        veiculoUrl + "/api/veiculos/" + veiculoId, Map.class);
                if (v != null) result.add(v);
            } catch (Exception ignored) {}
        }
        return result;
    }

    @Transactional
    public VendaResponse criar(VendaRequest req) {
        if (req.getEmpresaId() == null) {
            throw new IllegalArgumentException("empresaId é obrigatório.");
        }

        List<ErroDeCampo> erros = new ArrayList<>();

        boolean semItens = (req.getItens() == null || req.getItens().isEmpty());
        boolean semServicos = (req.getServicos() == null || req.getServicos().isEmpty());
        if (semItens && semServicos) {
            erros.add(new ErroDeCampo("itens", "A venda deve conter pelo menos uma mercadoria ou um serviço."));
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            boolean isVendedor = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"));
            if (isVendedor) {
                Long meuId = buscarIdDoAutenticado(auth.getName());
                if (meuId == null) {
                    throw new IllegalStateException(
                        "Não foi possível identificar o usuário autenticado. Tente novamente.");
                }
                if (req.getFuncionarioId() == null) {
                    req.setFuncionarioId(meuId);
                } else if (!meuId.equals(req.getFuncionarioId())) {
                    throw new AccessDeniedException(
                        "Vendedor só pode registrar vendas em seu próprio nome. " +
                        "Seu ID: " + meuId + ", funcionarioId informado: " + req.getFuncionarioId());
                }
            } else {
                if (req.getFuncionarioId() == null) {
                    throw new IllegalArgumentException("funcionarioId é obrigatório para ADMIN e GERENTE.");
                }
            }
        }

        if (req.getClienteId().equals(req.getFuncionarioId())) {
            erros.add(new ErroDeCampo("funcionarioId",
                    "O cliente e o funcionário responsável não podem ser a mesma pessoa."));
        }

        UsuarioInfo clienteInfo = buscarUsuarioInfo(req.getClienteId());
        if (clienteInfo == null || !clienteInfo.perfis().contains(PerfilUsuario.ROLE_CLIENTE)) {
            erros.add(new ErroDeCampo("clienteId",
                    "O usuário informado como cliente não possui o perfil ROLE_CLIENTE."));
        }
        UsuarioInfo funcionarioInfo = buscarUsuarioInfo(req.getFuncionarioId());
        if (funcionarioInfo == null || !funcionarioInfo.perfis().contains(PerfilUsuario.ROLE_VENDEDOR)) {
            erros.add(new ErroDeCampo("funcionarioId",
                    "O usuário informado como funcionário não possui o perfil ROLE_VENDEDOR."));
        }

        if (req.getVeiculoId() != null) {
            try {
                Map<?, ?> veiculoInfo = restTemplate.getForObject(
                        veiculoUrl + "/api/veiculos/" + req.getVeiculoId(), Map.class);
                if (veiculoInfo == null) {
                    erros.add(new ErroDeCampo("veiculoId",
                            "Veículo " + req.getVeiculoId() + " não encontrado."));
                } else if (veiculoInfo.get("proprietarioId") != null) {
                    Long proprietarioId = ((Number) veiculoInfo.get("proprietarioId")).longValue();
                    if (!proprietarioId.equals(req.getClienteId())) {
                        erros.add(new ErroDeCampo("veiculoId",
                                "O veículo não pertence ao cliente informado (proprietário atual: "
                                + proprietarioId + ")."));
                    }
                } else {
                    erros.add(new ErroDeCampo("veiculoId",
                            "O veículo " + req.getVeiculoId() + " não possui proprietário registrado."));
                }
            } catch (Exception e) {
                erros.add(new ErroDeCampo("veiculoId",
                        "Não foi possível validar o veículo informado. Tente novamente: " + e.getMessage()));
            }
        }

        if (req.getItens() != null) {
            for (ItemVendaDto dto : req.getItens()) {
                try {
                    verificarEstoqueDisponivel(dto.getMercadoriaId(), dto.getQuantidade());
                } catch (IllegalStateException e) {
                    erros.add(new ErroDeCampo("itens", e.getMessage()));
                }
            }
        }

        if (!erros.isEmpty()) {
            throw new VendaNaoValidaException(erros);
        }

        Venda v = new Venda();
        v.setIdentificacao(req.getIdentificacao());
        v.setStatus(StatusVenda.ABERTA);
        v.setCadastro(LocalDateTime.now());
        v.setEmpresaId(req.getEmpresaId());
        v.setClienteId(req.getClienteId());
        v.setFuncionarioId(req.getFuncionarioId());
        v.setVeiculoId(req.getVeiculoId());

        v.setClienteNomeSnapshot(buscarNomeUsuario(req.getClienteId()));
        v.setFuncionarioNomeSnapshot(buscarNomeUsuario(req.getFuncionarioId()));
        v.setVeiculoPlacaSnapshot(buscarPlacaVeiculo(req.getVeiculoId()));

        BigDecimal totalCalculado = BigDecimal.ZERO;

        if (req.getItens() != null) {
            for (ItemVendaDto dto : req.getItens()) {
                BigDecimal precoReal = buscarPrecoDaMercadoria(dto.getMercadoriaId());
                BigDecimal subtotalCalculado = precoReal.multiply(BigDecimal.valueOf(dto.getQuantidade()));

                ItemVenda item = new ItemVenda();
                item.setVenda(v);
                item.setMercadoriaId(dto.getMercadoriaId());
                item.setMercadoriaNomeSnapshot(
                        dto.getMercadoriaNomeSnapshot() != null
                                ? dto.getMercadoriaNomeSnapshot()
                                : buscarNomeDaMercadoria(dto.getMercadoriaId()));
                item.setPrecoUnitarioSnapshot(precoReal);
                item.setQuantidade(dto.getQuantidade());
                item.setSubtotal(subtotalCalculado);
                v.getItens().add(item);
                totalCalculado = totalCalculado.add(subtotalCalculado);
            }
        }

        if (req.getServicos() != null) {
            for (ItemServicoDto dto : req.getServicos()) {
                BigDecimal precoReal = buscarPrecoDoServico(dto.getServicoId());

                ItemServico item = new ItemServico();
                item.setVenda(v);
                item.setServicoId(dto.getServicoId());
                item.setServicoNomeSnapshot(
                        dto.getServicoNomeSnapshot() != null
                                ? dto.getServicoNomeSnapshot()
                                : buscarNomeDoServico(dto.getServicoId()));
                item.setPrecoSnapshot(precoReal);
                v.getServicos().add(item);
                totalCalculado = totalCalculado.add(precoReal);
            }
        }

        v.setValorTotal(totalCalculado);

        Venda vendaSalva = repositorio.save(v);

        List<Long> mercadoriasConsumidas = new ArrayList<>();
        Map<Long, Integer> qtdConsumidas = new HashMap<>();
        try {
            if (req.getItens() != null) {
                for (ItemVendaDto dto : req.getItens()) {
                    consumirEstoque(dto.getMercadoriaId(), dto.getQuantidade());
                    mercadoriasConsumidas.add(dto.getMercadoriaId());
                    qtdConsumidas.put(dto.getMercadoriaId(), dto.getQuantidade());
                }
            }
        } catch (Exception e) {
            for (Long mid : mercadoriasConsumidas) {
                try { restaurarEstoque(mid, qtdConsumidas.get(mid)); } catch (Exception ignored) {}
            }
            vendaSalva.setStatus(StatusVenda.CANCELADA);
            repositorio.save(vendaSalva);
            throw new IllegalStateException(
                "Falha ao consumir estoque. A venda foi criada com status CANCELADA. Detalhe: " + e.getMessage());
        }

        return toResponse(vendaSalva);
    }

    @Transactional
    public VendaResponse atualizar(Long id, VendaRequest req) {
        Venda v = buscarEntidade(id);

        if (v.getStatus() == StatusVenda.FECHADA || v.getStatus() == StatusVenda.CANCELADA) {
            throw new IllegalStateException(
                    "Venda com status " + v.getStatus() + " não pode ser alterada.");
        }

        if (req.getClienteId() != null && !req.getClienteId().equals(v.getClienteId())) {
            throw new IllegalStateException("O cliente de uma venda não pode ser alterado após a criação.");
        }
        if (req.getFuncionarioId() != null && !req.getFuncionarioId().equals(v.getFuncionarioId())) {
            throw new IllegalStateException("O funcionário responsável não pode ser alterado após a criação.");
        }
        if (req.getVeiculoId() != null && !req.getVeiculoId().equals(v.getVeiculoId())) {
            throw new IllegalStateException("O veículo da venda não pode ser alterado após a criação.");
        }
        if (req.getEmpresaId() != null && !req.getEmpresaId().equals(v.getEmpresaId())) {
            throw new IllegalStateException("A empresa de uma venda não pode ser alterada após a criação.");
        }

        boolean itensAtualizados = req.getItens() != null;
        boolean servicosAtualizados = req.getServicos() != null;
        boolean semItensNovos = itensAtualizados && req.getItens().isEmpty();
        boolean semServicosNovos = servicosAtualizados && req.getServicos().isEmpty();
        boolean itensFinais = itensAtualizados ? !req.getItens().isEmpty() : !v.getItens().isEmpty();
        boolean servicosFinais = servicosAtualizados ? !req.getServicos().isEmpty() : !v.getServicos().isEmpty();
        if (!itensFinais && !servicosFinais) {
            throw new IllegalStateException("A venda deve conter pelo menos uma mercadoria ou um serviço.");
        }

        if (req.getStatus() == StatusVenda.CANCELADA && v.getStatus() == StatusVenda.ABERTA) {
            for (ItemVenda item : v.getItens()) {
                restaurarEstoque(item.getMercadoriaId(), item.getQuantidade());
            }
        }

        if (req.getItens() != null) {
            Map<Long, Integer> qtdAntigas = v.getItens().stream()
                    .collect(Collectors.toMap(ItemVenda::getMercadoriaId, ItemVenda::getQuantidade,
                            Integer::sum));
            Map<Long, Integer> qtdNovas = req.getItens().stream()
                    .collect(Collectors.toMap(ItemVendaDto::getMercadoriaId, ItemVendaDto::getQuantidade,
                            Integer::sum));


            for (Map.Entry<Long, Integer> entry : qtdAntigas.entrySet()) {
                Long mid = entry.getKey();
                int antiga = entry.getValue();
                int nova = qtdNovas.getOrDefault(mid, 0);
                if (nova < antiga) {
                    restaurarEstoque(mid, antiga - nova);
                }
            }
            for (Map.Entry<Long, Integer> entry : qtdNovas.entrySet()) {
                Long mid = entry.getKey();
                int nova = entry.getValue();
                int antiga = qtdAntigas.getOrDefault(mid, 0);
                if (nova > antiga) {
                    consumirEstoque(mid, nova - antiga);
                }
            }

            v.getItens().clear();
            BigDecimal totalItens = BigDecimal.ZERO;
            for (ItemVendaDto dto : req.getItens()) {
                BigDecimal precoReal = buscarPrecoDaMercadoria(dto.getMercadoriaId());
                BigDecimal subtotalCalculado = precoReal.multiply(BigDecimal.valueOf(dto.getQuantidade()));

                ItemVenda item = new ItemVenda();
                item.setVenda(v);
                item.setMercadoriaId(dto.getMercadoriaId());
                item.setMercadoriaNomeSnapshot(
                        dto.getMercadoriaNomeSnapshot() != null
                                ? dto.getMercadoriaNomeSnapshot()
                                : buscarNomeDaMercadoria(dto.getMercadoriaId()));
                item.setPrecoUnitarioSnapshot(precoReal);
                item.setQuantidade(dto.getQuantidade());
                item.setSubtotal(subtotalCalculado);
                v.getItens().add(item);
                totalItens = totalItens.add(subtotalCalculado);
            }

            BigDecimal totalServicosAtual = v.getServicos().stream()
                    .map(s -> s.getPrecoSnapshot() != null ? s.getPrecoSnapshot() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (req.getServicos() == null) {
                v.setValorTotal(totalItens.add(totalServicosAtual));
            }
        }

        if (req.getServicos() != null) {
            v.getServicos().clear();
            BigDecimal totalServicos = BigDecimal.ZERO;
            for (ItemServicoDto dto : req.getServicos()) {
                BigDecimal precoReal = buscarPrecoDoServico(dto.getServicoId());

                ItemServico item = new ItemServico();
                item.setVenda(v);
                item.setServicoId(dto.getServicoId());
                item.setServicoNomeSnapshot(
                        dto.getServicoNomeSnapshot() != null
                                ? dto.getServicoNomeSnapshot()
                                : buscarNomeDoServico(dto.getServicoId()));
                item.setPrecoSnapshot(precoReal);
                v.getServicos().add(item);
                totalServicos = totalServicos.add(precoReal);
            }

            BigDecimal totalItensAtual = v.getItens().stream()
                    .map(i -> i.getSubtotal() != null ? i.getSubtotal() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            v.setValorTotal(totalItensAtual.add(totalServicos));
        }

        if (req.getIdentificacao() != null) v.setIdentificacao(req.getIdentificacao());
        if (req.getStatus() != null) v.setStatus(req.getStatus());

        return toResponse(repositorio.save(v));
    }

    @Transactional
    public void remover(Long id) {
        Venda v = buscarEntidade(id);

        if (v.getStatus() == StatusVenda.FECHADA || v.getStatus() == StatusVenda.CANCELADA) {
            throw new IllegalStateException(
                    "Venda com status " + v.getStatus() + " não pode ser excluída.");
        }

        for (ItemVenda item : v.getItens()) {
            restaurarEstoque(item.getMercadoriaId(), item.getQuantidade());
        }

        repositorio.delete(v);
    }

    @Transactional
    public void associarEmpresa(Long vendaId, Long empresaId) {
        Venda v = buscarEntidade(vendaId);
        v.setEmpresaId(empresaId);
        repositorio.save(v);
    }

    @Transactional
    public void desassociarEmpresa(Long vendaId, Long empresaId) {
        throw new IllegalStateException(
            "Venda não pode ser desassociada de uma empresa: operação proibida por integridade contábil.");
    }

    public long contarPorEmpresa(Long empresaId) {
        return repositorio.countByEmpresaId(empresaId);
    }

    public long contarPorCliente(Long clienteId) {
        return repositorio.countByClienteId(clienteId);
    }

    public long contarPorFuncionario(Long funcionarioId) {
        return repositorio.countByFuncionarioId(funcionarioId);
    }

    public long contarPorVeiculo(Long veiculoId) {
        return repositorio.countByVeiculoId(veiculoId);
    }

    public boolean existeVendaAbertaComVeiculo(Long veiculoId) {
        return repositorio.existsByVeiculoIdAndStatus(veiculoId, StatusVenda.ABERTA);
    }

    public long contarItensMercadoria(Long mercadoriaId) {
        return repositorio.countItensByMercadoriaId(mercadoriaId);
    }

    public long contarItensServico(Long servicoId) {
        return repositorio.countServicosByServicoId(servicoId);
    }

    private Venda buscarEntidade(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venda não encontrada: " + id));
    }

    private BigDecimal buscarPrecoDaMercadoria(Long mercadoriaId) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    catalogoUrl + "/api/mercadorias/" + mercadoriaId, Map.class);
            if (r != null && r.get("valor") != null)
                return new BigDecimal(r.get("valor").toString());
        } catch (Exception ignored) {}
        return BigDecimal.ZERO;
    }

    private String buscarNomeDaMercadoria(Long mercadoriaId) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    catalogoUrl + "/api/mercadorias/" + mercadoriaId, Map.class);
            if (r != null) return (String) r.get("nome");
        } catch (Exception ignored) {}
        return null;
    }

    private BigDecimal buscarPrecoDoServico(Long servicoId) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    catalogoUrl + "/api/servicos/" + servicoId, Map.class);
            if (r != null && r.get("valor") != null)
                return new BigDecimal(r.get("valor").toString());
        } catch (Exception ignored) {}
        return BigDecimal.ZERO;
    }

    private String buscarNomeDoServico(Long servicoId) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    catalogoUrl + "/api/servicos/" + servicoId, Map.class);
            if (r != null) return (String) r.get("nome");
        } catch (Exception ignored) {}
        return null;
    }

    private void chamarEstoqueInterno(Long mercadoriaId, int quantidade, String operacao) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Internal-Token", internalToken);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(
                Map.of("quantidade", quantidade, "operacao", operacao), headers);
        restTemplate.exchange(
                catalogoUrl + "/api/mercadorias/interno/" + mercadoriaId + "/estoque",
                HttpMethod.PATCH, entity, Void.class);
    }

    private void consumirEstoque(Long mercadoriaId, int quantidade) {
        try {
            chamarEstoqueInterno(mercadoriaId, quantidade, "CONSUMIR");
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            if (e.getStatusCode() == org.springframework.http.HttpStatus.CONFLICT) {
                throw new IllegalStateException("Estoque insuficiente para a mercadoria " + mercadoriaId + ".");
            }
            throw e;
        }
    }

    private void restaurarEstoque(Long mercadoriaId, int quantidade) {
        try {
            chamarEstoqueInterno(mercadoriaId, quantidade, "RESTAURAR");
        } catch (Exception ignored) {}
    }

    private void verificarEstoqueDisponivel(Long mercadoriaId, int quantidade) {
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    catalogoUrl + "/api/mercadorias/" + mercadoriaId, Map.class);
            if (r != null && r.get("quantidadeEstoque") != null) {
                long estoque = ((Number) r.get("quantidadeEstoque")).longValue();
                if (estoque < quantidade) {
                    throw new IllegalStateException(
                        "Estoque insuficiente para mercadoria " + mercadoriaId +
                        ". Disponível: " + estoque + ", solicitado: " + quantidade);
                }
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(
                "Não foi possível verificar estoque da mercadoria " + mercadoriaId + ": " + e.getMessage());
        }
    }

    private UsuarioInfo buscarUsuarioInfo(Long usuarioId) {
        if (usuarioId == null) return null;
        try {
            return restTemplate.getForObject(
                    usuarioUrl + "/api/usuarios/" + usuarioId, UsuarioInfo.class);
        } catch (Exception ignored) {}
        return null;
    }

    private String buscarNomeUsuario(Long usuarioId) {
        UsuarioInfo info = buscarUsuarioInfo(usuarioId);
        return info != null ? info.nome() : null;
    }

    private String buscarPlacaVeiculo(Long veiculoId) {
        if (veiculoId == null) return null;
        try {
            Map<?, ?> r = restTemplate.getForObject(
                    veiculoUrl + "/api/veiculos/" + veiculoId, Map.class);
            if (r != null) return (String) r.get("placa");
        } catch (Exception ignored) {}
        return null;
    }

    public VendaResponse toResponse(Venda v) {
        VendaResponse r = new VendaResponse();
        r.setId(v.getId());
        r.setIdentificacao(v.getIdentificacao());
        r.setStatus(v.getStatus());
        r.setCadastro(v.getCadastro());
        r.setValorTotal(v.getValorTotal());
        r.setClienteId(v.getClienteId());
        r.setClienteNomeSnapshot(v.getClienteNomeSnapshot());
        r.setFuncionarioId(v.getFuncionarioId());
        r.setFuncionarioNomeSnapshot(v.getFuncionarioNomeSnapshot());
        r.setVeiculoId(v.getVeiculoId());
        r.setVeiculoPlacaSnapshot(v.getVeiculoPlacaSnapshot());
        r.setEmpresaId(v.getEmpresaId());

        r.setItens(v.getItens().stream().map(i -> {
            ItemVendaDto dto = new ItemVendaDto();
            dto.setMercadoriaId(i.getMercadoriaId());
            dto.setMercadoriaNomeSnapshot(i.getMercadoriaNomeSnapshot());
            dto.setPrecoUnitarioSnapshot(i.getPrecoUnitarioSnapshot());
            dto.setQuantidade(i.getQuantidade());
            dto.setSubtotal(i.getSubtotal());
            return dto;
        }).collect(Collectors.toList()));

        r.setServicos(v.getServicos().stream().map(s -> {
            ItemServicoDto dto = new ItemServicoDto();
            dto.setServicoId(s.getServicoId());
            dto.setServicoNomeSnapshot(s.getServicoNomeSnapshot());
            dto.setPrecoSnapshot(s.getPrecoSnapshot());
            return dto;
        }).collect(Collectors.toList()));

        return r;
    }
}
