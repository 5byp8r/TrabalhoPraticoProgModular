-- Seed do Sistema Hospitalar
-- Popula o banco com dados coerentes de exemplo.
-- Idempotente o suficiente para rodar em banco recem-criado.

-- =====================================================================
-- Pacientes
-- =====================================================================
insert into paciente (nome, cpf, data_nascimento, telefone, endereco, email) values
    ('Ana Souza',        '11111111111', '1990-04-12', '31988880001', 'Rua das Flores, 100 - BH', 'ana.souza@email.com'),
    ('Bruno Lima',       '22222222222', '1985-11-30', '31988880002', 'Av. Brasil, 2500 - BH',    'bruno.lima@email.com'),
    ('Carla Mendes',     '33333333333', '2001-07-05', '31988880003', 'Rua Minas, 45 - Contagem', 'carla.mendes@email.com'),
    ('Diego Fernandes',  '44444444444', '1978-02-20', '31988880004', 'Rua Bahia, 900 - BH',      'diego.fernandes@email.com'),
    ('Elaine Castro',    '55555555555', '1995-09-17', '31988880005', 'Av. Amazonas, 1200 - BH',  'elaine.castro@email.com');

-- =====================================================================
-- Profissionais de saude (base + filhas)
-- =====================================================================
-- Clinicos gerais
with p as (
    insert into profissional_saude (tipo, nome, registro_profissional, especialidade, telefone, email)
    values ('CLINICO_GERAL', 'Dr. Paulo Rocha', 'CRM-10001', null, '31977770001', 'paulo.rocha@hospital.com')
    returning id)
insert into medico_clinico_geral (id) select id from p;

with p as (
    insert into profissional_saude (tipo, nome, registro_profissional, especialidade, telefone, email)
    values ('CLINICO_GERAL', 'Dra. Marina Alves', 'CRM-10002', null, '31977770002', 'marina.alves@hospital.com')
    returning id)
insert into medico_clinico_geral (id) select id from p;

-- Especialistas
with p as (
    insert into profissional_saude (tipo, nome, registro_profissional, especialidade, telefone, email)
    values ('ESPECIALISTA', 'Dr. Rafael Nunes', 'CRM-20001', 'CARDIOLOGIA', '31977770003', 'rafael.nunes@hospital.com')
    returning id)
insert into medico_especialista (id) select id from p;

with p as (
    insert into profissional_saude (tipo, nome, registro_profissional, especialidade, telefone, email)
    values ('ESPECIALISTA', 'Dra. Sofia Dias', 'CRM-20002', 'NEUROLOGIA', '31977770004', 'sofia.dias@hospital.com')
    returning id)
insert into medico_especialista (id) select id from p;

-- Cirurgioes
with p as (
    insert into profissional_saude (tipo, nome, registro_profissional, especialidade, telefone, email)
    values ('CIRURGIAO', 'Dr. Thiago Martins', 'CRM-30001', 'ORTOPEDIA', '31977770005', 'thiago.martins@hospital.com')
    returning id)
insert into cirurgiao (id, area_cirurgica) select id, 'Ortopedia' from p;

with p as (
    insert into profissional_saude (tipo, nome, registro_profissional, especialidade, telefone, email)
    values ('CIRURGIAO', 'Dra. Juliana Prado', 'CRM-30002', 'CARDIOLOGIA', '31977770006', 'juliana.prado@hospital.com')
    returning id)
insert into cirurgiao (id, area_cirurgica) select id, 'Cirurgia Cardiaca' from p;

-- =====================================================================
-- Quartos
-- =====================================================================
insert into quarto (numero, andar, capacidade_maxima, quantidade_atual, situacao) values
    ('101', 1, 2, 1, 'OCUPADO'),
    ('102', 1, 2, 0, 'DISPONIVEL'),
    ('201', 2, 1, 1, 'OCUPADO'),
    ('202', 2, 4, 0, 'DISPONIVEL'),
    ('301', 3, 2, 0, 'MANUTENCAO');

-- =====================================================================
-- Consultas (Atendimento base -> Consulta -> rotina/especializada)
-- =====================================================================
-- Consulta de rotina: Ana com o clinico Paulo Rocha
with a as (
    insert into atendimento (paciente_id)
    values ((select id from paciente where cpf = '11111111111'))
    returning id),
