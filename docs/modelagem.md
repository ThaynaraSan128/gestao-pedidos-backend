# ST01 — Análise de requisitos e modelagem do banco de dados

## Escopo

Este documento apresenta uma proposta de modelo relacional para os requisitos RF001–RF007 da HU001. Inclui entidades, atributos, chaves, relacionamentos e regras de integridade. O projeto adotou MySQL; os tipos abaixo são sugestões SQL compatíveis com o modelo relacional e podem ser ajustados durante a implementação física. Esta etapa não implementa entidades Java nem endpoints.

## Diagrama Entidade-Relacionamento

O diagrama exportado está em [diagrama-der.svg](diagrama-der.svg). O código Mermaid equivalente:

```mermaid
erDiagram
    CLIENTE ||--o{ PEDIDO : realiza
    CATEGORIA ||--o{ PRODUTO : classifica
    PEDIDO ||--|{ ITEM_PEDIDO : contem
    PRODUTO ||--o{ ITEM_PEDIDO : aparece_em

    CLIENTE {
        BIGINT id PK
        VARCHAR nome_completo "obrigatorio"
        VARCHAR cpf UK "obrigatorio"
        VARCHAR email UK "obrigatorio"
        VARCHAR telefone "obrigatorio"
    }
    CATEGORIA {
        BIGINT id PK
        VARCHAR nome UK "obrigatorio"
        VARCHAR descricao "opcional"
    }
    PRODUTO {
        BIGINT id PK
        VARCHAR nome "obrigatorio"
        TEXT descricao "obrigatorio"
        DECIMAL preco_unitario "maior que zero"
        INTEGER quantidade_estoque "zero ou maior"
        BIGINT categoria_id FK
    }
    PEDIDO {
        BIGINT id PK
        BIGINT cliente_id FK
        TIMESTAMP data_criacao "obrigatorio"
        VARCHAR situacao "obrigatorio"
        DECIMAL valor_total "obrigatorio"
    }
    ITEM_PEDIDO {
        BIGINT id PK
        BIGINT pedido_id FK
        BIGINT produto_id FK
        INTEGER quantidade "maior que zero"
        DECIMAL preco_unitario "preco no momento do pedido"
    }
```

## Entidades e atributos

Os tamanhos indicados são escolhas iniciais para a modelagem, pois a HU não define limites de caracteres.

| Entidade | Atributo | Tipo sugerido | Obrigatório | Restrições e finalidade |
|---|---|---|---|---|
| Cliente | id | BIGINT | Sim | PK, gerada pelo banco |
| Cliente | nome_completo | VARCHAR(150) | Sim | Não pode ser vazio |
| Cliente | cpf | VARCHAR(11) | Sim | Único; armazenar dígitos e validar CPF na aplicação |
| Cliente | email | VARCHAR(254) | Sim | Único; validar formato na aplicação |
| Cliente | telefone | VARCHAR(20) | Sim | Texto para permitir DDI, DDD e símbolos |
| Categoria | id | BIGINT | Sim | PK, gerada pelo banco |
| Categoria | nome | VARCHAR(100) | Sim | Único |
| Categoria | descricao | VARCHAR(500) | Não | A HU não torna descrição obrigatória |
| Produto | id | BIGINT | Sim | PK, gerada pelo banco |
| Produto | nome | VARCHAR(150) | Sim | Não pode ser vazio |
| Produto | descricao | TEXT | Sim | Listada como dado obrigatório na HU |
| Produto | preco_unitario | DECIMAL(12,2) | Sim | Deve ser maior que zero |
| Produto | quantidade_estoque | INTEGER | Sim | Deve ser zero ou maior |
| Produto | categoria_id | BIGINT | Sim | FK para Categoria |
| Pedido | id | BIGINT | Sim | PK, gerada pelo banco |
| Pedido | cliente_id | BIGINT | Sim | FK para Cliente |
| Pedido | data_criacao | TIMESTAMP | Sim | Data e hora de criação |
| Pedido | situacao | VARCHAR(10) | Sim | `CRIADO`, `FINALIZADO` ou `CANCELADO`; inicia `CRIADO` |
| Pedido | valor_total | DECIMAL(14,2) | Sim | Calculado pela aplicação e persistido para consulta |
| ItemPedido | id | BIGINT | Sim | PK, gerada pelo banco |
| ItemPedido | pedido_id | BIGINT | Sim | FK para Pedido |
| ItemPedido | produto_id | BIGINT | Sim | FK para Produto |
| ItemPedido | quantidade | INTEGER | Sim | Deve ser maior que zero |
| ItemPedido | preco_unitario | DECIMAL(12,2) | Sim | Snapshot do preço do produto no momento do pedido |

