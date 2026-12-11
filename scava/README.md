# SCAV — Sistema de Controle de Acesso Veicular

API REST para cadastro de veículos, validação de acesso por placa e consulta do histórico de eventos. O projeto usa Java 17, Spring Boot, PostgreSQL e Maven Wrapper.

## Requisitos

- Java 17 ou superior.
- Docker com o plugin Docker Compose, para iniciar o PostgreSQL local.
- No Windows, os comandos abaixo usam PowerShell e `curl.exe`.

## Iniciar o PostgreSQL

Na raiz do projeto, inicie o serviço definido em `docker-compose.yaml`:

```powershell
docker compose up -d postgres-scav
docker compose ps
```

O Compose inicia PostgreSQL 16, exposto em `localhost:5432`, com banco `scav`. Os valores locais padrão são usuário `admin` e senha `123`, definidos apenas para desenvolvimento no arquivo Compose. O volume `pgdata` mantém os dados entre reinicializações; `docker compose down -v` também remove esse volume e os dados.

## Configuração da aplicação

`src/main/resources/application.properties` lê as variáveis abaixo. Se não forem definidas, usa os valores que correspondem ao PostgreSQL local do Compose:

| Variável | Padrão local |
| --- | --- |
| `SCAV_DB_URL` | `jdbc:postgresql://localhost:5432/scav` |
| `SCAV_DB_USERNAME` | `admin` |
| `SCAV_DB_PASSWORD` | `123` |

Para apontar para outro banco, defina as variáveis no mesmo terminal antes de iniciar a aplicação. Exemplo em PowerShell:

```powershell
$env:SCAV_DB_URL = "jdbc:postgresql://localhost:5432/scav"
$env:SCAV_DB_USERNAME = "admin"
$env:SCAV_DB_PASSWORD = "123"
```

Em Bash, a forma equivalente é:

```bash
export SCAV_DB_URL="jdbc:postgresql://localhost:5432/scav"
export SCAV_DB_USERNAME="admin"
export SCAV_DB_PASSWORD="123"
```

Os valores de exemplo do Compose não são credenciais para produção. Configure credenciais próprias e proteja a rede e o banco em qualquer ambiente compartilhado.

## Iniciar a aplicação

Com o PostgreSQL em execução, use o Maven Wrapper na raiz do projeto:

```powershell
.\mvnw.cmd spring-boot:run
```

Em Linux ou macOS:

```bash
./mvnw spring-boot:run
```

A aplicação fica disponível em `http://localhost:8080`. O schema é atualizado pelo Hibernate conforme `spring.jpa.hibernate.ddl-auto=update`.

## Documentação interativa

- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- Especificação OpenAPI em JSON: <http://localhost:8080/v3/api-docs>

A documentação não exige autenticação. Qualquer cliente que consiga alcançar a aplicação pode consultar a especificação e, pela interface, enviar chamadas à API. As operações interativas usam o banco configurado e **alteram dados reais**: por exemplo, cadastro, atualização, exclusão, alternância de autorização e validações geram efeitos persistentes. Use os exemplos somente em um ambiente de desenvolvimento controlado; não exponha a interface nem a API publicamente sem implementar e configurar os controles de segurança apropriados.

## Endpoints

| Método e caminho | Finalidade | Respostas principais |
| --- | --- | --- |
| `POST /api/v1/veiculos` | Cadastrar veículo; retorna também o cabeçalho `Location`. | `201`, `400`, `409` |
| `GET /api/v1/veiculos` | Listar veículos cadastrados. | `200` |
| `GET /api/v1/veiculos/{id}` | Consultar veículo por ID. | `200`, `404` |
| `PUT /api/v1/veiculos/{id}` | Atualizar veículo; se `autorizado` for omitido, preserva o valor atual. | `200`, `400`, `404`, `409` |
| `PATCH /api/v1/veiculos/{id}/autorizacao` | Alternar a autorização do veículo. | `200`, `404` |
| `DELETE /api/v1/veiculos/{id}` | Excluir veículo; resposta sem corpo. | `204`, `404` |
| `POST /api/v1/acessos/validar` | Verificar e auditar o acesso de uma placa. | `200`, `400`, `403`, `503` |
| `GET /api/v1/acessos/historico` | Consultar registros do banco, com filtros de data opcionais. | `200`, `400` |

