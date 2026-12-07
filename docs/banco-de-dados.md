# Banco de dados

O sistema usa **PostgreSQL** hospedado no **Supabase**, acessado pelo Spring Data JPA (Hibernate), no schema `public`.

> **Importante:** o Hibernate está configurado com `spring.jpa.hibernate.ddl-auto=validate`. Ele **não cria nem altera tabelas**: ao subir, apenas confere se o schema existente corresponde às entidades e falha se algo estiver diferente. As tabelas precisam ser criadas antes, com os scripts da seção [Script de criação](#script-de-criação).

## Justificativa técnica da escolha

O enunciado (PROJETO.md, seção *Persistência de Dados*) permite escolher entre um banco **relacional** (MySQL, PostgreSQL ou equivalente) ou **não relacional orientado a documentos** (MongoDB), exigindo que a escolha seja justificada tecnicamente. A equipe optou por um banco **relacional — PostgreSQL** pelos seguintes motivos:

1. **Os dados do domínio são altamente relacionais.** O modelo é composto por entidades fortemente conectadas por referências obrigatórias: toda consulta aponta para um paciente e um profissional; toda internação aponta para paciente, profissional responsável e quarto; todo procedimento aponta para paciente e cirurgião. Essas associações são naturalmente expressas por **chaves estrangeiras**, e o banco garante a integridade referencial (não é possível gravar uma internação apontando para um quarto inexistente, por exemplo). Num banco de documentos, essa integridade teria de ser garantida inteiramente na aplicação.

2. **As regras de negócio dependem de integridade e consistência fortes.** Requisitos como "um quarto não pode ultrapassar a capacidade máxima", "um profissional não pode ter dois atendimentos no mesmo horário" e "não internar em quarto sem vaga" se beneficiam de **transações ACID** e de **restrições declarativas** (`CHECK`, `UNIQUE`, `NOT NULL`). O PostgreSQL permite expressar parte dessas invariantes no próprio schema (ex.: `CHECK (quantidade_atual <= capacidade_maxima)`, `UNIQUE (cpf)`), servindo como uma segunda linha de defesa além das validações dos *services*.

3. **A herança do domínio mapeia bem para o modelo relacional.** As hierarquias `ProfissionalSaude` (clínico/especialista/cirurgião) e `Atendimento` (consulta/emergência/procedimento) são representadas com a estratégia **JOINED** do JPA — uma tabela por classe, ligadas por chave primária/estrangeira compartilhada. Isso mantém o esquema **normalizado**, sem colunas nulas desnecessárias, algo que o modelo tabular suporta de forma direta.

4. **Consultas estruturadas e agregações.** As funcionalidades de filtragem (atendimentos por paciente, consultas por profissional, quartos disponíveis) e os indicadores gerenciais (quantidade de consultas por período, atendimentos por modalidade, quartos ocupados) são consultas com junções e agregações — o ponto forte do SQL e do modelo relacional.

5. **Integração nativa com a stack e custo zero de operação.** O Spring Data JPA/Hibernate tem suporte maduro e idiomático a PostgreSQL, e o Supabase oferece um PostgreSQL gerenciado gratuito, com painel de administração e pooler de conexões, reduzindo o esforço de infraestrutura.

Em resumo, como o domínio é relacional por natureza e a correção do sistema depende de integridade referencial e transações, um banco relacional é a escolha tecnicamente mais adequada. Os benefícios de um banco de documentos (esquema flexível, dados aninhados sem junções) não se aplicam a este domínio, cujos dados são regulares e fortemente inter-relacionados.

## Configuração da conexão

A conexão é definida em `application.properties` por variáveis de ambiente, que podem vir do sistema ou de um arquivo `.env` na pasta onde o backend é executado (`codigo/backend`):

| Variável | Descrição |
| --- | --- |
| `SUPABASE_DB_URL` | URL JDBC do banco |
| `SUPABASE_DB_USER` | Usuário do banco |
| `SUPABASE_DB_PASSWORD` | Senha. **Nunca deve ser versionada**; o `.gitignore` do backend já ignora `.env*`. |

A conexão usa o **pooler (Supavisor)** do Supabase, em vez do host direto, porque o host direto (`db.<projeto>.supabase.co`) só resolve por IPv6 e pode ficar inacessível em redes sem rota IPv6. Valores usados:

```
SUPABASE_DB_URL=jdbc:postgresql://aws-0-<região>.pooler.supabase.com:5432/postgres
SUPABASE_DB_USER=postgres.<ref-do-projeto>
SUPABASE_DB_PASSWORD=<senha do banco>
```

- Porta **5432** = *session mode* do pooler, adequado para o pool de conexões persistentes do Hibernate (HikariCP).
- O usuário no pooler tem o formato `postgres.<ref-do-projeto>`.

Demais propriedades: `spring.jpa.open-in-view=false` e `spring.jpa.properties.hibernate.default_schema=public`.

> **Requisito de execução:** o backend compila para Java 21; use um JDK 21+ para empacotar e executar.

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

- Os enums (`situacao`, `tipo`, `prioridade`, `especialidade`) são gravados como **texto** com o nome da constante (ex.: `EM_ATENDIMENTO`). O schema foi originalmente criado com tipos `ENUM` nativos do PostgreSQL e, em seguida, convertido para `text` (migração `20261207000000_enums_para_text.sql`) para simplificar a interoperação com o Hibernate e evitar o acoplamento ao nome do tipo nativo. A integridade dos valores é garantida pelos enums Java da aplicação.
- Todas as chaves primárias são geradas pelo banco (`IDENTITY`).
- Os campos de data/hora do procedimento cirúrgico usam `OffsetDateTime` (tipo com fuso); os demais usam `LocalDate`/`LocalTime`.
- As associações `@ManyToOne` (paciente, médico, responsável, cirurgião, quarto) usam carregamento `EAGER`, porque `open-in-view=false` fecha a sessão antes da serialização dos DTOs.
- A unicidade de CPF, registro profissional e número de quarto é garantida tanto pelo schema (`UNIQUE`) quanto pelos *services*.

## Script de criação

O schema é versionado como migrações em `supabase/migrations/` e foi aplicado ao banco com a Supabase CLI. Há duas migrações:

| Arquivo | Conteúdo |
| --- | --- |
| `20261206212437_schema_hospitalar.sql` | Cria os tipos, todas as tabelas (com herança JOINED), chaves estrangeiras, restrições `CHECK`/`UNIQUE` e índices. |
| `20261207000000_enums_para_text.sql` | Converte as colunas de enum nativo para `text` e remove os tipos enum. |

### Como aplicar (Supabase CLI)

```powershell
# a partir da raiz do repositório, com a CLI logada e o projeto linkado
npx supabase db push
# ou aplicar um arquivo específico:
npx supabase db query --remote --yes --file supabase/migrations/20261206212437_schema_hospitalar.sql
npx supabase db query --remote --yes --file supabase/migrations/20261207000000_enums_para_text.sql
```

### Dados de exemplo (seed)

O arquivo `supabase/seed.sql` popula o banco com dados coerentes para teste (5 pacientes, 6 profissionais das três categorias, 5 quartos, 3 consultas, 1 emergência, 1 procedimento e 3 internações). Aplicar com:

```powershell
npx supabase db query --remote --yes --file supabase/seed.sql
```

### Resumo das tabelas e restrições criadas

- **Tabelas:** `paciente`, `profissional_saude` (+ `medico_clinico_geral`, `medico_especialista`, `cirurgiao`), `quarto`, `atendimento` (+ `consulta` (+ `consulta_rotina`, `consulta_especializada`), `atendimento_emergencia`, `procedimento_cirurgico`), `internacao`.
- **Restrições:** `UNIQUE` em `paciente.cpf`, `profissional_saude.registro_profissional` e `quarto.numero`; `CHECK (quantidade_atual <= capacidade_maxima)` e `CHECK (capacidade_maxima > 0)` em `quarto`; `CHECK (data_alta is null or data_alta >= data_entrada)` em `internacao`; todas as FKs das associações.
- **Índices:** nas colunas de FK mais consultadas e um índice parcial para internações ativas (`where data_alta is null`).
