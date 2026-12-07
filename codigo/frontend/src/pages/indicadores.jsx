import { useState } from 'react'
import { listarProcedimentos } from '../api'
import { Cartao, EstadoLista, Filtros, Pagina } from '../components/Hospital'
import { resumoIndicadores } from '../dadosHospitalares'
import { useApi } from '../hooks/useApi'

const periodo = [
  { nome: 'inicio', titulo: 'Data inicial das consultas', type: 'date' },
  { nome: 'fim', titulo: 'Data final das consultas', type: 'date' },
]

export default function Indicadores() {
  const [filtros, setFiltros] = useState({})
  const [revisao, setRevisao] = useState(0)
  const consultas = useApi('/consultas?situacao=CONCLUIDA', revisao)
  const emergencias = useApi('/consultas/emergencias', revisao)
  const procedimentos = useApi('/profissionais?tipo=CIRURGIAO', revisao, listarProcedimentos)
  const quartos = useApi('/quartos', revisao)
  const profissionais = useApi('/profissionais', revisao)
  const fontes = [consultas, emergencias, procedimentos, quartos, profissionais]
  const erro = fontes.find((fonte) => fonte.erro)
  const disponivel = fontes.every((fonte) => fonte.dados)
  const consulta = erro ?? { carregando: !disponivel, dados: disponivel }
  const periodoValido = !filtros.inicio || !filtros.fim || filtros.inicio <= filtros.fim
  const total = disponivel && resumoIndicadores({
    consultas: consultas.dados, emergencias: emergencias.dados,
    procedimentos: procedimentos.dados, quartos: quartos.dados,
    profissionais: profissionais.dados, ...filtros,
  })

  return (
    <Pagina titulo="Indicadores" acao={<button onClick={() => setRevisao((valor) => valor + 1)}>Atualizar dados</button>}>
      <Filtros campos={periodo} aplicar={setFiltros} />
      {!periodoValido && <p role="alert">A data inicial deve ser anterior ou igual à data final.</p>}
      <EstadoLista consulta={consulta} atualizar={() => setRevisao((valor) => valor + 1)}>
        {total && (
          <div className="hospital-grade">
            {periodoValido && <Cartao titulo="Consultas no período" dados={[['Concluídas', total.consultasRealizadas]]} />}
            <Cartao titulo="Atendimentos concluídos por modalidade" dados={[
              ['Rotina', total.modalidades.rotina], ['Especializada', total.modalidades.especializada],
              ['Emergência', total.modalidades.emergencia], ['Cirurgia', total.modalidades.cirurgia],
            ]} />
            <Cartao titulo="Quartos" dados={[
              ['Com vaga', total.quartosComVaga], ['Com todos os leitos ocupados', total.quartosOcupados],
            ]} />
            <section className="hospital-painel">
              <h2>Atendimentos concluídos por profissional</h2>
              {total.porProfissional.length ? (
                <dl>{total.porProfissional.map(({ id, nome, total: quantidade }) => (
                  <div key={id}><dt>{nome}</dt><dd>{quantidade}</dd></div>
                ))}</dl>
              ) : <p>Nenhum profissional cadastrado.</p>}
            </section>
          </div>
        )}
      </EstadoLista>
    </Pagina>
  )
}
