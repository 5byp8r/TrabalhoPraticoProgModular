# Regras de negócio

Este documento descreve as regras implementadas no backend, separadas entre as que ficam no **domínio** (entidades) e as aplicadas pelos **services** (que dependem de outros cadastros ou do banco).

## Pacientes

- Nome, telefone, endereço e e-mail são obrigatórios.
- O CPF é normalizado (remove `.`, `-` e espaços), deve ter **11 dígitos** e é **único**. Apenas o formato é validado; os dígitos verificadores não são calculados.
- A data de nascimento deve ser informada e não pode ser futura.
- Só nome, telefone, endereço e e-mail podem ser alterados. CPF e data de nascimento são imutáveis após o cadastro.
- Um paciente com **qualquer** consulta, internação, procedimento ou emergência registrada não pode ser excluído.

## Profissionais de saúde

- Nome, registro profissional, telefone e e-mail são obrigatórios.
- O registro profissional é **único**, sem diferenciar maiúsculas de minúsculas.
- Há três categorias, cada uma com um dado próprio:

| Categoria | Dado adicional | Obrigatório |
| --- | --- | --- |
| Clínico geral | nenhum | n/a |
| Especialista | `especialidade` | sim |
| Cirurgião | `areaCirurgica` | sim (texto não vazio) |

- Só nome, telefone e e-mail podem ser alterados.
- Um profissional com qualquer atendimento ou internação vinculado não pode ser excluído.

## Consultas

### Tipos e profissional exigido

| Tipo | Quem atende | Validação |
| --- | --- | --- |
| Rotina | Clínico geral | `ProfissionalIncompativelException` (422) se o médico não for clínico geral |
| Especializada | Especialista **da mesma especialidade** da consulta | `ProfissionalIncompativelException` (422) se o médico não for especialista ou tiver outra especialidade |

- **Encaminhamento:** um clínico geral encaminha o paciente a um especialista. O sistema cria uma consulta especializada usando a especialidade do destino. O emissor precisa ser clínico geral e o destino, especialista.
- Todo agendamento exige paciente, médico, data/horário e motivo não vazio.

### Situações

```mermaid
stateDiagram-v2
    [*] --> AGENDADA
    AGENDADA --> CONFIRMADA: confirmar
    AGENDADA --> EM_ATENDIMENTO: iniciar
    CONFIRMADA --> EM_ATENDIMENTO: iniciar
    AGENDADA --> CANCELADA: cancelar
    CONFIRMADA --> CANCELADA: cancelar
    AGENDADA --> NAO_COMPARECEU: registrar ausência
    CONFIRMADA --> NAO_COMPARECEU: registrar ausência
    EM_ATENDIMENTO --> CONCLUIDA: concluir
    CANCELADA --> AGENDADA: reagendar
    NAO_COMPARECEU --> AGENDADA: reagendar
    AGENDADA --> AGENDADA: reagendar
    CONFIRMADA --> AGENDADA: reagendar
```

| Situação atual | Operações permitidas |
| --- | --- |
| `AGENDADA` | confirmar, iniciar, cancelar, registrar não comparecimento, reagendar |
| `CONFIRMADA` | iniciar, cancelar, registrar não comparecimento, reagendar |
| `EM_ATENDIMENTO` | registrar observações, concluir |
| `CONCLUIDA` | registrar observações |
| `CANCELADA` / `NAO_COMPARECEU` | reagendar (novo agendamento explícito) |

- A confirmação é opcional: uma consulta `AGENDADA` pode ser iniciada diretamente.
- Pelo endpoint de situação **não** é possível voltar para `AGENDADA`; para isso use o reagendamento, que informa a nova data.
- **Reagendar** limpa as observações e volta a consulta para `AGENDADA`. Não é permitido para consultas `EM_ATENDIMENTO` ou `CONCLUIDA`.
- **Observações** só podem ser registradas com a consulta `EM_ATENDIMENTO` ou `CONCLUIDA`.

### Conflitos de agenda

Ao **agendar** e **reagendar** uma consulta, o sistema verifica (no mesmo dia e horário **exatos**):

1. O **médico** não pode ter outra consulta ativa nem cirurgia não cancelada no horário.
2. O **paciente** não pode ter outra consulta ativa nem cirurgia não cancelada no horário.

