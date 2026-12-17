package br.com.academia.gestaopedidos.controller;

import br.com.academia.gestaopedidos.dto.ClienteRequest;
import br.com.academia.gestaopedidos.dto.ClienteResponse;
import br.com.academia.gestaopedidos.service.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clientes")
@Tag(name = "Clientes", description = "Cadastro e consulta de clientes.")
public class ClienteController {
    private final ClienteService service;
    public ClienteController(ClienteService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Lista clientes", description = "Retorna todos os clientes cadastrados.")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public List<ClienteResponse> listar() { return service.listar(); }

    @GetMapping("/{id}")
    @Operation(summary = "Busca cliente por ID")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado")})
    public ClienteResponse buscar(@PathVariable Long id) { return service.buscar(id); }

    @PostMapping
    @Operation(summary = "Cadastra cliente", description = "CPF e e-mail devem ser únicos; envie CPF sem pontuação.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @io.swagger.v3.oas.annotations.media.Content(
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = """
                    {"nomeCompleto":"Maria Silva","cpf":"52998224725","email":"maria.silva@example.com","telefone":"11987654321"}
                    """)))
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Cliente criado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "409", description = "CPF ou e-mail já cadastrado")})
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody ClienteRequest request) {
        ClienteResponse criado = service.criar(request);
        return ResponseEntity.created(URI.create("/api/clientes/" + criado.id())).body(criado);
    }
    @PutMapping("/{id}")
    @Operation(summary = "Atualiza cliente", description = "Substitui os dados do cliente informado.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @io.swagger.v3.oas.annotations.media.Content(
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = """
                    {"nomeCompleto":"Maria Silva","cpf":"52998224725","email":"maria.silva@example.com","telefone":"11987654321"}
                    """)))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Cliente atualizado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado"),
            @ApiResponse(responseCode = "409", description = "CPF ou e-mail já cadastrado")})
    public ClienteResponse atualizar(@PathVariable Long id,
                                                            @Valid @RequestBody ClienteRequest request) {
        return service.atualizar(id, request);
    }
    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui cliente")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Cliente excluído"),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado")})
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
