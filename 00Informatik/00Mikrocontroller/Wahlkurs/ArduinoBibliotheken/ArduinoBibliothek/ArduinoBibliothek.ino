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
