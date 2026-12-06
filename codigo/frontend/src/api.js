const base = (import.meta.env?.VITE_API_URL || '/api').replace(/\/+$/, '')

export function comFiltros(path, filtros) {
  const query = new URLSearchParams()
  for (const [nome, valor] of Object.entries(filtros)) {
    if (valor !== '' && valor != null) query.set(nome, valor)
  }
  return query.size ? path + '?' + query : path
}

const mensagensHttp = {
  400: 'Confira os dados informados.',
  404: 'O registro solicitado não foi encontrado.',
  409: 'A operação entrou em conflito com o estado atual dos registros.',
  422: 'Os dados informados não atendem às regras do sistema.',
}

export class ErroApi extends Error {
  constructor(status, problema) {
    super(problema?.detail || problema?.message || mensagensHttp[status] || 'A API retornou o erro ' + status + '.')
    this.name = 'ErroApi'
    this.status = status
  }
}

export async function api(path, { method = 'GET', body, signal } = {}) {
  let resposta
  try {
    resposta = await fetch(base + path, {
      method,
      signal,
      headers: {
        Accept: 'application/json, application/problem+json',
        ...(body !== undefined && { 'Content-Type': 'application/json' }),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch (erro) {
    if (erro.name === 'AbortError') throw erro
    throw new Error('Não foi possível conectar à API do hospital.')
  }

  const json = resposta.headers.get('content-type')?.includes('json')
  const dados = json ? await resposta.json().catch(() => null) : null

  if (!resposta.ok) {
    throw new ErroApi(resposta.status, dados)
  }
  if (resposta.status === 204) return null
  if (dados === null) throw new Error('A API retornou uma resposta inválida.')
  return dados
}

export async function listarProcedimentos(path, opcoes) {
  const cirurgioes = await api(path, opcoes)
  const listas = await Promise.all(cirurgioes.map(({ id }) => api('/profissionais/' + id + '/procedimentos', opcoes)))
  return listas.flat()
}