Placas são normalizadas para maiúsculas, sem espaços ou traços. No cadastro, `autorizado` omitido assume `true`. `placa` e `proprietario` são obrigatórios.

## Exemplos de chamadas

Os exemplos abaixo usam `curl.exe`, disponível no Windows. Eles chamam a aplicação local e modificam ou consultam o banco de desenvolvimento.

### Cadastrar um veículo

```powershell
curl.exe -i -X POST "http://localhost:8080/api/v1/veiculos" `
  -H "Content-Type: application/json" `
  -d '{"placa":"abc-1d23","proprietario":"Ana Silva","unidade":"Apt 102"}'
```

A placa é normalizada para `ABC1D23`; como `autorizado` não foi enviado, o veículo fica autorizado. A resposta é `201 Created`, contém o veículo criado e inclui `Location` com o endereço do recurso. Se a placa já estiver cadastrada, a resposta é `409 Conflict`.

### Validar acesso

```powershell
curl.exe -i -X POST "http://localhost:8080/api/v1/acessos/validar" `
  -H "Content-Type: application/json" `
  -d '{"placa":"ABC1D23"}'
```

Quando o veículo está cadastrado, autorizado e a decisão pode ser auditada, a resposta `200 OK` contém `placa`, `proprietario` e `unidade`. Uma placa não cadastrada ou um veículo não autorizado resulta em `403 Forbidden`. A API também nega com `403` quando não consegue consultar a autorização no banco. Se uma liberação não puder ser auditada nem no banco nem no arquivo local, a API não libera o acesso e retorna `503 Service Unavailable`.

### Consultar o histórico

Sem filtros, a chamada retorna os registros persistidos no banco em ordem decrescente de data e hora:

```powershell
curl.exe -i "http://localhost:8080/api/v1/acessos/historico"
```

Os parâmetros `dataInicial` e `dataFinal` são opcionais, inclusivos e usam `LocalDateTime` no formato ISO-8601, sem fuso horário. Exemplo com ambos os limites:

```powershell
curl.exe -G "http://localhost:8080/api/v1/acessos/historico" `
  --data-urlencode "dataInicial=2030-01-15T00:00:00" `
  --data-urlencode "dataFinal=2030-01-15T23:59:59"
```

Uma data inválida ou `dataInicial` posterior a `dataFinal` resulta em `400 Bad Request`.

## Auditoria e modo de contingência

Cada decisão é registrada no PostgreSQL. Se a gravação no banco falhar, a aplicação tenta acrescentar uma linha em `historico_acessos.txt`, no diretório de execução por padrão; cada linha contém data/hora, placa e status. O caminho pode ser alterado pela propriedade `scav.audit.file`.

A consulta em `GET /api/v1/acessos/historico` lê somente os registros do PostgreSQL. Eventos gravados no arquivo de contingência **não são sincronizados automaticamente** e não aparecem nessa consulta. Se a consulta de autorização ao banco falhar, a decisão é negar e registrar `NEGADO` no arquivo local. Se nem o banco nem o arquivo puderem auditar uma liberação, o acesso permanece negado.

Erros da API usam o formato `{"codigo":400,"mensagem":"..."}`. Além dos códigos descritos por operação, erros inesperados podem retornar `500 Internal Server Error`.

## Testes

Os testes usam H2 em memória por padrão e não precisam do PostgreSQL do Compose:

```powershell
.\mvnw.cmd test
```

Em Linux ou macOS:

```bash
./mvnw test
```