Consultas `CANCELADA` e `NAO_COMPARECEU` não contam como conflito, ou seja, liberam o horário. No reagendamento a própria consulta é ignorada na verificação. Violações resultam em `AtendimentoIndisponivelException` (409).

Ao **iniciar** uma consulta, a verificação de horário é refeita apenas para o médico, e ele ainda não pode estar com consulta, cirurgia ou emergência `EM_ATENDIMENTO`.

## Atendimentos de emergência

- Exigem paciente, responsável e prioridade (`BAIXA`, `MODERADA`, `ALTA`, `CRITICA`).
- O registro **não** reserva horário nem verifica agenda, pois o modelo não tem data/hora para emergências.

```mermaid
stateDiagram-v2
    [*] --> AGUARDANDO_AVALIACAO
    AGUARDANDO_AVALIACAO --> EM_ATENDIMENTO: iniciar
    EM_ATENDIMENTO --> CONCLUIDO: concluir
```

- `iniciar` só aceita emergências aguardando avaliação e exige que o responsável não tenha outro atendimento em andamento.
- `concluir` só aceita emergências em atendimento.
- A **fila** (`aguardando=true`) ordena da prioridade mais alta para a mais baixa; empates seguem a ordem de registro (menor ID primeiro). A fila é apenas uma consulta ordenada: o sistema não impõe qual emergência deve ser atendida.

## Procedimentos cirúrgicos

- Só um **cirurgião** pode ser o responsável; outro tipo de profissional gera `ProfissionalIncompativelException` (422).
- Exigem descrição, tipo de cirurgia e data/hora prevista.
- No agendamento valem os mesmos conflitos de agenda das consultas (cirurgião e paciente).

```mermaid
stateDiagram-v2
    [*] --> AGENDADO
    AGENDADO --> EM_ANDAMENTO: iniciar
    AGENDADO --> CANCELADO: cancelar
    EM_ANDAMENTO --> CONCLUIDO: concluir
```

- `iniciar` registra o início efetivo e exige que o cirurgião não tenha outro atendimento em andamento nem conflito no horário informado.
- `concluir` registra o fim efetivo, que não pode ser anterior ao início.
- `cancelar` só vale para procedimentos `AGENDADO`.
- **Observações pré-operatórias** só podem ser registradas com o procedimento `AGENDADO`; as **pós-operatórias**, apenas depois de `CONCLUIDO`.
- Os horários são gravados com fuso (`OffsetDateTime`), usando o fuso padrão do servidor, e devolvidos à API como data/hora local.

## Quartos

- O número é obrigatório e **único** (sem diferenciar maiúsculas de minúsculas); a capacidade deve ser maior que zero.
- A quantidade atual de ocupantes **não é editável**: aumenta ao internar e diminui ao dar alta.

```mermaid
stateDiagram-v2
    [*] --> DISPONIVEL
    DISPONIVEL --> OCUPADO: última vaga preenchida
    OCUPADO --> DISPONIVEL: alta libera vaga
    DISPONIVEL --> MANUTENCAO: manutenção (quarto vazio)
    MANUTENCAO --> DISPONIVEL: finalizar manutenção
```

- `DISPONIVEL` significa que ainda há vagas; `OCUPADO`, lotação máxima.
- **Manutenção** só pode ser iniciada em quarto sem pacientes e bloqueia novas internações. Ao finalizar, a situação é recalculada pela ocupação.
- Um quarto com histórico de internações não pode ser excluído.
- O modelo não define tipos de quarto; apenas número, andar, capacidade e situação.

## Internações

- Exigem paciente, responsável, quarto e data de entrada (a API assume a data de hoje se não for informada).
- A previsão de alta é opcional e não pode ser anterior à entrada.
- Um paciente só pode ter **uma internação ativa** por vez (`dataAlta` vazia significa internação ativa).
- Ao internar, o quarto precisa ter vaga e não estar em manutenção; senão `QuartoSemVagasException` (409).
- **Alta:** a data não pode ser anterior à entrada, não pode se repetir, e libera exatamente uma vaga do quarto. A API assume hoje se a data não for informada.
- Observações podem ser registradas a qualquer momento (texto não vazio).

## Histórico médico

A consulta de histórico de um paciente retorna, em listas separadas, todas as consultas, internações, procedimentos e emergências, **incluindo** os cancelados e ausências, para conservar o registro completo.
