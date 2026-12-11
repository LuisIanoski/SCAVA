# SCAVA — Sistema de Controle de Acesso Veicular

Documentação geral do **SCAVA**, uma solução integrada para controle automatizado de acesso veicular em portarias/estacionamentos, combinando **IoT (ESP32)**, **Visão Computacional (Python/OpenCV/EasyOCR)**, **API REST (Java/Spring Boot + PostgreSQL)** e **Painel Web (React/Vite/Tailwind CSS)**.

## Integrantes

1. **Felipe Oliveira Camargo** — 2852969
2. **Jonathan Lobodá** — 2853027
3. **Luís Henrique Ianoski Hüttener** — 2853078

## Transparência no Uso de IA

O desenvolvimento deste projeto contou com o apoio de ferramentas de Inteligência Artificial em diferentes níveis, conforme a responsabilidade de cada módulo:

| Módulo | Abordagem de Desenvolvimento |
| --- | --- |
| **Backend (`scava/`)** | Desenvolvimento humano assistido por IA para revisão de código e implementação de funcionalidades simples. |
| **Frontend (`front/`)** | Desenvolvimento *AI-driven*, com revisão humana. |
| **Visão Computacional (`cv_scava/`)** | Desenvolvimento humano com auxílio de IA para otimização das requisições e detecções. |
| **Arduino / ESP32 (`arduino/`)** | Desenvolvimento humano, com pesquisas e revisões feitas por IA. |
| **Documentação** | Todas as documentações foram feitas com o auxílio de IA. |

## Arquitetura Geral

O sistema é dividido em quatro módulos desacoplados que se comunicam via HTTP em rede local:

```text
[Sensor HC-SR04 + ESP32] <--(GET /status, /abrir, /negar)-- [Módulo CV Python (lpr_scav.py)]
         |                                                             |
   [Servo + LCD I2C]                                      (MJPEG) [Câmera IP]
                                                                       |
                                                        (POST /api/v1/acessos/validar)
                                                                       v
[Painel Web React (front/)] <---(HTTP REST /api/v1)---> [Backend Spring Boot (scava/)] ---> [PostgreSQL / Contingência]
```

### Fluxo de operação ponta a ponta

1. **Detecção física:** o sensor ultrassônico conectado ao ESP32 mede a distância a cada `150ms`. Ao detectar um veículo a `<= 21 cm`, atualiza o LCD I2C (`"VEICULO DETECT. / Lendo placa..."`) e passa a responder `"1"` em `GET /status`.
2. **Captura e OCR:** o script Python (`cv_scava/lpr_scav.py`) consulta `GET /status` a cada `0.3s`. Ao receber `"1"`, descarta frames antigos do buffer da câmera IP, aplica pré-processamento (CLAHE + filtro bilateral), detecta regiões candidatas (ROIs) e executa leitura OCR com `EasyOCR` e correção posicional para placas brasileiras (padrão antigo e Mercosul).
3. **Validação e auditoria:** o módulo Python envia `POST http://localhost:8080/api/v1/acessos/validar` com `{"placa": "..."}`. O backend verifica o cadastro e a autorização no PostgreSQL, grava o evento de auditoria (com fallback em arquivo local `historico_acessos.txt`) e retorna `200 OK`, `403 Forbidden` ou `503 Service Unavailable`.
4. **Atuação na cancela:** com `200 OK`, o Python aciona `GET /abrir` no ESP32 (servo em `0°` por `4s` e mensagem `"ACESSO LIBERADO!"` no LCD). Em qualquer negação ou falha de leitura, aciona `GET /negar` (cancela em `90°` e `"ACESSO NEGADO!"` por `3s`).
5. **Monitoramento e gestão web:** o painel frontend exibe o stream MJPEG da câmera IP ao vivo, consulta `GET /api/v1/acessos/historico` a cada `2s` para refletir o estado da cancela em tempo real, permite o CRUD de veículos autorizados e exporta relatórios em CSV.

## Estrutura do Repositório

