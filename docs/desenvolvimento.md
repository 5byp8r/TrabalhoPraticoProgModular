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
| `/pacientes` | Pacientes | Lista com busca, edição e remoção (visual) |
| `/proSaude` | Profissionais de saúde | Lista de profissionais |
| `/internacoes` | Internações | Lista de internações |
| `/consultas` | Consultas | Agendamento e lista de consultas |
| `/quartos` | Quartos | Lista com status e pacientes por quarto |
| `/login` | Login | Formulário de e-mail e senha |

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
3. **O frontend não está integrado à API.** As telas usam dados fixos escritos no código e não há nenhuma chamada HTTP (`fetch`/`axios`). O formulário de login apenas guarda os valores no estado local.
4. **Sem autenticação e autorização.** O backend não usa Spring Security; todos os endpoints são públicos. A classe `Usuario` prevista nos [cartões CRC](Cart%C3%B5es_CRC.md) não foi implementada.
5. **Sem CORS.** Para o frontend (porta 5173) chamar o backend (porta 8080) no navegador, será necessário configurar CORS no Spring ou um proxy no `vite.config.js` (hoje só existe o plugin do React).
6. **Filtros em memória.** As listagens de pacientes, profissionais, consultas, internações e quartos carregam todos os registros do banco e filtram em Java. Funciona para volumes pequenos, mas não escala.
7. **Sem paginação nem controle de concorrência explícito.** A atomicidade depende das transações do JPA; não há restrições `UNIQUE`/`EXCLUDE` no mapeamento para impedir dois agendamentos simultâneos no mesmo horário.
8. **Módulos do frontend sem telas para** emergências e procedimentos cirúrgicos, embora o backend já os suporte.
9. **Documentos históricos.** `ModelsSprint2.md` e `ServicesSprint2.md` descrevem a versão em memória e estão desatualizados em relação ao código.
10. **Tipos de quarto** são mencionados no enunciado, mas o modelo (e o diagrama) não os definem; existem apenas número, andar, capacidade e situação.

## Fluxo de trabalho com Git

O repositório usa branches por funcionalidade (por exemplo `feature/implementar-db`, `GbException`, `preparar-frontend`) integradas à `main` por Pull Request.
