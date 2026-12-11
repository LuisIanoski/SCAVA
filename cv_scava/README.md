# SCAVA — Módulo de Visão Computacional (LPR)

Módulo em Python para leitura automática de placas veiculares (LPR/ANPR). O script monitora o sensor ultrassônico no ESP32, captura frames de uma câmera IP via MJPEG, extrai a placa com OpenCV e EasyOCR e consulta a API REST Java/Spring Boot para acionar a cancela.

## Requisitos

- Python 3.
- Bibliotecas Python: `opencv-python`, `easyocr` e `requests`.
- Câmera IP transmitindo stream MJPEG na rede local.
- ESP32 da cancela acessível na rede local (endpoints `/status`, `/abrir` e `/negar`).
- Backend SCAVA em execução em `http://localhost:8080`.

Para instalar as dependências em um ambiente virtual ou globalmente:

```powershell
pip install opencv-python easyocr requests
```

## Configuração

As constantes de rede e comportamento ficam no topo de `lpr_scav.py`:

| Constante | Padrão | Finalidade |
| --- | --- | --- |
| `URL_ESP32` | `http://10.225.144.227:80` | Endereço do ESP32 da cancela |
| `URL_CAMERA` | `http://10.225.144.204:8080/video` | URL do stream MJPEG da câmera IP |
| `URL_API_BACKEND` | `http://localhost:8080/api/v1/acessos/validar` | Endpoint de validação do backend |
| `TIMEOUT_SENSOR` | `2` | Timeout (s) na consulta ao `/status` do ESP32 |
| `TIMEOUT_REQUISICAO` | `5` | Timeout (s) das chamadas ao backend e ESP32 |
| `FRAMES_DESCARTE` | `5` | Frames descartados do buffer antes da leitura |
| `TENTATIVAS_CAPTURA` | `3` | Tentativas de captura e OCR por detecção |
| `COOLDOWN_VEICULO` | `5` | Pausa (s) após processar um veículo |
| `INTERVALO_POLLING` | `0.3` | Intervalo (s) entre leituras do sensor em repouso |
| `SALVAR_DEBUG_FRAME` | `True` | Salva `debug_frame.jpg` quando não há leitura válida |
| `ALLOWLIST_PLACA` | `A-Z` e `0-9` | Caracteres permitidos no EasyOCR |

Ajuste `URL_ESP32` e `URL_CAMERA` conforme os IPs atribuídos na sua rede local antes de iniciar.

## Iniciar o módulo

Caso utilize o ambiente virtual `.venv` na pasta raiz do projeto, ative-o e execute o script:

```powershell
..\.venv\Scripts\Activate.ps1
python lpr_scav.py
```

Em Linux ou macOS:

```bash
source ../.venv/bin/activate
python lpr_scav.py
```

Pressione `Ctrl + C` para encerrar o script e liberar o recurso da câmera.

## Pipeline de reconhecimento

1. **Monitoramento do sensor (`main`):** consulta `GET {URL_ESP32}/status` a cada `0.3s`. Quando o retorno é `"1"`, inicia o ciclo de captura com até `3` tentativas (`TENTATIVAS_CAPTURA`).
2. **Captura de frame (`capturar_frame_atual`):** descarta `5` frames (`FRAMES_DESCARTE`) via `cap.grab()` para evitar atrasos do buffer MJPEG e reinicializa o `VideoCapture` caso ocorra perda de conexão.
3. **Pré-processamento e ROIs (`_preprocessar_imagem`, `_detectar_rois_placa`):** converte para escala de cinza, aplica CLAHE (`clipLimit=2.0`, `tileGridSize=(8, 8)`) e filtro bilateral (`bilateralFilter`), detecta bordas com Canny (`50, 150`) e seleciona até `5` contornos com largura mínima `60px`, altura mínima `18px` e proporção entre `2.0` e `5.5`, ampliando os recortes em `2x` (`INTER_CUBIC`).
4. **OCR e validação (`extrair_placa`, `_validar_textos_ocr`, `_corrigir_candidato_placa`):** executa `EasyOCR` (`reader.readtext`) com `allowlist` nas ROIs e, como fallback, no frame completo. Concatena fragmentos adjacentes, aplica janela deslizante de 7 caracteres, corrige confusões comuns por posição (ex.: `0`/`O`, `1`/`I`, `8`/`B`) e valida contra o padrão brasileiro antigo (`ABC1234`) e Mercosul (`ABC1D23`).

## Integração com ESP32 e backend

Após identificar uma placa válida, o módulo envia `POST /api/v1/acessos/validar` com `{"placa": "<PLACA>"}`:

| Condição | Ação no ESP32 |
| --- | --- |
| Backend retorna `200 OK` | Envia `GET {URL_ESP32}/abrir` e exibe placa, proprietário e unidade. |
| Backend retorna `403`, `503` ou erro inesperado/rede | Envia `GET {URL_ESP32}/negar` e exibe o motivo retornado. |
| Falha ao capturar frame ou nenhuma placa legível encontrada | Envia `GET {URL_ESP32}/negar`. |

Ao final de cada atendimento, o script aguarda `5s` (`COOLDOWN_VEICULO`) antes de retomar o polling do sensor.

## Depuração

- **Frame de depuração:** com `SALVAR_DEBUG_FRAME = True`, quando nenhuma placa legível é encontrada nas tentativas, o último frame capturado é gravado em `debug_frame.jpg` no diretório de execução.
- **Execução sem GPU:** o script inicializa `easyocr.Reader(["pt"], gpu=True)` na linha 34. Em máquinas sem suporte CUDA, altere para `gpu=False`.