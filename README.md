# 🐾 AdotaLar: Sistema de Adoção de Animais

<p align="center">
  <strong>API REST para gerenciamento de processos de adoção responsável de animais</strong>
</p>

<p align="center">
  Java 21 • Spring Boot • PostgreSQL • Spring Data JPA • MinIO • Swagger/OpenAPI
</p>

---

## 📌 Sobre o projeto

O **Sistema de Adoção de Animais** é uma API REST desenvolvida em **Java com Spring Boot** para apoiar o gerenciamento de processos relacionados à adoção responsável de animais.

A aplicação permite administrar informações de:

* Usuários;
* Animais;
* Abrigos;
* Solicitações de adoção.

O projeto foi estruturado utilizando princípios de **Programação Orientada a Objetos**, arquitetura em camadas, separação de responsabilidades, validação de dados e persistência utilizando **Spring Data JPA / Hibernate**.

Além disso, a aplicação possui integração com **MinIO** para armazenamento de imagens e utiliza **Swagger/OpenAPI** para documentação dos endpoints.

---

## 🎯 Objetivos do projeto

O projeto possui como principais objetivos:

* Desenvolver uma API REST utilizando Java e Spring Boot;
* Aplicar conceitos de Programação Orientada a Objetos;
* Implementar arquitetura em camadas;
* Persistir dados utilizando PostgreSQL;
* Utilizar Spring Data JPA e Hibernate;
* Aplicar DTOs para transferência de dados;
* Implementar validações de entrada;
* Centralizar regras de negócio na camada Service;
* Documentar a API utilizando Swagger/OpenAPI;
* Implementar armazenamento de imagens utilizando MinIO;
* Aplicar boas práticas de desenvolvimento backend;
* Evoluir progressivamente o projeto para uma arquitetura mais próxima de ambientes corporativos.

---

# 🚀 Funcionalidades

## 👤 Usuários

O módulo de usuários é responsável pelo gerenciamento das pessoas cadastradas no sistema.

Principais operações:

* Cadastro de usuários;
* Consulta de usuários;
* Atualização de dados;
* Gerenciamento de informações pessoais;
* Gerenciamento de informações de contato.

---

## 🐶 Animais

O módulo de animais permite controlar os animais cadastrados e disponíveis no sistema.

Entre as informações gerenciadas estão:

* Nome;
* Espécie;
* Raça;
* Idade;
* Descrição;
* Status;
* Abrigo responsável;
* Imagem do animal.

Principais operações:

* Cadastro de animais;
* Consulta de animais;
* Atualização dos dados;
* Controle do status do animal;
* Associação com abrigo;
* Armazenamento de imagens.

---

## ❤️ Adoções

O módulo de adoções é responsável por controlar o relacionamento entre usuários e animais.

Principais responsabilidades:

* Registro de solicitações de adoção;
* Associação entre usuário e animal;
* Controle das informações da adoção;
* Consulta dos registros existentes.

---

## 🏠 Abrigos

O módulo de abrigos permite gerenciar as instituições responsáveis pelo acolhimento dos animais.

Principais operações:

* Cadastro de abrigos;
* Consulta de abrigos;
* Atualização das informações;
* Associação dos animais aos respectivos abrigos.

---

# 🧱 Arquitetura

O sistema utiliza uma arquitetura organizada em camadas.

O objetivo dessa organização é separar responsabilidades e facilitar manutenção, evolução e testes da aplicação.

```text
Cliente
   │
   ▼
Controller
   │
   ▼
Service
   │
   ▼
Repository
   │
   ▼
PostgreSQL
```

A aplicação também utiliza:

```text
DTO
 │
 ▼
Mapper
 │
 ▼
Model
```

---

## 📂 Estrutura do projeto

```text
src
├── main
│   ├── java
│   │   └── br
│   │       └── com
│   │           └── adocao
│   │               └── system
│   │                   ├── controller
│   │                   ├── docs
│   │                   ├── dto
│   │                   ├── enums
│   │                   ├── exception
│   │                   ├── mapper
│   │                   ├── model
│   │                   ├── repository
│   │                   └── service
│   │
│   └── resources
│       └── application.properties
│
└── test
    └── java
```

