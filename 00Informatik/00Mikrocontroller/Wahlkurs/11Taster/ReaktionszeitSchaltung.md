<link rel="stylesheet" href="https://hi2272.github.io/StyleMD.css">


# Reaktionszeit messen
## Schaltung
![alt text](2FarbLEDTaster.png)  

## Code

### Variable definieren
Definiere eine Variable **zeit** vom Typ **long**.

```C++
long zeit;

void setup(){

}

void loop(){

}
```

### setup()
Setze den pinMode der beiden LED-Pins (Pin 10 und 11) als Ausgang (OUTPUT) und des Taster-Pins (Pin 6) als Eingang (INPUT).

Schalte den LED-Pin 11 LOW und den LED-Pin 10 HIGH. 

**Teste dein Programm:**   
Jetzt muss die rote LED leuchten.

### loop()

```C++
void loop(){
    if (digitalRead(6)==HIGH){
        while (digitalRead(6)==HIGH){
            delay(1);
        }
        digitalWrite(10,LOW);
        digitalWrite(11,HIGH);
        zeit = millis()+2000+random(3000);
        while (millis()<zeit){
            delay(1);
        }
        digitalWrite(10,HIGH);
        digitalWrite(11,LOW);
    }
}
```

### Erläuterungen zum Code
Wenn der Taster gedrückt wurde, wird...
1. solange gewartet, bis er wieder losgelassen ist.
2. die LED von rot auf grün geschaltet.
3. ein zufälliger (**random**) Zeitpunkt gewählt, der von jetzt (**millis()**) mindestens 2 Sekunden (**+2000**) und höchstens 5 Sekunden entfernt ist.  
**random(3000)** liefert eine Zufallszahl zwischen 0 und 3000.
4. solange gewartet, bis dieser Zeitpunkt erreicht ist.
5. Die LED von grün auf rot geschaltet.

## Messung der Reaktionszeit

Wenn die LED rot wird, muss der Nutzer so schnell wie möglich auf den Taster drücken. Das System misst diese Reaktionszeit.

Ergänze deine **loop()**-Methode um diese Zeilen:

```C++
    zeit=millis();
    while (digitalRead(taster)==LOW){
        delay(1);
    }
    zeit=millis()-zeit;
```
### Erläuterung zum Code
Wir speichern die aktuelle Zeit (**millis()**) in unserer Variable **zeit**.  
Dann wartet das System solange, bis der Taster wieder gedrückt wurde.  
Jetzt berechnet es die Zeitdifferenz, indem es von der aktuellen Zeit (**millis()**) die vorher gespeichert Zeit abzieht.

## Ausgabe des Ergebnisses
Das Ergebnis soll über den Seriellen Monitor am Computer angezeigt werden.  
Ergänze deine **setup()**-Methode um diese Zeile:  
```C++
Serial.begin(9600);
```
Damit schaltest du die Kommunikation zwischen dem Arduino und dem Computer über das USB-Kabel (Universal **Serial** Bus) ein und legst die Datenrate auf 9600 Baud fest. Pro Sekunde können damit 9600 Symbole übertragen werden.  

Um Text vom Arduino zum Computer zu senden, musst du am Ende der  **loop()**-Methode diese Zeilen einfügen:
```C++
Serial.print("Reaktionszeit: ");
Serial.print(zeit);
Serial.println(" ms");
```

Wenn du den Code hochgeladen hast, mussst du rechts oben in der Arduino-IDE den Seriellen Monitor einschalten:


Die Ausgabe kann dann so aussehen:
**Reaktionzeit: 2403 ms**

### Erläuterungen zum Code

**Serial.print()** schreibt Zeichenketten oder die Werte von Variablen an die Serielle Schnittstelle.  
**Serial.println()** fügt am Ende einen Zeilenumbruch ein.

## Zusatzaufgaben

### Weitere Textausgaben
Beim Start soll das System den Text "Reaktionstest - drücke die Taste" ausgeben.

Nach dem ersten Tastendruck soll der Text "Drücke die Taste erneut, wenn die LED grün wird" erscheinen.

### Methoden für die LED-Farben

Füge diese Methoden ein und verwende sie für den Farbwechsel der LEDs

```C++
void rot(){
    digitalWrite(10,HIGH);
    digitalWrite(11,LOW);
}

void gruen(){
    digitalWrite(10,LOW);
    digitalWrite(11,HIGH);
}
```


[zurück](../index.html)
