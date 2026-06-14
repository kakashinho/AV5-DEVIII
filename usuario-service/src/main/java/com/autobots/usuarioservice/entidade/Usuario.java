package com.autobots.usuarioservice.entidade;

import java.util.HashSet;
import java.util.Set;

import com.autobots.usuarioservice.enumeracao.PerfilUsuario;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToOne;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column
    private String nomeSocial;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<PerfilUsuario> perfis = new HashSet<>();

    @ManyToMany
    @JoinTable(
        name = "usuario_telefone",
        joinColumns = @JoinColumn(name = "usuario_id"),
        inverseJoinColumns = @JoinColumn(name = "telefone_id")
    )
    private Set<Telefone> telefones = new HashSet<>();

    @OneToOne(fetch = FetchType.LAZY)
    private Endereco endereco;

    @ManyToMany
    @JoinTable(
        name = "usuario_documento",
        joinColumns = @JoinColumn(name = "usuario_id"),
        inverseJoinColumns = @JoinColumn(name = "documento_id")
    )
    private Set<Documento> documentos = new HashSet<>();

    @ManyToMany
    @JoinTable(
        name = "usuario_email",
        joinColumns = @JoinColumn(name = "usuario_id"),
        inverseJoinColumns = @JoinColumn(name = "email_id")
    )
    private Set<Email> emails = new HashSet<>();

    @ManyToMany
    @JoinTable(
        name = "usuario_credencial",
        joinColumns = @JoinColumn(name = "usuario_id"),
        inverseJoinColumns = @JoinColumn(name = "credencial_id")
    )
    private Set<Credencial> credenciais = new HashSet<>();

    @Column(name = "empresa_id")
    private Long empresaId;
}
