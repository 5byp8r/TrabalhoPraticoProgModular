import { useState } from 'react'
import { Link } from 'react-router-dom'
import { comFiltros } from '../api'
import { Cartao, EstadoLista, Filtros, Formulario, Pagina, Retorno } from '../components/Hospital'
import { rotulo, situacoesQuarto } from '../dadosHospitalares'
import { useApi, useOperacoes } from '../hooks/useApi'

const campos = [
  { nome: 'numero', titulo: 'Número', required: true },
  { nome: 'andar', titulo: 'Andar', type: 'number', min: 0, required: true },
  { nome: 'capacidadeMaxima', titulo: 'Quantidade de leitos', type: 'number', min: 1, required: true },
]
const camposFiltro = [
  { nome: 'situacao', titulo: 'Situação', opcoes: situacoesQuarto },
  { nome: 'somenteComVaga', titulo: 'Disponibilidade', opcoes: [{ id: 'true', nome: 'Somente quartos com vaga' }] },
]

export default function Quartos() {
  const [filtros, setFiltros] = useState({})
  const [criando, setCriando] = useState(false)
  const operacao = useOperacoes()
  const lista = useApi(comFiltros('/quartos', filtros), operacao.revisao)

  return (
    <Pagina titulo="Quartos" acao={
      <button onClick={() => setCriando(true)} disabled={operacao.pendente}>Novo quarto</button>
    }>
      <Filtros campos={camposFiltro} aplicar={setFiltros} />
      <Retorno operacao={operacao} />
      {criando && (
        <Formulario campos={campos} titulo="Novo quarto" pendente={operacao.pendente}
          fechar={() => setCriando(false)} salvar={(body) => operacao.executar(
            '/quartos', { method: 'POST', body }, 'Quarto cadastrado.', () => setCriando(false),
          )} />
      )}
      <EstadoLista consulta={lista} atualizar={operacao.atualizar} vazio="Nenhum quarto encontrado.">
        <div className="hospital-grade">
          {lista.dados?.map((quarto) => {
            const manutencao = quarto.situacao === 'MANUTENCAO'
            const rota = '/quartos/' + quarto.id
            return (
              <Cartao key={quarto.id} titulo={'Quarto ' + quarto.numero} dados={[
                ['Andar', quarto.andar], ['Situação', rotulo(quarto.situacao)],
                ['Leitos ocupados', quarto.quantidadeAtual + ' de ' + quarto.capacidadeMaxima],
                ['Aceita internação', quarto.possuiVaga ? 'Sim' : 'Não'],
              ]}>
                <Link to={'/internacoes?quartoId=' + quarto.id}>Ver internações</Link>
                <button disabled={operacao.pendente || quarto.quantidadeAtual > 0} onClick={() => operacao.executar(
                  rota + '/manutencao/' + (manutencao ? 'finalizar' : 'iniciar'),
                  { method: 'PATCH' }, manutencao ? 'Manutenção finalizada.' : 'Manutenção iniciada.',
                )}>{manutencao ? 'Finalizar manutenção' : 'Iniciar manutenção'}</button>
                <button disabled={operacao.pendente || quarto.quantidadeAtual > 0} onClick={() => {
                  if (window.confirm('Remover este quarto?')) {
                    operacao.executar(rota, { method: 'DELETE' }, 'Quarto removido.')
                  }
                }}>Remover</button>
              </Cartao>
            )
          })}
        </div>
      </EstadoLista>
    </Pagina>
  )
}
