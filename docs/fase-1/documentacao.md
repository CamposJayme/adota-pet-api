# Fase 1: cadastro de abrigos e pets

Documentação técnica do que foi construído na fase 1 do projeto [adota-pet-api](https://github.com/CamposJayme/adota-pet-api), das decisões tomadas e dos motivos.

| | |
|---|---|
| **Período** | 16 a 24 de dezembro de 2026 |
| **Escopo** | Preparação do ambiente (0.1 e 0.2) e tarefas 1.1 a 1.7 |
| **Resultado** | Duas APIs REST (abrigos e pets), documentadas e com 53 testes passando |
| **Versão do código** | `master` em `237f1b9` (merge do PR 7) |

## Sumário

1. [O que foi entregue](#1-o-que-foi-entregue)
2. [Tecnologias](#2-tecnologias)
3. [Ambiente](#3-ambiente)
4. [Arquitetura](#4-arquitetura)
5. [Banco de dados](#5-banco-de-dados)
6. [Referência da API](#6-referência-da-api)
7. [Tratamento de erros](#7-tratamento-de-erros)
8. [Decisões técnicas](#8-decisões-técnicas)
9. [Testes](#9-testes)
10. [Histórico das tarefas](#10-histórico-das-tarefas)
11. [Limitações e pendências](#11-limitações-e-pendências)

## 1. O que foi entregue

- CRUD de abrigos em `/api/v1/shelters`, com paginação.
- CRUD de pets em `/api/v1/pets`, com paginação e filtros combináveis.
- Banco SQL Server em Docker, com a estrutura versionada pelo Flyway.
- Erros padronizados em `ProblemDetail`, com mensagens em português nos casos tratados pelo projeto.
- Documentação OpenAPI gerada a partir do código, com Swagger UI.
- Testes de unidade, de camada e de integração, estes com um SQL Server real.

Ficaram fora desta fase, de propósito: login e permissões, candidaturas de adoção, CI e empacotamento da aplicação em container.

## 2. Tecnologias

| Tecnologia | Versão | Uso |
|---|---|---|
| Java | 25 | Linguagem |
| Spring Boot | 4.2.0 | Base da aplicação e gestão de versões |
| Spring Framework | 7.1.0 | Web, injeção de dependências, transações |
| Spring Data JPA | 4.2.0 | Repositories |
| Hibernate | 7.4.15 | Mapeamento objeto-relacional |
| Jackson | 3 | Conversão entre JSON e objetos |
| SQL Server | 2022, edição Developer | Banco de dados |
| Flyway | gerenciada pelo Spring Boot | Migrations |
| springdoc-openapi | 3.3.1 | OpenAPI e Swagger UI |
| Testcontainers | 2.x | SQL Server descartável nos testes |
| Maven | 3.10.2, pelo Maven Wrapper | Build |

O springdoc é a única dependência com versão declarada no `pom.xml`. As outras seguem o conjunto testado pelo `spring-boot-starter-parent`.

## 3. Ambiente

### Particularidades desta máquina

| Situação | Solução |
|---|---|
| Há JDKs 11, 17 e 21 usados em outros projetos | O script local `mvn25.cmd` aponta para o JDK 25 só durante o comando. O `JAVA_HOME` global não muda. |
| Um SQL Server instalado no Windows ocupa a porta 1433 | O container é publicado em `14330:1433`. |
| A senha do banco não pode ir para o Git | Ela fica no `.env`, ignorado pelo Git. O `.env.example` documenta a variável com um valor fictício. |

`mvn25.cmd` e `.env` não são versionados: cada pessoa cria os seus. Para o `.env`, copie o `.env.example` e troque a senha. O `mvn25.cmd` contém o caminho do JDK 25 da máquina:

```bat
@echo off
setlocal
set "JAVA_HOME=C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
call "%~dp0mvnw.cmd" %*
```

### Configuração da aplicação

```properties
spring.application.name=adota-pet-api

# Carrega o .env da raiz como se fosse um .properties (optional: não quebra se faltar)
spring.config.import=optional:file:.env[.properties]

# Datasource
spring.datasource.url=jdbc:sqlserver://localhost:14330;databaseName=adotapet;encrypt=true;trustServerCertificate=true
spring.datasource.username=sa
spring.datasource.password=${MSSQL_SA_PASSWORD}

# JPA
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false

# Actuator
management.endpoint.health.show-details=always

# Rules
spring.data.web.pageable.max-page-size=50

# OpenAPI
springdoc.default-flat-param-object=true
springdoc.default-produces-media-type=application/json
```

| Propriedade | Motivo |
|---|---|
| `spring.config.import` | O Spring não lê `.env` sozinho. Assim, um único arquivo atende o Docker Compose e a aplicação. |
| `ddl-auto=validate` | Só o Flyway altera a estrutura do banco. O Hibernate confere se as entidades batem com as tabelas. |
| `open-in-view=false` | A sessão do banco não fica aberta até o fim da resposta, e acessos lazy fora da transação aparecem como erro. |
| `show-details=always` | O health check mostra o estado do banco. Adequado só para uso local. |
| `max-page-size=50` | Um cliente não consegue pedir milhares de registros de uma vez. |
| `default-flat-param-object` | Filtros e paginação aparecem na documentação como parâmetros separados. |
| `default-produces-media-type` | A documentação mostra `application/json` no lugar de `*/*`. |

### Como executar

Com o Docker Desktop aberto, o `.env` preenchido e o banco `adotapet` já criado:

```powershell
docker compose up -d
```

```powershell
.\mvn25.cmd spring-boot:run
```

| Endereço | Conteúdo |
|---|---|
| http://localhost:8080/swagger-ui.html | Swagger UI |
| http://localhost:8080/v3/api-docs | Documento OpenAPI em JSON |
| http://localhost:8080/actuator/health | Estado da aplicação e do banco |

O container não cria o banco `adotapet`. Isso é feito uma vez e fica guardado no volume `sqlserver-data`. Entre no container:

```powershell
docker exec -it adotapet-sqlserver bash
```

Já dentro dele, execute:

```bash
/opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "$MSSQL_SA_PASSWORD" -C -Q "CREATE DATABASE adotapet"
```

## 4. Arquitetura

### Visão geral

O projeto é um **monolito modular**: uma única aplicação, dividida em pacotes por funcionalidade. A extração de serviços está prevista só para a fase 7.

```mermaid
flowchart LR
    C[Cliente] -->|HTTP e JSON| CT[Controller]
    CT -->|DTO de entrada| S[Service]
    S -->|entidade| R[Repository]
    R -->|SQL| DB[(SQL Server)]
    S -->|DTO de saída| CT
    CT -.->|exceção| H[GlobalExceptionHandler]
    H -.->|ProblemDetail| C
```

| Camada | Responsabilidade | O que não faz |
|---|---|---|
| Controller | Rotas, validação da entrada, código HTTP | Regra de negócio e acesso ao banco |
| Service | Regras, transação, conversão de entidade para DTO | Conhecer HTTP |
| Repository | Consultas | Regra de negócio |
| Entidade | Estado e valores iniciais do objeto | Ser exposta na API |

### Pacotes

```text
br.com.jayme.adotapet
├── AdotaPetApiApplication    ponto de entrada
├── common                    erros e configuração do OpenAPI
├── shelter                   tudo sobre abrigos
└── pet                       tudo sobre pets
```

```mermaid
flowchart LR
    pet --> shelter
    pet --> common
    shelter --> common
```

A regra é que as setas não voltam: `common` não conhece os módulos, e `shelter` não conhece `pet`. Isso evita dependência circular e facilita uma futura separação. Por isso `common` trata apenas os tipos genéricos `ResourceNotFoundException` e `ConflictException`, e cada módulo cria as suas exceções filhas.

A regra vale para o código principal. O teste `ShelterApiIntegrationTest` usa `Pet`, porque precisa de um abrigo com pets.

## 5. Banco de dados

```mermaid
erDiagram
    SHELTER ||--o{ PET : possui
    SHELTER {
        bigint id PK
        nvarchar name
        nvarchar email UK
        nvarchar phone
        nvarchar city
        nvarchar state
        nvarchar status
        datetimeoffset created_at
    }
    PET {
        bigint id PK
        nvarchar name
        nvarchar species
        nvarchar status
        date birth_date
        nvarchar description
        bigint shelter_id FK
        datetimeoffset created_at
    }
```

| Migration | Conteúdo |
|---|---|
| [`V1__create_shelter.sql`](../../src/main/resources/db/migration/V1__create_shelter.sql) | Tabela `shelter` |
| [`V2__create_pet.sql`](../../src/main/resources/db/migration/V2__create_pet.sql) | Tabela `pet`, chave estrangeira e índice em `shelter_id` |

| Constraint | Garante |
|---|---|
| `uk_shelter_email` | Não existem dois abrigos com o mesmo e-mail |
| `ck_shelter_status` | Status é `PENDING` ou `APPROVED` |
| `fk_pet_shelter` | Todo pet pertence a um abrigo existente, e um abrigo com pets não pode ser excluído |
| `ck_pet_species` | Espécie é `DOG` ou `CAT` |
| `ck_pet_status` | Status é `AVAILABLE`, `IN_PROCESS` ou `ADOPTED` |

O código usa os nomes `uk_shelter_email` e `fk_pet_shelter` para identificar qual regra foi violada.

**Migrations já incorporadas à `master` não são editadas.** Qualquer mudança vira uma nova: a próxima é a `V3`.

## 6. Referência da API

### Endpoints

| Método e rota | Ação | Sucesso | Erros |
|---|---|---|---|
| `GET /api/v1/shelters` | Lista abrigos | 200 | 400 |
| `GET /api/v1/shelters/{id}` | Busca um abrigo | 200 | 400, 404 |
| `POST /api/v1/shelters` | Cadastra | 201 e `Location` | 400, 409 |
| `PUT /api/v1/shelters/{id}` | Atualiza | 200 | 400, 404, 409 |
| `DELETE /api/v1/shelters/{id}` | Exclui | 204 | 400, 404, 409 |
| `GET /api/v1/pets` | Lista pets, com filtros | 200 | 400 |
| `GET /api/v1/pets/{id}` | Busca um pet | 200 | 400, 404 |
| `POST /api/v1/pets` | Cadastra | 201 e `Location` | 400, 404 |
| `PUT /api/v1/pets/{id}` | Atualiza | 200 | 400, 404 |
| `DELETE /api/v1/pets/{id}` | Exclui | 204 | 400, 404 |

### Paginação

| Parâmetro | Padrão | Regra |
|---|---|---|
| `page` | 0 | A primeira página é a 0 |
| `size` | 10 | Acima de 50, a API usa 50 |
| `sort` | `id,ASC` | Campo inexistente devolve 400 |

```json
{
  "content": [],
  "page": { "size": 10, "number": 0, "totalElements": 0, "totalPages": 0 }
}
```

### Filtros de pets

`species`, `status`, `shelterId`, `city` e `state`. Todos são opcionais e se combinam com "E". Exemplo:

```text
GET /api/v1/pets?species=DOG&state=SP&size=20
```

`city` e `state` são os do abrigo e exigem o valor completo: não há busca por parte do nome.

### Validação

| Campo do abrigo | Regra |
|---|---|
| `name` | Obrigatório, até 120 caracteres |
| `email` | Obrigatório, formato de e-mail, até 254 caracteres, único |
| `phone` | Obrigatório, de 10 a 13 números |
| `city` | Obrigatório, até 100 caracteres |
| `state` | Obrigatório, duas letras maiúsculas |

| Campo do pet | Regra |
|---|---|
| `name` | Obrigatório, até 80 caracteres |
| `species` | Obrigatório, `DOG` ou `CAT` |
| `birthDate` | Opcional, não pode ser futura |
| `description` | Opcional, até 1000 caracteres |
| `shelterId` | Obrigatório no cadastro; ignorado na atualização |

`status` e `createdAt` são definidos pela aplicação. Se um cliente enviar `status`, o valor é ignorado: todo abrigo nasce `PENDING` e todo pet nasce `AVAILABLE`.

## 7. Tratamento de erros

Os erros abaixo passam pelo [`GlobalExceptionHandler`](../../src/main/java/br/com/jayme/adotapet/common/GlobalExceptionHandler.java) e saem como `application/problem+json`:

| Situação | Código | Conteúdo |
|---|---|---|
| Registro não encontrado | 404 | `detail` com o id |
| E-mail de abrigo repetido | 409 | `detail` |
| Exclusão de abrigo que possui pets | 409 | `detail` |
| Campo inválido no corpo ou no filtro | 400 | `errors` com `field` e `message` |
| JSON malformado | 400 | `detail` |
| Ordenação por campo inexistente | 400 | `detail` com o campo |

Resposta real para `GET /api/v1/pets?species=BIRD`:

```json
{
  "detail": "Invalid request content.",
  "status": 400,
  "title": "Bad Request",
  "errors": [
    { "field": "species", "message": "Valor inválido." }
  ]
}
```

Violações de integridade que o código não reconhece continuam como erro 500, porque indicam falha da aplicação, e não do cliente.

## 8. Decisões técnicas

| # | Decisão | Motivo | Custo ou alternativa |
|---|---|---|---|
| 1 | Pacotes por funcionalidade, e não por camada | O que muda junto fica junto | Com poucas classes, a diferença ainda é pequena |
| 2 | SQL Server em Docker, com imagem da versão 2022 | Ambiente igual para todos e descartável | Exige o Docker aberto |
| 3 | Flyway cria o banco; Hibernate só valida | Mudanças revisadas, em ordem e com histórico | Toda alteração exige escrever SQL |
| 4 | Testcontainers no lugar de um banco em memória | O teste usa o mesmo banco da aplicação, com as mesmas regras | Suíte mais lenta, cerca de um minuto |
| 5 | Sem Lombok | Entender construtores, getters e `equals` antes de escondê-los | Mais código escrito à mão |
| 6 | DTOs como `record`, separados da entidade | O cliente não define `status`, e a tabela pode mudar sem quebrar a API | Conversão escrita à mão |
| 7 | Enums gravados como texto | Reordenar o enum não corrompe os dados | Ocupa mais espaço que um número |
| 8 | E-mail único garantido no banco | Uma consulta antes de salvar falha com duas requisições simultâneas | É preciso traduzir o erro do banco |
| 9 | `flush` dentro do `try` nos casos de 409 | O erro do banco aparece onde pode ser tratado, e não só no commit | Mais um detalhe a conhecer |
| 10 | Data de nascimento no banco, idade calculada | Uma idade gravada fica desatualizada | Cálculo a cada resposta |
| 11 | `@ManyToOne` lazy | O abrigo só é carregado quando necessário | Exige cuidado com N+1 |
| 12 | `@EntityGraph` na listagem de pets | Pets e abrigos vêm na mesma consulta | A consulta usa JOIN |
| 13 | Filtros com `Specification` | Filtros opcionais sem um método por combinação | Sintaxe menos direta que a dos métodos do repository |
| 14 | Atualizar não troca o pet de abrigo | Uma transferência é outra operação, com regras próprias | Não há como corrigir um cadastro feito no abrigo errado |
| 15 | Criar pet com abrigo inexistente devolve 404 | A mensagem diz qual recurso não existe | Há quem prefira 400 ou 422 |
| 16 | Pet sem o campo porte | Ficou fora por enquanto | Entrará por uma migration, se fizer falta |
| 17 | Poucas anotações de documentação; erros comuns em `OpenApiConfig` | Os controllers continuam legíveis | O record `ErrorResponse` precisa acompanhar o formato real do erro |

## 9. Testes

São 53 testes em 10 classes, sem falhas na última execução completa.

| Tipo | Classes | Testes | Verifica |
|---|---|---|---|
| Unidade | `PetAgeTest` | 3 | Cálculo da idade, sem Spring |
| Camada web (`@WebMvcTest`) | `ShelterControllerTest`, `PetControllerTest` | 12 | Validação e códigos HTTP, com o service simulado |
| Persistência (`@DataJpaTest`) | `ShelterRepositoryTest`, `PetRepositoryTest` | 8 | Mapeamento e constraints |
| Integração (`@SpringBootTest`) | `ShelterApiIntegrationTest`, `PetApiIntegrationTest` | 24 | A requisição inteira, até o banco |
| Aplicação (`@SpringBootTest`) | `AdotaPetApiApplicationTests`, `HealthEndpointTest`, `OpenApiDocumentationTest` | 6 | Inicialização, health check e documentação |

Alguns testes protegem decisões que quebrariam sem aviso:

- `shouldListPetsFromSeveralSheltersWithSingleQuery` conta as consultas e falha se o N+1 voltar.
- `shouldPersistUpdateWithoutChangingShelter` garante que o `PUT` não muda o pet de abrigo.
- `shouldDocumentPetFiltersAndPaginationAsSeparateParameters` garante que os filtros são documentados como parâmetros separados.

```powershell
.\mvn25.cmd test
```

Os testes criam o próprio SQL Server e não dependem do `docker compose`. Avisos `Prelogin error` durante a inicialização do container são normais.

## 10. Histórico das tarefas

| Tarefa | Entrega | PR | Testes ao final |
|---|---|---|---|
| 0.1 e 0.2 | Ferramentas, projeto inicial e health check | commit `8f57d2a` | 2 |
| 1.1 | SQL Server, Flyway e Testcontainers | [PR 1](https://github.com/CamposJayme/adota-pet-api/pull/1) | 2 |
| 1.2 | Tabela, entidade e repository de abrigos | [PR 2](https://github.com/CamposJayme/adota-pet-api/pull/2) | 4 |
| 1.3 | API de abrigos | [PR 3](https://github.com/CamposJayme/adota-pet-api/pull/3) | 11 |
| 1.4 | Tratamento global de erros | [PR 4](https://github.com/CamposJayme/adota-pet-api/pull/4) | 16 |
| 1.5 | Tabela, entidade e repository de pets | [PR 5](https://github.com/CamposJayme/adota-pet-api/pull/5) | 22 |
| 1.6 | API de pets, filtros e correção do N+1 | [PR 6](https://github.com/CamposJayme/adota-pet-api/pull/6) | 49 |
| 1.7 | OpenAPI e Swagger UI | [PR 7](https://github.com/CamposJayme/adota-pet-api/pull/7) | 53 |

Da 1.1 em diante, cada tarefa teve a própria branch e entrou na `master` por PR.

## 11. Limitações e pendências

As fases indicadas são sugestões quando o plano do projeto ainda não define a tarefa.

| Limitação | Quando tratar |
|---|---|
| Não há login: qualquer pessoa pode alterar qualquer registro | Fase 4 |
| Abrigos `PENDING` também cadastram pets | Fase 4 |
| Não há endpoint para aprovar abrigos nem para mudar o status de um pet | Fases 3 e 4 |
| Os testes só rodam na máquina local | Fase 2 (CI) |
| A aplicação ainda não roda em container | Fase 2 |
| A aplicação usa o usuário `sa`, com poder total sobre o servidor | Fase 4 |
| `show-details=always` e `trustServerCertificate=true` servem só para uso local, e ainda não há perfis por ambiente | Antes de qualquer publicação |
| Swagger UI aberto | Rever na fase 4 |
| Sem controle de concorrência nas atualizações: a última gravação prevalece | Fase 3, junto com a regra de uma única adoção |
| Algumas mensagens geradas pelo Spring continuam em inglês, como a de um id não numérico | Sem data |
| O projeto não tem README | Fase 2 |
