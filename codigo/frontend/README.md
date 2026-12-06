# Frontend do Sistema Hospitalar

## Executar localmente

Com o backend Spring Boot em execução na porta 8080, entre em `codigo/frontend` e rode:

```sh
npm ci
npm run dev
```


O Vite encaminha chamadas de `/api` para o backend. Para outro endereço no
desenvolvimento ou na prévia, configure `HOSPITAL_API_TARGET` no arquivo
`.env.local` deste diretório. Em produção, configure o servidor para
encaminhar `/api` removendo esse prefixo ou defina `VITE_API_URL` durante o
build para a URL da API. Se o frontend e a API estiverem em origens diferentes,
configure CORS no backend.

```sh
npm run lint
npm run build
```


## Integração da Sprint 3

- As consultas aceitam filtros combinados por paciente, profissional, situação e
  data. O formulário mostra profissionais compatíveis com o tipo e a especialidade.
  A API valida a disponibilidade ao receber o agendamento.
- Internações usam os quartos com vaga retornados pela API. A alta atualiza a
  listagem e o quarto. O histórico inclui quarto, data de entrada e data de saída.
- A fila de emergências ordena da prioridade crítica à baixa.
- O painel calcula os indicadores a partir das listagens da API atual. O período
  se aplica às consultas concluídas e usa a data de agendamento exposta pela API.
- A versão atual do backend armazena registros em memória. Persistência,
  autenticação, controle de sala cirúrgica e validações adicionais de concorrência
  dependem da API. Os formulários exibem os erros retornados pelo servidor.