| Pasta | Tecnologia | Documentação Específica |
| --- | --- | --- |
| `scava/` | Java 17, Spring Boot, PostgreSQL, Docker Compose | [scava/README.md](./scava/README.md) |
| `front/` | React 19, Vite 6, Tailwind CSS v4, Lucide React | [front/README.md](./front/README.md) |
| `cv_scava/` | Python 3, OpenCV, EasyOCR, Requests | [cv_scava/README.md](./cv_scava/README.md) |
| `arduino/` | C++ (Arduino/ESP32), WiFi, WebServer, Servo, LCD I2C | Documentado abaixo (`arduino/scava.ino`) |

## Módulo Embarcado (`arduino/scava.ino`)

Firmware responsável pelo sensoriamento de presença, interface visual no display LCD e acionamento mecânico da cancela via servo motor.

### Requisitos de hardware e bibliotecas

- Placa **ESP32** conectada à mesma rede Wi-Fi do computador que executa o módulo de visão computacional.
- Sensor ultrassônico **HC-SR04**.
- **Servo motor** para acionamento da cancela.
- **Display LCD 16x2 com módulo I2C** (endereço padrão `0x27`; caso não exiba caracteres, alterar para `0x3F`).
- Bibliotecas na Arduino IDE: `WiFi.h`, `WebServer.h`, `ESP32Servo.h`, `Wire.h` e `LiquidCrystal_I2C.h`.

### Mapeamento de pinos e parâmetros

| Identificador | Valor | Descrição |
| --- | --- | --- |
| `PIN_TRIG` | `27` | Pino Trigger do sensor ultrassônico |
| `PIN_ECHO` | `26` | Pino Echo do sensor ultrassônico |
| `PIN_SERVO` | `13` | Pino PWM de controle do servo motor |
| `DISTANCIA_DETECCAO_CM` | `21` | Distância máxima (cm) para considerar veículo presente |
| `ANGULO_FECHADO` | `90` | Ângulo do servo com a cancela fechada |
| `ANGULO_ABERTO` | `0` | Ângulo do servo com a cancela aberta |
| `TEMPO_ABERTA_MS` | `4000` | Tempo (ms) de permanência da cancela aberta antes de retornar ao repouso |

Antes de gravar o firmware no ESP32, configure `ssid` e `password` da rede Wi-Fi no topo de `arduino/scava.ino`. O código desativa o modo de economia de energia (`WiFi.setSleep(false)`) para evitar *timeouts* nas requisições HTTP e exibe o IP obtido via DHCP no próprio display LCD (`SCAVA - AGUARD. / <IP>`).

### Endpoints HTTP do ESP32 (porta `80`)

| Método e caminho | Finalidade |
| --- | --- |
| `GET /status` | Retorna `"1"` quando há veículo detectado (`<= 21 cm`) ou `"0"` em repouso. |
| `GET /abrir` | Abre a cancela (`0°`), exibe `"ACESSO LIBERADO!"` no LCD por `4s` e retorna ao repouso. |
| `GET /negar` | Mantém a cancela fechada (`90°`), exibe `"ACESSO NEGADO!"` no LCD por `3s` e retorna ao repouso. |

## Ordem de Execução do Sistema

1. **Banco de dados e Backend (`scava/`):**
   ```powershell
   cd scava
   docker compose up -d postgres-scav
   .\mvnw.cmd spring-boot:run
   ```
2. **ESP32 (`arduino/scava.ino`) e Câmera IP:**
   - Grave o firmware no ESP32 e anote o IP exibido no LCD.
   - Inicie o stream MJPEG na câmera IP/celular e anote o endereço (ex.: `http://<IP>:8080/video`).
3. **Visão Computacional (`cv_scava/`):**
   - Atualize `URL_ESP32` e `URL_CAMERA` em `cv_scava/lpr_scav.py`.
   ```powershell
   cd cv_scava
   ..\.venv\Scripts\Activate.ps1
   python lpr_scav.py
   ```
4. **Frontend (`front/`):**
   ```powershell
   cd front
   npm install
   npm run dev
   ```
   Acesse o endereço exibido pelo Vite (padrão `http://localhost:5173`).
