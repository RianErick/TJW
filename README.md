# EventIF — Sistema de Gestão de Eventos Acadêmicos

Sistema web para divulgar eventos acadêmicos (semanas de curso, congressos, jornadas), receber inscrições em
atividades, controlar presença e emitir certificados.

Trabalho final de **Tópicos em Java para a Web** — IFCE Campus Fortaleza — 2026.2
Prof. Corneli Gomes Furtado Júnior

| | |
|---|---|
| **Integrante** | Rian Erick (trabalho individual) |
| **Vídeo** | _link do vídeo (YouTube não listado / Google Drive)_ |

**Tecnologias:** Java 21 · Spring Boot 3.5 · Spring MVC + Thymeleaf · Spring Data JPA (Hibernate) · Spring Security 6 ·
PostgreSQL 16 · Bootstrap 5 · Keycloak 26 (login SSO opcional) · OpenPDF · JUnit 5 + Mockito · Docker Compose

---

## 1. Como subir (Docker — forma recomendada)

### Pré-requisitos

- **Docker** 24+ com **Docker Compose v2** (o comando `docker compose`)
- Portas livres: **8080** (aplicação), **8180** (Keycloak) e **5432** (PostgreSQL)

Não é preciso ter Java nem Maven instalados: o `Dockerfile` compila o projeto dentro do container.

### Passo a passo

```bash
git clone <url-do-repositorio> eventif
cd eventif
docker compose up --build
```

A primeira subida baixa as imagens e as dependências do Maven e leva alguns minutos. A aplicação está pronta quando
o log mostra `Started EventifApplication`.

| Serviço | URL |
|---|---|
| **EventIF** | **http://localhost:8080** |
| Keycloak (console de administração) | http://localhost:8180 (usuário `admin`, senha `admin`) |

Para parar: `Ctrl+C` ou `docker compose down`.
Para apagar também o banco e recomeçar do zero: `docker compose down -v`.

> **Porta 5432 ocupada?** Se já existe um PostgreSQL na máquina, escolha outra porta no host:
> `DB_PORT=5434 docker compose up --build`. A aplicação continua falando com o banco pela rede interna do Docker.

---

## 2. Usuários de teste

Criados automaticamente na subida da aplicação (classe `DataLoader`):

| Perfil | Email | Senha |
|---|---|---|
| Administrador | `admin@eventif.com` | `admin123` |
| Organizador | `organizador@eventif.com` | `org123` |
| Organizador (outro) | `organizador2@eventif.com` | `org123` |
| Participante | `participante@eventif.com` | `part123` |
| Participante | `participante2@eventif.com` | `part123` |

**Dados de exemplo:** 2 categorias e 4 eventos — dois **publicados** (de organizadores diferentes), um **encerrado** com
presença registrada para `participante@eventif.com` (certificado disponível) e um em **rascunho**.

### Login com Keycloak (diferencial)

Na tela de login há o botão **Entrar com Keycloak (SSO)**. Usuários cadastrados no realm `eventif`:

| Email | Senha | Observação |
|---|---|---|
| `sso.participante@eventif.com` | `sso123` | Não existe no EventIF: no primeiro acesso a conta local é criada como participante |
| `organizador@eventif.com` | `sso123` | Mesmo email da organizadora local: entra como organizador |

Também é possível criar conta direto na tela do Keycloak (link "Register").

---

## 3. Como subir sem Docker (manual)

### Pré-requisitos

- **JDK 21** (por exemplo, `sudo apt install openjdk-21-jdk`). O JRE sozinho não compila.
- **PostgreSQL 14+**
- Maven **não** é obrigatório: o projeto traz o Maven Wrapper (`./mvnw`).

### Passo a passo

1. Crie o banco e o usuário (ou use um existente e ajuste as variáveis do item 4):

   ```sql
   CREATE USER eventif WITH PASSWORD 'eventif';
   CREATE DATABASE eventif OWNER eventif;
   ```

   Alternativa: subir só o banco pelo Compose com `docker compose up -d db`.

2. Rode a aplicação:

   ```bash
   ./mvnw spring-boot:run
   ```

3. Acesse **http://localhost:8080**. As tabelas são criadas pelo Hibernate (`ddl-auto=update`) e os dados de exemplo
   são carregados na subida.

Sem o perfil `keycloak` o botão do Keycloak não aparece, e o login por formulário funciona normalmente. Para testar o
SSO fora do Docker:

```bash
docker compose up -d keycloak
SPRING_PROFILES_ACTIVE=keycloak ./mvnw spring-boot:run
```

### Testes automatizados

```bash
./mvnw test
```

Os testes usam H2 em memória; não precisam de PostgreSQL nem de Docker.

---

## 4. Variáveis de ambiente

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
| `KEYCLOAK_CLIENT_SECRET` | `eventif-dev-secret` | Segredo do cliente OIDC (o mesmo do arquivo `keycloak/eventif-realm.json`) |
| `DB_PORT` | `5432` | Só no Compose: porta do PostgreSQL publicada no host |

