# Referência da API

API REST em JSON. Por padrão o backend sobe em `http://localhost:8080` (porta padrão do Spring Boot; não há configuração própria de porta).

## Convenções

- **Formatos de data:**
  - `LocalDate`: `2026-12-10`
  - `LocalDateTime`: `2026-12-10T14:30:00` (sem fuso)
- **Enums** são enviados e recebidos como texto, em maiúsculas (ex.: `CARDIOLOGIA`). Valores inválidos retornam 400.
- **Criação** retorna `201 Created` com o cabeçalho `Location` apontando para o recurso criado.
- **Exclusão** retorna `204 No Content`.
- Não há autenticação nem configuração de CORS no backend (veja [desenvolvimento.md](desenvolvimento.md#limitações-conhecidas)).

## Erros

Todos os erros usam o formato `ProblemDetail` (RFC 9457), por exemplo:

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Já existe um paciente com este CPF.",
  "instance": "/pacientes"
}
```

| Status | Causa | Exceção de origem |
| --- | --- | --- |
| `400 Bad Request` | Campo obrigatório ausente ou inválido, JSON malformado, enum ou data em formato errado, regra de dado violada | `MethodArgumentNotValidException`, `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `IllegalArgumentException` |
| `404 Not Found` | Registro inexistente (inclusive procedimento que não pertence ao cirurgião da URL) | `NoSuchElementException` |
| `409 Conflict` | Duplicidade (CPF, registro, número de quarto), transição de estado inválida, vínculo que impede exclusão, conflito de agenda, quarto sem vagas | `IllegalStateException`, `AtendimentoIndisponivelException`, `QuartoSemVagasException` |
| `422 Unprocessable Entity` | Profissional sem a categoria ou especialidade exigida | `ProfissionalIncompativelException` |

Em erros de validação do corpo, `detail` lista os campos: `campo: mensagem; campo: mensagem`.

---

## Pacientes — `/pacientes`

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/pacientes?busca=` | Lista pacientes. `busca` filtra por trecho do nome ou do CPF (somente dígitos são considerados no CPF). |
| `GET` | `/pacientes/{id}` | Busca por ID. |
| `POST` | `/pacientes` | Cadastra. |
| `PUT` | `/pacientes/{id}` | Atualiza nome e contato. |
| `DELETE` | `/pacientes/{id}` | Exclui, se não houver histórico. |
| `GET` | `/pacientes/{id}/historico` | Consultas, internações, procedimentos e emergências do paciente. |

**Cadastro** (`POST`):

```json
{
  "nome": "Ana Oliveira",
  "cpf": "123.456.789-00",
  "dataNascimento": "1995-03-15",
  "telefone": "(31) 99999-1111",
  "endereco": "Rua das Flores, 123 - Belo Horizonte/MG",
  "email": "ana@email.com"
}
```

Todos os campos são obrigatórios; `dataNascimento` deve ser passada e `email` precisa ser válido.

**Atualização** (`PUT`): `nome`, `telefone`, `endereco`, `email` (todos obrigatórios).

**Resposta:**

```json
{
  "id": 1,
  "nome": "Ana Oliveira",
  "cpf": "12345678900",
  "dataNascimento": "1995-03-15",
  "telefone": "(31) 99999-1111",
  "endereco": "Rua das Flores, 123 - Belo Horizonte/MG",
  "email": "ana@email.com"
}
```

> O CPF é armazenado e devolvido apenas com dígitos.

**Histórico** (`GET /pacientes/{id}/historico`):

```json
{
  "consultas": [ /* ConsultaResposta */ ],
  "internacoes": [ /* InternacaoResposta */ ],
  "procedimentos": [ /* ProcedimentoResposta */ ],
  "emergencias": [ /* EmergenciaResposta */ ]
}
```

---

## Profissionais — `/profissionais`

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/profissionais?tipo=&especialidade=&busca=` | Lista com filtros opcionais. `busca` procura no nome e no registro. |
| `GET` | `/profissionais/especialidades` | Lista as especialidades disponíveis. |
| `GET` | `/profissionais/disponiveis?especialidade=&horario=` | Especialistas da especialidade sem conflito no horário. Ambos os parâmetros são obrigatórios; `horario` em `LocalDateTime`. |
| `GET` | `/profissionais/{id}` | Busca por ID. |
| `POST` | `/profissionais` | Cadastra. |
| `PUT` | `/profissionais/{id}` | Atualiza nome e contato. |
| `DELETE` | `/profissionais/{id}` | Exclui, se não houver histórico. |

**Cadastro** (`POST`): o campo `tipo` define quais campos extras são exigidos.

```json
{
  "tipo": "ESPECIALISTA",
  "nome": "Dra. Helena Prado",
  "registroProfissional": "CRM-MG 12345",
  "telefone": "(31) 98888-2222",
  "email": "helena@hospital.com",
  "especialidade": "CARDIOLOGIA"
}
```

| `tipo` | Campo extra |
| --- | --- |
| `CLINICO_GERAL` | nenhum |
| `ESPECIALISTA` | `especialidade` |
| `CIRURGIAO` | `areaCirurgica` |

**Atualização** (`PUT`): `nome`, `telefone`, `email`.

**Resposta:**

```json
{
  "id": 3,
  "tipo": "ESPECIALISTA",
  "nome": "Dra. Helena Prado",
  "registroProfissional": "CRM-MG 12345",
  "telefone": "(31) 98888-2222",
  "email": "helena@hospital.com",
  "especialidade": "CARDIOLOGIA",
  "areaCirurgica": null
}
```

### Procedimentos cirúrgicos — `/profissionais/{id}/procedimentos`

O `{id}` é sempre o de um **cirurgião**.

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/profissionais/{id}/procedimentos` | Lista os procedimentos do cirurgião. |
| `POST` | `/profissionais/{id}/procedimentos` | Agenda um procedimento. |
| `GET` | `/profissionais/{id}/procedimentos/{procedimentoId}` | Busca um procedimento. |
| `PATCH` | `.../{procedimentoId}/iniciar?inicio=` | Inicia. `inicio` (`LocalDateTime`) é opcional; o padrão é o momento atual. |
| `PATCH` | `.../{procedimentoId}/concluir?fim=` | Conclui. `fim` é opcional; o padrão é o momento atual. |
| `PATCH` | `.../{procedimentoId}/cancelar` | Cancela (somente se `AGENDADO`). |
| `PUT` | `.../{procedimentoId}/observacoes-pre` | Registra observações pré-operatórias. |
| `PUT` | `.../{procedimentoId}/observacoes-pos` | Registra observações pós-operatórias. |

**Agendamento** (`POST`):

```json
{
  "pacienteId": 1,
  "descricao": "Apendicectomia",
  "tipoCirurgia": "Videolaparoscopia",
  "dataHoraPrevista": "2026-12-15T08:00:00",
  "observacoesPre": "Jejum de 8 horas"
}
```

`observacoesPre` é opcional. **Observações** (`PUT`): `{ "observacoes": "texto" }`.

**Resposta:**

```json
{
  "id": 7,
  "pacienteId": 1,
  "pacienteNome": "Ana Oliveira",
  "cirurgiaoId": 5,
  "cirurgiaoNome": "Dr. Paulo Mendes",
  "descricao": "Apendicectomia",
  "tipoCirurgia": "Videolaparoscopia",
  "dataHoraPrevista": "2026-12-15T08:00:00",
  "inicioEfetivo": null,
  "fimEfetivo": null,
  "observacoesPre": "Jejum de 8 horas",
  "observacoesPos": null,
  "situacao": "AGENDADO"
}
```

---

## Consultas — `/consultas`

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/consultas?situacao=&pacienteId=&profissionalId=&data=` | Lista com filtros opcionais. `data` em `LocalDate`. |
| `GET` | `/consultas/{id}` | Busca por ID. |
| `POST` | `/consultas/rotina` | Agenda consulta de rotina (clínico geral). |
| `POST` | `/consultas/especializada` | Agenda consulta especializada (especialista da área). |
| `POST` | `/consultas/encaminhamentos` | Clínico geral encaminha paciente a um especialista. |
| `PATCH` | `/consultas/{id}/reagendar` | Define nova data e hora. |
| `PATCH` | `/consultas/{id}/situacao` | Altera a situação (exceto para `AGENDADA`). |
| `PUT` | `/consultas/{id}/observacoes` | Registra observações. |

**Rotina** (`POST /consultas/rotina`):

```json
{
  "pacienteId": 1,
  "medicoId": 2,
  "dataHora": "2026-12-10T14:30:00",
  "motivo": "Avaliação inicial"
}
```

**Especializada** (`POST /consultas/especializada`): os mesmos campos mais `"especialidade": "CARDIOLOGIA"`.

**Encaminhamento** (`POST /consultas/encaminhamentos`):

```json
{
  "clinicoId": 2,
  "pacienteId": 1,
  "especialistaId": 3,
  "dataHora": "2026-12-12T09:00:00",
  "motivo": "Avaliação cardiológica"
}
```

**Reagendamento:** `{ "dataHora": "2026-12-11T10:00:00" }`
**Situação:** `{ "situacao": "EM_ATENDIMENTO" }` (valores aceitos: `CONFIRMADA`, `EM_ATENDIMENTO`, `CONCLUIDA`, `CANCELADA`, `NAO_COMPARECEU`)
**Observações:** `{ "observacoes": "Retorno em 30 dias" }`

**Resposta:**

```json
{
  "id": 10,
  "tipo": "ROTINA",
  "pacienteId": 1,
  "pacienteNome": "Ana Oliveira",
  "medicoId": 2,
  "medicoNome": "Dr. Bruno Lima",
  "dataHora": "2026-12-10T14:30:00",
  "motivo": "Avaliação inicial",
  "observacoes": null,
  "situacao": "AGENDADA",
  "especialidade": null
}
```

`tipo` vale `ROTINA` ou `ESPECIALIZADA`; `especialidade` só vem preenchida nas especializadas.

### Emergências — `/consultas/emergencias`

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/consultas/emergencias?aguardando=` | Lista emergências. Com `aguardando=true`, devolve a fila ordenada por prioridade. |
| `GET` | `/consultas/emergencias/{id}` | Busca por ID. |
| `POST` | `/consultas/emergencias` | Registra uma emergência. |
| `PATCH` | `/consultas/emergencias/{id}/iniciar` | Inicia o atendimento. |
| `PATCH` | `/consultas/emergencias/{id}/concluir` | Conclui o atendimento. |

**Registro:**

```json
{ "pacienteId": 1, "responsavelId": 2, "prioridade": "CRITICA" }
```

**Resposta:**

```json
{
  "id": 4,
  "pacienteId": 1,
  "pacienteNome": "Ana Oliveira",
  "responsavelId": 2,
  "responsavelNome": "Dr. Bruno Lima",
  "prioridade": "CRITICA",
  "situacao": "AGUARDANDO_AVALIACAO"
}
```

---

## Internações — `/internacoes`

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/internacoes?ativas=&pacienteId=&quartoId=` | Lista com filtros opcionais. `ativas=true` devolve só as sem alta. |
| `GET` | `/internacoes/{id}` | Busca por ID. |
| `POST` | `/internacoes` | Interna um paciente. |
| `PATCH` | `/internacoes/{id}/alta?dataAlta=` | Dá alta. `dataAlta` (`LocalDate`) é opcional; o padrão é hoje. |
| `PUT` | `/internacoes/{id}/observacoes` | Registra observações. |

**Internação** (`POST`):

```json
{
  "pacienteId": 1,
  "responsavelId": 2,
  "quartoId": 4,
  "dataEntrada": "2026-12-10",
  "previsaoAlta": "2026-12-14",
  "observacoes": "Observação clínica"
}
```

`dataEntrada` (padrão: hoje), `previsaoAlta` e `observacoes` são opcionais.

**Resposta:**

```json
{
  "id": 6,
  "pacienteId": 1,
  "pacienteNome": "Ana Oliveira",
  "responsavelId": 2,
  "responsavelNome": "Dr. Bruno Lima",
  "quartoId": 4,
  "quartoNumero": "101",
  "dataEntrada": "2026-12-10",
  "previsaoAlta": "2026-12-14",
  "dataAlta": null,
  "observacoes": "Observação clínica",
  "ativa": true
}
```

---

## Quartos — `/quartos`

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/quartos?situacao=&somenteComVaga=` | Lista com filtros opcionais. `somenteComVaga=true` devolve só quartos com vaga. |
| `GET` | `/quartos/{id}` | Busca por ID. |
| `POST` | `/quartos` | Cadastra. |
| `PATCH` | `/quartos/{id}/manutencao/iniciar` | Coloca em manutenção (quarto vazio). |
| `PATCH` | `/quartos/{id}/manutencao/finalizar` | Encerra a manutenção. |
| `GET` | `/quartos/{id}/internacoes` | Internações **ativas** do quarto. |
| `DELETE` | `/quartos/{id}` | Exclui, se não houver histórico de internações. |

**Cadastro:**

```json
{ "numero": "101", "andar": 1, "capacidadeMaxima": 2 }
```

`andar` deve ser maior ou igual a 0 e `capacidadeMaxima` maior que 0.

**Resposta:**

```json
{
  "id": 4,
  "numero": "101",
  "andar": 1,
  "capacidadeMaxima": 2,
  "quantidadeAtual": 0,
  "situacao": "DISPONIVEL",
  "possuiVaga": true
}
```

---

## Exemplo de uso

```bash
# 1. cadastrar um clínico geral
curl -X POST http://localhost:8080/profissionais \
  -H "Content-Type: application/json" \
  -d '{"tipo":"CLINICO_GERAL","nome":"Dr. Bruno Lima","registroProfissional":"CRM-MG 1","telefone":"31988888888","email":"bruno@hospital.com"}'

# 2. cadastrar um paciente
curl -X POST http://localhost:8080/pacientes \
  -H "Content-Type: application/json" \
  -d '{"nome":"Ana Oliveira","cpf":"12345678900","dataNascimento":"1995-03-15","telefone":"31999991111","endereco":"Rua A, 1","email":"ana@email.com"}'

# 3. agendar a consulta (use os IDs devolvidos acima)
curl -X POST http://localhost:8080/consultas/rotina \
  -H "Content-Type: application/json" \
  -d '{"pacienteId":1,"medicoId":1,"dataHora":"2026-12-10T14:30:00","motivo":"Avaliação inicial"}'

# 4. iniciar, registrar observações e concluir
curl -X PATCH http://localhost:8080/consultas/1/situacao -H "Content-Type: application/json" -d '{"situacao":"EM_ATENDIMENTO"}'
curl -X PUT   http://localhost:8080/consultas/1/observacoes -H "Content-Type: application/json" -d '{"observacoes":"Retorno em 30 dias"}'
curl -X PATCH http://localhost:8080/consultas/1/situacao -H "Content-Type: application/json" -d '{"situacao":"CONCLUIDA"}'
```
