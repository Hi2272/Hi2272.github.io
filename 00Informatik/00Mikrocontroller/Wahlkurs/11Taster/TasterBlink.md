## Code zum Einschalten aller LEDS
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
    digitalWrite(8, HIGH); // ein
    digitalWrite(9, HIGH); // ein
    digitalWrite(10, HIGH); // ein
  }
}
```

## Code zum Ein- und Ausschalten der LEDS

Damit wir die LEDs durch einen Druck auf den Taster auch wieder ausschalten können, müssen wir uns ihren Zustand merken. Wir definieren daher eine neue Variable zustand vom Typ **bool**. Diese kann entweder **wahr = HIGH** oder **falsch=LOW** als Wert annehmen und passt damit optimal zu unserer Frage, ob die LED ein (HIGH, wahr) oder aus (LOW, falsch) ist.  

```C++

bool zustand=LOW;

void setup() {
  pinMode(8, OUTPUT);
  pinMode(9, OUTPUT);
  pinMode(10, OUTPUT);

  pinMode(2,INPUT);
  
  digitalWrite(8,zustand);  // aus
  digitalWrite(9,zustand);  // aus
  digitalWrite(10,zustand);  // aus

}

void loop() {
  if (digitalRead(2)==HIGH){
    if (zustand==LOW){
        zustand = HIGH;
    } else {
        zustand = LOW;
    }

    digitalWrite(8, zustand); // ein oder aus
    digitalWrite(9, zustand); // ein oder aus
    digitalWrite(10, zustand); // ein oder aus
    delay(1000);
  }
}
```

## Erläuterungen zum Code

```C++
bool zustand=LOW;
```

Hier wird die Variable zustand deklariert und gleich mit dem Wert **LOW** für aus belegt (initalisiert).

```C++
  digitalWrite(8,zustand);  // aus
  digitalWrite(9,zustand);  // aus
  digitalWrite(10,zustand);  // aus
```

Beim Start des Systems werden alle LEDs wieder ausgeschaltet. Hierfür kann jetzt der Wert der Variable **zustand** verwendet werden. Die alte Form mit **LOW** funktioniert aber genauso.

```C++
    if (zustand==LOW){
        zustand = HIGH;
    } else {
        zustand = LOW;
    }
```
Hier wird der Wert der Variable zustand geändert. Wenn er ausgeschaltet (LOW) ist, dann wird er eingeschaltet (HIGH), ansonsten wird er ausgeschaltet (LOW), da er eingeschaltet (HIGH) war.  
Ins Deutsche übersetzt lautet der Code:

```C++
     Wenn zustand LOW ist, dann
          setze zustand auf HIGH
     sonst
          setze zustand auf LOW
````

```C++
    delay(1000);
```

Durch die Pause von 1 Sekunde ist sichergestellt, dass der Nutzer den Taster wieder losgelassen hat. Sonst besteht die Gefahr, dass die LEDs ein- und sofort wieder ausgeschaltet werden. Dieser feste Zeitpuffer kann auch durch eine elegantere Schleife ersetzt werden:

```C++
    while (digitalRead(2)==HIGH){
        delay(1);
    }
```
Solange wie der Taster gedrückt ist, wartet das System. Es verlässt diese Schleife erst, wenn der Taster losgelassen wurde. Auf diese Weise ist sichergestellt, dass ein Tastendruck auch nur einmal verarbeitet wird.

## Zusatzaufgabe
Verkürze den Code, indem du die Zeilen **if (zustand==LOW){...} else {...}** durch diese Zeile ersetzt: **zustand=!zustand;**  

**Erklärung**   
Das **!**-Zeichen kehrt den Wert automatisch um: **!HIGH = LOW** und **!LOW = HIGH**. Es steht für ein logisches **NICHT**: NICHT WAHR = FALSCH und NICHT FALSCH = WAHR.

