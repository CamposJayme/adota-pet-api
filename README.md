# Adota Pet API

[![CI](https://github.com/CamposJayme/adota-pet-api/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/CamposJayme/adota-pet-api/actions/workflows/ci.yml)

API REST para adoção de pets: abrigos cadastram seus animais e qualquer pessoa pode consultá-los com filtros.
É um projeto pessoal de estudo, feito em fases, e não foi pensado para uso em produção.

## O que já existe

- Cadastro de abrigos e de pets, com paginação.
- Busca de pets por espécie, situação, abrigo, cidade e estado.
- Erros padronizados com `ProblemDetail`.
- Documentação interativa com Swagger UI.
- Testes de integração com um SQL Server real, executados no CI a cada pull request.

Ainda não há login: todos os endpoints são abertos.

**Planejado:** candidaturas de adoção, segurança, IA, mensageria, microsserviços, Kubernetes e front-end.

## Tecnologias

Java 25, Spring Boot 4.2, Maven, SQL Server 2022, Flyway, Testcontainers, Docker e GitHub Actions.

## Como rodar

Você precisa de:

- Git;
- [Docker](https://docs.docker.com/get-started/get-docker/) com Docker Compose, em execução;
- processador x86-64 (Intel ou AMD) e pelo menos 2 GB de memória livre para o SQL Server;
- portas `8080` e `14330` livres.

Não é preciso instalar Java nem Maven: a compilação acontece dentro do Docker.

**1. Baixe o projeto**

```shell
git clone https://github.com/CamposJayme/adota-pet-api.git
cd adota-pet-api
```

**2. Crie o arquivo `.env`** (o comando funciona no PowerShell, no Linux e no macOS)

```shell
cp .env.example .env
```

Abra o `.env` e troque a senha de exemplo. O SQL Server exige pelo menos 8 caracteres, com três destes quatro tipos: maiúsculas, minúsculas, números e símbolos. Com uma senha fraca, o container do banco para logo depois de iniciar. Evite `$`, `#`, `\`, aspas e espaços, que têm significado especial nesse arquivo.

**3. Suba a aplicação e o banco**

```shell
docker compose up -d
```

A primeira vez demora alguns minutos, porque baixa as imagens e compila o projeto. O banco e as tabelas são criados automaticamente.

**4. Confira**

| Endereço | O que esperar |
|---|---|
| <http://localhost:8080/actuator/health> | `"status":"UP"` |
| <http://localhost:8080/swagger-ui/index.html> | Documentação para testar a API |

Se a página não abrir, espere alguns segundos: a aplicação ainda pode estar iniciando. Se continuar assim, veja os logs:

```shell
docker compose logs
```

### Como parar

```shell
docker compose down
```

Esse comando remove os containers e **mantém** os dados para a próxima vez.

> **Atenção:** `docker compose down -v` também remove o volume do banco e **apaga todos os dados**, sem volta.

## Como testar

Você precisa do [JDK 25](https://adoptium.net/temurin/releases/?version=25), com a variável `JAVA_HOME` apontando para ele, e do Docker em execução. O Maven vem com o projeto.

Windows (PowerShell):

```powershell
.\mvnw.cmd verify
```

Linux e macOS:

```shell
./mvnw verify
```

Os testes criam um SQL Server temporário com Testcontainers. Não é preciso subir o Compose nem criar o `.env`.

## Imagem Docker

A cada merge na `master`, o CI publica a imagem da aplicação no [GitHub Container Registry](https://github.com/CamposJayme/adota-pet-api/pkgs/container/adota-pet-api). O `compose.yaml` não usa essa imagem: ele compila o código da sua máquina.

## Documentação

- [Fase 1: cadastro de abrigos e pets](docs/fase-1/documentacao.md)
- [Fase 2: container e CI](docs/fase-2/documentacao.md)
- 
