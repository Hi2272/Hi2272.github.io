# Anleitung SafeExamBrowser

## Installation
### Ipads
Installation des Programms Safe Exam Browser über den Appstore.

### Computer
Download und Installation von dieser Seite:
https://safeexambrowser.org/download_en.html

## Grundprinzip

Das Programm muss auf den Rechnern oder Tablets der Schüler installiert werden. Zum Start einer Übung öffnen die Schüler mit diesem Programm eine **.seb-Datei**. Nach dem Öffnen dieser Datei sind alle übrigen Programme auf dem Schülergerät blockiert.
Die Blockade wird erst nach dem Beenden des Programms aufgehoben. Hierzu muss der Schüler einen Code eingeben, der ihm vom Lehrer mitgeteilt wird. 

## Erstellen der .seb-Dateien

Mit dem Safe Exam Browser wird auch das **SEB Configuration Tool** installiert. Mit diesem Programm können .seb-Dateien erstellt oder bearbeitet werden.

### 1. Passwörter
![alt text](Config01.png)
1. Hier wird die Adresse der Online-Übung eingetragen, die in der Übung aufgerufen wird.
2. Der Schüler muss die Übung beenden können, um das IPad wieder zu entsperren.
3. Hier muss ein Passwort festgelegt werden, damit das IPad in den Sperrmodus geht.
![alt text](Config02.png)
1. Hier muss **Starting an exam** angewählt sein, damit der SEB regelmäßig neue Prüfungen scannen kann.
   


## Verteilen der .seb-Dateien
### Computerraum
Die **seb-Dateien** werden vom Lehrer an die Schülerrechner oder ins Laufwerk Tausch geschickt. Die Schüler öffnen sie von dort mit dem Safe Exam Browser

Alternativ können die seb-Dateien auch auf einem Internetserver gespeichert werden und von dort heruntergeladen werden.

### Ipad
Die **seb-Dateien** werden auf einem Internetserver gehostet.  
Auf der Seite https://www.qrcode-monkey.com/ wird ein QR-Code erstellt, der auf die gespeicherte seb-Datei verweist. Hierbei muss der Vorsatz http durch seb ersetzt werden:
Bsp.: **seb**://hi2272.github.io/00seb/Attributeditor/Attributeditor.seb
Die meisten QR-Code Generatoren streiken an dieser Stelle, da sie den Link nicht als regulären Hyperlink anerkennen.

Der QR-Code kann in einer beliebigen Datei gespeichert und den Schülern projiziert werden. Sie scannen ihn mit der Safe Exam Browser App und starten damit die Übung.

