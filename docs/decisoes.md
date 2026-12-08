# Decisões de projeto e rastreabilidade

## Interpretação das regras

1. Os limites 4 obrigatórias e 2 optativas são máximos, não mínimos. O aluno pode compor sua seleção gradualmente.
2. As alternativas são inscrições efetivas: ocupam vagas, contam para o quórum e são incluídas na notificação de cobrança. O enunciado não define lista de espera nem promoção automática de alternativas.
3. O mínimo de 3 é avaliado somente ao encerrar. Até lá, a oferta fica PREVISTA. Ao atingir 60, novas inscrições são recusadas; um cancelamento durante o período reabre a vaga.
4. O intervalo permite matrícula em opensAt e a bloqueia em closesAt: [início, fim). A API usa Instant e a interface usa o fuso local.
5. O agendador encerra períodos vencidos a cada 30 segundos. Mesmo antes do ciclo, a regra de horário bloqueia alterações. A secretaria também pode encerrar antecipadamente com confirmação na interface.
6. O currículo é específico de um curso e semestre. Alunos só se matriculam em seu curso. Cada currículo contém no máximo 100 ofertas, sem repetição da disciplina.
7. A edição do catálogo não reescreve ofertas já publicadas. Nome, créditos e professor ficam registrados no semestre como snapshot.
8. Uma escolha em turma cancelada é preservada no histórico, mas excluída do snapshot final de cobrança. Não há remanejamento automático definido no enunciado.
9. O financeiro recebe a seleção completa atualizada, incluindo lista vazia em caso de cancelamento total. O projeto não inventa preços, boletos ou regras de cálculo.
10. A secretaria cria todos os acessos; não há autoinscrição pública nem possibilidade de escolher o próprio perfil.

## Persistência e concorrência

As coleções são users, courses, disciplines e semesters. Semester incorpora ofertas, escolhas e eventos; Spring Data grava o conjunto em uma operação atômica. @Version impede lost updates: gravações baseadas em versão antiga falham com 409. O cliente atualiza e repete a operação, sujeita novamente a todas as regras. Não se exige uma transação multidocumento para matricular.

A coleção users tem índice único em username. O hash é omitido da serialização. As entidades de catálogo com referências não podem ser excluídas; o curso de aluno com histórico não pode ser alterado.

Este desenho atende a um protótipo acadêmico. Antes de uso institucional, é necessário separar agregados de grande volume, limitar/reter eventos, implementar paginação, auditoria detalhada, rate limiting de login, bloqueio de contas e política de recuperação de senha. Dados de alunos devem ser tratados conforme as políticas reais da universidade.

## Cobrança e falhas

O evento é persistido na mesma escrita da matrícula. A entrega ocorre em segundo plano, com timeout e tentativa posterior. Idempotency-Key permite deduplicação no receptor; sequence permite rejeitar snapshots antigos. Um problema no receptor não desfaz a matrícula e aparece como pendência na secretaria.

## Requisito para código e modelo

| Requisito | Código | Modelagem / validação |
|---|---|---|
| Cursos com créditos e disciplinas | Course, Discipline, CampusService | classes.puml, testes HTTP de cadastro |
| Secretaria gera currículo | Semester, Offering, createSemester | casos de uso e arquitetura |
| Até 4 obrigatórias e 2 optativas | EnrollmentRules.enroll | EnrollmentRulesTest |
| Matrícula e cancelamento durante o período | requireWindow, cancel | testes das fronteiras temporais |
| Mínimo 3 e máximo 60 | close, count, enroll | testes de quórum e capacidade |
| Notificação financeira | BillingEvent, BackgroundJobs.dispatch | sequência; receptor de teste falha e reenvio |
| Professor consulta alunos de suas turmas | CampusService.roster | teste de professor responsável e alheio |
| Senha para todos | SecurityConfig, Bootstrap | login real, CSRF e logout no teste HTTP |
| MongoDB Atlas | configuração spring.mongodb.uri e repositories | teste compatível em memória; Atlas requer URI do usuário |
| Modelos alinhados ao código | UML v2, evolução da v1 | docs/uml/README.md |

## Limites da entrega acadêmica

O código e os modelos estão na pasta lab 3. Publicação no GitHub, envio da URL no Canvas, dados de identificação dos integrantes e feedback das aulas não foram fornecidos e devem ser concluídos pelos responsáveis pela entrega.