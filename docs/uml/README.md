# Modelagem UML

Os arquivos PlantUML são editáveis; os SVGs permitem visualizar os diagramas diretamente no repositório.

- [Casos de uso](use-cases.svg) · [fonte](use-cases.puml).
- [Classes implementadas, v2](classes.svg) · [fonte](classes.puml).
- [Arquitetura e pacotes](architecture.svg) · [fonte](architecture.puml).
- [Sequência de matrícula e cobrança](enrollment-sequence.svg) · [fonte](enrollment-sequence.puml).
- [Proposta de classes, v1](v1/classes.svg) · [fonte](v1/classes.puml).
- [Stubs da proposta inicial](v1/ProjetoEstrutural.java.txt).

## Evolução da proposta para a implementação

| Proposta v1 | Implementação v2 | Motivo |
|---|---|---|
| Matrícula como entidade isolada | Selection incorporada em Semester | Vagas e cotas atualizadas na mesma escrita atômica |
| Notificação direta de cobrança | BillingEvent persistido com a matrícula | Uma indisponibilidade externa não perde a notificação |
| Semestre e ofertas separados conceitualmente | Ofertas, escolhas e eventos no agregado versionado | Conflitos concorrentes detectados por @Version |
| Usuários de tipos diferentes | User com Role e courseId para aluno | Login único, autorização por perfil e vínculo do aluno |
| Disciplina usada diretamente | Offering guarda nome, créditos e professor no semestre | Preservar o currículo histórico após editar o catálogo |
| Operações dentro das entidades | EnrollmentRules e CampusService | Regras testáveis e separação entre domínio e persistência |

A v1 registra uma proposta conceitual desta entrega; não representa um histórico de feedback de aulas. Não houve feedback docente fornecido. A v2 descreve o código final e deve ser atualizada junto de alterações futuras.

Para renderizar, instale PlantUML e execute na pasta lab 3:

```powershell
java -jar plantuml.jar -charset UTF-8 -tsvg docs/uml/*.puml docs/uml/v1/*.puml
```