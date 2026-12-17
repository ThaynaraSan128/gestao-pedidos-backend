package br.com.academia.gestaopedidos.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "pedidos")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SituacaoPedido situacao;

    @Column(name = "valor_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal valorTotal;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPedido> itens = new ArrayList<>();

    @Version
    private Long versao;

    protected Pedido() {}

    public Pedido(Cliente cliente, Instant dataCriacao) {
        this.cliente = cliente;
        this.dataCriacao = dataCriacao;
        this.situacao = SituacaoPedido.CRIADO;
        this.valorTotal = BigDecimal.ZERO.setScale(2);
    }

    public void adicionarItem(ItemPedido item) {
        itens.add(item);
        item.definirPedido(this);
    }

    public void definirValorTotal(BigDecimal valorTotal) { this.valorTotal = valorTotal; }
    public void finalizar() { this.situacao = SituacaoPedido.FINALIZADO; }
    public void cancelar() { this.situacao = SituacaoPedido.CANCELADO; }

    public Long getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public Instant getDataCriacao() { return dataCriacao; }
    public SituacaoPedido getSituacao() { return situacao; }
    public BigDecimal getValorTotal() { return valorTotal; }
    public List<ItemPedido> getItens() { return Collections.unmodifiableList(itens); }
}
