<link rel="stylesheet" href="https://hi2272.github.io/StyleMD.css">

# Taster

## Ein Taster als digitaler Sensor
![alt text](2024-10-09_09-01.png)

### Einschalten der gelben LED
```C++
void setup() {
  pinMode(8, OUTPUT);
  pinMode(9, OUTPUT);
  pinMode(10, OUTPUT);

  pinMode(2,INPUT);
  
  digitalWrite(8,LOW);  // aus
  digitalWrite(9,LOW);  // aus
  digitalWrite(10,LOW);  // aus

}

void loop() {
  if (digitalRead(2)==HIGH){
    digitalWrite(9, HIGH); // ein
  }
}
```

### Erklärung des Codes

```C++
  if (digitalRead(2)==HIGH){
```
Mit **digitalRead(2)** lesen wir den Wert des Tasterpins ein.  
Solange der Taster nicht gedrückt ist, ist er nur über den Widerstand mit GND verbunden. Sein Potential ist damit LOW.  
Wenn der Taster gedrückt wird, dann ist er mit +5V verbunden. Sein Potential wird damit HIGH.  
Mit **if** beginnt eine bedingte Anweisung. Der Befehl **digitalWrite(9, HIGH)** wird nur ausgeführt, **wenn** der Taster gedrückt ist.

### Zusatzaufgabe
Ändere den Code so ab, dass alle 3 LEDS beim Drücken des Tasters eingeschaltet werden.

[weiter](TasterBlink.html)



### Taster-Code
Als nächstes bauen wir den Taster in unseren Sketch ein:  
```C++
bool zustand=LOW;
int taster=2;
int ledPin=9;

void setup() {
  pinMode(ledPin, OUTPUT);
  digitalWrite(ledPin,LOW);  // aus
  
  pinMode(taster,INPUT);  
}

void loop() {
  if (digitalRead(taster)==HIGH){
    if (zustand==LOW){
        zustand=HIGH;
    } else {
        zustand=LOW;
    }
   digitalWrite(ledPin, zustand); // ein
   delay(1000);
  }  
  delay(1);
}
```
### Erläuterungen zum Code
#### bool zustand=LOW;
Wir definieren eine Variable, die den Zustand unserer LED speichert. Zu Beginn soll sie ausgeschaltet (LOW) sein.  
Der Datentyp bool lässt nur zwei Werte zu:  
- false = 0 = LOW
- true = 1 = HIGH  

Wir verwenden ihn, um zu speichern, ob unsere LED ein- oder ausgeschaltet ist.
#### if (digitalRead(taster)==HIGH){
Mit dieser Zeile wird geprüft, ob der Taster gedrückt ist. Der Arduino liest dazu das Potential des Pins D2 ab, der mit dem Taster verbunden ist.
- Wenn der Taster gedrückt ist, verbindet er D2 mit dem +5V-Pin des Arduinos. Damit liegen diese 5 V an D2 an und der Pin ist HIGH.  

- Wenn der Taster nicht gedrückt ist, ist Pin2 über den 10 kOhm Widerstand mit GND verbunden. Er wird damit auf LOW heruntergezogen (engl. Pull Down). 
- Der Widerstand verhindert einen Kurzschluss zwischen +5V und GND, wenn der Taster gedrückt ist. (Pull-Down-Widerstand)
#### if (zustand==LOW){...}
Hier wird die LED ein- oder ausgeschaltet. 
#### delay(1000);
Die Pause von 1000 ms soll verhindern, dass ein Tastendruck mehrfach ausgelesen wird.

[zurück](../index.html)
