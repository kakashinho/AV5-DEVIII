package com.autobots.usuarioservice.entidade;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class CredencialCodigoBarra extends Credencial {

    @Column(nullable = false, unique = true)
    private long codigo;
}
