import { useState } from 'react'
import { comFiltros } from '../api'
import { Atendimentos, Cartao, EstadoLista, Filtros, Formulario, Pagina, Retorno } from '../components/Hospital'
import { dataBrasileira } from '../dadosHospitalares'
import { useApi, useOperacoes } from '../hooks/useApi'

const campos = [
  { nome: 'nome', titulo: 'Nome', required: true },
  { nome: 'telefone', titulo: 'Telefone', type: 'tel', required: true },
  { nome: 'endereco', titulo: 'Endereço', required: true },
  { nome: 'email', titulo: 'E-mail', type: 'email', required: true },
]
const cadastro = [
  ...campos,
  { nome: 'cpf', titulo: 'CPF', required: true },
  { nome: 'dataNascimento', titulo: 'Data de nascimento', type: 'date', required: true },
]
const secoes = [
  ['consultas', 'Consultas'], ['internacoes', 'Internações'],
  ['procedimentos', 'Procedimentos cirúrgicos'], ['emergencias', 'Emergências'],
]

export default function Pacientes() {
  const [filtros, setFiltros] = useState({})
  const [edicao, setEdicao] = useState(null)
  const [selecionado, setSelecionado] = useState(null)
  const operacao = useOperacoes()
  const lista = useApi(comFiltros('/pacientes', filtros), operacao.revisao)
  const historico = useApi(selecionado && '/pacientes/' + selecionado.id + '/historico', operacao.revisao)

  return (
    <Pagina titulo="Pacientes" acao={
      <button onClick={() => setEdicao({})} disabled={operacao.pendente}>Novo paciente</button>
    }>
      <Filtros campos={[{ nome: 'busca', titulo: 'Nome ou CPF' }]} aplicar={setFiltros} />
      <Retorno operacao={operacao} />
      {edicao && (
        <Formulario key={edicao.id ?? 'novo'} titulo={edicao.id ? 'Editar paciente' : 'Novo paciente'}
          campos={edicao.id ? campos : cadastro} valores={edicao} pendente={operacao.pendente}
          fechar={() => setEdicao(null)} salvar={(body) => operacao.executar(
            edicao.id ? '/pacientes/' + edicao.id : '/pacientes',
            { method: edicao.id ? 'PUT' : 'POST', body }, 'Paciente salvo.', () => {
              setEdicao(null)
              setSelecionado(null)
            },
          )} />
      )}
      {selecionado && (
        <section className="hospital-painel">
          <h2>Histórico de {selecionado.nome}</h2>
          <button onClick={() => setSelecionado(null)}>Fechar histórico</button>
          <EstadoLista consulta={historico} atualizar={operacao.atualizar}>
            {historico.dados && secoes.filter(([tipo]) => Array.isArray(historico.dados[tipo])).map(([tipo, titulo]) => (
              <section key={tipo}>
                <h3>{titulo}</h3>
                <Atendimentos tipo={tipo} registros={historico.dados[tipo]} />
              </section>
            ))}
          </EstadoLista>
        </section>
      )}
      <EstadoLista consulta={lista} atualizar={operacao.atualizar}>
        <div className="hospital-grade">
          {lista.dados?.map((paciente) => (
            <Cartao key={paciente.id} titulo={paciente.nome} dados={[
              ['CPF', paciente.cpf], ['Nascimento', dataBrasileira(paciente.dataNascimento)],
              ['Telefone', paciente.telefone], ['Endereço', paciente.endereco], ['E-mail', paciente.email],
            ]}>
              <button onClick={() => setSelecionado(paciente)} disabled={operacao.pendente}>Ver histórico</button>
              <button onClick={() => setEdicao(paciente)} disabled={operacao.pendente}>Editar</button>
              <button disabled={operacao.pendente} onClick={() => {
                if (window.confirm('Remover este paciente?')) operacao.executar(
                  '/pacientes/' + paciente.id, { method: 'DELETE' }, 'Paciente removido.', () => {
                    if (edicao?.id === paciente.id) setEdicao(null)
                    if (selecionado?.id === paciente.id) setSelecionado(null)
                  },
                )
              }}>Remover</button>
            </Cartao>
          ))}
        </div>
      </EstadoLista>
    </Pagina>
  )
}
