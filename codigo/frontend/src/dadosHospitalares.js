export const situacoesConsulta = ['AGENDADA', 'CONFIRMADA', 'EM_ATENDIMENTO', 'CONCLUIDA', 'CANCELADA', 'NAO_COMPARECEU']
export const tiposProfissional = ['CLINICO_GERAL', 'ESPECIALISTA', 'CIRURGIAO']
export const situacoesQuarto = ['DISPONIVEL', 'OCUPADO', 'MANUTENCAO']
export const prioridades = ['CRITICA', 'ALTA', 'MODERADA', 'BAIXA']

const rotulos = {
  CLINICO_GERAL: 'Clínico geral',
  CIRURGIAO: 'Cirurgião',
  CONCLUIDA: 'Concluída',
  CONCLUIDO: 'Concluído',
  NAO_COMPARECEU: 'Não compareceu',
  DISPONIVEL: 'Disponível',
  MANUTENCAO: 'Manutenção',
  CRITICA: 'Crítica',
  AGUARDANDO_AVALIACAO: 'Aguardando avaliação',
}

export function rotulo(valor) {
  if (!valor) return '—'
  return rotulos[valor] ?? (valor[0] + valor.slice(1).toLowerCase().replaceAll('_', ' '))
}

export function dataBrasileira(valor) {
  if (!valor) return '—'
  const [data, hora] = valor.split('T')
  const dia = data.split('-').reverse().join('/')
  return hora ? dia + ' às ' + hora.slice(0, 5) : dia
}

export function resumoIndicadores({ consultas, emergencias, procedimentos, quartos, profissionais, inicio, fim }) {
  const porProfissional = new Map(profissionais.map(({ id, nome }) => [id, { id, nome, total: 0 }]))
  function contabilizar(id, nome) {
    const registro = porProfissional.get(id) ?? { id, nome, total: 0 }
    registro.total += 1
    porProfissional.set(id, registro)
  }

  const modalidades = { rotina: 0, especializada: 0, emergencia: 0, cirurgia: 0 }
  let consultasRealizadas = 0

  for (const consulta of consultas) {
    if (consulta.situacao !== 'CONCLUIDA') continue
    modalidades[consulta.tipo === 'ESPECIALIZADA' ? 'especializada' : 'rotina'] += 1
    contabilizar(consulta.medicoId, consulta.medicoNome)
    const dia = consulta.dataHora.slice(0, 10)
    if ((!inicio || dia >= inicio) && (!fim || dia <= fim)) consultasRealizadas += 1
  }
  for (const emergencia of emergencias) {
    if (emergencia.situacao !== 'CONCLUIDO') continue
    modalidades.emergencia += 1
    contabilizar(emergencia.responsavelId, emergencia.responsavelNome)
  }
  for (const procedimento of procedimentos) {
    if (procedimento.situacao !== 'CONCLUIDO') continue
    modalidades.cirurgia += 1
    contabilizar(procedimento.cirurgiaoId, procedimento.cirurgiaoNome)
  }

  return {
    consultasRealizadas,
    modalidades,
    quartosComVaga: quartos.filter((quarto) => quarto.possuiVaga).length,
    quartosOcupados: quartos.filter((quarto) => quarto.situacao === 'OCUPADO').length,
    porProfissional: [...porProfissional.values()].sort((a, b) => b.total - a.total || a.nome.localeCompare(b.nome, 'pt-BR')),
  }
}
