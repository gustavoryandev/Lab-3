<div align="center">
<img src="frontend/public/logo.svg" width="76" alt="Campus"/>
<h1>Campus · Sistema de Matrículas</h1>
<p>Organize seu semestre. Construa seu próximo passo.</p>
</div>

Projeto do Laboratório 03 de Desenvolvimento e Integração de Aplicações Web (DIAW), Engenharia de Software, PUC Minas. Professor: João Paulo Carneiro Aramuni.

## Status do projeto

Protótipo implementado em Java 25, Spring Boot 4.0.9, React 19 + Vite 7 e Spring Data MongoDB, preparado para MongoDB Atlas. Há autenticação por sessão, interface para aluno, professor e secretaria, testes automatizados e documentação UML. A conexão com um cluster Atlas real depende das credenciais do ambiente. A integração financeira depende do endpoint do sistema de cobranças.

## Índice

- [Links úteis](#links-úteis)
- [Sobre o projeto](#sobre-o-projeto)
- [Funcionalidades principais](#funcionalidades-principais)
- [Histórias de usuário](#histórias-de-usuário)
- [Tecnologias utilizadas](#tecnologias-utilizadas)
- [Arquitetura](#arquitetura)
- [Instalação e execução](#instalação-e-execução)
- [Deploy](#deploy)
- [Estrutura de pastas](#estrutura-de-pastas)
- [Demonstração](#demonstração)
- [Testes](#testes)
- [Documentações utilizadas](#documentações-utilizadas)
- [Autores](#autores)
- [Contribuição](#contribuição)
- [Agradecimentos](#agradecimentos)
- [Licença](#licença)

## Links úteis

- [Interface local](http://localhost:5174).
- [API e contrato de cobrança](docs/api.md).
- [Diagramas UML e evolução dos modelos](docs/uml/README.md).
- [Decisões de projeto e rastreabilidade](docs/decisoes.md).
- [Roteiro de apresentação](docs/apresentacao.md).
- [Validação](docs/validacao.md).

## Sobre o projeto

A universidade precisa organizar currículos semestrais, disponibilizar as disciplinas aos alunos e permitir que os professores acompanhem as turmas. O Campus concentra essas operações e registra as notificações necessárias para a cobrança das disciplinas escolhidas.

Cada aluno pertence a um curso. A secretaria cadastra cursos, disciplinas e pessoas e publica currículos, associando as disciplinas a professores. O aluno escolhe suas disciplinas durante o período estabelecido. No fechamento, o sistema confirma ou cancela cada turma de acordo com o número de inscritos.

## Funcionalidades principais

- Login obrigatório com senha armazenada com BCrypt; logout e troca de senha.
- Autorizações aplicadas no backend para ALUNO, PROFESSOR e SECRETARIA.
- Cadastro e edição de cursos, disciplinas, alunos, professores e secretaria.
- Exclusão de cursos e disciplinas sem vínculos; preservação do histórico.
- Currículo por curso e semestre, com professor responsável e datas de matrícula.
- Até 4 primeiras opções obrigatórias e 2 alternativas optativas.
- Bloqueio de matrícula duplicada, de turma lotada (60 alunos) e fora do período.
- Cancelamento da própria matrícula apenas no período, liberando a vaga.
- Fechamento automático após o prazo ou antecipado pela secretaria.
- Confirmação das turmas com pelo menos 3 inscritos; cancelamento das demais.
- Consulta de alunos limitada ao professor responsável ou à secretaria.
- Eventos persistidos de cobrança a cada matrícula, cancelamento e fechamento; entrega HTTP com novas tentativas.
- Interface responsiva com indicadores, ocupação de vagas e mensagens de erro.

## Histórias de usuário

| ID | História | Critérios de aceite |
|---|---|---|
| HU01 | Como usuário, quero entrar com usuário e senha para acessar meu espaço. | Credenciais inválidas retornam 401; não autenticados não consultam dados acadêmicos; senhas não aparecem na API. |
| HU02 | Como secretaria, quero manter cursos e disciplinas para organizar a formação acadêmica. | Curso possui nome e créditos; disciplina pertence a curso e possui créditos; registros utilizados não são excluídos. |
| HU03 | Como secretaria, quero cadastrar e atualizar pessoas para conceder acesso. | Usuário único, senha com pelo menos 10 caracteres, perfil definido e curso obrigatório para aluno; senha pode ser redefinida. |
| HU04 | Como secretaria, quero publicar o currículo semestral para abrir o período de matrícula. | Curso, início, fim, ao menos uma disciplina e professor válido; fim posterior ao início; disciplina não repetida e pertencente ao curso. |
| HU05 | Como aluno, quero escolher até 4 obrigatórias e 2 optativas para planejar o semestre. | Apenas no próprio curso e dentro do prazo; sem duplicidade; limites independentes; tentativa adicional não altera a seleção. |
| HU06 | Como aluno, quero cancelar uma matrícula para ajustar minhas escolhas. | Somente a própria matrícula e dentro do prazo; vaga liberada e nova notificação de cobrança registrada. |
| HU07 | Como aluno, quero consultar as vagas para saber onde posso me matricular. | Máximo de 60 por turma; ao atingir 60, a inscrição é bloqueada no backend e na interface; conflitos simultâneos retornam 409. |
| HU08 | Como secretaria, quero encerrar o período para confirmar as turmas viáveis. | Com 3 ou mais inscritos, turma ATIVA; com 0 a 2, CANCELADA; inscrições e cancelamentos fechados; seleção histórica preservada. |
| HU09 | Como professor, quero consultar meus alunos para acompanhar cada turma. | Apenas turmas atribuídas; acesso a turma alheia retorna 403; aluno não acessa listas de colegas. |
| HU10 | Como responsável financeiro, quero receber a seleção do aluno para atualizar a cobrança. | Evento gravado junto da matrícula; falha externa preserva pendência; reenvio com Idempotency-Key; cancelamentos e fechamento atualizam a seleção cobrável. |
| HU11 | Como usuário, quero trocar minha senha para manter meu acesso. | Senha atual validada e nova senha com pelo menos 10 caracteres; secretaria pode redefinir senha de acesso. |

## Tecnologias utilizadas

| Camada | Tecnologia |
|---|---|
| Backend | Java JDK 25, Spring Boot 4.0.9, Maven |
| Web e validação | Spring MVC, Jakarta Bean Validation |
| Persistência | Spring Data MongoDB, driver MongoDB, MongoDB Atlas |
| Segurança | Spring Security, sessão HTTP, BCrypt, CSRF |
| Frontend | React 19.2, Vite 7, CSS responsivo |
| Testes | JUnit 5, Spring Boot Test, cliente HTTP Java, mongo-java-server em escopo test |
| Modelagem | PlantUML, fontes .puml e visualizações .svg |

## Arquitetura

O React acessa a API pelo mesmo domínio usando /api. No desenvolvimento, o Vite encaminha as requisições para a porta 8081. Spring MVC separa controllers, serviços, regras de domínio, repositórios e documentos persistidos.

Semester é o agregado que incorpora ofertas, escolhas e eventos de cobrança. Uma única escrita atualiza vagas, escolhas e notificações; @Version impede que duas operações concorrentes confirmem o mesmo estado antigo. Um conflito gera HTTP 409 para atualização e nova tentativa.

Os perfis ficam no User. courseId identifica o curso do aluno; professorId identifica o responsável pela oferta. A API não retorna hashes, eventos financeiros ou escolhas de outros alunos ao aluno.

![Arquitetura](docs/uml/architecture.svg)

[Diagrama de classes](docs/uml/classes.svg) · [Casos de uso](docs/uml/use-cases.svg) · [Sequência](docs/uml/enrollment-sequence.svg) · [Modelo inicial e evolução](docs/uml/README.md).

## Instalação e execução

### Pré-requisitos

- JDK 25 e Apache Maven 3.9+ no PATH.
- Node.js 22.12+ ou 24 LTS e npm.
- Cluster MongoDB Atlas para persistência da aplicação. A demonstração temporária abaixo funciona sem uma conta Atlas.

### Backend e MongoDB Atlas

No Atlas, crie um cluster, um usuário de banco com permissão readWrite no banco campus e autorize o IP da máquina em Network Access. Copie a URI em Connect > Drivers. Use a senha do usuário de banco; codifique caracteres especiais da senha na URI.

Na pasta backend:

```powershell
cd "lab 3/backend"
Copy-Item .env.example .env
```

Edite .env:

```dotenv
MONGODB_URI=mongodb+srv://USUARIO:SENHA@SEU-CLUSTER.mongodb.net/campus?retryWrites=true&w=majority
BOOTSTRAP_USERNAME=secretaria
BOOTSTRAP_PASSWORD=EscolhaUmaSenhaForte
COOKIE_SECURE=false
BILLING_URL=
BILLING_TOKEN=
```

O arquivo .env é ignorado pelo Git e carregado pelo Spring ao iniciar dentro de backend. Não coloque a URI nem credenciais no frontend. As coleções e o índice único de username são criados automaticamente.

No banco vazio, o sistema cria o primeiro usuário da secretaria com a senha configurada. Depois, a senha deve ser alterada pelo portal; BOOTSTRAP_PASSWORD não sobrescreve contas existentes.

```powershell
mvn spring-boot:run
```

Backend: http://localhost:8081. Verificação simples: http://localhost:8081/api/health.

### Frontend

Em outro terminal, a partir da raiz do repositório:

```powershell
cd "lab 3/frontend"
npm ci
npm run dev
```

Abra [http://localhost:5174](http://localhost:5174) e entre com o usuário inicial da secretaria. Use o mesmo hostname durante a sessão para preservar os cookies.

### Demonstração local sem Atlas

O ponto de entrada DemoApplication fica em src/test e usa MongoDB compatível em memória apenas para demonstração e testes. Ele executa os mesmos serviços, repositórios, segurança e regras da aplicação. Os dados desaparecem ao encerrar; este modo não substitui a persistência Atlas exigida na entrega.

Em backend, com a porta 8081 livre:

```powershell
mvn spring-boot:test-run "-Dspring-boot.run.main-class=br.edu.diaw.campus.DemoApplication"
```

Execute o frontend normalmente. A demonstração publica seis disciplinas e três colegas já inscritos nas primeiras turmas.

| Perfil | Usuário | Senha somente da demonstração |
|---|---|---|
| Secretaria | secretaria | CampusDemo123 |
| Professor | professor | CampusDemo123 |
| Aluno | aluno | CampusDemo123 |

### Build

```powershell
# Dentro de backend
mvn clean verify
# Dentro de frontend
npm run build
```

O JAR executável fica em backend/target/campus-matriculas-1.0.0.jar e o frontend em frontend/dist. O JAR de produção não inclui as dependências de testes nem a demonstração.

## Deploy

Não há publicação externa configurada. Para hospedar, execute o JAR com JDK 25 e as variáveis do Atlas; sirva frontend/dist em um servidor HTTPS que encaminhe /api ao backend. Use COOKIE_SECURE=true em HTTPS. Vite dev/preview servem à execução local, não à hospedagem de produção.

A sessão e o agendador deste protótipo foram projetados para uma instância do backend. A documentação da API registra as adaptações necessárias antes de escalar a aplicação. Configure BILLING_URL e, se exigido pelo receptor, BILLING_TOKEN para ativar a entrega das notificações.

## Estrutura de pastas

```text
lab 3/
  backend/
    pom.xml
    .env.example
    src/main/java/br/edu/diaw/campus/
      config/          Segurança e criação inicial da secretaria
      model/           Documentos e objetos incorporados
      repository/      Repositórios Spring Data
      service/         Regras, operações e tarefas agendadas
      web/             API, entradas e tratamento de erros
    src/main/resources/application.properties
    src/test/java/     Testes e demonstração temporária
  frontend/
    public/logo.svg
    src/api.js
    src/main.jsx
    src/styles.css
    package.json
    package-lock.json
    vite.config.js
  docs/
    uml/               Modelos inicial e final; fontes e SVGs
    screenshots/       Telas capturadas do protótipo
    api.md
    decisoes.md
    apresentacao.md
    validacao.md
  README.md
```

## Demonstração

![Portal do aluno](docs/screenshots/aluno-visao-geral.png)

![Matrícula em disciplinas](docs/screenshots/aluno-matricula.png)

As telas foram capturadas com dados fictícios da demonstração. O [roteiro de apresentação](docs/apresentacao.md) mostra como comparar os modelos com o sistema.

## Testes

Em backend, execute mvn test. Os testes não usam o Atlas: um servidor MongoDB compatível em memória valida o driver, os mapeamentos, a persistência e o controle de versão. O teste integrado sobe a API HTTP real e um receptor financeiro temporário para testar falha e reenvio.

A suíte cobre limites 4+2, capacidade 60, cancelamento liberando vaga, duplicidade, limites do período, mínimo de 3 inscritos, autenticação, CSRF, autorização por perfil, professor responsável, sigilo de senhas, outbox e concorrência otimista.

Em frontend, npm run build valida a compilação. Consulte [a validação realizada](docs/validacao.md) para os fluxos exercitados no navegador e seus limites.

## Documentações utilizadas

- [Template de README da disciplina](https://github.com/joaopauloaramuni/desenvolvimento-e-integracao-de-aplicacoes-web/blob/main/TEMPLATES/template_README.md), adaptado às características deste projeto.
- [Spring Boot](https://docs.spring.io/spring-boot/).
- [Spring Data MongoDB e controle de versão](https://docs.spring.io/spring-data/mongodb/reference/mongodb/template-crud-operations.html).
- [Spring Security e CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).
- [MongoDB Atlas](https://www.mongodb.com/docs/atlas/).
- [React](https://react.dev/) e [Vite](https://vite.dev/).
- [mongo-java-server](https://github.com/bwaldvogel/mongo-java-server), dependência restrita a testes.

## Autores

Projeto acadêmico desenvolvido neste repositório. Os integrantes devem preencher seus nomes e identificações acadêmicas antes da entrega.

## Contribuição

Execute os testes e o build antes de alterar o projeto. Atualize a modelagem UML, as histórias e os critérios afetados junto com o código. Preserve as credenciais fora do versionamento.

## Agradecimentos

Ao professor João Paulo Carneiro Aramuni pelo enunciado do laboratório e pelo template de documentação.

## Licença

Uso acadêmico. Nenhuma licença de distribuição foi definida para este projeto.