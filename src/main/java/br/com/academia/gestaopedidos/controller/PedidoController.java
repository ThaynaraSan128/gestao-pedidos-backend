package br.com.academia.gestaopedidos.controller;

import br.com.academia.gestaopedidos.dto.CriarPedidoRequest;
import br.com.academia.gestaopedidos.dto.PedidoResponse;
import br.com.academia.gestaopedidos.entity.SituacaoPedido;
import br.com.academia.gestaopedidos.service.PedidoService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {
    private final PedidoService service;

    public PedidoController(PedidoService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<PedidoResponse> criar(@Valid @RequestBody CriarPedidoRequest request) {
        PedidoResponse pedido = service.criar(request);
        return ResponseEntity.created(URI.create("/api/pedidos/" + pedido.id())).body(pedido);
    }

    @GetMapping("/{id}")
    public PedidoResponse buscar(@PathVariable Long id) { return service.buscar(id); }

    @GetMapping
    public List<PedidoResponse> listar(@RequestParam(required = false) Long clienteId,
                                       @RequestParam(required = false) SituacaoPedido situacao) {
        return service.listar(clienteId, situacao);
    }

    @PostMapping("/{id}/finalizar")
    public PedidoResponse finalizar(@PathVariable Long id) { return service.finalizar(id); }

    @PostMapping("/{id}/cancelar")
    public PedidoResponse cancelar(@PathVariable Long id) { return service.cancelar(id); }
}
