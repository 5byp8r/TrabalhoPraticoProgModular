-- Converte as colunas de tipo enum nativo para text, preservando os valores.
-- Motivo: interop mais simples e robusta com JPA/Hibernate (@Enumerated(STRING)),
-- evitando o acoplamento ao nome do tipo nativo do PostgreSQL.
-- As colunas com default precisam ter o default removido antes do ALTER TYPE
-- e recriado como text depois.

-- Remove defaults que dependem dos tipos enum
alter table profissional_saude     alter column tipo       drop default;
alter table consulta               alter column situacao   drop default;
alter table atendimento_emergencia alter column situacao   drop default;
alter table procedimento_cirurgico alter column situacao   drop default;
alter table quarto                 alter column situacao   drop default;

-- Converte os tipos das colunas para text
alter table profissional_saude     alter column tipo          type text using tipo::text;
alter table profissional_saude     alter column especialidade type text using especialidade::text;
alter table consulta               alter column situacao      type text using situacao::text;
alter table consulta_especializada alter column especialidade type text using especialidade::text;
alter table atendimento_emergencia alter column prioridade    type text using prioridade::text;
alter table atendimento_emergencia alter column situacao      type text using situacao::text;
alter table procedimento_cirurgico alter column situacao      type text using situacao::text;
alter table quarto                 alter column situacao      type text using situacao::text;

-- Recria os defaults como texto
alter table consulta               alter column situacao set default 'AGENDADA';
alter table atendimento_emergencia alter column situacao set default 'AGUARDANDO_AVALIACAO';
alter table procedimento_cirurgico alter column situacao set default 'AGENDADO';
alter table quarto                 alter column situacao set default 'DISPONIVEL';

-- Remove os tipos enum, agora sem uso
drop type if exists situacao_consulta;
drop type if exists prioridade_emergencia;
drop type if exists situacao_emergencia;
drop type if exists situacao_procedimento;
drop type if exists situacao_quarto;
drop type if exists especialidade;
drop type if exists tipo_profissional;