---

## 📚 Responsabilidades das camadas

| Camada         | Responsabilidade                                         |
| -------------- | -------------------------------------------------------- |
| **Controller** | Receber requisições HTTP e disponibilizar endpoints REST |
| **Service**    | Implementar regras de negócio                            |
| **Repository** | Realizar persistência e consulta dos dados               |
| **Model**      | Representar as entidades do domínio                      |
| **DTO**        | Transferir dados entre cliente e aplicação               |
| **Mapper**     | Converter entidades em DTOs e DTOs em entidades          |
| **Exception**  | Centralizar tratamento de erros                          |
| **Docs**       | Organizar a documentação dos endpoints da API            |

---

# 🛠️ Tecnologias utilizadas

## Backend

* **Java 21**
* **Spring Boot 3**
* **Spring Web**
* **Spring Data JPA**
* **Hibernate**
* **Bean Validation**
* **Spring Security**
* **JWT**
* **Lombok**

---

## Banco de dados

* **PostgreSQL** — único banco do projeto, em desenvolvimento, testes e produção.

---

## Armazenamento de arquivos

* **MinIO**

O MinIO é utilizado para armazenamento de arquivos e imagens e possui compatibilidade com a API do Amazon S3.

---

## Documentação da API

* **Swagger**
* **OpenAPI**
* **Springdoc OpenAPI**

Após iniciar a aplicação, a documentação poderá ser acessada pelo Swagger UI.

Exemplo:

```text
http://localhost:8080/swagger-ui/index.html
```

---

## Gerenciamento do projeto

* **Maven**
* **Git**
* **GitHub**

---

## Ambiente de desenvolvimento

* **IntelliJ IDEA**

---

# 🗄️ Persistência de dados

A aplicação utiliza **PostgreSQL** como banco de dados relacional.

O acesso aos dados é realizado através do **Spring Data JPA**, utilizando o Hibernate como implementação ORM.

Fluxo simplificado:

```text
Controller
    │
    ▼
Service
    │
    ▼
Repository
    │
    ▼
Spring Data JPA
    │
    ▼
Hibernate
    │
    ▼
PostgreSQL
```

O modelo de domínio possui relacionamentos envolvendo:

```text
Usuário
   │
   │
   ▼
Adoção
   ▲
   │
   │
Animal
   │
   ▼
Abrigo
```

---

# 🐘 PostgreSQL

O PostgreSQL é o único banco suportado, sem perfis. O esquema é criado e atualizado pelas migrações do **Flyway** em `src/main/resources/db/migration`, e o Hibernate apenas valida se as entidades correspondem (`ddl-auto=validate`).

Exemplo de criação do banco:

```sql
CREATE DATABASE adocao_db;
```

Variáveis de ambiente:

| Variável | Descrição |
| --- | --- |
| `DB_URL` | Opcional. Padrão: `jdbc:postgresql://localhost:5434/adocao_db`, o PostgreSQL do Docker Compose |
| `DB_USUARIO` / `DB_SENHA` | Credenciais do banco. Obrigatórias, sem valor padrão |
| `JWT_SECRET` | Segredo da sessão, com pelo menos 32 caracteres |
| `JWT_EXPIRACAO_MINUTOS` | Opcional. Duração da sessão. Padrão: 120 |
| `APP_URL` | Endereço público do site, usado no link de recuperação de senha |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | Servidor de e-mail. Sem ele, ninguém recebe o link de recuperação |
| `MAIL_REMETENTE` | Opcional. Endereço de envio dos e-mails |
| `COOKIE_SECURE` | Opcional. Padrão: `true`. Use `false` apenas em ambiente local sem HTTPS |
| `ADMIN_EMAIL` / `ADMIN_SENHA` | Primeiro administrador, criado ao iniciar |
| `CORS_ORIGENS` | Opcional. Origens exatas de clientes em outro domínio, separadas por vírgula |
| `MINIO_URL` | Opcional. Padrão: `http://localhost:9000` |
| `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY` | Credenciais do MinIO |
| `MINIO_BUCKET` | Opcional. Padrão: `adocao` |

