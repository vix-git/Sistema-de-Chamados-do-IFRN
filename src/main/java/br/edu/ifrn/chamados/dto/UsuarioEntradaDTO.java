package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.TipoUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioEntradaDTO(
        @NotBlank(message = "O nome do usuário é obrigatório.")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
        String nome,
        @NotBlank(message = "O email é obrigatório.")
        @Email(message = "O email informado é inválido.")
        @Size(max = 180, message = "O email deve ter no máximo 180 caracteres.")
        String email,
        @NotBlank(message = "A matrícula é obrigatória.")
        @Size(max = 40, message = "A matrícula deve ter no máximo 40 caracteres.")
        String matricula,
        @NotNull(message = "O tipo do usuário é obrigatório.")
        TipoUsuario tipo,
        Long setorId
) {
}
