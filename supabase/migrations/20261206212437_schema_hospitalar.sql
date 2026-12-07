-- Schema do Sistema Hospitalar
-- Mapeia o modelo de dominio (br.com.hospital.model) para tabelas PostgreSQL.
-- Herança JPA JOINED: tabela base + tabelas filhas ligadas por PK/FK.

-- =====================================================================
-- Tipos enumerados (value objects do dominio)
-- =====================================================================
create type especialidade as enum ('CARDIOLOGIA', 'NEUROLOGIA', 'ORTOPEDIA');
create type situacao_consulta as enum ('AGENDADA', 'CONFIRMADA', 'EM_ATENDIMENTO', 'CONCLUIDA', 'CANCELADA', 'NAO_COMPARECEU');
create type prioridade_emergencia as enum ('BAIXA', 'MODERADA', 'ALTA', 'CRITICA');
create type situacao_emergencia as enum ('AGUARDANDO_AVALIACAO', 'EM_ATENDIMENTO', 'CONCLUIDO');
create type situacao_procedimento as enum ('AGENDADO', 'EM_ANDAMENTO', 'CONCLUIDO', 'CANCELADO');
create type situacao_quarto as enum ('DISPONIVEL', 'OCUPADO', 'MANUTENCAO');
create type tipo_profissional as enum ('CLINICO_GERAL', 'ESPECIALISTA', 'CIRURGIAO');

-- =====================================================================
-- Paciente
-- =====================================================================
create table paciente (
    id              bigint generated always as identity primary key,
    nome            text not null,
    cpf             text not null unique,
    data_nascimento date not null,
    telefone        text not null,
    endereco        text not null,
    email           text not null
);

-- =====================================================================
-- Profissional de saude (herança JOINED)
-- base: profissional_saude; filhas: medico_clinico_geral, medico_especialista, cirurgiao
-- =====================================================================
create table profissional_saude (
    id                    bigint generated always as identity primary key,
    tipo                  tipo_profissional not null,
    nome                  text not null,
    registro_profissional text not null unique,
    especialidade         especialidade,
    telefone              text not null,
    email                 text not null
);

create table medico_clinico_geral (
    id bigint primary key references profissional_saude (id) on delete cascade
);

create table medico_especialista (
    id bigint primary key references profissional_saude (id) on delete cascade
);

create table cirurgiao (
    id             bigint primary key references profissional_saude (id) on delete cascade,
    area_cirurgica text not null
);

-- =====================================================================
-- Quarto
-- =====================================================================
create table quarto (
    id               bigint generated always as identity primary key,
    numero           text not null unique,
    andar            integer not null check (andar >= 0),
    capacidade_maxima integer not null check (capacidade_maxima > 0),
    quantidade_atual integer not null default 0 check (quantidade_atual >= 0),
    situacao         situacao_quarto not null default 'DISPONIVEL',
    constraint chk_capacidade check (quantidade_atual <= capacidade_maxima)
);

-- =====================================================================
-- Atendimento (herança JOINED)
-- base: atendimento; filhas: consulta (tbm abstrata -> consulta_rotina,
-- consulta_especializada), atendimento_emergencia, procedimento_cirurgico
-- =====================================================================
create table atendimento (
    id          bigint generated always as identity primary key,
    paciente_id bigint not null references paciente (id)
);

-- Consulta (abstrata) estende Atendimento
create table consulta (
    id          bigint primary key references atendimento (id) on delete cascade,
    medico_id   bigint not null references profissional_saude (id),
    data        date not null,
    horario     time not null,
    motivo      text not null,
    observacoes text,
    situacao    situacao_consulta not null default 'AGENDADA'
);

create table consulta_rotina (
    id bigint primary key references consulta (id) on delete cascade
);

create table consulta_especializada (
    id            bigint primary key references consulta (id) on delete cascade,
    especialidade especialidade not null
);

create table atendimento_emergencia (
    id            bigint primary key references atendimento (id) on delete cascade,
    responsavel_id bigint not null references profissional_saude (id),
    prioridade    prioridade_emergencia not null,
    situacao      situacao_emergencia not null default 'AGUARDANDO_AVALIACAO'
);

create table procedimento_cirurgico (
    id                bigint primary key references atendimento (id) on delete cascade,
    cirurgiao_id      bigint not null references cirurgiao (id),
    descricao         text not null,
    tipo_cirurgia     text not null,
    data_hora_prevista timestamptz not null,
    inicio_efetivo    timestamptz,
    fim_efetivo       timestamptz,
    observacoes_pre   text,
    observacoes_pos   text,
    situacao          situacao_procedimento not null default 'AGENDADO'
);

-- =====================================================================
-- Internacao
-- =====================================================================
create table internacao (
    id             bigint generated always as identity primary key,
    paciente_id    bigint not null references paciente (id),
    responsavel_id bigint not null references profissional_saude (id),
    quarto_id      bigint not null references quarto (id),
    data_entrada   date not null,
    previsao_alta  date,
    data_alta      date,
    observacoes    text,
    constraint chk_alta_pos_entrada check (data_alta is null or data_alta >= data_entrada)
);

-- =====================================================================
-- Indices para os relacionamentos consultados com frequencia
-- =====================================================================
create index idx_atendimento_paciente       on atendimento (paciente_id);
create index idx_consulta_medico            on consulta (medico_id);
create index idx_consulta_situacao          on consulta (situacao);
create index idx_emergencia_situacao        on atendimento_emergencia (situacao);
create index idx_procedimento_cirurgiao     on procedimento_cirurgico (cirurgiao_id);
create index idx_internacao_paciente        on internacao (paciente_id);
create index idx_internacao_quarto          on internacao (quarto_id);
-- internacao ativa = data_alta is null
create index idx_internacao_ativa           on internacao (paciente_id) where data_alta is null;
