import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Cartao, EstadoLista, Filtros, Formulario, Pagina, Retorno } from '../components/Hospital'
import { dataBrasileira, rotulo } from '../dadosHospitalares'
import { useApi, useOperacoes } from '../hooks/useApi'

export default function Procedimentos() {
  const [filtros, setFiltros] = useSearchParams()
  const [formulario, setFormulario] = useState(null)
  const operacao = useOperacoes()
  const cirurgioes = useApi('/profissionais?tipo=CIRURGIAO', operacao.revisao)
  const cirurgiaoId = filtros.get('cirurgiaoId') ?? ''
  const rota = /^\d+$/.test(cirurgiaoId) ? '/profissionais/' + cirurgiaoId + '/procedimentos' : null
  const lista = useApi(rota, operacao.revisao)
  const formAtual = formulario?.rota === rota ? formulario : null
  const pacientes = useApi(formAtual?.tipo === 'novo' ? '/pacientes' : null, operacao.revisao)
  const fechar = () => setFormulario(null)

  const campos = [
    { nome: 'pacienteId', titulo: 'Paciente', opcoes: pacientes.dados ?? [], required: true },
    { nome: 'descricao', titulo: 'Descrição', required: true },
    { nome: 'tipoCirurgia', titulo: 'Tipo de cirurgia', required: true },
    { nome: 'dataHoraPrevista', titulo: 'Data e horário previstos', type: 'datetime-local', required: true },
    { nome: 'observacoesPre', titulo: 'Observações pré-operatórias' },
  ]

  return (
    <Pagina titulo="Procedimentos cirúrgicos" acao={
      <button disabled={!cirurgioes.dados?.some((item) => String(item.id) === cirurgiaoId) || operacao.pendente} onClick={() => setFormulario({ tipo: 'novo', rota })}>
        Agendar procedimento
      </button>
    }>
      <EstadoLista consulta={cirurgioes} atualizar={operacao.atualizar} vazio="Cadastre um cirurgião para consultar os procedimentos.">
        <Filtros key={cirurgiaoId}
          campos={[{ nome: 'cirurgiaoId', titulo: 'Cirurgião', opcoes: cirurgioes.dados ?? [], required: true }]}
          valores={{ cirurgiaoId }} aplicar={(novosFiltros) => {
            fechar()
            setFiltros(novosFiltros)
          }} />
      </EstadoLista>
      <Retorno operacao={operacao} />
      {formAtual?.tipo === 'novo' && (
        <Formulario titulo="Agendar procedimento" campos={campos} pendente={operacao.pendente}
          fechar={fechar} bloqueado={!pacientes.dados?.length}
          salvar={(body) => operacao.executar(rota, { method: 'POST', body }, 'Procedimento agendado.', fechar)}>
          <EstadoLista consulta={pacientes} atualizar={operacao.atualizar} vazio="Cadastre um paciente para continuar." />
        </Formulario>
      )}
      {formAtual?.registro && (
        <Formulario key={formulario.tipo + formulario.registro.id}
          titulo={formulario.tipo === 'pre' ? 'Observações pré-operatórias' : 'Observações pós-operatórias'}
          campos={[{ nome: 'observacoes', titulo: 'Observações', required: true }]}
          valores={{ observacoes: formulario.tipo === 'pre'
            ? formulario.registro.observacoesPre : formulario.registro.observacoesPos }}
          pendente={operacao.pendente} fechar={fechar}
          salvar={(body) => operacao.executar(
            rota + '/' + formulario.registro.id + '/observacoes-' + formulario.tipo,
            { method: 'PUT', body }, 'Observações salvas.', fechar,
          )} />
      )}
      {rota && (
        <EstadoLista consulta={lista} atualizar={operacao.atualizar} vazio="Nenhum procedimento para este cirurgião.">
          <div className="hospital-grade">
            {lista.dados?.map((registro) => {
              const agendado = registro.situacao === 'AGENDADO'
              const emAndamento = registro.situacao === 'EM_ANDAMENTO'
              const concluido = registro.situacao === 'CONCLUIDO'
              const atualizar = (acao) => operacao.executar(
                rota + '/' + registro.id + '/' + acao, { method: 'PATCH' }, 'Procedimento atualizado.',
              )
              return (
                <Cartao key={registro.id} titulo={registro.pacienteNome} dados={[
                  ['Cirurgião', registro.cirurgiaoNome], ['Descrição', registro.descricao],
                  ['Tipo de cirurgia', registro.tipoCirurgia], ['Situação', rotulo(registro.situacao)],
                  ['Agendado para', dataBrasileira(registro.dataHoraPrevista)],
                  ['Início', dataBrasileira(registro.inicioEfetivo)], ['Fim', dataBrasileira(registro.fimEfetivo)],
                  ['Pré-operatório', registro.observacoesPre], ['Pós-operatório', registro.observacoesPos],
                ]}>
                  {agendado && <>
                    <button disabled={operacao.pendente} onClick={() => atualizar('iniciar')}>Iniciar</button>
                    <button disabled={operacao.pendente} onClick={() => atualizar('cancelar')}>Cancelar</button>
                    <button disabled={operacao.pendente} onClick={() => setFormulario({ tipo: 'pre', registro, rota })}>
                      Editar observações pré-operatórias
                    </button>
                  </>}
                  {emAndamento && <button disabled={operacao.pendente} onClick={() => atualizar('concluir')}>Concluir</button>}
                  {concluido && (
                    <button disabled={operacao.pendente} onClick={() => setFormulario({ tipo: 'pos', registro, rota })}>
                      Editar observações pós-operatórias
                    </button>
                  )}
                </Cartao>
              )
            })}
          </div>
        </EstadoLista>
      )}
    </Pagina>
  )
}