> ⚠️ Bancos criados por versões anteriores são migrados automaticamente, e senhas antigas em texto puro recebem hash ao iniciar. Faça backup antes da primeira execução.

---

# 🖼️ Armazenamento de imagens

O projeto utiliza **MinIO** para armazenamento das imagens dos animais.

Fluxo simplificado:

```text
Cliente
   │
   │ Upload
   ▼
Spring Boot
   │
   ▼
MinIO Service
   │
   ▼
MinIO
   │
   ▼
Bucket
```

O envio é feito por `POST /api/animais/{id}/foto` (multipart, campo `foto`) e exige perfil de administrador. A API aceita JPEG, PNG ou WebP de até 5 MB e identifica o tipo pelo conteúdo do arquivo, sem confiar no nome ou no tipo informado pelo navegador.

`GET /api/animais/{id}/foto` é público e entrega a imagem pela própria API. Assim, o MinIO não precisa ficar exposto e o endereço da foto é o mesmo em desenvolvimento e no Docker. `DELETE /api/animais/{id}/foto` remove a foto.

Se o MinIO estiver indisponível, o cadastro do animal continua funcionando: a tela informa os dois resultados separadamente e permite tentar enviar a foto de novo.

---

# 📖 Swagger / OpenAPI

A documentação da API é disponibilizada utilizando **Springdoc OpenAPI**.

O objetivo é permitir:

* Visualização dos endpoints;
* Visualização dos parâmetros;
* Documentação das respostas;
* Testes das requisições diretamente pelo navegador (faça login por `POST /api/auth/login`; o Swagger envia o token CSRF automaticamente);
* Melhor entendimento da API por outros desenvolvedores.

Após iniciar a aplicação:

```text
http://localhost:8080/swagger-ui/index.html
```

---

# ⚙️ Como executar o projeto

Nas duas opções o banco é o mesmo: o PostgreSQL do Docker Compose. Assim os dados não se dividem entre bancos diferentes.

## Opção 1: tudo pelo Docker Compose

Sobe a API, o PostgreSQL e o MinIO:

```bash
cp .env.example .env
# edite o .env e troque todos os valores
docker compose up --build --wait
bash scripts/validar-docker.sh
```

O script confere, pela API, login, CSRF, CORS, gravação no PostgreSQL e foto no MinIO.

A API fica disponível apenas nesta máquina, em `http://localhost:8080`, para o Swagger. O MinIO também fica só nesta máquina: a API S3 em `http://localhost:9000` e o console web em `http://localhost:9001`, com o `MINIO_ACCESS_KEY` e o `MINIO_SECRET_KEY` do `.env`. O PostgreSQL fica em `localhost:5434` (as portas 5432 e 5433 costumam estar ocupadas por outros PostgreSQL da máquina); use essa porta no pgAdmin, com o `DB_USUARIO` e o `DB_SENHA` do `.env`. Como a imagem `minio/minio` saiu do Docker Hub, o padrão é `pgsty/minio`, um fork comunitário; use `MINIO_IMAGE` para escolher outra compatível.

O administrador inicial é criado na primeira subida, com o banco sem administrador ativo, a partir de `ADMIN_EMAIL` e `ADMIN_SENHA` (de 8 a 72 caracteres); sem `ADMIN_SENHA`, a aplicação não sobe. Trocar esses valores depois não altera um administrador já criado.

> ⚠️ Em produção, sirva a aplicação por HTTPS e use `COOKIE_SECURE=true`. Inclua o endereço público do front-end em `CORS_ORIGENS`.

---

## Opção 2: API pela IDE ou pelo Maven

Útil para depurar. Requer Java 21 com `JAVA_HOME` configurado. Suba só o banco e o MinIO e rode a API:

```bash
docker compose up -d postgres minio
./mvnw spring-boot:run        # Linux/macOS
.\mvnw.cmd spring-boot:run    # Windows
```

