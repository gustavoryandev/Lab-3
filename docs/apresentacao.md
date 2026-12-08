# Roteiro de apresentação

1. Abra o README e explique o problema, os perfis e as histórias HU01 a HU11.
2. Mostre os diagramas de casos de uso e classes. Compare a proposta v1 com a implementação v2 e explique o agregado Semester, as ofertas históricas e a outbox.
3. Entre como secretaria. No ambiente Atlas vazio, cadastre um curso, seis disciplinas, um professor e três alunos. No modo de demonstração, esses registros já existem.
4. Publique um currículo com período aberto e atribua o professor às disciplinas.
5. Entre como aluno. Faça até quatro escolhas obrigatórias e duas optativas. Observe os indicadores e tente exceder o limite. Cancele uma opção e confira a vaga liberada.
6. Use os três alunos para inscrever 3 na mesma disciplina e apenas 1 ou 2 em outra. No modo demo, as três primeiras ofertas já têm três colegas inscritos.
7. Entre como professor e abra “Ver alunos”. Mostre que só suas turmas estão disponíveis.
8. Entre como secretaria e consulte Cobranças. Sem BILLING_URL, os eventos estão pendentes. Explique o contrato e a demonstração automatizada de falha e reenvio em CampusIntegrationTest.
9. Encerre o período. Compare uma turma com 3 ou mais inscritos (ATIVA) e outra com menos de 3 (CANCELADA). Confira o evento FECHAMENTO, que não cobra turmas canceladas.
10. Entre novamente como aluno. Mostre que as alterações estão bloqueadas após o encerramento.
11. Execute mvn test e npm run build e mostre os resultados.
12. Apresente as decisões de projeto, os limites da integração e a configuração Atlas real.

Antes de entregar: preencher integrantes no README, executar no cluster Atlas do grupo, revisar o feedback docente, publicar as alterações no GitHub e enviar a URL no Canvas. O modo em memória é um apoio à demonstração; a entrega deve utilizar Atlas.