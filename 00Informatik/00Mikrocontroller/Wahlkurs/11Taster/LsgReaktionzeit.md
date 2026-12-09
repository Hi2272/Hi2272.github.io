```C++
long zeit;

void rot(){
    digitalWrite(10,HIGH);
    digitalWrite(11,LOW);
}

void gruen(){
    digitalWrite(10,LOW);
    digitalWrite(11,HIGH);
}

void setup(){
    Serial.begin(9600);
    pinMode(10,OUTPUT);
    pinMode(11,OUTPUT);
    pinMode(6,INPUT);
    rot();
    Serial.println("Reaktionstest: Drücke die Taste");
}

void loop(){
    if (digitalRead(6)==HIGH){
        while (digitalRead(6)==HIGH){
            delay(1);
        }
        gruen();
        Serial.println("Drücke die Taste erneut, wenn die LED rot wird!");
        zeit = millis()+2000+random(3000);
        while (millis()<zeit){
            delay(1);
        }
        rot();
    }
    zeit=millis();
    while (digitalRead(6)==LOW){
        delay(1);
    }
    zeit=millis()-zeit;
    Serial.print("Reaktionszeit: ");
    Serial.print(zeit);
    Serial.println(" ms");
    while (digitalRead(6)==HIGH){
        delay(1);
    }
}

```
