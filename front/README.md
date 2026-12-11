# SCAVA — Sistema de Controle de Acesso Veicular (Frontend)

Painel web para monitoramento em tempo real da portaria, gerenciamento de veículos autorizados e auditoria do histórico de acessos. O projeto usa React 19, Vite 6, Tailwind CSS v4 e Lucide React, integrando-se à API REST Java/Spring Boot em `http://localhost:8080/api/v1`.

## Requisitos

- Node.js 18 ou superior e npm.
- Backend SCAVA em execução em `http://localhost:8080`, com CORS habilitado para a origem local do Vite (`http://localhost:5173`).
- Câmera IP (opcional, para visualização ao vivo do stream MJPEG na aba de monitoramento).

## Iniciar a aplicação

Na raiz do projeto, instale as dependências e inicie o servidor de desenvolvimento:

```powershell
npm install
npm run dev
```

A aplicação fica disponível no endereço exibido pelo Vite no terminal (por padrão `http://localhost:5173`). Não há tela de login ou autenticação no painel.

Para gerar o build de produção em `dist/` e pré-visualizá-lo localmente:

```powershell
npm run build
npm run preview
```

## Estrutura do projeto

```text
front/
├── index.html                  # Documento raiz e fontes (Inter e JetBrains Mono)
├── package.json                # Dependências e scripts npm
├── vite.config.js              # Configuração do Vite, React e Tailwind CSS v4
└── src/
    ├── main.jsx                # Ponto de entrada React
    ├── App.jsx                 # Controle das abas, tema claro/escuro e toasts
    ├── index.css               # Variáveis CSS dos temas e estilos globais
    ├── services/
    │   └── api.js              # Cliente HTTP (fetch) e classe ApiError
    ├── utils/
    │   └── formatters.js       # Formatação de data/hora, normalização de logs e CSV
    └── components/
        ├── Header.jsx          # Cabeçalho, navegação em 3 abas e botão de tema
        ├── SimulatorTab.jsx    # Aba Monitoramento (câmera IP, cancela e últimos 5 acessos)
        ├── VehiclesTab.jsx     # Aba Veículos Cadastrados (CRUD e busca)
        ├── HistoryTab.jsx      # Aba Histórico de Acessos (filtros e exportação CSV)
        ├── PlateBadge.jsx      # Exibição estilizada de placa veicular
        ├── StatusBadge.jsx     # Badges LIBERADO / NEGADO e Ativo / Bloqueado
        └── ToastContainer.jsx  # Notificações flutuantes de erro e confirmação
```

## Telas e funcionalidades

### Monitoramento (`SimulatorTab.jsx`)

Layout dividido em duas colunas lado a lado, com a lista dos **5 últimos acessos registrados** logo abaixo:

- **Câmera da Portaria (Ao Vivo):** campo compacto com botão **Conectar** para informar a URL do stream MJPEG (padrão `http://192.168.1.105:8080/video`), exibido em uma tag `<img>`. Em caso de falha (`onError`), mostra o aviso `"Aguardando sinal da câmera IP..."` com botão **Tentar reconectar**.
- **Status da Cancela (Tempo Real):** realiza *polling* a cada 2 segundos em `GET /api/v1/acessos/historico` e avalia o evento mais recente:
  - **CANCELA ABERTA / ACESSO LIBERADO** (verde `#16A34A`): exibido quando o último evento tem status `LIBERADO` e ocorreu nos últimos 10 segundos, mostrando placa, proprietário e data/hora.
  - **CANCELA FECHADA / ACESSO NEGADO** (vermelho `#DC2626`): exibido quando o último evento tem status `NEGADO` e ocorreu nos últimos 10 segundos, mostrando placa lida e data/hora.
  - **AGUARDANDO VEÍCULO** (repouso): estado padrão após 10 segundos sem novos eventos ou quando não há registros, mantendo a última passagem registrada como referência.
- **Testar Placa Manualmente:** botão no rodapé do card de status que abre um campo rápido para simular validações via `POST /api/v1/acessos/validar` sem uso da câmera.

### Veículos Cadastrados (`VehiclesTab.jsx`)

- **Cadastro:** formulário compacto para `placa` (obrigatório, em maiúsculas), `proprietario` (obrigatório), `unidade` (opcional) e `autorizado` (marcado por padrão).
- **Listagem e busca:** filtro em tempo real por placa, proprietário ou unidade.
- **Ações por linha:** *switch* para alternar autorização (`PATCH /api/v1/veiculos/{id}/autorizacao`), modal de edição (`PUT /api/v1/veiculos/{id}`) e modal de confirmação para exclusão (`DELETE /api/v1/veiculos/{id}`).

### Histórico de Acessos (`HistoryTab.jsx`)

- **Filtros por período:** campos `datetime-local` (`dataInicial` e `dataFinal`) convertidos para ISO-8601 sem fuso (`YYYY-MM-DDTHH:mm:ss`), com botões **Filtrar** e **Limpar**.
- **Tabela decrescente:** exibe data/hora formatada (`pt-BR`), placa lida, proprietário (`"Não identificado"` quando nulo) e badge colorido (`LIBERADO` / `NEGADO`).
- **Exportar CSV:** gera e baixa um arquivo `.csv` (UTF-8 com BOM) contendo os registros visíveis na tela.

## Integração com a API

O cliente HTTP em `src/services/api.js` usa a URL base `http://localhost:8080/api/v1`:

| Método e caminho | Finalidade |
| --- | --- |
| `POST /api/v1/acessos/validar` | Validar acesso por placa (`{"placa":"..."}`) no teste manual. |
| `GET /api/v1/acessos/historico` | Consultar histórico de acessos, com `dataInicial` e `dataFinal` opcionais. |
| `GET /api/v1/veiculos` | Listar veículos cadastrados. |
| `POST /api/v1/veiculos` | Cadastrar novo veículo. |
| `PUT /api/v1/veiculos/{id}` | Atualizar dados de veículo existente. |
| `PATCH /api/v1/veiculos/{id}/autorizacao` | Alternar autorização do veículo (`{"autorizado": boolean}`). |
| `DELETE /api/v1/veiculos/{id}` | Excluir veículo cadastrado. |

Erros no formato `{"codigo": 409, "mensagem": "..."}` retornados pelo backend são convertidos em `ApiError` e exibidos em notificações *toast*. Falhas de conexão exibem aviso orientando verificar se o servidor está ativo em `http://localhost:8080`.

## Temas e identidade visual

O botão no cabeçalho alterna entre os temas claro e escuro, persistindo a escolha no `localStorage` (`scava-theme`):

| Token | Tema Claro (Creme) | Tema Escuro (Arroxeado) |
| --- | --- | --- |
| Fundo principal | `#FAF8F1` | `#130F1D` |
| Cards e tabelas | `#FFFFFF` (borda `#EAE5D5`) | `#1C162B` (borda `#2E2545`) |
| Texto principal / secundário | `#1F1D18` / `#6B6659` | `#F4F1FA` / `#A69DB8` |
| Cor principal | `#0D9488` (hover `#0F766E`) | `#2DD4BF` (texto `#130F1D`) |

As cores `#16A34A` (verde) e `#DC2626` (vermelho) são usadas exclusivamente para os status `LIBERADO`/`Ativo` e `NEGADO`/`Bloqueado`.
