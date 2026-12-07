import { useState } from 'react'
import { comFiltros } from '../api'
import { Cartao, EstadoLista, Filtros, Formulario, Pagina, Retorno } from '../components/Hospital'
import { prioridades, rotulo } from '../dadosHospitalares'
import { useApi, useOperacoes } from '../hooks/useApi'

const camposFiltro = [{ nome: 'situacao', titulo: 'Situação', required: true, opcoes: [
  { id: 'AGUARDANDO_AVALIACAO', nome: 'Aguardando avaliação' },
  { id: 'EM_ATENDIMENTO', nome: 'Em atendimento' },
  { id: 'TODAS', nome: 'Todas as emergências' },
] }]

export default function Emergencias() {
  const [criando, setCriando] = useState(false)
  const [filtros, setFiltros] = useState({ situacao: 'AGUARDANDO_AVALIACAO' })
  const operacao = useOperacoes()
  const aguardandoAvaliacao = filtros.situacao === 'AGUARDANDO_AVALIACAO'
  const lista = useApi(comFiltros('/consultas/emergencias', { aguardando: aguardandoAvaliacao || undefined }), operacao.revisao)
  const pacientes = useApi(criando ? '/pacientes' : null, operacao.revisao)
  const profissionais = useApi(criando ? '/profissionais' : null, operacao.revisao)
  const registros = filtros.situacao === 'EM_ATENDIMENTO'
    ? lista.dados?.filter((registro) => registro.situacao === 'EM_ATENDIMENTO')
    : lista.dados

  return (
    <Pagina titulo="Emergências" acao={
      <button disabled={operacao.pendente} onClick={() => setCriando(true)}>Registrar emergência</button>
    }>
      <Filtros campos={camposFiltro} valores={filtros} aplicar={setFiltros} />
      <Retorno operacao={operacao} />
      {criando && (
        <Formulario titulo="Registrar emergência" pendente={operacao.pendente} fechar={() => setCriando(false)}
          bloqueado={!pacientes.dados?.length || !profissionais.dados?.length}
          campos={[
            { nome: 'pacienteId', titulo: 'Paciente', opcoes: pacientes.dados ?? [], required: true },
            { nome: 'responsavelId', titulo: 'Profissional responsável', opcoes: profissionais.dados ?? [], required: true },
            { nome: 'prioridade', titulo: 'Prioridade', opcoes: prioridades, required: true },
          ]} salvar={(body) => operacao.executar(
            '/consultas/emergencias', { method: 'POST', body }, 'Emergência registrada.', () => setCriando(false),
          )}>
          <EstadoLista consulta={pacientes} atualizar={operacao.atualizar} vazio="Cadastre um paciente para continuar." />
          <EstadoLista consulta={profissionais} atualizar={operacao.atualizar} vazio="Cadastre um profissional para continuar." />
        </Formulario>
      )}
      <EstadoLista consulta={{ ...lista, dados: registros }} atualizar={operacao.atualizar} vazio="Nenhuma emergência nesta situação.">
        <div className="hospital-grade">
          {registros?.map((registro) => {
            const aguardando = registro.situacao === 'AGUARDANDO_AVALIACAO'
            return (
              <Cartao key={registro.id} titulo={registro.pacienteNome} dados={[
                ['Prioridade', rotulo(registro.prioridade)], ['Situação', rotulo(registro.situacao)],
                ['Responsável', registro.responsavelNome],
              ]}>
                {registro.situacao !== 'CONCLUIDO' && (
                  <button disabled={operacao.pendente} onClick={() => operacao.executar(
                    '/consultas/emergencias/' + registro.id + '/' + (aguardando ? 'iniciar' : 'concluir'),
                    { method: 'PATCH' }, aguardando ? 'Atendimento iniciado.' : 'Atendimento concluído.',
                  )}>{aguardando ? 'Iniciar atendimento' : 'Concluir atendimento'}</button>
                )}
              </Cartao>
            )
          })}
        </div>
      </EstadoLista>
    </Pagina>
  )
}