c as (
    insert into consulta (id, medico_id, data, horario, motivo, observacoes, situacao)
    select a.id,
           (select id from profissional_saude where registro_profissional = 'CRM-10001'),
           date '2026-01-10', time '09:00', 'Check-up anual', 'Paciente saudavel.', 'CONCLUIDA'
    from a returning id)
insert into consulta_rotina (id) select id from c;

-- Consulta especializada: Bruno com cardiologista Rafael Nunes
with a as (
    insert into atendimento (paciente_id)
    values ((select id from paciente where cpf = '22222222222'))
    returning id),
c as (
    insert into consulta (id, medico_id, data, horario, motivo, observacoes, situacao)
    select a.id,
           (select id from profissional_saude where registro_profissional = 'CRM-20001'),
           date '2026-01-15', time '14:30', 'Dor no peito', null, 'AGENDADA'
    from a returning id)
insert into consulta_especializada (id, especialidade) select id, 'CARDIOLOGIA' from c;

-- Consulta especializada: Carla com neurologista Sofia Dias
with a as (
    insert into atendimento (paciente_id)
    values ((select id from paciente where cpf = '33333333333'))
    returning id),
c as (
    insert into consulta (id, medico_id, data, horario, motivo, observacoes, situacao)
    select a.id,
           (select id from profissional_saude where registro_profissional = 'CRM-20002'),
           date '2026-01-16', time '10:00', 'Enxaqueca recorrente', null, 'CONFIRMADA'
    from a returning id)
insert into consulta_especializada (id, especialidade) select id, 'NEUROLOGIA' from c;

-- =====================================================================
-- Atendimento de emergencia: Diego, prioridade ALTA, responsavel Marina
-- =====================================================================
with a as (
    insert into atendimento (paciente_id)
    values ((select id from paciente where cpf = '44444444444'))
    returning id)
insert into atendimento_emergencia (id, responsavel_id, prioridade, situacao)
select a.id,
       (select id from profissional_saude where registro_profissional = 'CRM-10002'),
       'ALTA', 'AGUARDANDO_AVALIACAO'
from a;

-- =====================================================================
-- Procedimento cirurgico: Elaine, cirurgiao Thiago (Ortopedia), agendado
-- =====================================================================
with a as (
    insert into atendimento (paciente_id)
    values ((select id from paciente where cpf = '55555555555'))
    returning id)
insert into procedimento_cirurgico (id, cirurgiao_id, descricao, tipo_cirurgia, data_hora_prevista, situacao)
select a.id,
       (select id from profissional_saude where registro_profissional = 'CRM-30001'),
       'Reconstrucao de ligamento do joelho', 'Artroscopia',
       timestamptz '2026-02-01 08:00:00-03', 'AGENDADO'
from a;

-- =====================================================================
-- Internacoes
-- =====================================================================
-- Ativa: Ana no quarto 101, responsavel Paulo Rocha
insert into internacao (paciente_id, responsavel_id, quarto_id, data_entrada, previsao_alta, data_alta, observacoes)
values (
    (select id from paciente where cpf = '11111111111'),
    (select id from profissional_saude where registro_profissional = 'CRM-10001'),
    (select id from quarto where numero = '101'),
    date '2026-01-08', date '2026-01-20', null, 'Observacao pos check-up.');

-- Ativa: Diego no quarto 201, responsavel Marina Alves
insert into internacao (paciente_id, responsavel_id, quarto_id, data_entrada, previsao_alta, data_alta, observacoes)
values (
    (select id from paciente where cpf = '44444444444'),
    (select id from profissional_saude where registro_profissional = 'CRM-10002'),
    (select id from quarto where numero = '201'),
    date '2026-01-12', date '2026-01-18', null, 'Internacao de emergencia.');

-- Encerrada (historico): Bruno no quarto 102, com alta
insert into internacao (paciente_id, responsavel_id, quarto_id, data_entrada, previsao_alta, data_alta, observacoes)
values (
    (select id from paciente where cpf = '22222222222'),
    (select id from profissional_saude where registro_profissional = 'CRM-20001'),
    (select id from quarto where numero = '102'),
    date '2025-12-01', date '2025-12-05', date '2025-12-04', 'Alta concedida sem intercorrencias.');
