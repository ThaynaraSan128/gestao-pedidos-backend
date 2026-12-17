package br.com.academia.gestaopedidos.controller;

import br.com.academia.gestaopedidos.dto.CategoriaRequest;
import br.com.academia.gestaopedidos.dto.CategoriaResponse;
import br.com.academia.gestaopedidos.service.CategoriaService;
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
@RequestMapping("/api/categorias")
@Tag(name = "Categorias", description = "Cadastro e consulta de categorias de produtos.")
public class CategoriaController {
    private final CategoriaService service;
    public CategoriaController(CategoriaService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Lista categorias")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public List<CategoriaResponse> listar() { return service.listar(); }

    @GetMapping("/{id}")
    @Operation(summary = "Busca categoria por ID")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Categoria encontrada"),
            @ApiResponse(responseCode = "404", description = "Categoria não encontrada")})
    public CategoriaResponse buscar(@PathVariable Long id) { return service.buscar(id); }

    @PostMapping
    @Operation(summary = "Cadastra categoria", description = "O nome é obrigatório e deve ser único.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @io.swagger.v3.oas.annotations.media.Content(
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = """
                    {"nome":"Papelaria","descricao":"Materiais de escritório e estudo"}
                    """)))
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Categoria criada"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "409", description = "Nome já cadastrado")})
    public ResponseEntity<CategoriaResponse> criar(@Valid @RequestBody CategoriaRequest request) {
        CategoriaResponse criada = service.criar(request);
        return ResponseEntity.created(URI.create("/api/categorias/" + criada.id())).body(criada);
    }
    @PutMapping("/{id}")
    @Operation(summary = "Atualiza categoria")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @io.swagger.v3.oas.annotations.media.Content(
            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = """
                    {"nome":"Papelaria","descricao":"Materiais de escritório e estudo"}
                    """)))
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Categoria atualizada"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Categoria não encontrada"),
            @ApiResponse(responseCode = "409", description = "Nome já cadastrado")})
    public CategoriaResponse atualizar(@PathVariable Long id,
                                                               @Valid @RequestBody CategoriaRequest request) {
        return service.atualizar(id, request);
    }
    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui categoria")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Categoria excluída"),
            @ApiResponse(responseCode = "404", description = "Categoria não encontrada"),
            @ApiResponse(responseCode = "409", description = "Categoria possui produtos vinculados")})
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
