import { useState } from 'react'
import { comFiltros } from '../api'
import { Cartao, EstadoLista, Filtros, Formulario, Pagina, Retorno } from '../components/Hospital'
import { dataBrasileira, rotulo, situacoesConsulta } from '../dadosHospitalares'
import { useApi, useOperacoes } from '../hooks/useApi'

const horario = { nome: 'dataHora', titulo: 'Data e horário', type: 'datetime-local', required: true }
const observacoes = { nome: 'observacoes', titulo: 'Observações', required: true }
const transicoes = {
  AGENDADA: [['Confirmar', 'CONFIRMADA'], ['Iniciar', 'EM_ATENDIMENTO'], ['Cancelar', 'CANCELADA'], ['Registrar ausência', 'NAO_COMPARECEU']],
  CONFIRMADA: [['Iniciar', 'EM_ATENDIMENTO'], ['Cancelar', 'CANCELADA'], ['Registrar ausência', 'NAO_COMPARECEU']],
  EM_ATENDIMENTO: [['Concluir', 'CONCLUIDA']],
}
const modalidades = [
  { id: 'rotina', nome: 'Rotina' },
  { id: 'especializada', nome: 'Especializada' },
  { id: 'encaminhamentos', nome: 'Encaminhamento' },
]

export default function Consultas() {
  const [filtros, setFiltros] = useState({})
  const [formulario, setFormulario] = useState(null)
  const [modalidade, setModalidade] = useState('rotina')
  const [especialidade, setEspecialidade] = useState('')
  const [dataHora, setDataHora] = useState('')
  const operacao = useOperacoes()
  const lista = useApi(comFiltros('/consultas', filtros), operacao.revisao)
  const pacientes = useApi('/pacientes', operacao.revisao)
  const profissionais = useApi('/profissionais', operacao.revisao)
  const especializada = modalidade === 'especializada'
  const encaminhamento = modalidade === 'encaminhamentos'
  const novaConsulta = formulario?.tipo === 'nova'
  const precisaEspecialista = especializada || encaminhamento
  const especialidades = useApi(novaConsulta && precisaEspecialista ? '/profissionais/especialidades' : null, operacao.revisao)
  const rotaDisponiveis = novaConsulta && precisaEspecialista && especialidade && dataHora
    ? comFiltros('/profissionais/disponiveis', { especialidade, horario: dataHora })
    : null
  const disponiveis = useApi(rotaDisponiveis, operacao.revisao)
  const campoPaciente = { nome: 'pacienteId', titulo: 'Paciente', opcoes: pacientes.dados ?? [] }
  const clinicos = (profissionais.dados ?? []).filter((p) => p.tipo === 'CLINICO_GERAL')
  const elegiveis = precisaEspecialista ? disponiveis.dados ?? [] : clinicos

  const camposNova = [
    { ...campoPaciente, required: true },
    { ...horario, value: dataHora, onChange: (evento) => setDataHora(evento.target.value) },
    {
      nome: encaminhamento ? 'especialistaId' : 'medicoId',
      titulo: precisaEspecialista ? 'Especialista disponível' : 'Clínico geral responsável',
      opcoes: elegiveis,
      required: true,
      disabled: !elegiveis.length,
      chave: precisaEspecialista ? (rotaDisponiveis ?? 'especialista') + ':' + operacao.revisao : 'medicoId',
    },
    { nome: 'motivo', titulo: 'Motivo', required: true },
  ]
  if (encaminhamento) camposNova.unshift({ nome: 'clinicoId', titulo: 'Clínico que encaminha', opcoes: clinicos, required: true })
  const fechar = () => setFormulario(null)

  return (
    <Pagina titulo="Consultas" acao={
      <button disabled={operacao.pendente || novaConsulta} onClick={() => {
        setModalidade('rotina')
        setEspecialidade('')
        setDataHora('')
        setFormulario({ tipo: 'nova' })
      }}>Nova consulta</button>
    }>
      <Filtros campos={[
        campoPaciente,
        { nome: 'profissionalId', titulo: 'Profissional', opcoes: profissionais.dados ?? [] },
        { nome: 'situacao', titulo: 'Situação', opcoes: situacoesConsulta },
        { nome: 'data', titulo: 'Data', type: 'date' },
      ]} aplicar={setFiltros} />
      <Retorno operacao={operacao} />
      {pacientes.erro && <EstadoLista consulta={pacientes} atualizar={operacao.atualizar} />}
      {profissionais.erro && <EstadoLista consulta={profissionais} atualizar={operacao.atualizar} />}
      {novaConsulta && (
        <Formulario titulo="Nova consulta" campos={camposNova} pendente={operacao.pendente} fechar={fechar}
          bloqueado={!pacientes.dados?.length || !elegiveis.length || (encaminhamento && !clinicos.length)}
          salvar={(body) => operacao.executar('/consultas/' + modalidade, {
            method: 'POST', body: especializada ? { ...body, especialidade } : body,
          }, 'Consulta agendada.', fechar)}>
          <label>
            Modalidade
            <select value={modalidade} onChange={(evento) => {
              setModalidade(evento.target.value)
              setEspecialidade('')
            }}>
              {modalidades.map(({ id, nome }) => <option key={id} value={id}>{nome}</option>)}
            </select>
          </label>
          {precisaEspecialista && (
            <>
              <label>
                Especialidade
                <select required value={especialidade} onChange={(evento) => setEspecialidade(evento.target.value)}>
                  <option value="">Selecione</option>
                  {especialidades.dados?.map((item) => <option key={item} value={item}>{rotulo(item)}</option>)}
                </select>
              </label>
              <EstadoLista consulta={especialidades} atualizar={operacao.atualizar} vazio="Nenhuma especialidade disponível." />
            </>
          )}
          {pacientes.dados?.length === 0 && <p>Cadastre um paciente para continuar.</p>}
          {rotaDisponiveis && (
            <EstadoLista consulta={disponiveis} atualizar={operacao.atualizar} vazio="Nenhum especialista disponível neste horário." />
          )}
          {!precisaEspecialista && profissionais.dados && !clinicos.length && <p>Cadastre um clínico geral para continuar.</p>}
          {encaminhamento && profissionais.dados && !clinicos.length && <p>Cadastre um clínico geral para encaminhar.</p>}
        </Formulario>
      )}
      {formulario && formulario.tipo !== 'nova' && (
        <Formulario key={formulario.tipo + formulario.registro.id}
          titulo={(formulario.tipo === 'reagendar' ? 'Reagendar consulta de ' : 'Observações de ') + formulario.registro.pacienteNome}
          campos={[formulario.tipo === 'reagendar' ? horario : observacoes]} valores={formulario.registro}
          pendente={operacao.pendente} fechar={fechar}
          salvar={(body) => operacao.executar(
            '/consultas/' + formulario.registro.id + '/' + formulario.tipo,
            { method: formulario.tipo === 'reagendar' ? 'PATCH' : 'PUT', body }, 'Consulta atualizada.', fechar,
          )} />
      )}
      <EstadoLista consulta={lista} atualizar={operacao.atualizar} vazio="Nenhuma consulta encontrada.">
        <div className="hospital-grade">
          {lista.dados?.map((registro) => {
            const emAtendimento = ['EM_ATENDIMENTO', 'CONCLUIDA'].includes(registro.situacao)
            return (
              <Cartao key={registro.id} titulo={registro.pacienteNome} dados={[
                ['Profissional', registro.medicoNome], ['Data', dataBrasileira(registro.dataHora)],
                ['Modalidade', rotulo(registro.tipo)], ['Especialidade', rotulo(registro.especialidade)],
                ['Situação', rotulo(registro.situacao)], ['Motivo', registro.motivo], ['Observações', registro.observacoes],
              ]}>
                {transicoes[registro.situacao]?.map(([texto, situacao]) => (
                  <button key={situacao} disabled={operacao.pendente} onClick={() => operacao.executar(
                    '/consultas/' + registro.id + '/situacao', { method: 'PATCH', body: { situacao } }, 'Situação atualizada.',
                  )}>{texto}</button>
                ))}
                <button disabled={operacao.pendente} onClick={() => setFormulario({
                  tipo: emAtendimento ? 'observacoes' : 'reagendar', registro,
                })}>{emAtendimento ? 'Editar observações' : 'Reagendar'}</button>
              </Cartao>
            )
          })}
        </div>
      </EstadoLista>
    </Pagina>
  )
}
