import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { comFiltros } from '../api'
import { Cartao, EstadoLista, Filtros, Formulario, Pagina, Retorno } from '../components/Hospital'
import { dataBrasileira } from '../dadosHospitalares'
import { useApi, useOperacoes } from '../hooks/useApi'

const observacoes = { nome: 'observacoes', titulo: 'Observações' }
const dataAlta = { nome: 'dataAlta', titulo: 'Data da alta', type: 'date', required: true }

export default function Internacoes() {
  const [filtros, setFiltros] = useSearchParams()
  const [formulario, setFormulario] = useState(null)
  const operacao = useOperacoes()
  const lista = useApi(comFiltros('/internacoes', Object.fromEntries(filtros)), operacao.revisao)
  const pacientes = useApi('/pacientes', operacao.revisao)
  const quartos = useApi('/quartos', operacao.revisao)
  const vagas = useApi(formulario?.tipo === 'nova' ? '/quartos?somenteComVaga=true' : null, operacao.revisao)
  const profissionais = useApi(formulario?.tipo === 'nova' ? '/profissionais' : null, operacao.revisao)
  const quartosOpcoes = (quartos.dados ?? []).map((quarto) => ({ id: quarto.id, nome: 'Quarto ' + quarto.numero }))
  const campoPaciente = { nome: 'pacienteId', titulo: 'Paciente', opcoes: pacientes.dados ?? [] }
  const camposFiltro = [
    campoPaciente,
    { nome: 'quartoId', titulo: 'Quarto', opcoes: quartosOpcoes },
    { nome: 'ativas', titulo: 'Situação', opcoes: [{ id: 'true', nome: 'Somente internações ativas' }] },
  ]

  const camposNova = [
    { ...campoPaciente, required: true },
    { nome: 'responsavelId', titulo: 'Profissional responsável', opcoes: profissionais.dados ?? [], required: true },
    { nome: 'quartoId', titulo: 'Quarto com vaga', required: true, opcoes: (vagas.dados ?? []).map((quarto) => ({
      id: quarto.id, nome: 'Quarto ' + quarto.numero + ' (' + (quarto.capacidadeMaxima - quarto.quantidadeAtual) + ' vaga(s))',
    })) },
    { nome: 'dataEntrada', titulo: 'Data de entrada', type: 'date' },
    { nome: 'previsaoAlta', titulo: 'Previsão de alta', type: 'date' },
    observacoes,
  ]
  const fechar = () => setFormulario(null)

  return (
    <Pagina titulo="Internações" acao={
      <button onClick={() => setFormulario({ tipo: 'nova' })} disabled={operacao.pendente}>Nova internação</button>
    }>
      <Filtros key={filtros.toString() + ':' + Boolean(pacientes.dados) + ':' + Boolean(quartos.dados)}
        campos={camposFiltro} valores={Object.fromEntries(filtros)} aplicar={setFiltros} />
      <Retorno operacao={operacao} />
      {formulario?.tipo === 'nova' && (
        <Formulario titulo="Nova internação" campos={camposNova}
          bloqueado={![pacientes, profissionais, vagas].every((item) => item.dados?.length)}
          pendente={operacao.pendente} fechar={fechar}
          salvar={(body) => operacao.executar('/internacoes', { method: 'POST', body }, 'Internação registrada.', fechar)}>
          <EstadoLista consulta={pacientes} atualizar={operacao.atualizar} vazio="Cadastre um paciente para continuar." />
          <EstadoLista consulta={profissionais} atualizar={operacao.atualizar} vazio="Cadastre um profissional para continuar." />
          <EstadoLista consulta={vagas} atualizar={operacao.atualizar} vazio="Nenhum quarto com vaga." />
        </Formulario>
      )}
      {formulario?.tipo === 'alta' && (
        <Formulario key={formulario.registro.id} titulo={'Registrar alta de ' + formulario.registro.pacienteNome}
          campos={[{ ...dataAlta, min: formulario.registro.dataEntrada }]} pendente={operacao.pendente}
          fechar={fechar} salvar={(dados) => operacao.executar(
            comFiltros('/internacoes/' + formulario.registro.id + '/alta', dados),
            { method: 'PATCH' }, 'Alta registrada.', fechar,
          )} />
      )}
      {formulario?.tipo === 'observacoes' && (
        <Formulario key={formulario.registro.id} titulo={'Observações de ' + formulario.registro.pacienteNome}
          campos={[{ ...observacoes, required: true }]} valores={formulario.registro} pendente={operacao.pendente}
          fechar={fechar} salvar={(body) => operacao.executar(
            '/internacoes/' + formulario.registro.id + '/observacoes',
            { method: 'PUT', body }, 'Observações salvas.', fechar,
          )} />
      )}
      <EstadoLista consulta={lista} atualizar={operacao.atualizar} vazio="Nenhuma internação encontrada.">
        <div className="hospital-grade">
          {lista.dados?.map((registro) => (
            <Cartao key={registro.id} titulo={registro.pacienteNome} dados={[
              ['Quarto', registro.quartoNumero], ['Responsável', registro.responsavelNome],
              ['Entrada', dataBrasileira(registro.dataEntrada)], ['Previsão de alta', dataBrasileira(registro.previsaoAlta)],
              ['Alta', !registro.dataAlta ? 'Em internação' : dataBrasileira(registro.dataAlta)],
              ['Observações', registro.observacoes],
            ]}>
              {!registro.dataAlta && <button disabled={operacao.pendente}
                onClick={() => setFormulario({ tipo: 'alta', registro })}>Registrar alta</button>}
              <button disabled={operacao.pendente}
                onClick={() => setFormulario({ tipo: 'observacoes', registro })}>Editar observações</button>
            </Cartao>
          ))}
        </div>
      </EstadoLista>
    </Pagina>
  )
}
