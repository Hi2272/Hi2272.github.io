# CRC-Berechnung

Zu übertragende Daten: 3 Byte = 24 Bit : f = 1111 0000 0000 0000 0000 0000 

Polynom zur Berechnung: 2 Byte = 16 Bit: g = 0001 0000 0010 0001

1. Schritt:
   f um 16 Stellen nach links verschieben
   1111 0000 0000 0000 0000 0000 **0000 0000 0000 0000**
2. Ermitteln des Restes der Division von f mit g
    1111 0000 0000 0000 0000 0000 **0000 0000 0000 0000**
    0001 0000 0010 0001

    1110 0000 0010 0001 
