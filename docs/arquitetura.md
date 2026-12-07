# Arquitetura

O backend segue uma arquitetura em **quatro camadas** sobre um modelo de domínio orientado a objetos. Todas as classes ficam sob o pacote base `br.com.hospital`.

```mermaid
flowchart LR
    C[Cliente / Frontend] -->|HTTP JSON| CT[controller]
    CT --> S[service]
    S --> R[repository]
    R --> DB[(PostgreSQL<br/>Supabase)]
    CT -.usa.-> M[model]
    S -.usa.-> M
    R -.usa.-> M
```

## Camadas e responsabilidades

| Pacote | Responsabilidade | Principais classes |
| --- | --- | --- |
| `application` | Inicialização da aplicação Spring Boot. Configura o escaneamento de componentes, repositórios (`br.com.hospital.repository`) e entidades (`br.com.hospital.model`). | `BackendApplication` |
| `controller` | Expõe a API REST, valida o formato das requisições (Bean Validation), converte entidades em DTOs de resposta e traduz exceções em respostas HTTP. | `PacienteController`, `ProfissionalController`, `ConsultaController`, `InternacaoController`, `QuartoController`, `Respostas`, `ApiExceptionHandler` |
| `service` | Orquestra os casos de uso: busca as entidades por ID, verifica unicidade e disponibilidade, delega as transições de estado ao domínio e persiste. Cada operação é transacional. | `PacienteService`, `ProfissionalSaudeService`, `ConsultaService`, `InternacaoService`, `QuartoService`, `ProcedimentoCirurgicoService`, `AtendimentoEmergenciaService`, `HistoricoMedicoService`, `DisponibilidadeService`, `Validacoes` |
| `repository` | Acesso a dados via Spring Data JPA, com consultas derivadas e JPQL para conflitos de horário. | `PacienteRepository`, `ConsultaRepository`, `ProfissionalSaudeRepository`, ... |
| `model` | Entidades JPA com as regras de negócio e as transições de estado, enums e exceções de domínio. | `Paciente`, `ProfissionalSaude`, `Atendimento`, `Consulta`, `Internacao`, `Quarto`, ... |

## Modelo de domínio

```mermaid
classDiagram
    class ProfissionalSaude {
        <<abstract>>
        Long id
        TipoProfissional tipo
        String nome
        String registroProfissional
        String telefone
        String email
    }
    ProfissionalSaude <|-- MedicoClinicoGeral
    ProfissionalSaude <|-- MedicoEspecialista
    ProfissionalSaude <|-- Cirurgiao
    class MedicoEspecialista { Especialidade especialidade }
    class Cirurgiao { String areaCirurgica }

    class Atendimento {
        <<abstract>>
        Long id
        validarCondicoes()
    }
    Atendimento <|-- Consulta
    Atendimento <|-- AtendimentoEmergencia
    Atendimento <|-- ProcedimentoCirurgico
    class Consulta {
        <<abstract>>
        LocalDate data
        LocalTime horario
        String motivo
        String observacoes
        SituacaoConsulta situacao
    }
    Consulta <|-- ConsultaRotina
    Consulta <|-- ConsultaEspecializada
    class ConsultaEspecializada { Especialidade especialidade }
    class AtendimentoEmergencia {
        PrioridadeEmergencia prioridade
        SituacaoEmergencia situacao
    }
    class ProcedimentoCirurgico {
        String descricao
        String tipoCirurgia
        SituacaoProcedimento situacao
    }

    class Paciente {
        Long id
        String nome
        String cpf
        LocalDate dataNascimento
    }
    class Quarto {
        String numero
        int andar
        int capacidadeMaxima
        int quantidadeAtual
        SituacaoQuarto situacao
    }
    class Internacao {
        LocalDate dataEntrada
        LocalDate previsaoAlta
        LocalDate dataAlta
    }

    Paciente "1" --> "*" Atendimento
    Paciente "1" --> "*" Internacao
    Consulta "*" --> "1" ProfissionalSaude : medico
    AtendimentoEmergencia "*" --> "1" ProfissionalSaude : responsavel
    ProcedimentoCirurgico "*" --> "1" Cirurgiao
    Internacao "*" --> "1" ProfissionalSaude : responsavel
    Internacao "*" --> "1" Quarto
```

Os diagramas originais (imagens e arquivo `.asta`) estão em `docs/diagramas/`.

### Enums