A API lê o `.env` da raiz do projeto sozinha (`spring.config.import` no `application.properties`) e se conecta ao PostgreSQL em `localhost:5434`. Variáveis definidas no sistema têm prioridade sobre o `.env`.

---

## Testes

Os testes de integração usam o PostgreSQL do Docker Compose. ATENÇÃO: eles apagam os dados do banco, por isso só rodam em um banco com nome terminado em `_teste`. Crie-o uma vez:

```bash
docker compose up -d postgres
docker compose exec postgres sh -c 'createdb -U "$POSTGRES_USER" adocao_teste'
```

Depois rode os testes. As credenciais vêm do `.env`:

```bash
DB_URL=jdbc:postgresql://localhost:5434/adocao_teste ./mvnw verify

# Com o MinIO real
DB_URL=jdbc:postgresql://localhost:5434/adocao_teste MINIO_TEST_URL=http://localhost:9000 ./mvnw verify
```

---

# 🔎 API

A aplicação possui recursos REST para gerenciamento de:

```text
Usuários
Animais
Adoções
Abrigos
```

| Rota | Acesso |
| --- | --- |
| `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/sessao`, `POST /api/auth/esqueci-senha`, `POST /api/auth/redefinir-senha` | Público |
| `POST /api/usuarios` | Público (sempre cria perfil `USUARIO`) |
| `POST /api/doacoes` | Público |
| `GET /api/animais/**`, `GET /api/abrigos/**` | Público |
| Demais rotas de animais e abrigos | `ADMIN` |
| `GET /api/usuarios`, `GET /api/usuarios/nome`, `/api/admin/**` | `ADMIN` |
| `GET`, `PUT` e `DELETE /api/usuarios/{id}` | O próprio usuário ou `ADMIN` |
| `PUT /api/usuarios/{id}/senha` | Somente o próprio usuário, com a senha atual |
| `POST`, `GET` e `PUT /api/adocoes`, `PATCH /api/adocoes/{id}/cancelar` | Autenticado, nas próprias adoções; `ADMIN` em todas |
| `PATCH /api/adocoes/{id}/aprovar` e `/desfazer` | `ADMIN` |

Principais parâmetros e contratos:

| Rota | Detalhes |
| --- | --- |
| `GET /api/animais` | `status`, `nome` (parte do nome), `especie` (exata), `ordem` (`recentes` ou `nome`), `page`, `size` (até 100). Os totais vêm em `X-Total-Count` e `X-Total-Pages` |
| `GET /api/animais/especies` | Espécies cadastradas, para o filtro |
| `GET /api/usuarios` | `status` (`ativo` ou `inativo`), `nome`, `page`, `size`, com os mesmos cabeçalhos |
| `PUT /api/usuarios/{id}` | Nome, e-mail, telefone, endereço e idade. Não altera CPF, senha, perfil nem situação |
| `PUT /api/admin/usuarios/{id}` | Os mesmos campos, mais `ativo` e `perfil`. Não altera CPF nem senha |
| `PUT /api/usuarios/{id}/senha` | `senhaAtual` e `novaSenha`. Encerra as demais sessões do usuário |
| `GET /api/admin/adocoes` | `status`, `page`, `size`. Resposta com `itens`, `totalItens` e `totalPaginas` |
| `GET /api/admin/resumo` | Indicadores do painel, explicados abaixo |

Mudanças em relação às versões anteriores: `DELETE /api/adocoes/{id}` foi substituído por `PATCH .../cancelar` e `PATCH .../desfazer`, que preservam o histórico; `PUT /api/usuarios/{id}` deixou de aceitar senha; `GET /api/animais/{id}/foto` não redireciona mais, e entrega a imagem.

## Recuperação de senha

Em `/esqueci-senha`, a pessoa informa o e-mail e recebe um link válido por 30 minutos e de uso único. A resposta é a mesma para e-mails com e sem cadastro, e um novo envio só ocorre depois de 60 segundos. O banco guarda apenas o hash do token, e redefinir a senha encerra todas as sessões do usuário. Sem servidor de e-mail, o link aparece no log da API (`recuperacao.mostrar-link-no-log=true`).

