const base = (import.meta.env?.VITE_API_URL || '/api').replace(/\/+$/, '')

export function comFiltros(path, filtros) {
  const query = new URLSearchParams()
  for (const [nome, valor] of Object.entries(filtros)) {
    if (valor !== '' && valor != null) query.set(nome, valor)
  }
  return query.size ? path + '?' + query : path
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
    throw new Error(dados?.detail || dados?.message || 'A API retornou o erro ' + resposta.status + '.')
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
