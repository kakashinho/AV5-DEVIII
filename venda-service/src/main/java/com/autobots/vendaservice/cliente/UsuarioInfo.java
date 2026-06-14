package com.autobots.vendaservice.cliente;

import java.util.List;

import com.autobots.vendaservice.enumeracao.PerfilUsuario;

public record UsuarioInfo(Long id, String nome, List<PerfilUsuario> perfis) {}
