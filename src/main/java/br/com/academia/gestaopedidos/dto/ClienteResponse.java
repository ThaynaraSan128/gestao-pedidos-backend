package br.com.academia.gestaopedidos.dto;

import br.com.academia.gestaopedidos.entity.Cliente;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Dados cadastrais de um cliente.")
public record ClienteResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Maria Silva") String nomeCompleto,
        @Schema(example = "52998224725") String cpf,
        @Schema(example = "maria.silva@example.com") String email,
        @Schema(example = "11987654321") String telefone) {
    public static ClienteResponse from(Cliente cliente) {
        return new ClienteResponse(cliente.getId(), cliente.getNomeCompleto(), cliente.getCpf(),
                cliente.getEmail(), cliente.getTelefone());
    }
}