## Doações

Qualquer pessoa pode doar, sem conta, em `/doar`. O sistema **não processa pagamentos**: `POST /api/doacoes` registra a doação como `INFORMADA` e devolve a chave PIX do abrigo, cadastrada pelo administrador. O doador paga no aplicativo do banco, e o administrador confirma o recebimento (`CONFIRMADA`) ou cancela (`CANCELADA`) em `/api/admin/doacoes`. Abrigo com doações registradas não pode ser excluído.

## Doação de ração

O administrador cria campanhas por abrigo, com descrição e meta em kg. Em `/doar/racao`, qualquer pessoa, sem conta, vê o progresso das campanhas e promete uma quantidade, informando nome e contato; a resposta traz o endereço de entrega. O contato só aparece para o administrador, que marca a doação como `RECEBIDA` ou `CANCELADA`.

| Rota | Acesso |
| --- | --- |
| `GET /api/racao/necessidades`, `POST /api/racao/doacoes` | Público |
| `/api/admin/racao/necessidades` e `/api/admin/racao/doacoes` | `ADMIN` |

## Situações de uma adoção

```text
PENDENTE ──aprovar──► APROVADA ──desfazer──► DESFEITA
   │
   ├──cancelar──► CANCELADA
   └──animal adotado por outra via──► RECUSADA
```

Qualquer outra transição retorna `409`. Regras garantidas pela API:

* Só é possível solicitar um animal `DISPONIVEL`, com uma solicitação ativa por usuário;
* Aprovar marca o animal como `ADOTADO` e recusa as demais solicitações dele. Aprovações simultâneas são tratadas com trava no animal, controle de versão e restrições `UNIQUE` no banco;
* Desfazer devolve o animal para `DISPONIVEL`, sem reabrir as solicitações recusadas;
* Usuário ou animal com solicitação pendente ou adoção aprovada não pode ser excluído (`409`). Sem elas, a exclusão remove também os registros encerrados;
* Abrigo com animais não pode ser excluído (`409`);
* O sistema mantém pelo menos um administrador ativo, e ninguém pode remover o próprio acesso de administrador.

## Indicadores do painel

Calculados com consultas agregadas no banco:

| Indicador | Significado |
| --- | --- |
| `adocoesPendentes` | Solicitações aguardando decisão |
| `adocoesAprovadas` | Adoções em vigor; não inclui as desfeitas |
| `animaisDisponiveis` | Animais que podem ser solicitados |
| `animaisAdotados` | Animais adotados, inclusive os marcados manualmente |
| `abrigos` | Abrigos cadastrados |
| `usuariosAtivos` | Contas ativas, inclusive administradores |
| `usuariosInativos` | Contas desativadas |
| `doacoesInformadas` | Doações com recebimento ainda não confirmado |
| `totalDoacoesConfirmadas` | Soma, em reais, das doações confirmadas |
| `doacoesRacaoPrometidas` | Promessas de ração aguardando a entrega |
| `racaoRecebidaKg` | Soma, em kg, da ração recebida |

## Erros

Os erros seguem um único formato, sem detalhes internos:

```json
{ "status": 404, "mensagem": "Animal não encontrado" }
```

A documentação completa fica no Swagger: `http://localhost:8080/swagger-ui/index.html`.

---

# 🌿 Estratégia de branches

O projeto utiliza uma estratégia simples de versionamento.

```text
main
  ▲
  │
developer
  ▲
  │
feature/*
```

### `main`

Contém a versão estável do sistema.

### `developer`

Branch utilizada para integração e desenvolvimento contínuo.

### `feature/*`

Branches temporárias utilizadas para desenvolvimento de novas funcionalidades.

Exemplos:

```text
feature/swagger-abrigos
feature/autenticacao
feature/testes-unitarios
```

Após a conclusão e validação, a funcionalidade poderá ser integrada à branch `developer`.

---

