#include <ESP32Servo.h>
#include <LiquidCrystal_I2C.h>
#include <WebServer.h>
#include <WiFi.h>
#include <Wire.h>

// CONFIGURAÇÕES DE REDE
const char *ssid = "careca";
const char *password = "luiscagagrosso";

// PINOS
#define PIN_TRIG 27
#define PIN_ECHO 26
#define PIN_SERVO 13

// PARÂMETROS DA CANCELA, SENSOR E LCD
#define DISTANCIA_DETECCAO_CM 21 // Distância máxima para detectar veículo
#define ANGULO_FECHADO 90        // Posição do servo com a cancela abaixada
#define ANGULO_ABERTO 0          // Posição do servo com a cancela levantada
#define TEMPO_ABERTA_MS 4000 // Tempo aberta (4s, sincronizado com cooldown de 5s do Python)

// Endereço I2C padrão do LCD 16x2 é 0x27
LiquidCrystal_I2C lcd(0x27, 16, 2);

WebServer server(80);
Servo cancela;

bool veiculoDetectado = false;
unsigned long ultimaLeituraSensor = 0;

// FUNÇÕES AUXILIARES
void exibirLCD(String linha1, String linha2) {
  lcd.clear();
  lcd.setCursor(0, 0);
  lcd.print(linha1.substring(0, 16));
  lcd.setCursor(0, 1);
  lcd.print(linha2.substring(0, 16));
}

long medirDistanciaCm() {
  digitalWrite(PIN_TRIG, LOW);
  delayMicroseconds(2);
  digitalWrite(PIN_TRIG, HIGH);
  delayMicroseconds(10);
  digitalWrite(PIN_TRIG, LOW);

  long duracao = pulseIn(PIN_ECHO, HIGH, 25000);
  if (duracao == 0)
    return 999;
  return duracao * 0.034 / 2;
}

void estadoRepouso() {
  cancela.write(ANGULO_FECHADO);
  exibirLCD("SCAVA - AGUARD.", WiFi.localIP().toString());
}

// ENDPOINTS HTTP CONSUMIDOS PELO PYTHON
void handleStatus() {
  server.send(200, "text/plain", veiculoDetectado ? "1" : "0");
}

void handleAbrir() {
  Serial.println("[HTTP] Comando /abrir recebido -> Liberando acesso.");
  server.send(200, "text/plain", "OK - Cancela aberta");

  exibirLCD("ACESSO LIBERADO!", "Bem-vindo!");
  cancela.write(ANGULO_ABERTO);
  Serial.println("Cancela OPEN!");
  delay(TEMPO_ABERTA_MS);

  estadoRepouso();
}

void handleNegar() {
  Serial.println("[HTTP] Comando /negar recebido -> Acesso negado.");
  server.send(200, "text/plain", "OK - Acesso negado");

  cancela.write(ANGULO_FECHADO);
  Serial.println("Cancela CLOSE");
  exibirLCD("ACESSO NEGADO!", "Placa invalida");

  delay(3000);

  estadoRepouso();
}

void handleNotFound() {
  server.send(404, "text/plain", "Endpoint nao encontrado");
}

// SETUP E LOOP PRINCIPAL
void setup() {
  Serial.begin(115200);

  pinMode(PIN_TRIG, OUTPUT);
  pinMode(PIN_ECHO, INPUT);

  cancela.attach(PIN_SERVO);
  cancela.write(ANGULO_FECHADO);

  lcd.init();
  lcd.backlight();
  exibirLCD("INICIANDO SCAVA", "Conectando WiFi.");

  WiFi.mode(WIFI_STA);
  WiFi.setSleep(false);
  WiFi.begin(ssid, password);
  Serial.print("Conectando ao Wi-Fi");
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }

  Serial.println("\n[INFO] Wi-Fi conectado!");
  Serial.print("[INFO] IP do ESP32: ");
  Serial.println(WiFi.localIP());

  server.on("/status", HTTP_GET, handleStatus);
  server.on("/abrir", HTTP_GET, handleAbrir);
  server.on("/negar", HTTP_GET, handleNegar);
  server.onNotFound(handleNotFound);

  server.begin();
  Serial.println("[INFO] Servidor HTTP iniciado na porta 80.");

  estadoRepouso();
}

void loop() {
  server.handleClient();

  if (millis() - ultimaLeituraSensor >= 150) {
    ultimaLeituraSensor = millis();
    long distancia = medirDistanciaCm();

    bool detectadoAgora = (distancia > 0 && distancia <= DISTANCIA_DETECCAO_CM);

    if (detectadoAgora && !veiculoDetectado) {
      Serial.printf("[SENSOR] Veiculo detectado a %ld cm\n", distancia);
      exibirLCD("VEICULO DETECT.", "Lendo placa...");
    } else if (!detectadoAgora && veiculoDetectado) {
      estadoRepouso();
    }

    veiculoDetectado = detectadoAgora;
  }
}