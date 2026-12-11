---
sessionId: session-261207-153809-1g0y
---

# Requisitos

### Objetivo
Disponibilizar documentação interativa Swagger/OpenAPI para a API SCAV e um guia de uso em português, preservando o pacote `br.edu.utfpr.scava` e os contratos existentes.

### Escopo
- Oferecer Swagger UI em `/swagger-ui/index.html` e a especificação OpenAPI em `/v3/api-docs`, sem exigir autenticação adicional.
- Documentar os seis endpoints de veículos e os dois de acessos, incluindo parâmetros, exemplos, respostas e erros efetivamente retornados.
- Criar `README.md` com instruções para iniciar PostgreSQL e aplicação, acessar a documentação, executar exemplos e rodar testes.
- Explicar que as operações interativas alteram dados reais e que a documentação fica acessível sem autenticação; não implementar segurança ou modificar as regras de negócio.

# Projeto técnico

### Situação atual e decisões
- `pom.xml` usa Java 17, Spring Boot `4.2.0` e Spring MVC; ainda não há dependência OpenAPI. Adicionar `org.springdoc:springdoc-openapi-starter-webmvc-ui`, fixando uma versão publicada comprovadamente compatível com essa versão do Boot e Java 17; validar a resolução e inicialização. Se não existir versão compatível, interromper e comunicar o bloqueio em vez de trocar o framework silenciosamente.
- `VeiculoController` e `AcessoController` delegam às camadas de serviço, enquanto `ApiExceptionHandler` produz `ApiError(codigo, mensagem)`. Usar a geração OpenAPI do springdoc e anotações nos controllers e modelos necessários, sem alterar endpoints, serviços ou respostas.
- Expor metadados da API por uma configuração Spring dentro do pacote existente; manter os caminhos padrão do springdoc e o servidor relativo à origem da aplicação.
- `HELP.md` contém apenas documentação genérica do gerador; acrescentar um guia próprio em `README.md` sem removê-lo.

### Fluxo da documentação
```mermaid
graph LR
  U[Usuário] --> UI[Swagger UI]
  UI --> O[OpenAPI JSON]
  O --> C[Controllers e esquemas]
  UI --> API[Endpoints SCAV]
```

### Contratos a documentar
- Veículos: `POST /api/v1/veiculos` retorna `201` e `Location`; `GET` da coleção e `GET /{id}`, `PUT /{id}` e `PATCH /{id}/autorizacao` retornam `200`; `DELETE /{id}` retorna `204` sem corpo. Descrever `400`, `404` e `409` nas operações pertinentes.
- Placas são normalizadas para maiúsculas sem espaços ou traços; `placa` e `proprietario` são obrigatórios. `autorizado` omitido assume `true` no cadastro e preserva o valor atual na atualização.
- `POST /api/v1/acessos/validar` recebe `{"placa":"ABC1D23"}` e retorna `200` com `placa`, `proprietario` e `unidade`; documentar `400`, `403` para negação ou consulta indisponível e `503` quando a liberação não puder ser auditada.
- `GET /api/v1/acessos/historico` devolve registros em ordem decrescente; `dataInicial` e `dataFinal` são opcionais, inclusivos e usam `LocalDateTime` ISO-8601 sem fuso. Datas inválidas ou intervalo invertido retornam `400`.
- Documentar `ApiError` como esquema para erros aplicáveis, inclusive `500` inesperado, sem atribuir indiscriminadamente todas as respostas a todas as operações. O histórico consulta apenas o banco: eventos do fallback em arquivo não são sincronizados automaticamente.

### Arquivos
- Modificar `pom.xml`, `src/main/java/br/edu/utfpr/scava/controller/VeiculoController.java` e `AcessoController.java`; anotar os DTOs em `dto/`, `model/RegistroAcesso.java` e `exception/ApiError.java` conforme necessário para exemplos e esquemas corretos.
- Criar `src/main/java/br/edu/utfpr/scava/config/OpenApiConfig.java` para título, descrição e versão; criar `README.md` na raiz e um teste de integração OpenAPI em `src/test/java/br/edu/utfpr/scava/controller/`.
- No guia, referenciar `docker-compose.yaml`, `application.properties` e as variáveis `SCAV_DB_URL`, `SCAV_DB_USERNAME` e `SCAV_DB_PASSWORD`; explicar que os padrões do Compose são apenas para desenvolvimento.

# Validação

### Verificações automatizadas
- Com `@SpringBootTest`, `@AutoConfigureMockMvc` e a configuração H2 já existente, verificar `/v3/api-docs`, os oito métodos/caminhos, parâmetros de data, esquemas e códigos importantes, especialmente `201`, `204`, `403` e `503`.
- Verificar que `/swagger-ui/index.html`, os recursos essenciais da interface e a configuração que aponta para a especificação respondem corretamente; não aceitar apenas um redirecionamento como prova da interface funcional.
- Executar a suíte existente pelo Maven Wrapper e confirmar que os testes de CRUD, acesso, histórico e CORS continuam passando.
- Conferir os comandos e exemplos do `README.md` contra os contratos reais e a configuração local, sem depender de dados de produção.

# Delivery Steps

### ✓ Step 1: Integrar Swagger UI e OpenAPI
A aplicação disponibiliza a interface Swagger e a especificação gerada.
- Adicionar ao `pom.xml` uma versão do starter springdoc Web MVC comprovadamente compatível com Spring Boot 4.2.0 e Java 17.
- Criar `config/OpenApiConfig.java` com metadados do SCAV e preservar os caminhos padrão da interface e da especificação.
- Adicionar teste de integração para `/v3/api-docs`, `/swagger-ui/index.html`, recursos essenciais e configuração da interface.

### ✓ Step 2: Documentar os contratos da API
A especificação descreve corretamente as operações de veículos e acessos.
- Anotar `VeiculoController` e `AcessoController` com resumos, parâmetros, exemplos e respostas específicas por operação.
- Complementar os esquemas dos DTOs, `RegistroAcesso` e `ApiError` quando necessário, mantendo os contratos existentes.
- Testar caminhos, métodos, filtros de data, esquemas e códigos de resposta no JSON OpenAPI; executar a suíte existente para verificar regressões.

### ✓ Step 3: Criar guia de execução e consulta
O `README.md` orienta a execução local e o uso seguro da documentação.
- Descrever pré-requisitos, PostgreSQL via Compose, variáveis de ambiente, Maven Wrapper e endereços do Swagger e OpenAPI.
- Fornecer exemplos de cadastro, validação e consulta do histórico, com explicação das respostas e dos limites do fallback offline.
- Incluir comandos de teste e avisar que o Swagger é público e suas operações interativas modificam dados reais; conferir os exemplos com os contratos existentes.