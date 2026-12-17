# Gestão de Pedidos — API

API REST desenvolvida com Java 17 e Spring Boot. Esta etapa disponibiliza CRUDs para clientes, categorias e produtos. A modelagem está em [`docs/modelagem.md`](docs/modelagem.md).

## Requisitos

- Java 17+
- Docker Desktop com Docker Compose

## Executar localmente

Inicie a API e o banco MySQL em containers:

```bash
docker compose up --build -d
```

Consulte os logs da API:

```bash
docker compose logs -f api
```

A API fica disponível em `http://localhost:8080`. O Compose aguarda o MySQL ficar saudável antes de iniciar a API. O Hibernate atualiza o esquema durante a inicialização (`ddl-auto=update`), adequado para desenvolvimento local.

As configurações do banco podem ser substituídas pelas variáveis `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`. Os valores definidos no `compose.yaml` são somente para desenvolvimento.

Para parar os containers sem apagar os dados do banco, execute `docker compose down`. Os dados persistem no volume `mysql_data`.

## TiDB Cloud Starter no Render (DSV)

| Campo | Valor |
|---|---|
| Host | `gateway01.us-east-1.prod.aws.tidbcloud.com` |
| Porta | `4000` |
| Banco | `gestao_pedidos_dsv` |
| TLS | Obrigatório, com validação da CA e do hostname (`VERIFY_IDENTITY`). |

