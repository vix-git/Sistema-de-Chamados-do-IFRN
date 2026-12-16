package br.edu.ifrn.chamados.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 150) String nome,
        @Pattern(regexp = "(?s).*\\S.*") @Email @Size(max = 180) String email,
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 40) String matricula,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) @Size(min = 8, max = 72) String senha,
        @Positive Long setorId
) {
}