# 📚 Conceitos aplicados

Durante o desenvolvimento estão sendo aplicados conceitos importantes de desenvolvimento backend:

* Programação Orientada a Objetos;
* Classes e objetos;
* Encapsulamento;
* API REST;
* Arquitetura em camadas;
* Injeção de dependência;
* Spring Boot;
* Spring Data JPA;
* Hibernate;
* PostgreSQL;
* Relacionamentos entre entidades;
* DTOs;
* Mappers;
* Bean Validation;
* Tratamento de exceções;
* Upload de arquivos;
* Documentação com Swagger/OpenAPI;
* Git e GitHub;
* Organização de branches.

---

# 🔐 Segurança

A API usa **Spring Security**, senhas com **BCrypt** e sessão em **JWT assinado em HS256, guardado em cookie `HttpOnly`** (`SameSite=Lax` e `Secure` fora do ambiente local). O JavaScript não tem acesso ao token.

Os perfis são `USUARIO` e `ADMIN`:

| Perfil | Como obter | Pode |
| --- | --- | --- |
| Visitante | Sem login | Ver animais e abrigos |
| `USUARIO` | Cadastro no site | Solicitar adoções e cuidar da própria conta |
| `ADMIN` | `ADMIN_EMAIL` ao iniciar, ou promovido por outro administrador | Tudo o que está acima, mais gerenciar o sistema |

* **CSRF:** como a sessão está em cookie, toda escrita exige o cabeçalho `X-XSRF-TOKEN`, com o valor do cookie `XSRF-TOKEN`;
* **Invalidação:** a cada requisição, o usuário é lido do banco. Conta excluída ou desativada perde o acesso na hora, e trocar a senha encerra as outras sessões;
* **401 e 403:** `401` significa sessão ausente ou inválida, e o site volta ao login; `403` significa falta de permissão, e o usuário continua logado;
* **CORS:** clientes em outro domínio precisam estar em `CORS_ORIGENS`, sempre com origens exatas; curingas impedem a aplicação de iniciar. Um proxy na mesma origem deve preservar o cabeçalho `Host` e informar protocolo e porta originais em `X-Forwarded-*`.

Ainda não há limite de tentativas de login nem de envios públicos (cadastro, doações e pedidos de recuperação de senha).

---

# 🐳 Docker

O `docker-compose.yml` padroniza o ambiente:

```text
Cliente ──► Spring Boot ──► PostgreSQL
                  └───────► MinIO
```

Veja os comandos em **Como executar o projeto**.

---

# 🔮 Roadmap

Funcionalidades e melhorias previstas:

* [x] API REST com Spring Boot
* [x] Persistência com Spring Data JPA
* [x] PostgreSQL
* [x] DTOs
* [x] Mappers
* [x] Bean Validation
* [x] Migrações com Flyway
* [x] Tratamento de exceções
* [x] Integração com MinIO
* [x] Swagger/OpenAPI
* [x] Spring Security
* [x] Autenticação JWT
* [x] Testes unitários
* [x] Testes de integração
* [x] Docker
* [x] Docker Compose
* [x] Pipeline CI/CD
* [x] Dashboard administrativo
* [ ] Estatísticas adicionais de adoções (históricos, períodos e gráficos)
* [x] Doações via PIX com confirmação manual
* [x] Campanhas e doação de ração
* [ ] Pagamento PIX integrado a um provedor, com confirmação automática
* [ ] Integração com WhatsApp API

---

# 👨‍💻 Autor

**Diego Assunção Leite**

**Analista de Sistemas | Desenvolvedor Java**

📍 Cuiabá - MT

📧 [dev.diegocba@gmail.com](mailto:dev.diegocba@gmail.com)

GitHub:
https://github.com/diegocbaleite

---

# ⭐ Projeto

Este projeto está em desenvolvimento contínuo e faz parte da evolução prática de conhecimentos em **Java, Spring Boot, arquitetura de software, APIs REST e desenvolvimento backend**.

Novas funcionalidades serão adicionadas conforme a evolução da aplicação.
