# API HTTP

Base local: http://localhost:8081/api. O Vite encaminha /api da porta 5174 ao backend. Respostas de erro: {"message":"explicação"}. IDs são strings geradas pelo MongoDB ou UUIDs; não são sequenciais.

## Autenticação por sessão

1. GET /auth/csrf retorna token e headerName e cria a sessão.
2. POST /auth/login com Content-Type: application/x-www-form-urlencoded, campos username e password e o cabeçalho retornado no passo 1. Sucesso 204; credenciais incorretas 401.
3. Preserve o cookie JSESSIONID (HttpOnly). Após login/logout obtenha um novo token CSRF.
4. Para toda mutação, envie um token recente obtido em GET /auth/csrf no cabeçalho headerName. O frontend faz isso automaticamente.
5. GET /auth/me retorna id, username, name, role e courseId, sem hash de senha.
6. POST /auth/logout encerra a sessão; PUT /auth/password altera a senha com currentPassword e newPassword (10 a 72 caracteres).

Não há cadastro público. A secretaria cria os acessos. Todos os endpoints abaixo exigem sessão, exceto GET /health e GET /auth/csrf.

| Método | Rota | Perfil | Corpo / comportamento |
|---|---|---|---|
| GET | /courses | Todos | Lista cursos |
| GET | /disciplines | Todos | Lista catálogo de disciplinas |
| GET | /semesters | Todos | Aluno: currículos do curso e próprias escolhas. Professor: ofertas atribuídas. Não expõe escolhas alheias ou eventos |
| GET | /semesters/{id}/offerings/{oferta}/students | Professor responsável ou secretaria | Lista alunos da turma |
| POST | /semesters/{id}/enrollments | Aluno | offeringId, choice: OBRIGATORIA ou OPTATIVA |
| DELETE | /semesters/{id}/enrollments/{oferta} | Aluno | Cancela somente a própria escolha dentro do período |
| GET | /admin/users | Secretaria | Lista pessoas, sem hashes |
| POST | /admin/users | Secretaria | username, name, password, role, courseId (aluno) |
| PUT | /admin/users/{id} | Secretaria | name, courseId, password opcional; perfil e usuário são estáveis |
| POST / PUT | /admin/courses[/{id}] | Secretaria | name, credits |
| DELETE | /admin/courses/{id} | Secretaria | Exige ausência de vínculos |
| POST / PUT | /admin/disciplines[/{id}] | Secretaria | name, credits, courseId |
| DELETE | /admin/disciplines/{id} | Secretaria | Exige ausência de ofertas históricas |
| POST | /admin/semesters | Secretaria | name, courseId, opensAt, closesAt, offerings: [{disciplineId, professorId}] |
| POST | /admin/semesters/{id}/close | Secretaria | Fechamento definitivo, inclusive antecipado |
| GET | /admin/billing | Secretaria | Eventos, situação, tentativas e último erro |

Datas da API usam ISO 8601 com fuso, por exemplo 2027-02-01T12:00:00Z. A interface converte o horário local para UTC. Não é possível criar um período cujo término esteja no passado.

Principais retornos: 400 para regra de negócio ou entrada inválida; 401 para sessão ausente; 403 para perfil, CSRF ou turma sem permissão; 404 para registro inexistente; 409 para usuário duplicado ou conflito de versão; 500 para falha interna.

## Contrato de integração de cobrança

O protótipo implementa o produtor de notificações. O sistema financeiro é externo. Sem BILLING_URL as notificações continuam visíveis como PENDENTE; não se simula uma entrega bem-sucedida.

Com BILLING_URL, BackgroundJobs envia POST JSON a cada ciclo de 30 segundos, com timeout de conexão de 5 segundos e requisição de 10 segundos. BILLING_TOKEN opcional vira Authorization: Bearer. Utilize HTTPS em produção.

```json
{
  "id": "uuid-do-evento",
  "sequence": 1,
  "studentId": "id-do-aluno",
  "semesterId": "id-do-semestre",
  "reason": "MATRICULA",
  "createdAt": "2027-02-01T12:00:00Z",
  "items": [
    {"offeringId":"id-da-oferta","name":"Desenvolvimento Web","credits":4,"choice":"OBRIGATORIA"}
  ],
  "status": "PENDENTE",
  "attempts": 1,
  "lastError": null
}
```

- Idempotency-Key contém o id estável do evento. O receptor deve deduplicar esse identificador.
- items representa o estado completo cobrável daquele aluno no semestre, substituindo o anterior; não é um acréscimo. Uma lista vazia estorna a seleção inteira.
- reason pode ser MATRICULA, CANCELAMENTO ou FECHAMENTO. As turmas canceladas por quórum não entram no snapshot final.
- O consumidor deve aplicar apenas sequências maiores por par (semesterId, studentId). Isso protege contra repetição e atraso.
- HTTP 2xx confirma entrega. Em outros casos, o evento permanece pendente e é reenviado. Uma falha bloqueia os eventos seguintes do mesmo aluno naquele ciclo.
- A escrita da escolha e do evento é atômica no documento Semester. Se ocorrer conflito ao salvar a confirmação da entrega, o envio poderá repetir; daí a exigência de idempotência.
- Valores monetários e emissão de boletos são responsabilidade do sistema financeiro, pois o enunciado não define preços.

O protótipo destina-se a uma instância da aplicação. Antes de escalar, implementar claim/lease de eventos, paginação, retenção do histórico e uma outbox própria com transações MongoDB. O agregado acadêmico deve permanecer abaixo do limite de 16 MB por documento.