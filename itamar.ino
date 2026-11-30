#include <Wire.h> // Biblioteca utilizada gerenciar a comunicação entre dispositivos através do protocolo I2C
#include <LiquidCrystal_I2C.h> // Biblioteca controlar display 16x2 através do I2C
#include <ESP32Servo.h> // Biblioteca para controlar o servo
#include <WiFi.h> // Biblioteca para conectar o ESP na internet
#include <HTTPClient.h> // Biblioteca para fazer req. HTTP
#include <WiFiClientSecure.h>

const char* ssid = "Residencial Vivace";
const char* pw = "KOFPZcY990";
const char* baseUrl = "https://api.restful-api.dev/objects/";

#define col  16 // Define o número de colunas do display utilizado
#define lin   2 // Define o número de linhas do display utilizado
#define ende  0x27 // Define o endereço do display

#define trig 5
#define echo 18

#define servoPin 27

#define VEL_SOM 0.034

LiquidCrystal_I2C lcd(ende, col, lin); // Cria o objeto lcd passando como parâmetros o endereço, o nº de colunas e o nº de linhas

long duration;
float distanciaCm;

Servo servo;

void setup() {
  Serial.begin(9600);
  pinMode(trig, OUTPUT);
  pinMode(echo, INPUT);

  // Melhora a aleatoriedade usando ruído de pino analógico flutuante
  randomSeed(analogRead(34));
  WiFi.begin(ssid, pw);
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  Serial.println("\nWi-Fi conectado!");

  lcd.init();      // Inicializa a comunicação com o display já conectado
  lcd.clear();     // Limpa a tela do display
  lcd.backlight(); // Aciona a luz de fundo do display

  servo.attach(servoPin); // Inicializa o servo no servoPin
}

float medirDist() {
  digitalWrite(trig, LOW);
  delayMicroseconds(2);
  digitalWrite(trig, HIGH);
  delayMicroseconds(10);
  digitalWrite(trig, LOW);

  duration = pulseIn(echo, HIGH, 30000); // Timeout de 30 ms (~5 m) evita travar sem eco
  if (duration == 0) {
    return 999.0;
  }

  return (duration * VEL_SOM) / 2.0;
}

void dispararGet(float dist) {
  if (WiFi.status() == WL_CONNECTED) {
    WiFiClientSecure client;
    client.setInsecure(); // Ignora a validação de certificado SSL (evita erros de conexão)

    HTTPClient http;
    int distArredondada = round(dist);
    int aleatorio = random(0, 11); // Número aleatório de 0 a 10 (inclusive)
    int valorFinal = distArredondada + aleatorio;

    String url = String(baseUrl) + String(valorFinal);

    http.begin(client, url);
    int httpCode = http.GET();

    if (httpCode > 0) {
      Serial.printf("Dist: %.1f cm | Arred: %d | Aleat: %d | Soma: %d\n",
                    dist, distArredondada, aleatorio, valorFinal);
      Serial.printf("GET enviado para: %s | Código: %d\n", url.c_str(), httpCode);
    } else {
      Serial.printf("Erro ao enviar para %s: %s\n", url.c_str(), http.errorToString(httpCode).c_str());
    }

    http.end();
  } else {
    Serial.println("Wi-Fi desconectado. Requisição não enviada.");
  }
}

void loop() {
  distanciaCm = medirDist();

  lcd.setCursor(0, 0);
  lcd.print("Distância CM:   ");
  lcd.setCursor(0, 1);
  lcd.print("                ");
  lcd.setCursor(0, 1);
  lcd.print(distanciaCm, 1);

  /*if (distanciaCm < 10.0) {
    dispararGet(distanciaCm);

    for (int posDegrees = 0; posDegrees <= 180; posDegrees++) {
      servo.write(posDegrees);
      delay(1);
    }
    delay(1000);
    for (int posDegrees = 180; posDegrees >= 0; posDegrees--) {
      servo.write(posDegrees);
      delay(1);
    }
  }*/

  delay(200);
}