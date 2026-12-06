import { dataBrasileira, rotulo } from '../dadosHospitalares'
import './hospital.css'

export function Pagina({ titulo, acao, children }) {
  return (
    <main className="hospital">
      <header className="hospital-cabecalho">
        <h1>{titulo}</h1>
        {acao}
      </header>
      {children}
    </main>
  )
}

export function EstadoLista({ consulta, atualizar, vazio = 'Nenhum registro encontrado.', children }) {
  if (consulta.carregando) return <p role="status">Carregando…</p>
  if (consulta.erro) {
    return (
      <>
        <p role="alert">{consulta.erro}</p>
        {atualizar && <button type="button" onClick={atualizar}>Tentar novamente</button>}
      </>
    )
  }
  if (!consulta.dados || (Array.isArray(consulta.dados) && !consulta.dados.length)) {
    return <p role="status">{vazio}</p>
  }
  return children
}

export function Retorno({ operacao }) {
  return (
    <>
      {operacao.erro && <p role="alert">{operacao.erro}</p>}
      {operacao.sucesso && <p role="status">{operacao.sucesso}</p>}
    </>
  )
}

function Campos({ campos, valores = {} }) {
  return campos.map(({ nome, titulo, opcoes, chave, ...atributos }) => (
    <label key={chave ?? nome}>
      {titulo}
      {opcoes ? (
        <select name={nome} defaultValue={valores[nome] ?? ''} {...atributos}>
          <option value="">Selecione</option>
          {opcoes.map((opcao) => {
            const item = typeof opcao === 'string' ? { id: opcao, nome: rotulo(opcao) } : opcao
            return <option key={item.id} value={item.id}>{item.nome}</option>
          })}
        </select>
      ) : (
        <input name={nome} defaultValue={atributos.value === undefined ? valores[nome] ?? '' : undefined} {...atributos} />
      )}
    </label>
  ))
}

export function Filtros({ campos, aplicar, valores = {} }) {
  return (
    <form className="hospital-form" onSubmit={(evento) => {
      evento.preventDefault()
      aplicar(Object.fromEntries(new FormData(evento.currentTarget)))
    }}>
      <Campos campos={campos} valores={valores} />
      <button type="submit">Aplicar filtros</button>
    </form>
  )
}

export function Formulario({ campos, valores, titulo, salvar, fechar, pendente, children, bloqueado = false }) {
  return (
    <section className="hospital-painel">
      <h2>{titulo}</h2>
      <form className="hospital-form" onSubmit={(evento) => {
        evento.preventDefault()
        if (bloqueado || pendente) return
        const dados = new FormData(evento.currentTarget)
        for (const campo of campos) {
          const valor = String(dados.get(campo.nome) ?? '').trim()
          if (valor) dados.set(campo.nome, valor)
          else dados.delete(campo.nome)
        }
        const corpo = Object.fromEntries(dados)
        for (const [nome, valor] of Object.entries(corpo)) {
          if (nome.endsWith('Id') || campos.some((campo) => campo.nome === nome && campo.type === 'number')) {
            corpo[nome] = Number(valor)
          }
        }
        salvar(corpo)
      }}>
        <fieldset disabled={pendente}>
          {children}
          <Campos campos={campos} valores={valores} />
          <button type="submit" disabled={bloqueado}>{pendente ? 'Salvando…' : 'Salvar'}</button>
          <button type="button" onClick={fechar}>Cancelar</button>
        </fieldset>
      </form>
    </section>
  )
}

export function Cartao({ titulo, dados, children }) {
  return (
    <article className="hospital-painel">
      <h2>{titulo}</h2>
      <dl>
        {dados.map(([nome, valor]) => (
          <div key={nome}><dt>{nome}</dt><dd>{valor ?? '—'}</dd></div>
        ))}
      </dl>
      {children && <div className="hospital-acoes">{children}</div>}
    </article>
  )
}

export function Atendimentos({ registros, tipo }) {
  if (!registros.length) return <p>Nenhum registro.</p>
  return (
    <ul className="hospital-historico">
      {registros.map((registro) => (
        <li key={registro.id}>
          {tipo === 'internacoes'
            ? ['Quarto ' + registro.quartoNumero, 'Entrada ' + dataBrasileira(registro.dataEntrada),
              registro.dataAlta ? 'Alta ' + dataBrasileira(registro.dataAlta) : 'Em internação'].join(' · ')
            : [registro.motivo || registro.descricao || rotulo(registro.prioridade),
              registro.dataHora || registro.dataHoraPrevista
                ? dataBrasileira(registro.dataHora || registro.dataHoraPrevista) : null,
              rotulo(registro.situacao)].filter(Boolean).join(' · ')}
        </li>
      ))}
    </ul>
  )
}
