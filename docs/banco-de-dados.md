# Banco de dados

O sistema usa **PostgreSQL** hospedado no **Supabase**, acessado pelo Spring Data JPA (Hibernate), no schema `public`.

> **Importante:** o Hibernate está configurado com `spring.jpa.hibernate.ddl-auto=validate`. Ele **não cria nem altera tabelas**: ao subir, apenas confere se o schema existente corresponde às entidades e falha se algo estiver diferente. As tabelas precisam ser criadas antes, com o script da seção [Script de criação](#script-de-criação).

## Configuração da conexão

A conexão é definida em `application.properties` por variáveis de ambiente, que podem vir do sistema ou de um arquivo `.env` na pasta onde o backend é executado (`codigo/backend`):

| Variável | Descrição |
| --- | --- |
| `SUPABASE_DB_URL` | URL JDBC, por exemplo `jdbc:postgresql://db.<projeto>.supabase.co:5432/postgres` |
| `SUPABASE_DB_USER` | Usuário (normalmente `postgres`) |
| `SUPABASE_DB_PASSWORD` | Senha. **Nunca deve ser versionada**; o `.gitignore` do backend já ignora `.env*`. |

Demais propriedades: `spring.jpa.open-in-view=false` e `spring.jpa.properties.hibernate.default_schema=public`.

## Mapeamento entidade ↔ tabela

As hierarquias usam herança `JOINED`: cada classe tem sua tabela, e as tabelas filhas compartilham a chave primária com a tabela pai.

### Profissionais

```mermaid
erDiagram
    profissional_saude ||--o| medico_clinico_geral : "JOINED"
    profissional_saude ||--o| medico_especialista : "JOINED"
    profissional_saude ||--o| cirurgiao : "JOINED"
```

| Tabela | Entidade | Colunas mapeadas |
| --- | --- | --- |
| `profissional_saude` | `ProfissionalSaude` | `id`, `tipo` (texto, obrigatório), `especialidade` (texto), `nome`, `registro_profissional`, `telefone`, `email` |
| `medico_clinico_geral` | `MedicoClinicoGeral` | apenas a chave herdada |
| `medico_especialista` | `MedicoEspecialista` | apenas a chave herdada (a especialidade fica em `profissional_saude`) |
| `cirurgiao` | `Cirurgiao` | `area_cirurgica` |

### Atendimentos

```mermaid
erDiagram
    atendimento ||--o| consulta : "JOINED"
    consulta ||--o| consulta_rotina : "JOINED"
    consulta ||--o| consulta_especializada : "JOINED"
    atendimento ||--o| atendimento_emergencia : "JOINED"
    atendimento ||--o| procedimento_cirurgico : "JOINED"
```

| Tabela | Entidade | Colunas mapeadas |
| --- | --- | --- |
| `atendimento` | `Atendimento` | `id`, `paciente_id` (FK → `paciente`, obrigatória) |
| `consulta` | `Consulta` | `medico_id` (FK → `profissional_saude`, obrigatória), `data`, `horario`, `motivo`, `observacoes`, `situacao` (texto, obrigatória) |
| `consulta_rotina` | `ConsultaRotina` | apenas a chave herdada |
| `consulta_especializada` | `ConsultaEspecializada` | `especialidade` (texto, obrigatória) |
| `atendimento_emergencia` | `AtendimentoEmergencia` | `prioridade` (texto, obrigatória), `responsavel_id` (FK → `profissional_saude`, obrigatória), `situacao` (texto, obrigatória) |
| `procedimento_cirurgico` | `ProcedimentoCirurgico` | `cirurgiao_id` (FK → `cirurgiao`, obrigatória), `descricao`, `tipo_cirurgia`, `data_hora_prevista`, `inicio_efetivo`, `fim_efetivo` (todos `timestamptz`), `observacoes_pre`, `observacoes_pos`, `situacao` (texto, obrigatória) |

### Demais entidades

| Tabela | Entidade | Colunas mapeadas |
| --- | --- | --- |
| `paciente` | `Paciente` | `id`, `nome`, `cpf`, `data_nascimento`, `telefone`, `endereco`, `email` |
| `quarto` | `Quarto` | `id`, `numero`, `andar`, `capacidade_maxima`, `quantidade_atual` (obrigatória), `situacao` (texto, obrigatória) |
| `internacao` | `Internacao` | `id`, `paciente_id`, `responsavel_id` (FK → `profissional_saude`), `quarto_id` (FKs obrigatórias), `data_entrada`, `previsao_alta`, `data_alta`, `observacoes` |

### Observações sobre os tipos

- Os enums (`situacao`, `tipo`, `prioridade`, `especialidade`) são gravados como **texto** com o nome da constante (ex.: `EM_ATENDIMENTO`).
- Todas as chaves primárias são geradas pelo banco (`IDENTITY`).
- Os campos de data/hora do procedimento cirúrgico usam `OffsetDateTime` (tipo com fuso); os demais usam `LocalDate`/`LocalTime`.
- A unicidade de CPF, registro profissional e número de quarto é garantida pelos services; o mapeamento JPA não declara restrições `UNIQUE`. Se o script do banco as definir, elas servem como segunda proteção.

## Script de criação

> **Pendente:** esta seção será preenchida com o script SQL do Supabase, que será fornecido pela equipe. Até lá, use o mapeamento acima como referência das tabelas e colunas esperadas pelo Hibernate.
