const form = document.getElementById("form");
const filenameInput = document.getElementById("filename");
const result = document.getElementById("result");
const qrBox = document.getElementById("qr");
const addressText = document.getElementById("address");
const message = document.getElementById("message");

const baseUrl = "seb://hi2272.github.io/00seb/";

form.addEventListener("submit", (event) => {
  event.preventDefault();
  message.textContent = "";

  if (typeof QRCode === "undefined") {
    message.textContent =
      "Die QR-Code-Bibliothek konnte nicht geladen werden. Prüfe deine Internetverbindung und lade die Seite erneut.";
    result.hidden = true;
    return;
  }

  let filename = filenameInput.value.trim();

  if (!filename) {
    message.textContent = "Bitte gib einen Dateinamen ein.";
    return;
  }

  // Entfernt versehentlich eingegebene Pfade und ergänzt bei Bedarf .seb.
  filename = filename.replace(/[\\/]+/g, "");

  if (!filename.toLowerCase().endsWith(".seb")) {
    filename += ".seb";
  }

  const address = baseUrl + encodeURIComponent(filename);

  qrBox.replaceChildren();

  new QRCode(qrBox, {
    text: address,
    width: 220,
    height: 220,
    correctLevel: QRCode.CorrectLevel.H
  });

  addressText.textContent = address;
  result.hidden = false;
});
