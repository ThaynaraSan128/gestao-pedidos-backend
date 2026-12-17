package br.com.academia.gestaopedidos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "produtos")
@Check(constraints = "preco_unitario > 0 AND quantidade_estoque >= 0")
public class Produto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, columnDefinition = "text")
    private String descricao;

    @Column(name = "preco_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoUnitario;

    @Column(name = "quantidade_estoque", nullable = false)
    private Integer quantidadeEstoque;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_produtos_categoria"))
    private Categoria categoria;

    @Version
    private Long versao;

    protected Produto() {}

    public Produto(String nome, String descricao, BigDecimal precoUnitario, Integer quantidadeEstoque,
                   Categoria categoria) {
        this.nome = nome;
        this.descricao = descricao;
        this.precoUnitario = precoUnitario;
        this.quantidadeEstoque = quantidadeEstoque;
        this.categoria = categoria;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
    public BigDecimal getPrecoUnitario() { return precoUnitario; }
    public Integer getQuantidadeEstoque() { return quantidadeEstoque; }
    public Categoria getCategoria() { return categoria; }
    public void atualizar(String nome, String descricao, BigDecimal precoUnitario, Integer quantidadeEstoque,
                          Categoria categoria) {
        this.nome = nome;
        this.descricao = descricao;
        this.precoUnitario = precoUnitario;
        this.quantidadeEstoque = quantidadeEstoque;
        this.categoria = categoria;
    }

    public void baixarEstoque(int quantidade) {
        if (quantidade <= 0 || quantidadeEstoque == null || quantidadeEstoque < quantidade) {
            throw new IllegalArgumentException("Quantidade indisponível em estoque.");
        }
        quantidadeEstoque -= quantidade;
    }

    public void reporEstoque(int quantidade) {
        if (quantidade <= 0) throw new IllegalArgumentException("A quantidade deve ser positiva.");
        try {
            quantidadeEstoque = Math.addExact(quantidadeEstoque, quantidade);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("A reposição excede a capacidade do estoque.", exception);
        }
    }
}
