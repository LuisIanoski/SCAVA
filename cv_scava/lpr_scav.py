import re
import time
import cv2
import easyocr
import requests

# CONFIGURAÇÕES INICIAIS
URL_ESP32 = "http://10.225.144.227:80"  # Microcontrolador da cancela
URL_CAMERA = "http://10.225.144.204:8080/video"  # Stream MJPEG de câmera IP / celular
URL_API_BACKEND = "http://localhost:8080/api/v1/acessos/validar"  # API REST Java Spring Boot

TIMEOUT_SENSOR = 2
TIMEOUT_REQUISICAO = 5
FRAMES_DESCARTE = 5
TENTATIVAS_CAPTURA = 3
COOLDOWN_VEICULO = 5
INTERVALO_POLLING = 0.3
SALVAR_DEBUG_FRAME = True
ALLOWLIST_PLACA = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

# INICIALIZAÇÃO DO OCR E REGEX DE PLACAS BRASILEIRAS
print("[INFO] Carregando modelo EasyOCR (pt)...")
reader = easyocr.Reader(["pt"], gpu=True)
print("[INFO] EasyOCR carregado com sucesso.")

# Padrão antigo (ABC1234) e Mercosul (ABC1D23)
PADRAO_PLACA_EXATA = re.compile(r"^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$")
PADRAO_PLACA_SUBSTRING = re.compile(r"[A-Z]{3}[0-9][A-Z0-9][0-9]{2}")

# Correções comuns de OCR por posição (posições 0-2 = letras; 3, 5, 6 = números)
MAPA_PARA_LETRA = {"0": "O", "1": "I", "2": "Z", "4": "A", "5": "S", "6": "G", "8": "B"}
MAPA_PARA_NUMERO = {"O": "0", "Q": "0", "D": "0", "I": "1", "L": "1", "Z": "2", "A": "4", "S": "5", "G": "6", "B": "8"}


# PIPELINE DE PROCESSAMENTO DE IMAGEM
def _corrigir_candidato_placa(candidato):
    """
    Aplica correção posicional para confusões comuns de OCR (0/O, 1/I, 8/B, etc.)
    em um candidato de 7 caracteres e valida contra o padrão brasileiro.
    """
    if len(candidato) != 7:
        return None

    if PADRAO_PLACA_EXATA.match(candidato):
        return candidato

    chars = list(candidato)
    for idx in (0, 1, 2):
        chars[idx] = MAPA_PARA_LETRA.get(chars[idx], chars[idx])
    for idx in (3, 5, 6):
        chars[idx] = MAPA_PARA_NUMERO.get(chars[idx], chars[idx])

    corrigido = "".join(chars)
    if PADRAO_PLACA_EXATA.match(corrigido):
        return corrigido
    return None


def _validar_textos_ocr(textos_detectados):
    """
    Limpa, concatena fragmentos adjacentes e valida os textos retornados pelo OCR.
    Retorna a primeira placa válida encontrada ou None.
    """
    if not textos_detectados:
        return None

    limpos = [re.sub(r"[^A-Z0-9]", "", t.upper()) for t in textos_detectados]
    limpos = [t for t in limpos if t]

    # Monta lista de candidatos: individuais + pares adjacentes + tudo concatenado
    candidatos = list(limpos)
    for i in range(len(limpos) - 1):
        candidatos.append(limpos[i] + limpos[i + 1])
    if len(limpos) > 1:
        candidatos.append("".join(limpos))

    for texto_limpo in candidatos:
        if len(texto_limpo) == 7:
            placa = _corrigir_candidato_placa(texto_limpo)
            if placa:
                return placa

        correspondencia = PADRAO_PLACA_SUBSTRING.search(texto_limpo)
        if correspondencia:
            return correspondencia.group(0)

        # Janela deslizante de 7 caracteres para corrigir substrings (ex.: "BRASILABCO1D23")
        if len(texto_limpo) > 7:
            for i in range(len(texto_limpo) - 6):
                placa = _corrigir_candidato_placa(texto_limpo[i : i + 7])
                if placa:
                    return placa

    return None


def _preprocessar_imagem(frame):
    """Converte para escala de cinza, normaliza contraste (CLAHE) e suaviza preservando bordas."""
    imagem_cinza = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
    clahe = cv2.createCLAHE(clipLimit=2.0, tileGridSize=(8, 8))
    imagem_contraste = clahe.apply(imagem_cinza)
    return cv2.bilateralFilter(imagem_contraste, 11, 17, 17)