| Enum | Valores |
| --- | --- |
| `TipoProfissional` | `CLINICO_GERAL`, `ESPECIALISTA`, `CIRURGIAO` |
| `Especialidade` | `CARDIOLOGIA`, `NEUROLOGIA`, `ORTOPEDIA` |
| `SituacaoConsulta` | `AGENDADA`, `CONFIRMADA`, `EM_ATENDIMENTO`, `CONCLUIDA`, `CANCELADA`, `NAO_COMPARECEU` |
| `PrioridadeEmergencia` | `BAIXA`, `MODERADA`, `ALTA`, `CRITICA` |
| `SituacaoEmergencia` | `AGUARDANDO_AVALIACAO`, `EM_ATENDIMENTO`, `CONCLUIDO` |
| `SituacaoProcedimento` | `AGENDADO`, `EM_ANDAMENTO`, `CONCLUIDO`, `CANCELADO` |
| `SituacaoQuarto` | `DISPONIVEL`, `OCUPADO`, `MANUTENCAO` |

### Exceções de domínio

| Exceção | Quando ocorre |
| --- | --- |
| `ProfissionalIncompativelException` | O profissional não tem a categoria ou especialidade exigida (ex.: consulta de rotina com cirurgião). |
| `AtendimentoIndisponivelException` | Profissional ou paciente já ocupado no horário, ou profissional com atendimento em andamento. |
| `QuartoSemVagasException` | Tentativa de internar em quarto lotado ou em manutenção. |

## Persistência e herança

- As hierarquias `ProfissionalSaude` e `Atendimento` (e `Consulta`, subclasse de `Atendimento`) usam `InheritanceType.JOINED`: cada classe tem sua própria tabela, ligada à tabela da superclasse pela chave primária.
- `Internacao` **não** herda de `Atendimento`; é uma entidade independente.
- Os IDs são gerados pelo banco (`GenerationType.IDENTITY`) e os enums são gravados como texto (`EnumType.STRING`).
- As associações `@ManyToOne` são `EAGER` e `open-in-view` está desligado, então todo o acesso a dados acontece dentro de transações dos services.
- O Hibernate está em `ddl-auto=validate`: ele **não cria** tabelas, apenas confere se o schema existente bate com as entidades. Veja [banco-de-dados.md](banco-de-dados.md).

## Fluxo de uma requisição

Exemplo: agendamento de consulta de rotina (`POST /consultas/rotina`).

```mermaid
sequenceDiagram
    participant C as Cliente
    participant CT as ConsultaController
    participant S as ConsultaService
    participant D as DisponibilidadeService
    participant M as ConsultaRotina (model)
    participant R as ConsultaRepository

    C->>CT: POST /consultas/rotina (JSON)
    CT->>CT: @Valid valida o corpo
    CT->>S: agendarRotina(pacienteId, medicoId, dataHora, motivo)
    S->>S: busca paciente e médico por ID
    S->>D: exigirDisponibilidade(médico, horário)
    S->>D: exigirPacienteDisponivel(paciente, horário)
    S->>M: new ConsultaRotina(...) valida o médico
    S->>R: save(consulta)
    S-->>CT: Consulta
    CT-->>C: 201 Created + Location + ConsultaResposta
```

## Decisões de projeto

- **Domínio rico.** As regras de transição de estado (confirmar, iniciar, concluir, dar alta, admitir no quarto) ficam nas próprias entidades. Não há setters públicos para situação, vínculos ou ocupação; o service só aciona os métodos do domínio.
- **Services transacionais e sem estado.** Eles recebem IDs, resolvem as entidades, verificam o que depende de outros cadastros (unicidade, conflito de agenda, vínculos) e persistem.
- **DTOs como `record`.** Cada controller declara seus próprios `*Request` (com Bean Validation) e a classe `Respostas` converte as entidades em `*Resposta`. Isso evita expor as entidades e impede ciclos de serialização, já que `Paciente` e `ProfissionalSaude` guardam listas de atendimentos.
- **Erros padronizados.** `ApiExceptionHandler` converte exceções em `ProblemDetail` (RFC 9457) com o status HTTP adequado. Veja [api.md](api.md#erros).
- **Exclusão protegida.** Pacientes, profissionais e quartos com histórico de atendimentos não podem ser excluídos; atendimentos não têm operação de exclusão.
- **Duração não modelada.** Conflitos de agenda consideram data e horário exatos, pois o domínio não define duração de consulta ou cirurgia.

## Evolução do projeto

Resumo a partir do histórico do repositório:

| Período | Entrega |
| --- | --- |
| Outubro de 2026 | Telas do frontend, cartões CRC e diagrama UML inicial. |
| Novembro de 2026 (Sprint 2) | Backend com Spring Initializr, models, camada de serviços em memória e endpoints. |
| Dezembro de 2026 (Sprint 3) | Integração com PostgreSQL via JPA, novas exceções de domínio, atualização do diagrama de classes e preparação do frontend. |
