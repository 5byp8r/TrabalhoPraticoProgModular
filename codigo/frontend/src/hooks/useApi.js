import { useEffect, useRef, useState } from 'react'
import { api } from '../api'

export function useApi(path, revisao = 0, carregar = api) {
  const [resultado, setResultado] = useState(null)

  useEffect(() => {
    if (!path) return undefined

    const controle = new AbortController()
    carregar(path, { signal: controle.signal }).then(
      (dados) => {
        if (!controle.signal.aborted) setResultado({ path, revisao, dados })
      },
      (erro) => {
        if (!controle.signal.aborted) setResultado({ path, revisao, erro: erro.message })
      },
    )
    return () => controle.abort()
  }, [path, revisao, carregar])

  if (!path) return {}
  return resultado?.path === path && resultado.revisao === revisao
    ? resultado
    : { carregando: true }
}

export function useOperacoes() {
  const [revisao, setRevisao] = useState(0)
  const [estado, setEstado] = useState({})
  const enviando = useRef(false)
  const atualizar = () => setRevisao((valor) => valor + 1)

  async function executar(path, opcoes, sucesso, aoConcluir) {
    if (enviando.current) return
    enviando.current = true
    setEstado({ pendente: true })
    try {
      await api(path, opcoes)
      setEstado({ sucesso })
      aoConcluir?.()
      atualizar()
    } catch (erro) {
      setEstado({ erro: erro.message })
      if (erro.status === 409 || erro.status === 422) atualizar()
    } finally {
      enviando.current = false
    }
  }

  return { ...estado, revisao, executar, atualizar }
}
