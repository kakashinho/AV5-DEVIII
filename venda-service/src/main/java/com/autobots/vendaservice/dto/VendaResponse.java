package com.autobots.vendaservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.hateoas.RepresentationModel;

import com.autobots.vendaservice.enumeracao.StatusVenda;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VendaResponse extends RepresentationModel<VendaResponse> {
    private Long id;
    private String identificacao;
    private StatusVenda status;
    private LocalDateTime cadastro;
    private BigDecimal valorTotal;
    private Long clienteId;
    private String clienteNomeSnapshot;
    private Long funcionarioId;
    private String funcionarioNomeSnapshot;
    private Long veiculoId;
    private String veiculoPlacaSnapshot;
    private Long empresaId;
    private List<ItemVendaDto> itens;
    private List<ItemServicoDto> servicos;
}
