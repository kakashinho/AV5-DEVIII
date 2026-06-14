package com.autobots.vendaservice.entidade;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class ItemVenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venda_id")
    private Venda venda;

    @Column(name = "mercadoria_id", nullable = false)
    private Long mercadoriaId;

    @Column(name = "mercadoria_nome_snapshot")
    private String mercadoriaNomeSnapshot;

    @Column(name = "preco_unitario_snapshot", precision = 10, scale = 2)
    private BigDecimal precoUnitarioSnapshot;

    private int quantidade;

    @Column(precision = 10, scale = 2)
    private BigDecimal subtotal;
}
