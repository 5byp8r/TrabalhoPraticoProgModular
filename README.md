# Sistema Hospitalar

Os avanços tecnológicos têm transformado significativamente a gestão de instituições de saúde, permitindo maior controle sobre atendimentos, prontuários e processos internos. Hospitais modernos necessitam de sistemas capazes de organizar informações de pacientes, profissionais da saúde, consultas, internações e demais procedimentos realizados diariamente.

Um hospital de médio porte decidiu substituir seus registros manuais por um sistema informatizado que permita centralizar e gerenciar todas as informações relacionadas aos atendimentos realizados. O objetivo é melhorar a organização dos dados, reduzir erros operacionais e fornecer informações confiáveis para apoio às atividades administrativas e médicas.

Para atender essa necessidade, foi desenvolvido um Sistema de Informação Hospitalar utilizando conceitos avançados de Programação Orientada a Objetos (POO), arquitetura em camadas e desenvolvimento de APIs.

## Integrantes

- Davi Emanuel Moreira Sollar
- Francisco Berutti
- Gabriel do Carmo Assis
- Lukas Nathan Matos Candeia

## Visão geral

O sistema é dividido em duas aplicações:

| Parte | Tecnologias | Situação |
| --- | --- | --- |
| **Backend** (`codigo/backend`) | Java 21, Spring Boot 4.1.2, Spring Data JPA, Bean Validation, PostgreSQL (Supabase), Maven | API REST funcional, com persistência em banco |
| **Frontend** (`codigo/frontend`) | React 19, React Router 7, Vite 8 | Integrado à API REST (proxy `/api` do Vite); telas para todos os módulos |

### Funcionalidades do backend

- Cadastro, consulta, edição e exclusão de **pacientes**, com histórico médico consolidado.
- Cadastro de **profissionais de saúde** de três categorias: clínico geral, especialista (com especialidade) e cirurgião (com área cirúrgica).
- **Consultas** de rotina e especializadas, com encaminhamento, reagendamento, controle de situação e observações.
- **Atendimentos de emergência** com fila ordenada por prioridade.
- **Procedimentos cirúrgicos** com início/fim efetivos e observações pré e pós-operatórias.
- **Quartos** (capacidade, manutenção, ocupação) e **internações** (admissão, alta, observações).
- Verificação de **conflitos de agenda** de médicos e pacientes.

## Estrutura do repositório

```text
.
├── README.md
├── codigo/
│   ├── backend/            # API Spring Boot (pacote br.com.hospital)
│   │   ├── pom.xml
│   │   └── src/
│   │       ├── main/java/br/com/hospital/
│   │       │   ├── application/   # classe de inicialização
│   │       │   ├── controller/    # endpoints REST, DTOs e tratamento de erros
│   │       │   ├── service/       # regras de aplicação e transações
│   │       │   ├── repository/    # interfaces Spring Data JPA
│   │       │   └── model/         # entidades de domínio, enums e exceções
│   │       ├── main/resources/application.properties
│   │       └── test/              # testes unitários
│   └── frontend/           # aplicação React (Vite)
│       └── src/
│           ├── pages/             # telas e CSS de cada tela
│           ├── hooks/             # usePageStyles
│           └── assets/
└── docs/                   # documentação (veja abaixo)
```

## Como executar (resumo)

Pré-requisitos: JDK 21+, Node.js e acesso a um PostgreSQL com o schema do sistema já criado. Antes de rodar o backend, crie o arquivo `codigo/backend/.env` com as credenciais do banco (veja [docs/desenvolvimento.md](docs/desenvolvimento.md)).

### Backend e frontend juntos (recomendado)

O frontend tem um script que sobe as duas aplicações de uma vez (via `concurrently`):

```bash
cd codigo/frontend
npm install

# Linux / macOS
npm run dev:all

# Windows
npm run dev:all:windows
```

Isso executa, em paralelo:

- **BACK** — `spring-boot:run` pelo Maven Wrapper (`./mvnw` ou `mvnw.cmd` no Windows), backend na porta **8080**;
- **FRONT** — `vite` (frontend na porta **5173**, com proxy `/api` apontando para o backend).

### Separadamente

```bash
# Backend (porta padrão 8080)
cd codigo/backend
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run

# Frontend (porta padrão do Vite: 5173)
cd codigo/frontend
npm install
npm run dev
```

O passo a passo completo, incluindo o arquivo `.env`, está em [docs/desenvolvimento.md](docs/desenvolvimento.md).

## Documentação

| Documento | Conteúdo |
| --- | --- |
| [docs/arquitetura.md](docs/arquitetura.md) | Camadas, pacotes, hierarquia de classes, fluxo de uma requisição e decisões de projeto |
| [docs/regras-de-negocio.md](docs/regras-de-negocio.md) | Regras e máquinas de estado de cada entidade |
| [docs/api.md](docs/api.md) | Referência de todos os endpoints, corpos de requisição, filtros e códigos de erro |
| [docs/banco-de-dados.md](docs/banco-de-dados.md) | Mapeamento entidade-tabela e script do banco |
| [docs/desenvolvimento.md](docs/desenvolvimento.md) | Configuração do ambiente, testes, estado atual e limitações conhecidas |
| [docs/Cartões_CRC.md](docs/Cart%C3%B5es_CRC.md) | Cartões CRC da modelagem inicial |
| [docs/diagramas/](docs/diagramas/) | Diagrama de classes e modelo de domínio (imagens e arquivo `.asta`) |

> **Documentos históricos:** `docs/ModelsSprint2.md` e `docs/ServicesSprint2.md` descrevem a Sprint 2, quando os services usavam dados em memória (`DadosHospitalares`). Essa classe não existe mais; para o estado atual, use os documentos da tabela acima.
