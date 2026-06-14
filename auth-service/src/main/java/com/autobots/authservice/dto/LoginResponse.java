package com.autobots.authservice.dto;

import org.springframework.hateoas.RepresentationModel;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginResponse extends RepresentationModel<LoginResponse> {
    private String token;
    private String tipo = "Bearer";
}
