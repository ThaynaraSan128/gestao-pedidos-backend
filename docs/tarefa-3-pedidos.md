# Tarefa 3 — Pedidos e regras de negócio

## Implementação

Esta tarefa reutiliza os cadastros de cliente, categoria e produto já integrados em `develop`; não replica seus controllers, serviços ou entidades.

- `Pedido` pertence a um cliente e contém um ou mais `ItemPedido`; cada item referencia um produto.
- O pedido calcula o total com `BigDecimal`, guarda no item o preço vigente no momento da compra e inicia como `CRIADO`.
- A criação valida cliente, produtos, quantidades e saldo. A baixa do estoque e a gravação do pedido/itens ocorrem na mesma transação.
- Produtos são bloqueados para atualização em ordem de ID ao criar ou cancelar pedidos, protegendo o saldo em requisições concorrentes.
- Cancelar pedido criado repõe as quantidades ao estoque na mesma transação. Finalizar e cancelar só aceitam pedidos `CRIADO`; finalizar não baixa estoque novamente.
- As consultas buscam por ID e listam todos, com filtros opcionais de cliente e situação.
- Erros de negócio usam o formato JSON padronizado já existente no projeto.

## Endpoints de pedidos

| Método | Caminho | Ação |
|---|---|---|
| POST | `/api/pedidos` | Cria pedido |
| GET | `/api/pedidos/{id}` | Consulta pedido e itens |
| GET | `/api/pedidos` | Lista pedidos; filtros opcionais `clienteId` e `situacao` |
| POST | `/api/pedidos/{id}/finalizar` | Finaliza pedido criado |
| POST | `/api/pedidos/{id}/cancelar` | Cancela pedido criado e repõe estoque |

Exemplo do corpo para criação:

```json
{
  "clienteId": 1,
  "itens": [
    { "produtoId": 10, "quantidade": 2 },
    { "produtoId": 11, "quantidade": 1 }
  ]
}
```

Situações aceitas no filtro: `CRIADO`, `FINALIZADO` e `CANCELADO`.

O projeto já configura MySQL em desenvolvimento e MySQL Testcontainers no perfil de testes. As instruções de execução estão no README principal.
