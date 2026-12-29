# adota-pet-api

API de adoção de pets, projeto pessoal de estudo (Spring Boot, arquitetura, segurança, IA, mensageria, Kubernetes, microsserviços). Depois, um front-end.
Repositório: https://github.com/CamposJayme/adota-pet-api

## Como trabalhar comigo (regra principal)

- EU escrevo o código. Você explica, orienta e revisa. Não edite nem crie código do projeto, a menos que eu peça explicitamente.
- Sei pouco de Spring Boot: já vi entidade JPA, migrations e boas práticas. Se eu não conhecer um método ou conceito, mostre o padrão, explique e me deixe aplicar.
- Responda em português, direto, informal mas profissional. Se minha ideia tiver problema, diga. Se não souber, diga que não sabe.

## Restrições

- Cerca de 10 h por semana, sem prazo. Tudo gratuito e local.
- Fora do escopo: pagamentos, doações, mobile, nuvem paga, uso real por ONGs.

## Stack

Java 25, Spring Boot 4.2.0, Maven, SQL Server (Developer, em Docker), Flyway, JUnit + Testcontainers, Swagger UI (springdoc-openapi), Spring AI + Ollama, RabbitMQ + Mailpit, GitHub Actions + GHCR, kind.
Sem Lombok no início. DTOs como `record`.

## Arquitetura e convenções

- Monolito modular; extrair serviços só na fase 7.
- Pacote base `br.com.jayme.adotapet`, organizado por funcionalidade (`shelter`, `pet`, `common`). Código em inglês.
- Uma branch por tarefa; só entra na principal com testes passando e revisão.

## Ambiente (Windows)

- Há JDK 11, 17 e 21 usados em outros projetos. Não altere o `JAVA_HOME` global.
- Use `.\mvn25.cmd` (local, no `.gitignore`) no lugar de `mvnw.cmd`.
- Há um SQL Server instalado no Windows, que pode ocupar a porta 1433: publicar o container em `14330:1433`.

## Domínio

Entidades: Usuário (adotante, responsável pelo abrigo, admin), Abrigo (pendente, aprovado), Pet (disponível, em processo, adotado), Candidatura (enviada, em análise, aprovada, recusada, cancelada).

Regras:
1. Um pet aceita só uma candidatura aprovada, mesmo com aprovações simultâneas.
2. Aprovar marca o pet como adotado e recusa as demais.
3. Um abrigo só gerencia os próprios pets e candidaturas.
4. O adotante não tem duas candidaturas abertas para o mesmo pet.

## Fases

0 Ambiente · 1 Cadastro de abrigos e pets · 2 Container e CI · 3 Adoção e módulos · 4 Segurança · 5 IA · 6 Mensageria · 7 Microsserviços · 8 Kubernetes e CD · 9 Front-end

## Onde estamos

Fase 0:
- [x] 0.1 Ferramentas
- [x] 0.2 Projeto (Spring Web + Actuator), `HealthEndpointTest` passando, publicado no GitHub

Fase 1:
- [x] 1.1 SQL Server local: `compose.yaml` com SQL Server; senha em `.env` fora do Git; criar o banco `adotapet` (o container não cria); adicionar Data JPA, MS SQL Server Driver, Flyway (conferir `flyway-sqlserver`) e Validation. Pronto quando o health check mostrar o banco `UP`.
- [x] 1.2 `Shelter`: `V1__create_shelter.sql`, entidade, `ShelterStatus`, repository; testes com Testcontainers
- [x] 1.3 API de abrigos: CRUD em `/api/v1/shelters`, paginado; 201 com `Location`, 400, 404
- [x] 1.4 `GlobalExceptionHandler` com `ProblemDetail`; 409 para e-mail repetido
- [x] 1.5 `Pet`: `V2__create_pet.sql`, `Species`, `PetStatus`, `birthDate` (idade calculada na API); `ManyToOne` lazy
- [x] 1.6 API de pets com filtros, limite de página, sem N+1
- [x] 1.7 Swagger UI

Fase 2:
- [x] 2.1 CI: GitHub Actions roda todos os testes a cada PR; `master` só aceita merge com o check verde. Pronto quando um PR com teste quebrado ficar bloqueado e, corrigido, for liberado.
- [x] 2.2 `Dockerfile`: build em etapas, Java 25, usuário não root, `.dockerignore`. Pronto quando a imagem subir com health check `UP`, sem root e sem o `.env` dentro dela.
- [x] 2.3 Aplicação e banco no `compose.yaml`: variáveis de ambiente, espera pelo banco saudável, criação automática do `adotapet`. Pronto quando `docker compose up` funcionar com volume vazio, sem passo manual.
- [ ] 2.4 Imagem no GHCR: publicada após o merge, com tag do commit e `latest`. Pronto quando a imagem baixada do GHCR rodar na máquina local.
- [ ] 2.5 README: o que é, como rodar, como testar, selo do CI. Pronto quando alguém subir o projeto seguindo só o README.

## Considerações
- A cada fase concluída, faça um resumo da fase, crie um quiz sobre a fase e após finalização do quiz  abra um novo fork com a fase da tarefa a ser executada;
- Sempre quando um comando for executado ou uma revisão for necessário, me pergunte para autorizar