As senhas acima são apenas de desenvolvimento.

---

## 5. Estrutura do projeto

```
src/main/java/br/edu/ifce/eventif
├── config/        SecurityConfig (SecurityFilterChain), DataLoader (dados de exemplo),
│                  ErrosAdvice (erro de regra → mensagem flash), DadosGlobaisAdvice, AppConfig
├── controller/    PublicoController, AuthController, ParticipanteController,
│                  OrganizadorController, AdminController — só recebem a requisição e escolhem a view
├── domain/        Entidades JPA: Usuario, Perfil, Categoria, Evento, Atividade, Inscricao
│                  e enums StatusEvento, TipoAtividade
├── dto/           Formulários com Bean Validation (CadastroForm, EventoForm, AtividadeForm) e Certificado
├── exception/     RegraNegocioException, RecursoNaoEncontradoException (404)
├── repository/    Interfaces Spring Data JPA (consultas derivadas, paginada e com lock)
├── security/      UsuarioDetailsService, KeycloakOidcUserService, EventifLogoutSuccessHandler
└── service/       Regras de negócio (RN01–RN07, EX02) e checagem de dono do registro (RS05, RS06)

src/main/resources
├── templates/     Thymeleaf: fragments/layout.html (cabeçalho, menu, mensagens, rodapé), 13 telas e páginas de erro
├── static/css/    app.css
└── application*.properties

keycloak/eventif-realm.json   Realm importado automaticamente pelo Keycloak (cliente OIDC + usuários)
```

Fluxo das camadas: **controller → service → repository**. Toda regra de negócio está nos services; quando uma regra é
violada, o service lança `RegraNegocioException` e a mensagem aparece para o usuário.

---

## 6. Onde está cada requisito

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
| RN01 email único | `UsuarioService.cadastrar` + `unique` na coluna |
| RN02 datas do evento e da atividade | `EventoService.validarDatas`, `AtividadeService.validarHorario` |
| RN03–RN05 publicado, sem duplicidade, com vagas | `InscricaoService.inscrever` (+ restrição única e lock pessimista) |
| RN06 cancelamento antes do início | `InscricaoService.cancelar` |
| RN07 certificado só em evento encerrado com presença | `CertificadoService.gerar` |
| RS01/RS04 `SecurityFilterChain` e regras por URL | `SecurityConfig` |
| RS02 `UserDetailsService` pelo email | `UsuarioDetailsService` |
| RS03 BCrypt | `SecurityConfig.passwordEncoder` |
| RS05 organizador só altera o que é seu (403) | `EventoService.buscarDoOrganizador`, `AtividadeService.buscarDoOrganizador` |
| RS06 participante só cancela o que é seu | `InscricaoService.cancelar` (usuário vem da sessão) |
| RS07 menu com `sec:authorize` + admin na subida | `fragments/layout.html`, `DataLoader` |
| RI01–RI03 fragments, validação por campo, flash | `fragments/layout.html`, formulários, `ErrosAdvice` |
| RT02 consulta derivada e paginada | `EventoRepository`, `InscricaoRepository` |
| RT03 Bean Validation | `dto/*Form`, `Categoria` |

---

## 7. Extras

| Extra | Situação |
|---|---|
| EX01 lista de espera | Não implementado |
| **EX02** impedir horários sobrepostos | Implementado — `InscricaoRepository.existeConflitoDeHorario` |
| **EX03** certificado em PDF | Implementado — botão "PDF" em Minhas inscrições (`CertificadoService.gerarPdf`, OpenPDF) |
| **EX04** testes JUnit | Implementado — 22 testes: regras RN02–RN07 e EX02 com Mockito, e segurança (403, CSRF, login BCrypt) com MockMvc |

**Diferencial — login com Keycloak (OpenID Connect).** O login por formulário (RF02, RS01–RS03) continua sendo o
principal; o Keycloak entra como uma segunda opção de autenticação. O Keycloak só confirma *quem* é o usuário: os
perfis continuam no banco do EventIF, então o administrador segue controlando quem é organizador e as mesmas regras de
URL valem para os dois tipos de login (`KeycloakOidcUserService`). No logout, a sessão do Keycloak também é encerrada.

### Decisões de projeto

- **Organizador não se inscreve**, conforme a matriz de acesso. Ao tornar alguém organizador, o perfil de participante é
  substituído; ao retirar, ele volta.
- Só é possível publicar um evento que tenha ao menos uma atividade. Evento ou atividade com inscritos não pode ser
  excluído, e não se reduz o número de vagas abaixo do de inscritos.
- A inscrição trava a linha da atividade (`@Lock(PESSIMISTIC_WRITE)`), para que duas pessoas não fiquem com a última
  vaga ao mesmo tempo.
- Formulários usam DTOs, e não as entidades, para que o usuário não altere campos como `status` ou `organizador`
  pelo formulário.
