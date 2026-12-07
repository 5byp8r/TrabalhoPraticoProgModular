import { useState } from 'react'
import { Link } from 'react-router-dom'
import { comFiltros } from '../api'
import { Cartao, EstadoLista, Filtros, Formulario, Pagina, Retorno } from '../components/Hospital'
import { rotulo, tiposProfissional } from '../dadosHospitalares'
import { useApi, useOperacoes } from '../hooks/useApi'

const campos = [
  { nome: 'nome', titulo: 'Nome', required: true },
  { nome: 'telefone', titulo: 'Telefone', type: 'tel', required: true },
  { nome: 'email', titulo: 'E-mail', type: 'email', required: true },
]

export default function ProSaude() {
  const [filtros, setFiltros] = useState({})
  const [edicao, setEdicao] = useState(null)
  const [tipo, setTipo] = useState('CLINICO_GERAL')
  const operacao = useOperacoes()
  const lista = useApi(comFiltros('/profissionais', filtros), operacao.revisao)
  const especialidades = useApi('/profissionais/especialidades', operacao.revisao)
  const filtrosCampos = [
    { nome: 'busca', titulo: 'Nome ou registro' },
    { nome: 'tipo', titulo: 'Tipo', opcoes: tiposProfissional },
    { nome: 'especialidade', titulo: 'Especialidade', opcoes: especialidades.dados ?? [] },
  ]
  const cadastro = [...campos, { nome: 'registroProfissional', titulo: 'Registro profissional', required: true }]
  if (tipo === 'ESPECIALISTA') {
    cadastro.push({ nome: 'especialidade', titulo: 'Especialidade', opcoes: especialidades.dados ?? [], required: true })
  }
  if (tipo === 'CIRURGIAO') cadastro.push({ nome: 'areaCirurgica', titulo: 'Área cirúrgica', required: true })

  return (
    <Pagina titulo="Profissionais de saúde" acao={
      <button disabled={operacao.pendente} onClick={() => { setTipo('CLINICO_GERAL'); setEdicao({}) }}>
        Novo profissional
      </button>
    }>
      <Filtros campos={filtrosCampos} aplicar={setFiltros} />
      <Retorno operacao={operacao} />
      {edicao && (
        <Formulario key={edicao.id ?? 'novo'} titulo={edicao.id ? 'Editar profissional' : 'Novo profissional'}
          campos={edicao.id ? campos : cadastro} valores={edicao} pendente={operacao.pendente}
          bloqueado={!edicao.id && tipo === 'ESPECIALISTA' && !especialidades.dados?.length}
          fechar={() => setEdicao(null)} salvar={(body) => operacao.executar(
            edicao.id ? '/profissionais/' + edicao.id : '/profissionais',
            { method: edicao.id ? 'PUT' : 'POST', body: edicao.id ? body : { ...body, tipo } },
            'Profissional salvo.', () => setEdicao(null),
          )}>
          {!edicao.id && (
            <label>
              Tipo
              <select value={tipo} onChange={(evento) => setTipo(evento.target.value)}>
                {tiposProfissional.map((item) => <option key={item} value={item}>{rotulo(item)}</option>)}
              </select>
            </label>
          )}
          {!edicao.id && tipo === 'ESPECIALISTA' && (
            <EstadoLista consulta={especialidades} atualizar={operacao.atualizar}>{null}</EstadoLista>
          )}
        </Formulario>
      )}
      <EstadoLista consulta={lista} atualizar={operacao.atualizar}>
        <div className="hospital-grade">
          {lista.dados?.map((profissional) => (
            <Cartao key={profissional.id} titulo={profissional.nome} dados={[
              ['Registro', profissional.registroProfissional], ['Tipo', rotulo(profissional.tipo)],
              ['Especialidade ou área', profissional.areaCirurgica || rotulo(profissional.especialidade)],
              ['Telefone', profissional.telefone], ['E-mail', profissional.email],
            ]}>
              <button onClick={() => setEdicao(profissional)} disabled={operacao.pendente}>Editar</button>
              <button disabled={operacao.pendente} onClick={() => {
                if (window.confirm('Remover este profissional?')) operacao.executar(
                  '/profissionais/' + profissional.id, { method: 'DELETE' }, 'Profissional removido.',
                  () => { if (edicao?.id === profissional.id) setEdicao(null) },
                )
              }}>Remover</button>
              {profissional.tipo === 'CIRURGIAO' && (
                <Link to={'/procedimentos?cirurgiaoId=' + profissional.id}>Ver procedimentos</Link>
              )}
            </Cartao>
          ))}
        </div>
      </EstadoLista>
    </Pagina>
  )
}
