# Fase 2: container e CI

Documentação técnica do que foi construído na fase 2 do projeto [adota-pet-api](https://github.com/CamposJayme/adota-pet-api), das decisões tomadas e dos motivos. O que já existia antes está na [documentação da fase 1](../fase-1/documentacao.md).

| | |
|---|---|
| **Período** | Merges de 27 a 30 de dezembro de 2026 |
| **Escopo** | Tarefas 2.1 a 2.5 |
| **Resultado** | Testes automáticos a cada PR, ambiente completo com um comando e imagem publicada a cada merge |
| **Versão do código** | `master` em `2246d6f` (merge do PR 14) |

## Sumário

1. [O que foi entregue](#1-o-que-foi-entregue)
2. [Tecnologias](#2-tecnologias)
3. [Visão geral](#3-visão-geral)
4. [Integração contínua](#4-integração-contínua)
5. [Imagem Docker](#5-imagem-docker)
6. [Ambiente com Docker Compose](#6-ambiente-com-docker-compose)
7. [Publicação no GHCR](#7-publicação-no-ghcr)
8. [Segredos e segurança](#8-segredos-e-segurança)
9. [Decisões técnicas](#9-decisões-técnicas)
10. [Verificação](#10-verificação)
11. [Diagnóstico](#11-diagnóstico)
12. [Histórico das tarefas](#12-histórico-das-tarefas)
13. [Limitações e pendências](#13-limitações-e-pendências)

## 1. O que foi entregue

- Workflow de CI que compila e roda todos os testes em cada PR e depois de cada merge.
- Regra que impede o merge na `master` sem o check `test` verde.
- Imagem Docker da aplicação, construída em duas etapas e executada sem root.
- Aplicação e banco no mesmo `compose.yaml`, com criação automática do banco `adotapet`.
- Publicação da imagem no GitHub Container Registry (GHCR) depois de cada merge.
- README com instruções de uso e de testes.

Ficaram fora desta fase, de propósito: implantação em um servidor e Kubernetes, previstos para a fase 8.

O comportamento da API não mudou: as rotas, as regras e os 53 testes são os da fase 1.

## 2. Tecnologias

| Tecnologia | Versão | Uso |
|---|---|---|
| GitHub Actions | runner `ubuntu-24.04` | Execução do CI |
| Docker | a instalada em cada máquina | Construção e execução das imagens |
| Docker Compose | a que acompanha o Docker | Aplicação e banco juntos |
| Eclipse Temurin, JDK | `25-jdk-noble` | Etapa de compilação da imagem |
| Eclipse Temurin, JRE | `25-jre-noble` | Etapa final da imagem |
| SQL Server | `2022-latest`, edição Developer | Banco de dados |
| GHCR | serviço do GitHub | Registro público da imagem |

## 3. Visão geral

```mermaid
flowchart LR
    A[Branch] --> B[Pull request]
    B --> C["Job test: testes e build da imagem"]
    C -->|verde| D[Merge na master]
    C -->|vermelho| B
    D --> E["Job test: testes de novo"]
    E -->|verde| F["Job publish-image"]
    F --> G[GHCR]
```

| Arquivo | Responsabilidade |
|---|---|
| [`.github/workflows/ci.yml`](../../.github/workflows/ci.yml) | Testar e publicar |
| [`Dockerfile`](../../Dockerfile) | Transformar o código em imagem |
| [`.dockerignore`](../../.dockerignore) | Deixar arquivos fora do contexto de build |
| [`compose.yaml`](../../compose.yaml) | Subir a aplicação e o banco |
| [`.env.example`](../../.env.example) | Documentar a variável obrigatória |
| [`README.md`](../../README.md) | Orientar quem chega ao projeto |

## 4. Integração contínua

O workflow `CI` tem dois jobs:

| Job | Quando roda | O que faz |
|---|---|---|
| `test` | PR para a `master` e push na `master` | `./mvnw --batch-mode verify`; em PRs, também `docker build .` |
| `publish-image` | Só em push na `master`, depois do `test` | Constrói e publica a imagem |

O runner do GitHub já tem Docker, então o Testcontainers funciona nele sem configuração extra. As dependências do Maven ficam em cache entre execuções (`cache: maven`).

### Proteção da master

O CI apenas informa o resultado. Quem bloqueia o merge é o ruleset `protege-master`, configurado no GitHub:

- toda mudança entra por pull request, sem exigir aprovação de outra pessoa;
- o check `test` precisa estar verde;
- não é permitido forçar push nem apagar a branch.

> O nome do job `test` faz parte dessa regra. Renomeá-lo no workflow sem alterar o ruleset deixa os PRs esperando um check que nunca chega.

## 5. Imagem Docker

### Duas etapas

| Etapa | Base | Conteúdo |
|---|---|---|
| `build` | JDK 25 | Maven Wrapper, código-fonte, compilação e extração do jar em camadas |
| final | JRE 25 | Só a aplicação pronta e o necessário para executá-la |

A etapa final não leva o JDK, o Maven nem o código-fonte.

### Ordem das instruções e cache

O Docker reaproveita uma camada enquanto ela e as anteriores não mudam. Por isso o que muda pouco vem primeiro:

```dockerfile
# Dependências primeiro: só baixa de novo se o pom.xml ou o wrapper mudar
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw --batch-mode dependency:go-offline

# Os testes rodam no CI: o Testcontainers precisa de um Docker, que não existe aqui
COPY src/ src/
RUN ./mvnw --batch-mode package -DskipTests
```

| O que mudou | O que é refeito |
|---|---|
| Uma classe Java | Do `COPY src/` em diante |
| O `pom.xml` | Também o download das dependências |
| Só o `README.md` | Nada: o arquivo está no `.dockerignore` |

Na etapa final a ideia se repete: dependências, carregador do Spring Boot, dependências `SNAPSHOT` e, por último, as classes do projeto.

### Usuário

A aplicação roda com UID e GID `10001`, sem diretório pessoal e sem shell de login. O número é usado no lugar do nome para que outras ferramentas consigam confirmar que não é root.

## 6. Ambiente com Docker Compose

| Serviço | Imagem | Endereço no Windows | Endereço entre containers |
|---|---|---|---|
| `app` | `adota-pet-api:local`, construída na máquina | `localhost:8080` | `app:8080` |
| `sqlserver` | `mcr.microsoft.com/mssql/server:2022-latest` | `localhost:14330` | `sqlserver:1433` |

Em `14330:1433`, o primeiro número é a porta na máquina e o segundo, a porta dentro do container. Entre containers, valem o nome do serviço e a porta interna. Por isso a URL do banco muda conforme o lugar de onde a aplicação roda:

| Aplicação rodando | Endereço do banco | Definido em |
|---|---|---|
| Na IDE ou pelo Maven | `localhost:14330` | `application.properties` |
| No Compose | `sqlserver:1433` | Variável `SPRING_DATASOURCE_URL` |

O Spring Boot dá prioridade à variável de ambiente sobre o valor do `application.properties`, sem mudança no código.

### Ordem de inicialização

```yaml
healthcheck:
  test: SQLCMDPASSWORD="$$MSSQL_SA_PASSWORD" /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -C -d adotapet -Q "SELECT 1" || exit 1
```

1. O `sqlserver` inicia e, com o volume vazio, cria o banco indicado em `MSSQL_DB`.
2. O health check tenta um `SELECT 1` **no banco `adotapet`**.
3. Quando ele passa, o `depends_on` com `service_healthy` libera o `app`.
4. O Flyway aplica as migrations e a API começa a responder.

O `-d adotapet` é essencial. Sem ele, a consulta usaria o banco padrão do `sa` (`master`) e poderia passar antes de o `adotapet` existir.

O `$$` faz o Compose repassar um `$` literal. Assim a variável é lida dentro do container, e a senha não aparece no comando.

### Dados

Os dados ficam no volume nomeado `sqlserver-data`, e não no container:

| Comando | Containers | Dados |
|---|---|---|
| `docker compose stop` | Param, mas continuam existindo | Mantidos |
| `docker compose down` | Removidos | Mantidos |
| `docker compose down -v` | Removidos | **Apagados, sem volta** |

O nome real do volume começa com o nome do projeto do Compose, que por padrão é o da pasta: `adota-pet-api_sqlserver-data`. Dois clones em pastas com o mesmo nome usariam o mesmo volume.

### Uso no dia a dia

Para desenvolver pela IDE, basta o banco:

```powershell
docker compose up -d sqlserver
```

Para rodar tudo em containers:

```powershell
docker compose up -d
```

O serviço `app` usa a porta `8080`, a mesma da aplicação na IDE. Os dois não rodam ao mesmo tempo.

## 7. Publicação no GHCR

A imagem é pública e fica em [`ghcr.io/camposjayme/adota-pet-api`](https://github.com/CamposJayme/adota-pet-api/pkgs/container/adota-pet-api).

| Referência | Exemplo | Muda de imagem? |
|---|---|---|
| Tag do commit | `:27b636a15c59...` | Por convenção, não; tecnicamente, poderia |
| Tag `latest` | `:latest` | Sim, a cada merge |
| Digest | `@sha256:47e9cd12161b...` | Nunca: é calculado a partir do conteúdo |

A tag do commit liga a imagem ao código que a gerou. Para garantir exatamente a mesma imagem, use o digest.

A publicação acontece em todo merge, inclusive nos que só alteram documentação. Foi uma escolha consciente, para que toda versão da `master` tenha a sua imagem.

O `compose.yaml` **não** usa a imagem publicada: `pull_policy: build` faz o serviço `app` ser sempre construído com o código local.

### Rodar a imagem publicada

Com o `sqlserver` do Compose no ar e a porta `8080` livre:

```powershell
docker run --rm --network adota-pet-api_default --env-file .env -e "SPRING_DATASOURCE_URL=jdbc:sqlserver://sqlserver:1433;databaseName=adotapet;encrypt=true;trustServerCertificate=true" -p 127.0.0.1:8080:8080 ghcr.io/camposjayme/adota-pet-api:latest
```

A rede `adota-pet-api_default` é criada pelo Compose e também depende do nome da pasta.

## 8. Segredos e segurança

| Cuidado | Como foi feito |
|---|---|
| Senha fora do Git | `.env` no `.gitignore`; só o `.env.example` é versionado |
| Senha fora da imagem | `.env` e `.env.*` no `.dockerignore`; o valor chega na execução |
| Falha clara sem a senha | `${MSSQL_SA_PASSWORD:?defina no arquivo .env}` interrompe o Compose com uma mensagem |
| Aplicação sem root | `USER 10001:10001` |
| API acessível só na própria máquina | `127.0.0.1:8080:8080` |
| Permissão mínima no CI | `contents: read` por padrão; `packages: write` só no `publish-image` |
| Nenhum token pessoal | Login no GHCR com o `GITHUB_TOKEN`, criado a cada execução |
| Actions do Docker fixadas pelo hash do commit | Uma tag da action alterada por terceiros não afeta o workflow |

Comandos como `docker compose config` e um `docker inspect` completo do container mostram a senha em texto puro. Evite colar a saída deles em issues, PRs ou conversas.

## 9. Decisões técnicas

| # | Decisão | Motivo | Custo ou alternativa |
|---|---|---|---|
| 1 | Os mesmos testes no PR e depois do merge | Dois PRs verdes podem falhar quando se juntam | Mais alguns minutos de CI por mudança |
| 2 | Build da imagem também no PR | Um `Dockerfile` quebrado bloqueia o merge | O PR demora um pouco mais |
| 3 | Testes fora do `docker build` | O Testcontainers precisa de um Docker, que não existe ali | A imagem só é confiável porque o CI testa antes |
| 4 | Imagem em duas etapas | Menos conteúdo e menor superfície de ataque | `Dockerfile` mais longo |
| 5 | Jar extraído em camadas | Mudar o código não refaz a camada das dependências | Mais instruções de cópia |
| 6 | `MSSQL_DB` para criar o banco | Dispensa um container extra com `sqlcmd` | Só age com o volume vazio |
| 7 | Health check conectado ao `adotapet` | Testa aquilo de que a aplicação depende | Falha se o banco for apagado em um volume existente |
| 8 | `app` sem health check no Compose | Nenhum serviço depende dela, e a imagem não traz `curl` nem `wget` | O Compose mostra `Started`, não `Healthy` |
| 9 | Compose com build local, e não com a imagem do GHCR | Quem clona roda o código que está vendo | A primeira subida é mais lenta |
| 10 | Tag do commit e `latest` | Uma serve para rastrear, a outra para conveniência | Duas referências para explicar |
| 11 | Publicar em todo merge | Cada versão da `master` tem imagem | Novas imagens mesmo em mudanças só de documentação |
| 12 | README em português | Mensagens da API e documentação já são em português | Alcance menor fora do Brasil |

## 10. Verificação

| Tarefa | Como foi provada |
|---|---|
| 2.1 | Um PR com teste quebrado ficou bloqueado e foi liberado depois da correção |
| 2.2 | Imagem no ar com health check `UP`, processo com UID 10001 e nenhum `.env` dentro dela |
| 2.3 | `docker compose up` com volume vazio: banco criado, duas migrations aplicadas e health check `UP` |
| 2.4 | Imagem baixada do GHCR e executada localmente, com o mesmo digest registrado no log do CI |
| 2.5 | Clone novo, seguindo o README: ambiente no ar, dados mantidos após `down` e 53 testes aprovados |

A prova da 2.5 foi feita no Windows, e o build aproveitou o cache do Docker da máquina. No Linux, o CI executa os mesmos testes. O passo a passo não foi testado no macOS.

## 11. Diagnóstico

| Sintoma | Significado | Próximo passo |
|---|---|---|
| Conexão recusada em `localhost:8080` | Nada atende nessa porta: a aplicação parou ou ainda está iniciando | `docker compose ps` e `docker compose logs app` |
| 404 | A aplicação respondeu: a rota ou o registro não existe | Conferir a URL e o `id` |
| 500 | A aplicação respondeu, mas falhou ao processar | `docker compose logs app` |
| `sqlserver` para logo depois de iniciar | Senha fora da política do SQL Server é uma causa comum | `docker compose logs sqlserver` |
| `sqlserver` não fica saudável depois de trocar a senha no `.env` | O volume guarda a senha antiga | Voltar à senha anterior ou alterá-la no SQL Server |
| `defina no arquivo .env` | Falta o `.env` ou a variável | Criar o arquivo a partir do `.env.example` |
| Porta já em uso | Outro programa ou projeto ocupa `8080` ou `14330` | Parar o outro programa |

## 12. Histórico das tarefas

| Tarefa | Entrega | PR |
|---|---|---|
| 2.1 | CI e proteção da `master` | [PR 9](https://github.com/CamposJayme/adota-pet-api/pull/9) |
| 2.2 | `Dockerfile` e `.dockerignore` | [PR 10](https://github.com/CamposJayme/adota-pet-api/pull/10) |
| 2.3 | Aplicação e banco no Compose | [PR 11](https://github.com/CamposJayme/adota-pet-api/pull/11) |
| 2.4 | Publicação no GHCR | [PR 12](https://github.com/CamposJayme/adota-pet-api/pull/12) e [PR 13](https://github.com/CamposJayme/adota-pet-api/pull/13) |
| 2.5 | README | [PR 14](https://github.com/CamposJayme/adota-pet-api/pull/14) |

## 13. Limitações e pendências

As fases indicadas são sugestões quando o plano do projeto ainda não define a tarefa.

| Limitação | Quando tratar |
|---|---|
| A aplicação acessa o banco com o usuário `sa` | Fase 4 |
| A porta `14330` do banco fica aberta em todas as interfaces de rede da máquina | Sem data; a API já é limitada a `127.0.0.1` |
| O CI constrói a imagem, mas não sobe o Compose | Sem data |
| Não há verificação automática de vulnerabilidades na imagem nem nas dependências | Sem data |
| As imagens base e a do SQL Server usam tags que mudam com o tempo | Sem data |
| `actions/checkout` e `actions/setup-java` usam a tag da versão, e não o hash | Sem data |
| A imagem é publicada só para `amd64` | Sem data; o SQL Server em container também exige x86-64 |
| A publicação não implanta a aplicação em lugar nenhum | Fase 8 |
