package com.autobots.usuarioservice.entidade;

import java.time.LocalDate;

import com.autobots.usuarioservice.enumeracao.TipoDocumento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "documento", uniqueConstraints = {
    @UniqueConstraint(name = "uk_documento_tipo_numero", columnNames = {"tipo", "numero"})
})
@Getter
@Setter
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoDocumento tipo;

    @Column(nullable = false)
    private LocalDate dataEmissao;

    @Column(nullable = false)
    private String numero;
}
