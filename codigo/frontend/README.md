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
  data. Consultas especializadas e encaminhamentos consultam
  `GET /profissionais/disponiveis?especialidade=...&horario=...` antes de selecionar
  o especialista. A API valida novamente as regras ao receber o agendamento.
- Internações usam os quartos com vaga retornados pela API. A tela de quartos
  consulta `GET /quartos/{id}/internacoes` para a ocupação atual. O histórico
  inclui quarto, data de entrada e data de alta, que identifica o fim da internação.
- A fila usa a ordem de prioridade retornada por
  `GET /consultas/emergencias?aguardando=true`. Use o filtro de situação para
  consultar os atendimentos iniciados.
- Erros da API usam `ProblemDetail`. A interface exibe a mensagem do servidor
  e atualiza as consultas após conflitos (409) ou incompatibilidades (422).
- O painel agrega as listagens disponíveis. O período se aplica às consultas
  concluídas e usa a data de agendamento exposta pela API.

A migração para PostgreSQL é responsabilidade do backend. O documento de
arquitetura define regras de conflito de sala e processamento de indicadores no
backend, mas não especifica um campo de sala no DTO nem um endpoint de
indicadores. O formulário de procedimentos usa os campos aceitos pela API
atual.