## Relacionamentos e cardinalidades

- **Cliente 1 : 0..N Pedido** — um pedido pertence a um cliente; um cliente pode ter nenhum ou vários pedidos.
- **Categoria 1 : 0..N Produto** — cada produto pertence a uma categoria; uma categoria pode ter nenhum ou vários produtos.
- **Pedido 1 : 1..N ItemPedido** — cada pedido contém pelo menos um item; cada item pertence a um pedido.
- **Produto 1 : 0..N ItemPedido** — cada item referencia um produto; um produto pode aparecer em nenhum ou vários itens.

Pedido e Produto formam uma relação muitos-para-muitos resolvida por `ItemPedido`, que armazena quantidade e preço praticado.

## Regras de integridade

- Todos os IDs são PKs não nulas, geradas pelo banco.
- Cliente exige nome, CPF, e-mail e telefone; CPF e e-mail são únicos. Validar CPF e formato do e-mail na aplicação.
- Categoria exige nome único; descrição é opcional, pois a HU não a marca como obrigatória.
- Produto exige nome, descrição, preço, estoque e categoria. Preço `> 0`; estoque `>= 0`.
- Pedido exige cliente, data de criação, situação e valor total. Situação só aceita os três valores definidos e começa como `CRIADO`.
- Cada item exige pedido, produto, quantidade e preço unitário; quantidade `> 0`.
- O total deve corresponder à soma de `quantidade × preco_unitario` dos itens. Como é uma regra entre várias linhas, a aplicação deve calcular e manter essa consistência transacionalmente.
- FKs: `Produto.categoria_id → Categoria.id`; `Pedido.cliente_id → Cliente.id`; `ItemPedido.pedido_id → Pedido.id`; `ItemPedido.produto_id → Produto.id`.
- Impedir a exclusão de clientes com pedidos, categorias com produtos e produtos referenciados por itens, conforme a HU. FKs devem usar `RESTRICT`/`NO ACTION`, sem cascata nesses vínculos.
- A HU não define exclusão de pedidos; essa política fica para validação antes da implementação.

## Regras transacionais de pedidos e estoque

- Criar pedido, validar saldo, gravar pedido e itens, calcular total e baixar estoque numa única transação. Qualquer falha deve reverter todas as alterações.
- Cancelar pedido `CRIADO` e repor as quantidades ao estoque na mesma transação da mudança para `CANCELADO`.
- Finalizar pedido só muda `CRIADO` para `FINALIZADO`; não baixa estoque novamente.
- Recusar cancelamento ou finalização em situações inválidas, inclusive repetir uma transição já realizada.
- A implementação deverá proteger o saldo contra pedidos concorrentes, por bloqueio ou atualização condicional. A HU pede integridade, mas não prescreve a técnica.

## Premissas e pontos para validação

1. `ItemPedido` tem PK própria e uma restrição única `(pedido_id, produto_id)`, consolidando o mesmo produto em uma linha por pedido. Remover essa restrição caso linhas repetidas sejam desejadas.
2. Valores monetários usam `DECIMAL` com duas casas. A precisão proposta deve ser confirmada com os limites de negócio.
3. CPF é armazenado sem pontuação. Recomenda-se normalizar e-mail e nome de categoria para evitar duplicidade por diferenças de caixa ou espaços.
4. Não foram adicionados campos de auditoria ou datas de finalização/cancelamento porque não são exigidos pela HU.
5. Confirmar limites dos campos e política de exclusão de pedidos antes da implementação física.
