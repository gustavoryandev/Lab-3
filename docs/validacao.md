# Validação realizada

Data: 19/11/2026.

## Verificações automatizadas

| Verificação | Resultado |
|---|---|
| mvn verify com JDK 25 | Sucesso; JAR executável gerado |
| EnrollmentRulesTest | 6 testes; 0 falhas; 0 erros |
| CampusIntegrationTest | 1 fluxo integrado; 0 falhas; 0 erros |
| npm run build | Sucesso com React 19.2 e Vite 7.3.7 |
| PlantUML | Cinco diagramas renderizados em SVG sem erros |

O teste de domínio cobre 4 obrigatórias e 2 optativas, 60 vagas, liberação de vaga por cancelamento, duplicidade, tentativa de cancelar matrícula alheia, fronteiras do período, quórum de 3, histórico e snapshot financeiro.

O teste integrado inicia a aplicação HTTP com segurança real e um servidor MongoDB compatível temporário em memória. Exercita login válido e inválido, CSRF obrigatório, autorização por perfil, usuário único, criação de curso/disciplina/usuário/currículo, matrícula, cancelamento, consulta de alunos, professor alheio bloqueado, sigilo dos dados, concorrência otimista, receptor financeiro HTTP 503 seguido de sucesso, fechamento manual, troca de senha, logout e fechamento agendado.

## Verificação em navegador

Chrome em modo headless com Playwright, integrado ao mesmo backend e MongoDB temporário da demonstração:

- Login dos três perfis.
- Matrícula, cancelamento e nova matrícula pela interface do aluno.
- Lista de alunos no professor, incluindo aluno que acabou de se matricular.
- Cadastro de curso, disciplina e aluno pela secretaria.
- Publicação de currículo com período e professor.
- Fechamento do período e verificação de turma CANCELADA por quórum.
- Matrícula em viewport móvel de 390 x 844 sem rolagem horizontal da página.
- Logout em viewport móvel.
- Nenhum erro JavaScript observado nos fluxos verificados.

Os seletores dos campos select foram ajustados no script de verificação para usar o papel acessível combobox. O teste revelou a necessidade de tornar o logout acessível no menu móvel, que foi corrigida e validada.

As capturas em screenshots registram as telas de login, visão geral do aluno, matrícula, visualização móvel, professor e secretaria.

## Limites das verificações

- Não foi usado um cluster Atlas real: faltam URI e credenciais do usuário. A configuração de produção aponta para MONGODB_URI; o banco de teste não substitui a verificação final do ambiente Atlas.
- O teste financeiro usa um receptor HTTP temporário controlado, não um provedor financeiro real.
- Não houve deploy, envio ao Canvas, publicação GitHub ou feedback docente.
- Não se realizou teste de carga institucional, homologação de acessibilidade completa ou auditoria de segurança de produção.