def _detectar_rois_placa(imagem_processada, max_candidatos=5):
    """
    Localiza regiões retangulares candidatas a placa pela proporção largura/altura
    e retorna os recortes ampliados (2x) para melhorar a leitura do OCR.
    """
    altura_img, largura_img = imagem_processada.shape[:2]
    bordas = cv2.Canny(imagem_processada, 50, 150)
    kernel = cv2.getStructuringElement(cv2.MORPH_RECT, (5, 3))
    bordas_fechadas = cv2.morphologyEx(bordas, cv2.MORPH_CLOSE, kernel)

    contornos, _ = cv2.findContours(bordas_fechadas, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    contornos = sorted(contornos, key=cv2.contourArea, reverse=True)

    rois = []
    for contorno in contornos:
        x, y, w, h = cv2.boundingRect(contorno)
        if w < 60 or h < 18:
            continue
        proporcao = w / float(h)
        if 2.0 <= proporcao <= 5.5:
            # Adiciona margem de 10% ao redor do recorte
            pad_x = int(w * 0.1)
            pad_y = int(h * 0.1)
            x1 = max(0, x - pad_x)
            y1 = max(0, y - pad_y)
            x2 = min(largura_img, x + w + pad_x)
            y2 = min(altura_img, y + h + pad_y)

            recorte = imagem_processada[y1:y2, x1:x2]
            recorte_ampliado = cv2.resize(recorte, None, fx=2.0, fy=2.0, interpolation=cv2.INTER_CUBIC)
            rois.append(recorte_ampliado)
            if len(rois) >= max_candidatos:
                break

    return rois


def extrair_placa(frame):
    """
    Recebe um frame BGR do OpenCV, realiza pré-processamento, busca ROIs de placa
    e executa OCR com allowlist e correção posicional, retornando a placa ou None.
    """
    if frame is None:
        return None

    imagem_processada = _preprocessar_imagem(frame)

    # 1. Tenta primeiro nos recortes candidatos a placa (mais rápido e preciso)
    for roi in _detectar_rois_placa(imagem_processada):
        textos_roi = reader.readtext(roi, detail=0, allowlist=ALLOWLIST_PLACA)
        if textos_roi:
            print(f"[DEBUG OCR ROI] Textos brutos: {textos_roi}")
        placa = _validar_textos_ocr(textos_roi)
        if placa:
            return placa

    # 2. Fallback: leitura no frame completo pré-processado
    textos_full = reader.readtext(imagem_processada, detail=0, allowlist=ALLOWLIST_PLACA)
    if textos_full:
        print(f"[DEBUG OCR FULL] Textos brutos: {textos_full}")
    return _validar_textos_ocr(textos_full)


# FUNÇÕES AUXILIARES
def inicializar_camera():
    """Inicializa e retorna uma instância de VideoCapture conectada à câmera IP."""
    print(f"[INFO] Conectando à câmera em {URL_CAMERA}...")
    cap = cv2.VideoCapture(URL_CAMERA)
    if not cap.isOpened():
        print("[AVISO] Não foi possível abrir o stream da câmera.")
    else:
        print("[INFO] Câmera conectada.")
    return cap


def capturar_frame_atual(cap):
    """
    Descarta os primeiros FRAMES_DESCARTE do buffer para evitar frames atrasados
    e captura o frame mais recente. Reinicializa a câmera em caso de perda de conexão.
    """
    if cap is None or not cap.isOpened():
        cap = inicializar_camera()

    for _ in range(FRAMES_DESCARTE):
        cap.grab()

    ret, frame = cap.read()
    if not ret:
        print("[AVISO] Perda de conexão com a câmera. Tentando reinicializar...")
        if cap is not None:
            cap.release()
        cap = inicializar_camera()
        for _ in range(FRAMES_DESCARTE):
            cap.grab()
        ret, frame = cap.read()
        if not ret:
            print("[ERRO] Falha ao capturar frame após reinicializar a câmera.")
            return cap, None

    return cap, frame


def enviar_comando_esp32(endpoint):
    """Envia um comando GET ao ESP32 (ex.: '/abrir' ou '/negar')."""
    url = f"{URL_ESP32}{endpoint}"
    try:
        resposta = requests.get(url, timeout=TIMEOUT_REQUISICAO)
        print(f"[ESP32] Comando '{endpoint}' enviado (HTTP {resposta.status_code}).")
    except requests.exceptions.RequestException as exc:
        print(f"[ERRO] Falha ao enviar comando '{endpoint}' para o ESP32: {exc}")


def validar_acesso_backend(placa_lida):
    """
    Envia a placa para a API REST Java e aciona a cancela conforme o retorno.
    """
    payload = {"placa": placa_lida}
    try:
        resposta = requests.post(
            URL_API_BACKEND,
            json=payload,
            timeout=TIMEOUT_REQUISICAO,
        )

        if resposta.status_code == 200:
            dados = {}
            try:
                dados = resposta.json()
            except ValueError:
                pass

            placa = dados.get("placa", placa_lida)
            proprietario = dados.get("proprietario", "Não informado")
            unidade = dados.get("unidade", "Não informada")
            print(
                f"[ACESSO LIBERADO] Placa: {placa} | "
                f"Proprietário: {proprietario} | Unidade: {unidade}"
            )
            enviar_comando_esp32("/abrir")

        elif resposta.status_code in (403, 503):
            motivo = resposta.text
            try:
                dados_erro = resposta.json()
                motivo = (
                    dados_erro.get("mensagem")
                    or dados_erro.get("motivo")
                    or dados_erro.get("erro")
                    or str(dados_erro)
                )
            except ValueError:
                pass

            print(f"[ACESSO NEGADO] HTTP {resposta.status_code} - Motivo: {motivo}")
            enviar_comando_esp32("/negar")

        else:
            print(
                f"[AVISO] Resposta inesperada do backend: "
                f"HTTP {resposta.status_code} - {resposta.text}"
            )
            enviar_comando_esp32("/negar")

    except requests.exceptions.RequestException as exc:
        print(f"[ERRO] Falha na comunicação com o backend Java: {exc}")
        enviar_comando_esp32("/negar")

# LOOP PRINCIPAL DE OPERAÇÃO
def main():
    cap = inicializar_camera()
    print("[INFO] Sistema LPR/SCAV iniciado. Monitorando sensor...")

    try:
        while True:
            try:
                # 1. Monitorar sensor ultrassônico no ESP32
                resp_sensor = requests.get(
                    f"{URL_ESP32}/status",
                    timeout=TIMEOUT_SENSOR,
                )
                status = resp_sensor.text.strip()
            except requests.exceptions.RequestException as exc:
                print(f"[ERRO] Falha ao consultar sensor do ESP32: {exc}")
                time.sleep(INTERVALO_POLLING)
                continue

            # 2. Veículo detectado
            if status == "1":
                print("[SENSOR] Veículo detectado! Capturando frame...")
                placa_lida = None
                ultimo_frame = None

                for tentativa in range(1, TENTATIVAS_CAPTURA + 1):
                    if tentativa == 1:
                        cap, frame = capturar_frame_atual(cap)
                    else:
                        time.sleep(0.15)
                        ret, frame = cap.read() if cap is not None else (False, None)
                        if not ret:
                            cap, frame = capturar_frame_atual(cap)

                    if frame is None:
                        continue

                    ultimo_frame = frame
                    placa_lida = extrair_placa(frame)
                    if placa_lida:
                        break
                    print(f"[OCR] Tentativa {tentativa}/{TENTATIVAS_CAPTURA} sem placa válida.")

                if ultimo_frame is None:
                    print("[AVISO] Não foi possível obter imagem da câmera.")
                    enviar_comando_esp32("/negar")
                elif placa_lida:
                    print(f"[OCR] Placa identificada: {placa_lida}")
                    validar_acesso_backend(placa_lida)
                else:
                    if SALVAR_DEBUG_FRAME:
                        cv2.imwrite("debug_frame.jpg", ultimo_frame)
                        print("[DEBUG] Frame salvo em 'debug_frame.jpg' para inspeção.")
                    print("[AVISO] Nenhuma placa legível encontrada na imagem.")
                    enviar_comando_esp32("/negar")

                # 4. Cooldown após processar um veículo
                print(f"[INFO] Aguardando {COOLDOWN_VEICULO}s antes da próxima leitura...")
                time.sleep(COOLDOWN_VEICULO)
            else:
                # Ciclo normal sem veículo
                time.sleep(INTERVALO_POLLING)

    except KeyboardInterrupt:
        print("\n[INFO] Encerrando módulo LPR/SCAV...")
    finally:
        if cap is not None:
            cap.release()
        print("[INFO] Recursos liberados.")


if __name__ == "__main__":
    main()
