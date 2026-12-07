# Guia de desenvolvimento

## Pré-requisitos

| Ferramenta | Versão | Uso |
| --- | --- | --- |
| JDK | 21 ou superior | Backend (`java.version` = 21 no `pom.xml`) |
| Maven | opcional | O projeto inclui o Maven Wrapper (`mvnw` / `mvnw.cmd`) |
| Node.js + npm | versão compatível com Vite 8 | Frontend |
| PostgreSQL | acesso a uma instância com o schema criado | Banco (o projeto usa o Supabase; veja [banco-de-dados.md](banco-de-dados.md)) |

## Backend

### 1. Configurar o banco

Crie o arquivo `codigo/backend/.env` (ele é ignorado pelo Git) com as credenciais:

```properties
SUPABASE_DB_URL=jdbc:postgresql://aws-0-us-east-2.pooler.supabase.com:5432/postgres
SUPABASE_DB_USER=postgres.pfkwfxxtppkagqbsgfjq
SUPABASE_DB_PASSWORD=CQTUP2xx2gJ5qF
```

> A conexão usa o **pooler (Supavisor)** do Supabase, não o host direto. Detalhes e justificativa em [banco-de-dados.md](banco-de-dados.md#configuração-da-conexão).

O `application.properties` importa esse arquivo com `spring.config.import=optional:file:.env[.properties]`, então ele é lido a partir do **diretório de execução**: rode os comandos dentro de `codigo/backend`. As mesmas variáveis também podem ser definidas no ambiente do sistema.

Antes da primeira execução, o schema precisa existir no banco (veja [banco-de-dados.md](banco-de-dados.md)).

### 2. Executar

```bash
cd codigo/backend
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

A API fica em `http://localhost:8080`. Se a aplicação não subir, as causas mais comuns são:

| Sintoma | Causa provável |
| --- | --- |
| Erro de URL/driver ou `${SUPABASE_DB_URL}` não resolvido | `.env` ausente, fora do diretório de execução ou sem as três variáveis |
| `Schema-validation: missing table` ou `wrong column type` | Tabelas não criadas ou diferentes das entidades (`ddl-auto=validate`) |
| Falha de autenticação ou timeout na conexão | Credenciais incorretas ou rede sem acesso ao Supabase |

### 3. Gerar o pacote

```bash
./mvnw package
```

## Frontend

```bash
cd codigo/frontend
npm install
npm run dev        # servidor de desenvolvimento (porta padrão do Vite: 5173)
npm run build      # gera a versão de produção em dist/
npm run lint       # ESLint
npm run preview    # serve o build localmente
```

O frontend consome a API por caminhos `/api/*`. O `vite.config.js` define um **proxy** que encaminha `/api` para o backend (variável `HOSPITAL_API_TARGET`, padrão `http://localhost:8080`) e remove o prefixo `/api` antes de repassar. Assim, não é preciso configurar CORS no backend durante o desenvolvimento. Para apontar o frontend a um backend em outra porta (por exemplo 8081):

```bash
# PowerShell
$env:HOSPITAL_API_TARGET="http://localhost:8081"; npm run dev
```

O cliente HTTP fica em `src/api.js` (`api`, `comFiltros`, `ErroApi`) e o hook `src/hooks/useApi.js` carrega dados nas telas. A base pode ser sobrescrita por `VITE_API_URL` (padrão `/api`).

### Estrutura

| Caminho | Conteúdo |
| --- | --- |
| `src/main.jsx` | Ponto de entrada; renderiza `App`. |
| `src/App.jsx` | Barra de navegação e rotas, com carregamento sob demanda (`lazy`/`Suspense`). |
| `src/pages/*.jsx` | Uma tela por rota. |
| `src/pages/css/*.css` | Estilo de cada tela. |
| `src/hooks/usePageStyles.js` | Hook que injeta a folha de estilo da tela ao montá-la e a remove ao sair. |
| `src/assets/` | Imagens. |

### Rotas

| Rota | Tela | Conteúdo atual |
| --- | --- | --- |
| `/` | Início | Boas-vindas e atalhos |
| `/pacientes` | Pacientes | Lista com busca, cadastro, edição e remoção, integrada à API |
| `/proSaude` | Profissionais de saúde | Lista e cadastro de profissionais |
| `/internacoes` | Internações | Lista, internar e dar alta |
| `/consultas` | Consultas | Agendamento (rotina/especializada), encaminhamento e controle de situação |
| `/emergencias` | Emergências | Fila de emergências ordenada por prioridade; iniciar/concluir |
| `/procedimentos` | Procedimentos cirúrgicos | Agendamento e acompanhamento de procedimentos |
| `/indicadores` | Indicadores | Painel gerencial (consultas, atendimentos por modalidade, ocupação) |
| `/quartos` | Quartos | Lista com status, vagas e manutenção |
| `/login` | Login | Formulário de e-mail e senha (sem backend de autenticação) |

Todas as telas de dados consomem a API via `useApi`/`api.js`.

## Testes

```bash
cd codigo/backend
./mvnw test                                              # suíte completa
./mvnw '-Dtest=br.com.hospital.model.*Test' test         # apenas os models (PowerShell: aspas simples como mostrado)
```

| Arquivo | Escopo | Depende de |
| --- | --- | --- |
| `model/ConsultaTest`, `InternacaoTest`, `ProcedimentoCirurgicoTest`, `AtendimentoEmergenciaTest`, `HistoricosTest` | Regras de domínio: transições de estado, especialidades, capacidade e manutenção de quartos, horários cirúrgicos | Apenas JUnit (sem Spring nem banco) |
| `model/ModelFixtures` | Objetos auxiliares para os testes | n/a |
| `BackendApplicationTests` | Verifica se o contexto Spring sobe e se os oito services são encontrados | Banco acessível com o schema válido |
| `service/ServicesTest` | Testes dos services | **Desatualizado** (veja abaixo) |

## Limitações conhecidas

Estado do projeto na data desta documentação:

1. **`ServicesTest` não compila.** Ele ainda instancia `DadosHospitalares` e chama `new PacienteService(dados)`, mas essa classe foi removida e os services agora recebem repositories no construtor. Como o Maven compila todos os testes antes de executar qualquer um, isso impede `mvn test`, inclusive dos testes de model, até que o arquivo seja reescrito (por exemplo, com `@DataJpaTest` ou mocks dos repositories).
2. **`BackendApplicationTests` exige banco real**, pois sobe o contexto completo com `ddl-auto=validate`.
3. **O frontend está integrado à API.** As telas consomem os endpoints REST via `api.js`/`useApi` (chamadas `fetch` para `/api/*`). O formulário de login ainda é apenas visual (sem backend de autenticação).
4. **Sem autenticação e autorização.** O backend não usa Spring Security; todos os endpoints são públicos. A classe `Usuario` prevista nos [cartões CRC](Cart%C3%B5es_CRC.md) não foi implementada.
5. **CORS resolvido por proxy em desenvolvimento.** O frontend (porta 5173) chama o backend através do proxy `/api` do `vite.config.js`, então não há configuração de CORS no Spring. Num deploy com origens distintas sem proxy, o CORS precisaria ser configurado no backend.
6. **Filtros em memória.** As listagens de pacientes, profissionais, consultas, internações e quartos carregam todos os registros do banco e filtram em Java. Funciona para volumes pequenos, mas não escala.
7. **Sem paginação nem controle de concorrência explícito.** A atomicidade depende das transações do JPA; não há restrições `UNIQUE`/`EXCLUDE` no mapeamento para impedir dois agendamentos simultâneos no mesmo horário.
8. **Frontend cobre todas as modalidades.** Há telas para pacientes, profissionais, consultas, emergências, procedimentos cirúrgicos, internações, quartos e indicadores gerenciais.
9. **Documentos históricos.** `ModelsSprint2.md` e `ServicesSprint2.md` descrevem a versão em memória e estão desatualizados em relação ao código.
10. **Tipos de quarto** são mencionados no enunciado, mas o modelo (e o diagrama) não os definem; existem apenas número, andar, capacidade e situação.

## Fluxo de trabalho com Git

O repositório usa branches por funcionalidade (por exemplo `feature/implementar-db`, `GbException`, `preparar-frontend`) integradas à `main` por Pull Request.