No painel do TiDB Cloud, abra **Connect**, selecione o endpoint público e copie o usuário com o prefixo da instância. Guarde as credenciais nas variáveis do serviço DSV. [Conexão pública no TiDB Cloud](https://docs.pingcap.com/tidbcloud/connect-via-standard-connection-serverless/)

| Variável no Render | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `dsv` |
| `DB_URL` | `jdbc:mysql://gateway01.us-east-1.prod.aws.tidbcloud.com:4000/gestao_pedidos_dsv` |
| `DB_USERNAME` | Usuário com o prefixo da instância, conforme o painel do TiDB. |
| `DB_PASSWORD` | Senha do usuário, guardada como segredo. |

O perfil `dsv` configura o Connector/J com `VERIFY_IDENTITY` e o truststore padrão da JVM. Use a URL da tabela sem parâmetros TLS adicionais. Remova do serviço DSV o perfil `mysql-tls`, as variáveis `DB_TLS_*` e o arquivo secreto da CA anterior. Guarde a senha separada da URL. [TLS no TiDB Cloud Starter](https://docs.pingcap.com/tidbcloud/secure-connections-to-serverless-clusters/)

No Render, use o Dockerfile da raiz. A aplicação escuta em `0.0.0.0` por padrão e usa a variável `PORT` quando presente. A porta local padrão é `8080`. Em HMG, use o perfil `hmg` e os dados do banco desse ambiente. [Docker no Render](https://render.com/docs/docker)

Os perfis `dsv` e `hmg` usam `ddl-auto=validate`. O esquema precisa existir antes de iniciar a aplicação. Confira as tabelas, os índices únicos e a chave estrangeira `fk_produtos_categoria` ao validar o esquema. O teste JDBC abaixo pode ser usado para diagnóstico de conexão.

### Teste JDBC de leitura

Baixe a raiz pública **ISRG Root X1** pelo link da documentação oficial do TiDB e defina as variáveis no ambiente do terminal. Use o usuário e a senha de uma conta autorizada a acessar o DSV. [Certificado recomendado pelo TiDB](https://docs.pingcap.com/tidbcloud/secure-connections-to-serverless-clusters/#root-certificate-management)

| Variável | Valor para a sonda |
|---|---|
| `DB_URL` | `jdbc:mysql://gateway01.us-east-1.prod.aws.tidbcloud.com:4000/gestao_pedidos_dsv` |
| `DB_USERNAME` | Usuário com o prefixo da instância. |
| `DB_PASSWORD` | Senha obtida do gerenciador de segredos ou por entrada protegida. |
| `DB_TLS_CA_FILE` | Caminho para o PEM público baixado. |

Na raiz do projeto, com Java 17 e Maven, execute:

```sh
mvn dependency:copy-dependencies "-DincludeArtifactIds=mysql-connector-j" "-DoutputDirectory=target/tidb-jdbc"
java --class-path "target/tidb-jdbc/*" docs/TiDbJdbcProbe.java
```

O Maven resolve o Connector/J a partir do `pom.xml` da aplicação. Use uma pasta de saída que contenha somente a versão atual do driver. A sonda importa o PEM para um truststore temporário, valida a cadeia e o hostname com `VERIFY_IDENTITY` e remove o truststore ao terminar. Ela executa somente `SELECT DATABASE(), VERSION()` e `SHOW SESSION STATUS LIKE 'Ssl_cipher'`, sem subir o Spring ou o Hibernate. Em caso de sucesso, confira o banco `gestao_pedidos_dsv`, a versão retornada pelo servidor e o valor não vazio de `Ssl_cipher`.

### Migrações Flyway no Jenkins

A [V1](docs/V1__create_initial_schema.sql) cria `clientes`, `categorias` e `produtos`. As chaves primárias usam `BIGINT AUTO_INCREMENT`, de acordo com o mapeamento JPA `IDENTITY`. No TiDB, esses IDs podem ter saltos. A FK aponta de `produtos.categoria_id` para `categorias.id` e tem índice de apoio. A collation explícita `utf8mb4_0900_ai_ci` preserva a comparação sem distinção de maiúsculas e acentos típica do MySQL 8 para chaves textuais. [Compatibilidade MySQL](https://docs.pingcap.com/tidb/stable/mysql-compatibility/) · [Chaves estrangeiras](https://docs.pingcap.com/tidbcloud/foreign-key/) · [Collations](https://docs.pingcap.com/tidbcloud/character-set-and-collation/)

As migrações versionadas ficam em `docs/`. O perfil Maven `tidb-migrations` usa Flyway 11.9.0 com o módulo comunitário TiDB 10.26.2. A aplicação no Render valida o esquema ao iniciar. O Flyway integrado ao Spring Boot é usado nos testes.

| Build Jenkins | Banco e deploy no Render |
|---|---|
| `develop` | Após os testes e a validação do artefato, executa `mvn -B -Ptidb-migrations flyway:migrate flyway:validate` no DSV. O hook é chamado somente se ambos os objetivos terminarem com sucesso. |
| `release/*` | A migração e o hook de HMG estão desabilitados no Jenkinsfile. A ativação exige autorização e avaliação prévia do motor, do esquema e do histórico do banco HMG. Defina um único executor de migração para HMG antes de habilitar o fluxo em múltiplas branches de release. |
| Branches de feature e Merge Requests | Executam os testes automatizados em um MySQL descartável. Os estágios de migração dos ambientes e os hooks do Render são ignorados. |

Configure os serviços do Render para receber deploy pelo hook do Jenkins. Desative o auto-deploy por push no Render para que a publicação passe pela etapa de migração.

| Ambiente | Secret text (URL JDBC) | Username with password (conta de migração) | Deploy Hook existente |
|---|---|---|---|
| DSV | `flyway-dsv-url` | `flyway-dsv-account` | `render-dsv-deploy-hook` |
| HMG, após autorização | `flyway-hmg-url` | `flyway-hmg-account` | `render-hmg-deploy-hook` |

Cadastre a URL JDBC base com host, porta e nome do banco, sem parâmetros ou credenciais. Para DSV, use a URL da configuração do Render acima. O Jenkins acrescenta `sslMode=VERIFY_IDENTITY`, e a JVM do agente precisa confiar na CA do servidor. Use uma conta de migração própria para cada ambiente, com os privilégios necessários para a migração e para o histórico do Flyway. Restrinja o acesso a essas credenciais aos jobs de deploy confiáveis.

A V1 do DSV já consta como `Success` em `flyway_schema_history`. Em cada execução, o Flyway usa esse histórico para verificar as versões e os checksums e aplicar apenas migrações pendentes. Preserve o arquivo V1 aplicado. Para mudanças de esquema, crie uma nova versão, como `docs/V2__descricao_da_mudanca.sql`. O perfil mantém `baselineOnMigrate=false`. Se existir um esquema sem histórico, avalie o estado do banco antes de qualquer intervenção.

O TiDB confirma operações DDL separadamente. Uma falha pode deixar alterações parciais mesmo com o deploy bloqueado. Suspenda as novas tentativas, confira `flyway_schema_history` e o estado real dos objetos com consultas de leitura, como `SHOW CREATE TABLE`. Defina a recuperação antes de reexecutar a pipeline. Qualquer uso de `repair` exige revisão prévia, pois ele ajusta o histórico e a recuperação dos objetos do banco é feita separadamente. [Transações no TiDB](https://docs.pingcap.com/tidb/stable/transaction-overview/)

Em `mvn clean verify`, o MySQL 8.4 descartável do Testcontainers recebe a mesma V1 pelo Flyway 11.14.1 gerenciado pelo Spring Boot 4.0.9. O teste inicializa o contexto com o Hibernate em `validate`.

## Endpoints

Cada recurso oferece `POST /api/{recurso}`, `GET /api/{recurso}`, `GET /api/{recurso}/{id}`, `PUT /api/{recurso}/{id}` e `DELETE /api/{recurso}/{id}`.

| Recurso | Caminho | Regras principais |
|---|---|---|
| Clientes | `/api/clientes` | CPF válido e único, e-mail válido e único; CPF é armazenado sem pontuação e e-mail em minúsculas. |
| Categorias | `/api/categorias` | Nome obrigatório e único; não pode excluir categoria com produtos vinculados. |
| Produtos | `/api/produtos` | Preço maior que zero, estoque não negativo e categoria existente obrigatória. |

Campos de produto: `nome`, `descricao`, `precoUnitario`, `quantidadeEstoque` e `categoriaId`. A categoria aceita `nome` obrigatório e `descricao` opcional, conforme a documentação de modelagem.

Criações respondem `201 Created` com cabeçalho `Location`; exclusões respondem `204 No Content`. Erros usam JSON padronizado com `timestamp`, `status`, `error`, `message` e `details`.

## Exemplo

```json
{
  "nome": "Caderno",
  "descricao": "Caderno universitário",
  "precoUnitario": 19.90,
  "quantidadeEstoque": 25,
  "categoriaId": 1
}
```
