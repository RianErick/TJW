<div align="center">

# 🎓 EventIF

### Sistema de Gestão de Eventos Acadêmicos

Divulgue eventos, receba inscrições em atividades, controle a presença e emita certificados.

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6-6DB33F?logo=springsecurity&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-3.1-005F0F?logo=thymeleaf&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Keycloak](https://img.shields.io/badge/Keycloak-26-4D4D4D?logo=keycloak&logoColor=white)
![Docker](https://img.shields.io/badge/Docker_Compose-pronto-2496ED?logo=docker&logoColor=white)
![Testes](https://img.shields.io/badge/testes-65_passando-brightgreen)

**Tópicos em Java para a Web** · IFCE Campus Fortaleza · 2026.2 · Prof. Corneli Gomes Furtado Júnior

</div>

---

| | |
|---|---|
| 👤 **Integrante** | Rian Erick (trabalho individual) |
| 🎬 **Vídeo** | _link do vídeo (YouTube não listado / Google Drive)_ |
| 🚀 **Subir o projeto** | `docker compose up --build` → http://localhost:8080 |

## Sumário

- [Telas](#-telas)
- [Como subir com Docker](#-como-subir-com-docker-recomendado)
- [Usuários de teste](#-usuários-de-teste)
- [Como subir sem Docker](#-como-subir-sem-docker)
- [Variáveis de ambiente](#-variáveis-de-ambiente)
- [Quem faz o quê](#-quem-faz-o-quê)
- [Modelo de domínio](#-modelo-de-domínio)
- [Estrutura do projeto](#-estrutura-do-projeto)
- [Onde está cada requisito](#-onde-está-cada-requisito)
- [Extras e diferenciais](#-extras-e-diferenciais)
- [Testes](#-testes)

---

## 📸 Telas

| Página inicial | Detalhes do evento |
|---|---|
| ![Página inicial com eventos publicados e filtro por categoria](docs/capturas/01-inicio.png) | ![Atividades com vagas restantes e botão de inscrição](docs/capturas/04-detalhe-evento.png) |
| **Minhas inscrições** | **Certificado** |
| ![Inscrições agrupadas por evento, com presença e certificado](docs/capturas/05-minhas-inscricoes.png) | ![Certificado imprimível com a carga horária](docs/capturas/06-certificado.png) |
| **Meus eventos (organizador)** | **Nova atividade com horário sugerido** |
| ![Eventos do organizador com publicar e encerrar](docs/capturas/07-meus-eventos.png) | ![Formulário já preenchido com o próximo horário livre](docs/capturas/08-nova-atividade-sugestao.png) |
| **Inscritos e presença** | **Administração de usuários** |
| ![Lista de inscritos com checkboxes de presença](docs/capturas/09-inscritos-presenca.png) | ![Admin concede ou retira o perfil de organizador](docs/capturas/11-admin-usuarios.png) |
| **Cadastro: correção de email digitado errado** | **Acesso negado (403) ao evento de outro organizador** |
| ![Sugestão "Você quis dizer rian.eric@gmail.com?"](docs/capturas/03-cadastro-sugestao-email.png) | ![Página 403](docs/capturas/10-acesso-negado-403.png) |
| **Login** | **Login pelo Keycloak (SSO)** |
| ![Login por formulário com opção de Keycloak](docs/capturas/02-login.png) | ![Tela de login do Keycloak no realm eventif](docs/capturas/12-keycloak.png) |

---

## 🐳 Como subir com Docker (recomendado)

### Pré-requisitos

- **Docker** 24+ com **Docker Compose v2** (comando `docker compose`)
- Portas livres: **8080** (aplicação), **8180** (Keycloak) e **5432** (PostgreSQL)

> Não é preciso ter Java nem Maven: o `Dockerfile` compila o projeto dentro do container.

### Passo a passo

```bash
git clone https://github.com/RianErick/TJW.git
cd TJW
docker compose up --build
```

A primeira subida baixa as imagens e as dependências e leva alguns minutos. A aplicação está pronta quando o log
mostrar `Started EventifApplication`.

| Serviço | URL |
|---|---|
| **EventIF** | **http://localhost:8080** |
| Keycloak (console de administração) | http://localhost:8180 (usuário `admin`, senha `admin`) |

- Parar: `Ctrl+C` ou `docker compose down`
- Apagar também o banco e recomeçar do zero: `docker compose down -v`

> [!TIP]
> **Porta 5432 ocupada?** Se já existe um PostgreSQL na máquina, publique o banco em outra porta:
> `DB_PORT=5434 docker compose up --build`. A aplicação continua falando com o banco pela rede interna do Docker.

---

## 🔑 Usuários de teste

Criados automaticamente na subida da aplicação (classe `DataLoader`):

| Perfil | Email | Senha |
|---|---|---|
| 🛡️ Administrador | `admin@eventif.com` | `admin123` |
| 🗂️ Organizador | `organizador@eventif.com` | `org123` |
| 🗂️ Organizador (outro, para testar o 403) | `organizador2@eventif.com` | `org123` |
| 🙋 Participante | `participante@eventif.com` | `part123` |
| 🙋 Participante | `participante2@eventif.com` | `part123` |

**Dados de exemplo:** 2 categorias e 4 eventos. São dois **publicados**, de organizadores diferentes, um deles com uma
atividade esgotada e duas no mesmo horário; um **encerrado**, com presença registrada para `participante@eventif.com`
(certificado disponível); e um em **rascunho**.

### Login com Keycloak

Na tela de login há o botão **Entrar com Keycloak (SSO)**. Usuários do realm `eventif`:

| Email | Senha | O que acontece |
|---|---|---|
| `sso.participante@eventif.com` | `sso123` | Não existe no EventIF: a conta local é criada como participante no primeiro acesso |
| `organizador@eventif.com` | `sso123` | Mesmo email da organizadora local: entra como organizador |

Também dá para criar conta na própria tela do Keycloak (link **Cadastre-se**).

---

## 💻 Como subir sem Docker

### Pré-requisitos

- **JDK 21** (por exemplo, `sudo apt install openjdk-21-jdk`). O JRE sozinho não compila.
- **PostgreSQL 14+**
- Maven **não** é obrigatório: o projeto traz o Maven Wrapper (`./mvnw`).

### Passo a passo

1. Crie o banco e o usuário (ou use um existente e ajuste as [variáveis de ambiente](#-variáveis-de-ambiente)):

   ```sql
   CREATE USER eventif WITH PASSWORD 'eventif';
   CREATE DATABASE eventif OWNER eventif;
   ```

   Alternativa: subir só o banco pelo Compose com `docker compose up -d db`.

2. Rode a aplicação:

   ```bash
   ./mvnw spring-boot:run
   ```

3. Acesse **http://localhost:8080**. As tabelas são criadas pelo Hibernate (`ddl-auto=update`) e os dados de exemplo são
   carregados na subida.

Sem o perfil `keycloak`, o botão do Keycloak não aparece, e o login por formulário funciona normalmente. Para testar o SSO
fora do Docker:

```bash
docker compose up -d keycloak
SPRING_PROFILES_ACTIVE=keycloak ./mvnw spring-boot:run
```

---

## ⚙️ Variáveis de ambiente

Todas têm valor padrão; só é preciso mudar se o ambiente for diferente.

| Variável | Padrão | Para que serve |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/eventif` | URL JDBC do PostgreSQL |
| `DB_USER` | `eventif` | Usuário do banco |
| `DB_PASSWORD` | `eventif` | Senha do banco |
| `PORT` | `8080` | Porta HTTP da aplicação |
| `SPRING_PROFILES_ACTIVE` | _(vazio)_ | `keycloak` liga o login SSO (o Compose já liga) |
| `KEYCLOAK_PUBLIC_URL` | `http://localhost:8180` | Endereço do Keycloak usado pelo navegador |
| `KEYCLOAK_INTERNAL_URL` | `http://localhost:8180` | Endereço do Keycloak usado pela aplicação (no Compose: `http://keycloak:8080`) |
| `KEYCLOAK_CLIENT_SECRET` | `eventif-dev-secret` | Segredo do cliente OIDC (o mesmo de `keycloak/eventif-realm.json`) |
| `DB_PORT` | `5432` | Só no Compose: porta do PostgreSQL publicada no host |

> As senhas acima são apenas de desenvolvimento.

---

## 👥 Quem faz o quê

| Funcionalidade | Visitante | Participante | Organizador | Admin |
|---|:---:|:---:|:---:|:---:|
| Ver eventos publicados | ✅ | ✅ | ✅ | ✅ |
| Criar conta | ✅ | | | |
| Inscrever-se, cancelar e ver "Minhas inscrições" | | ✅ | | |
| Emitir certificado (tela e PDF) | | ✅ | | |
| Criar, editar, publicar e encerrar eventos e atividades | | | ✅ só os seus | |
| Listar inscritos e registrar presença | | | ✅ só os seus | |
| Gerenciar categorias e usuários | | | | ✅ |

```mermaid
flowchart LR
    A[Admin cria categorias<br/>e promove organizador] --> B[Organizador cria evento<br/>em rascunho]
    B --> C[Cadastra atividades] --> D[Publica]
    D --> E[Participante se inscreve]
    E --> F[Organizador marca presença] --> G[Encerra o evento]
    G --> H[Participante emite o certificado]
```

---

## 🗃️ Modelo de domínio

```mermaid
erDiagram
    USUARIO }o--o{ PERFIL : "@ManyToMany (usuario_perfil)"
    CATEGORIA ||--o{ EVENTO : "@OneToMany"
    USUARIO ||--o{ EVENTO : "organiza"
    EVENTO ||--o{ ATIVIDADE : "@OneToMany"
    ATIVIDADE ||--o{ INSCRICAO : "@OneToMany"
    USUARIO ||--o{ INSCRICAO : "se inscreve"

    USUARIO {
        Long id
        String nome
        String email "único"
        String senha "BCrypt"
        boolean ativo
    }
    PERFIL {
        Long id
        String nome "ROLE_*"
    }
    CATEGORIA {
        Long id
        String nome
    }
    EVENTO {
        Long id
        String titulo
        String descricao
        String local
        LocalDate dataInicio
        LocalDate dataFim
        StatusEvento status
    }
    ATIVIDADE {
        Long id
        String titulo
        TipoAtividade tipo
        String ministrante
        LocalDateTime inicio
        LocalDateTime fim
        Integer cargaHoraria
        Integer vagas
    }
    INSCRICAO {
        Long id
        LocalDateTime dataHora
        boolean presente
    }
```

- `StatusEvento`: `RASCUNHO` → `PUBLICADO` → `ENCERRADO`
- `TipoAtividade`: `PALESTRA`, `MINICURSO`, `OFICINA`
- Os enums são gravados como texto (`@Enumerated(EnumType.STRING)`).
- `INSCRICAO` tem restrição única `(usuario_id, atividade_id)`.
- O certificado não é entidade: é montado a partir das inscrições com presença.

---

## 📁 Estrutura do projeto

```
src/main/java/br/edu/ifce/eventif
├── config/        SecurityConfig (SecurityFilterChain), DataLoader (dados de exemplo),
│                  ErrosAdvice (erro de regra → mensagem flash), DadosGlobaisAdvice, AppConfig
├── controller/    PublicoController, AuthController, ParticipanteController,
│                  OrganizadorController, AdminController — só recebem a requisição e escolhem a view
├── domain/        Entidades JPA e enums
├── dto/           Formulários com Bean Validation (CadastroForm, EventoForm, AtividadeForm) e Certificado
├── exception/     RegraNegocioException, RecursoNaoEncontradoException (404)
├── repository/    Interfaces Spring Data JPA (consultas derivadas, paginada e com lock)
├── security/      UsuarioDetailsService, KeycloakOidcUserService, EventifLogoutSuccessHandler
├── service/       Regras de negócio e checagem de dono do registro
└── validation/    @EmailValido (domínio real + sugestão de correção)

src/main/resources
├── templates/     fragments/layout.html (cabeçalho, menu, mensagens, rodapé), 13 telas e páginas de erro
├── static/        css/app.css, js/atividade-form.js
└── application*.properties

keycloak/eventif-realm.json   Realm importado automaticamente (cliente OIDC + usuários de teste)
docs/capturas/                Imagens deste README
```

Fluxo das camadas: **controller → service → repository**. Toda regra de negócio está nos services; quando uma regra é
violada, o service lança `RegraNegocioException` e a mensagem aparece para o usuário.

---

## ✅ Onde está cada requisito

<details>
<summary><strong>Requisitos funcionais (RF01–RF14)</strong></summary>

| Requisito | Onde |
|---|---|
| RF01 cadastro (nasce `ROLE_PARTICIPANTE`) | `UsuarioService.cadastrar` |
| RF02 login/logout por formulário próprio | `templates/auth/login.html`, `SecurityConfig` |
| RF03 CRUD de categoria | `AdminController`, `CategoriaService` |
| RF04 conceder/retirar organizador | `UsuarioService.alternarOrganizador` |
| RF05–RF07 eventos e atividades | `OrganizadorController`, `EventoService`, `AtividadeService` |
| RF08 inscritos e presença (checkboxes) | `organizador/inscritos.html`, `AtividadeService.registrarPresenca` |
| RF09 página inicial paginada com filtro | `EventoService.listarPublicados`, `EventoRepository.findByStatus(..., Pageable)` |
| RF10 detalhes com vagas restantes | `eventos/detalhe.html`, `Atividade.getVagasRestantes` |
| RF11–RF13 inscrever, cancelar, minhas inscrições | `ParticipanteController`, `InscricaoService` |
| RF14 certificado imprimível | `CertificadoService.gerar`, `participante/certificado.html` |

</details>

<details>
<summary><strong>Regras de negócio (RN01–RN07)</strong></summary>

| Regra | Onde |
|---|---|
| RN01 email único | `UsuarioService.cadastrar` + `unique` na coluna |
| RN02 datas do evento e da atividade | `EventoService.validarDatas`, `AtividadeService.validarHorario` |
| RN03–RN05 publicado, sem duplicidade, com vagas | `InscricaoService.inscrever` (+ restrição única e lock pessimista) |
| RN06 cancelamento antes do início | `InscricaoService.cancelar` |
| RN07 certificado só em evento encerrado com presença | `CertificadoService.gerar` |

</details>

<details>
<summary><strong>Segurança, interface e requisitos técnicos</strong></summary>

| Requisito | Onde |
|---|---|
| RS01/RS04 `SecurityFilterChain` e regras por URL | `SecurityConfig` |
| RS02 `UserDetailsService` pelo email | `UsuarioDetailsService` |
| RS03 BCrypt | `SecurityConfig.passwordEncoder` |
| RS05 organizador só altera o que é seu (403) | `EventoService.buscarDoOrganizador`, `AtividadeService.buscarDoOrganizador` |
| RS06 participante só cancela o que é seu | `InscricaoService.cancelar` (usuário vem da sessão) |
| RS07 menu com `sec:authorize` + admin na subida | `fragments/layout.html`, `DataLoader` |
| RI01–RI03 fragments, validação por campo, flash | `fragments/layout.html`, formulários, `ErrosAdvice` |
| RT01 camadas | `controller` → `service` → `repository` |
| RT02 consulta derivada e paginada | `EventoRepository`, `InscricaoRepository` |
| RT03 Bean Validation | `dto/*Form`, `Categoria`, `@EmailValido` |
| RT04 dados de exemplo | `DataLoader` |

</details>

---

## ⭐ Extras e diferenciais

| Extra | Situação |
|---|---|
| EX01 lista de espera | ❌ Não implementado |
| **EX02** impedir horários sobrepostos | ✅ `InscricaoRepository.existeConflitoDeHorario` |
| **EX03** certificado em PDF | ✅ Botão **PDF** em Minhas inscrições (`CertificadoService.gerarPdf`, OpenPDF) |
| **EX04** testes JUnit | ✅ 65 testes (ver [Testes](#-testes)) |

### 🔐 Login com Keycloak (OpenID Connect)

O login por formulário (RF02, RS01–RS03) continua sendo o principal; o Keycloak entra como uma segunda opção. Ele só
confirma **quem** é o usuário. Os perfis continuam no banco do EventIF, então o administrador segue controlando quem é
organizador, e as mesmas regras de URL valem para os dois tipos de login (`KeycloakOidcUserService`). No logout, a sessão
do Keycloak também é encerrada.

### 📧 Email validado de verdade

O `@Email` padrão aceita `rian.eric@gmail.comn`. O `@EmailValido`:

- confere o final do domínio na lista oficial da IANA: `.comn` e `.brr` são recusados;
- detecta erro de digitação em provedores comuns e sugere a correção, como _"Você quis dizer rian.eric@gmail.com?"_, com
  um botão que aplica a correção;
- não acusa domínios reais parecidos, como `ifsc.edu.br`, `mail.com` e `ymail.com`.

O cadastro também exige nome e sobrenome (é o nome do certificado) e senha com letra e número.

### 🕒 Sugestão de horário para atividades

O formulário de nova atividade já vem preenchido com o **próximo horário livre** do evento: logo após a última atividade
ou às 8h do primeiro dia, com 2 horas, nunca no passado e sem passar das 22h. Os campos ficam limitados ao período do
evento e, ao mudar o início, o fim e a carga horária acompanham.

### Outras decisões

- **Organizador não se inscreve**, conforme a matriz de acesso. Ao tornar alguém organizador, o perfil de participante é
  substituído; ao retirar, ele volta.
- Só é possível publicar evento com ao menos uma atividade. Evento ou atividade com inscritos não pode ser excluído, e
  não se reduz o número de vagas abaixo do de inscritos.
- Evento e atividade não começam no passado, e a carga horária não passa da duração da atividade.
- A inscrição trava a linha da atividade (`@Lock(PESSIMISTIC_WRITE)`), para que duas pessoas não fiquem com a última
  vaga ao mesmo tempo.
- Formulários usam DTOs, e não as entidades, para que o usuário não altere `status` ou `organizador` pelo formulário.

---

## 🧪 Testes

```bash
./mvnw test        # ou, sem JDK local:
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-21 ./mvnw test
```

Os testes usam H2 em memória e não precisam de PostgreSQL.

| Classe | O que cobre |
|---|---|
| `InscricaoServiceTest` | RN03, RN04, RN05, RN06, EX02 e RS06 (Mockito) |
| `RegrasDeDatasECertificadoTest` | RN02 e RN07 |
| `ValidacoesDeDatasTest` | Datas no passado e carga horária × duração |
| `SugestaoHorarioTest` | Sugestão do próximo horário livre |
| `EmailValidoValidatorTest` | Domínios inexistentes, sugestões de correção, nome e senha |
| `SegurancaIntegracaoTest` | Rotas públicas, login BCrypt, 403 por perfil, **403 ao trocar o id na URL**, CSRF, certificado e PDF (MockMvc) |
