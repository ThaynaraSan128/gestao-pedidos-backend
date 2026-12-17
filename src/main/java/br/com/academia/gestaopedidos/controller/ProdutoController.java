package br.com.academia.gestaopedidos.controller;

import br.com.academia.gestaopedidos.dto.ProdutoRequest;
import br.com.academia.gestaopedidos.dto.ProdutoResponse;
import br.com.academia.gestaopedidos.service.ProdutoService;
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
@RequestMapping("/api/produtos")
@Tag(name = "Produtos", description = "Cadastro e consulta de produtos e seus estoques.")
public class ProdutoController {
    private final ProdutoService service;
    public ProdutoController(ProdutoService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Lista produtos")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public List<ProdutoResponse> listar() { return service.listar(); }

    @GetMapping("/{id}")
    @Operation(summary = "Busca produto por ID")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Produto encontrado"),
            @ApiResponse(responseCode = "404", description = "Produto não encontrado")})
    public ProdutoResponse buscar(@PathVariable Long id) { return service.buscar(id); }

    @PostMapping
    @Operation(summary = "Cadastra produto", description = "Preço deve ser positivo, estoque não negativo e categoria existente.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @io.swagger.v3.oas.annotations.media.Content(
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = """
                    {"nome":"Caderno universitário","descricao":"Caderno de 10 matérias","precoUnitario":19.90,"quantidadeEstoque":25,"categoriaId":1}
                    """)))
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Produto criado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Categoria não encontrada"),
            @ApiResponse(responseCode = "409", description = "Violação de integridade")})
    public ResponseEntity<ProdutoResponse> criar(@Valid @RequestBody ProdutoRequest request) {
        ProdutoResponse criado = service.criar(request);
        return ResponseEntity.created(URI.create("/api/produtos/" + criado.id())).body(criado);
    }
    @PutMapping("/{id}")
    @Operation(summary = "Atualiza produto")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @io.swagger.v3.oas.annotations.media.Content(
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = """
                    {"nome":"Caderno universitário","descricao":"Caderno de 10 matérias","precoUnitario":19.90,"quantidadeEstoque":25,"categoriaId":1}
                    """)))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Produto atualizado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Produto ou categoria não encontrado"),
            @ApiResponse(responseCode = "409", description = "Violação de integridade")})
    public ProdutoResponse atualizar(@PathVariable Long id,
                                                            @Valid @RequestBody ProdutoRequest request) {
        return service.atualizar(id, request);
    }
    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui produto")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Produto excluído"),
            @ApiResponse(responseCode = "404", description = "Produto não encontrado")})
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
