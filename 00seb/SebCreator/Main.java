import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {

    private static final File CONFIG_FILE =
        new File("seb-config.json");

    private static final File TEMPLATE_FILE =
        new File("template.seb");

    // Öffentliches Verzeichnis, in das die erzeugten Unterordner
    // einschließlich ihrer Dateien veröffentlicht werden.
    private static final String PUBLIC_SEB_BASE_URL =
        "seb://hi2272.github.io/00seb/";

    private static JTextField directoryField;
    private static JLabel qrLabel;
    private static JLabel addressLabel;
    private static JLabel statusLabel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::createWindow);
    }

    private static void createWindow() {
        JFrame frame = new JFrame("SEB-QR-Code erstellen");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTextField titleField = new JTextField(28);
        JTextField urlField = new JTextField(28);

        directoryField = new JTextField(28);
        directoryField.setEditable(false);

        JCheckBox allowSubpagesCheckBox =
            new JCheckBox("Unterseiten erlauben");

        JButton browseButton = new JButton("Suchen …");
        JButton generateButton =
            new JButton("Ordner und QR-Code erstellen");

        qrLabel = new JLabel("", SwingConstants.CENTER);
        addressLabel = new JLabel(" ");
        statusLabel = new JLabel(" ");

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 4, 5, 4);

        c.gridy = 0;
        panel.add(new JLabel("Titel:"), c);

        c.gridy = 1;
        panel.add(titleField, c);

        c.gridy = 2;
        panel.add(new JLabel("URL:"), c);

        c.gridy = 3;
        panel.add(urlField, c);

        c.gridy = 4;
        panel.add(new JLabel("SEB-Verzeichnis:"), c);

        JPanel directoryPanel =
            new JPanel(new BorderLayout(8, 0));

        directoryPanel.add(directoryField, BorderLayout.CENTER);
        directoryPanel.add(browseButton, BorderLayout.EAST);

        c.gridy = 5;
        panel.add(directoryPanel, c);

        c.gridy = 6;
        panel.add(allowSubpagesCheckBox, c);

        c.gridy = 7;
        panel.add(generateButton, c);

        c.gridy = 8;
        c.fill = GridBagConstraints.NONE;
        panel.add(qrLabel, c);

        c.gridy = 9;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(addressLabel, c);

        c.gridy = 10;
        panel.add(statusLabel, c);

        browseButton.addActionListener(
            event -> chooseDirectory(frame)
        );

        generateButton.addActionListener(event -> {
                    String title = titleField.getText().trim();
                    String url = normalizeUrl(urlField.getText());
                    String directoryPath = directoryField.getText().trim();
                    boolean allowSubpages =
                        allowSubpagesCheckBox.isSelected();

                    clearQr();

                    if (title.isEmpty()) {
                        statusLabel.setText("Bitte gib einen Titel ein.");
                        return;
                    }

                    if (!isSafeFileName(title)) {
                        statusLabel.setText(
                            "Der Titel ist als Datei- oder Ordnername ungültig."
                        );
                        return;
                    }

                    if (url == null || !isHttpUrl(url)) {
                        statusLabel.setText(
                            "Bitte gib eine gültige Website-Adresse ein."
                        );
                        return;
                    }

                    // HTTPS zuerst prüfen. Wenn es nicht erreichbar ist,
                    // wird HTTP versucht. Die verwendete URL wird danach
                    // für startURL und die Filterregex verwendet.
                    try {
                        url = checkUrlWithHttpFallback(url);
                        urlField.setText(url);
                    } catch (IOException ex) {
                        statusLabel.setText(
                            "<html>Die URL konnte weder über HTTPS "
                            + "noch über HTTP geladen werden: "
                            + escapeHtml(ex.getMessage())
                            + "</html>"
                        );
                        frame.pack();
                        return;
                    }

                    if (directoryPath.isEmpty()) {
                        statusLabel.setText(
                            "Bitte wähle ein SEB-Verzeichnis aus."
                        );
                        return;
                    }

                    File sebDirectory = new File(directoryPath);

                    if (!sebDirectory.isDirectory()) {
                        statusLabel.setText(
                            "Das SEB-Verzeichnis ist ungültig."
                        );
                        return;
                    }

                    if (!TEMPLATE_FILE.isFile()) {
                        statusLabel.setText(
                            "template.seb wurde im Programm-Arbeitsverzeichnis "
                            + "nicht gefunden."
                        );
                        return;
                    }

                    File rootIndex = new File(sebDirectory, "index.html");

                    if (!rootIndex.isFile()) {
                        statusLabel.setText(
                            "Im SEB-Stammverzeichnis fehlt die index.html."
                        );
                        return;
                    }

                    File newFolder = null;

                    try {
                        String templateText = new String(
                                Files.readAllBytes(TEMPLATE_FILE.toPath()),
                                StandardCharsets.UTF_8
                            );

                        // Vor dem Erstellen des Ordners prüfen,
                        // ob sich die Vorlage anpassen lässt.
                        String sebContent = createSebContent(
                                templateText,
                                url,
                                allowSubpages
                            );

                        newFolder = createUniqueFolder(sebDirectory, title);

                        if (newFolder == null) {
                            statusLabel.setText(
                                "Der neue Ordner konnte nicht erstellt werden."
                            );
                            return;
                        }

                        String folderName = newFolder.getName();
                        String encodedFolderName =
                            encodePathSegment(folderName);

                        // Die SEB-Datei liegt innerhalb des neuen Ordners.
                        String qrAddress = PUBLIC_SEB_BASE_URL
                            + encodedFolderName
                            + "/"
                            + encodedFolderName
                            + ".seb";

                        BufferedImage image = createQrCode(qrAddress);

                        File sebFile =
                            new File(newFolder, folderName + ".seb");

                        Files.write(
                            sebFile.toPath(),
                            sebContent.getBytes(StandardCharsets.UTF_8)
                        );

                        File pngFile =
                            new File(newFolder, folderName + ".png");

                        if (!ImageIO.write(image, "png", pngFile)) {
                            throw new IOException(
                                "Kein PNG-Bildschreiber verfügbar."
                            );
                        }

                        String html = createHtmlPage(
                                title,
                                folderName,
                                url
                            );

                        File indexFile = new File(newFolder, "index.html");

                        Files.write(
                            indexFile.toPath(),
                            html.getBytes(StandardCharsets.UTF_8)
                        );

                        appendFolderLinkToRootIndex(
                            sebDirectory,
                            folderName
                        );

                        qrLabel.setIcon(new ImageIcon(image));
                        addressLabel.setText(
                            "<html>" + escapeHtml(qrAddress) + "</html>"
                        );

                        statusLabel.setText(
                            "Dateien erstellt in: "
                            + newFolder.getAbsolutePath()
                        );

                    } catch (IOException ex) {
                        statusLabel.setText(
                            "<html>Fehler beim Lesen oder Speichern: "
                            + escapeHtml(ex.getMessage())
                            + partialOutputHint(newFolder)
                            + "</html>"
                        );
                        clearQr();

                    } catch (WriterException ex) {
                        statusLabel.setText(
                            "<html>Der QR-Code konnte nicht erstellt werden."
                            + partialOutputHint(newFolder)
                            + "</html>"
                        );
                        clearQr();

                    } catch (IllegalArgumentException ex) {
                        statusLabel.setText(
                            "<html>Ungültige Eingabe: "
                            + escapeHtml(ex.getMessage())
                            + "</html>"
                        );
                        clearQr();
                    }

                    frame.pack();
            });

        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        String savedDirectory = loadDirectoryFromJson();

        if (savedDirectory != null
        && !savedDirectory.trim().isEmpty()) {
            directoryField.setText(savedDirectory);
        } else {
            SwingUtilities.invokeLater(
                () -> chooseDirectory(frame)
            );
        }
    }

    private static String checkUrlWithHttpFallback(String address)
    throws IOException {
        URI uri = URI.create(address);
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);

        if ("http".equals(scheme)) {
            int status = checkUrl(address);

            if (status >= 200 && status < 400) {
                return address;
            }

            throw new IOException(
                "HTTP antwortete mit Status " + status + "."
            );
        }

        if (!"https".equals(scheme)) {
            throw new IOException(
                "Es wird eine HTTP- oder HTTPS-Adresse benötigt."
            );
        }

        IOException httpsFailure;

        try {
            int status = checkUrl(address);

            if (status >= 200 && status < 400) {
                return address;
            }

            httpsFailure = new IOException(
                "HTTPS antwortete mit Status " + status + "."
            );

        } catch (IOException ex) {
            httpsFailure = ex;
        }

        String httpAddress =
            address.replaceFirst("(?i)^https://", "http://");

        try {
            int status = checkUrl(httpAddress);

            if (status >= 200 && status < 400) {
                return httpAddress;
            }

            throw new IOException(
                "HTTPS war nicht erfolgreich ("
                + httpsFailure.getMessage()
                + "); HTTP antwortete mit Status "
                + status
                + "."
            );

        } catch (IOException httpFailure) {
            if (httpFailure.getMessage() != null
            && httpFailure.getMessage().startsWith(
                "HTTPS war nicht erfolgreich")) {
                throw httpFailure;
            }

            throw new IOException(
                "HTTPS war nicht erfolgreich ("
                + httpsFailure.getMessage()
                + "); auch HTTP konnte nicht geladen werden: "
                + httpFailure.getMessage(),
                httpFailure
            );
        }
    }

    private static int checkUrl(String address) throws IOException {
        HttpURLConnection connection =
            (HttpURLConnection) new URL(address).openConnection();

        try {
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 SEB-URL-Check"
            );

            return connection.getResponseCode();
        } finally {
            connection.disconnect();
        }
    }

    private static String partialOutputHint(File folder) {
        if (folder == null) {
            return "";
        }

        return "<br>Der bereits angelegte Ordner enthält eventuell "
        + "unvollständige Dateien: "
        + escapeHtml(folder.getAbsolutePath());
    }

    private static String createSebContent(
    String templateText,
    String url,
    boolean allowSubpages
    ) throws IOException {

        String urlRegex = createUrlRegex(url, allowSubpages);

        String result = replaceStringAfterKey(
                templateText,
                "<key>startURL</key>",
                url
            );

        result = replaceExpressionAfterUrlFilterRules(
            result,
            urlRegex
        );

        // Auch die ältere Filterkonfiguration aktualisieren.
        result = replaceStringAfterKey(
            result,
            "<key>whitelistURLFilter</key>",
            urlRegex
        );

        // Beide Filter bleiben unabhängig von der Checkbox aktiv.
        result = replaceBooleanAfterKey(
            result,
            "<key>URLFilterEnable</key>",
            true
        );

        result = replaceBooleanAfterKey(
            result,
            "<key>enableURLFilter</key>",
            true
        );

        // Der ältere Whitelist-Eintrag enthält einen Regex.
        result = replaceBooleanAfterKey(
            result,
            "<key>urlFilterRegex</key>",
            true
        );

        return result;
    }

    private static String createUrlRegex(
    String url,
    boolean allowSubpages
    ) {
        URI uri = URI.create(url);

        if (!isHttpUrl(url)) {
            throw new IllegalArgumentException(
                "Es wird eine gültige HTTP- oder HTTPS-URL benötigt."
            );
        }

        if (allowSubpages) {
            String host = uri.getHost().toLowerCase(Locale.ROOT);

            // www. entfernen, damit z. B. auch cdn.mathegym.de
            // freigegeben wird, wenn die Start-URL www.mathegym.de ist.
            if (host.startsWith("www.")) {
                host = host.substring(4);
            }

            String escapedHost = escapeRegexLiteral(host);

            // Erlaubt HTTP/HTTPS, Subdomains, optionale Ports
            // sowie beliebige Pfade, Query-Parameter und Fragmente.
            return "^https?://(?:[A-Za-z0-9-]+\\.)*"
            + escapedHost
            + "(?::\\d+)?(?:[/?#].*)?$";
        }

        // Checkbox aus: nur die konkrete Startadresse zulassen.
        String path = uri.getRawPath();

        if (path == null) {
            path = "";
        }

        // Abschließende Schrägstriche vereinheitlichen.
        while (path.endsWith("/") && !path.isEmpty()) {
            path = path.substring(0, path.length() - 1);
        }

        String baseUrl = uri.getScheme()
            + "://"
            + uri.getRawAuthority()
            + path;

        String escapedBase = escapeRegexLiteral(baseUrl);

        // Nur die Start-URL, optionaler abschließender Schrägstrich,
        // Query-Parameter und Fragmente erlauben.
        return "^" + escapedBase + "/?(?:[?#].*)?$";
    }

    private static String escapeRegexLiteral(String text) {
        StringBuilder escaped = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);

            if ("\\.^$|?*+()[]{}-".indexOf(ch) >= 0) {
                escaped.append('\\');
            }

            escaped.append(ch);
        }

        return escaped.toString();
    }

    private static String replaceExpressionAfterUrlFilterRules(
    String text,
    String replacement
    ) throws IOException {

        String rulesKey = "<key>URLFilterRules</key>";

        int rulesIndex = text.indexOf(rulesKey);

        if (rulesIndex < 0) {
            throw new IOException(
                "Der Schlüssel " + rulesKey
                + " fehlt in template.seb."
            );
        }

        Pattern arrayStartPattern =
            Pattern.compile("\\s*<array\\s*>");

        Matcher arrayStartMatcher =
            arrayStartPattern.matcher(text);

        arrayStartMatcher.region(
            rulesIndex + rulesKey.length(),
            text.length()
        );

        if (!arrayStartMatcher.lookingAt()) {
            throw new IOException(
                "Nach " + rulesKey
                + " wurde kein nichtleeres Array gefunden."
            );
        }

        int arrayStart = arrayStartMatcher.end();
        int arrayEnd = text.indexOf("</array>", arrayStart);

        if (arrayEnd < 0) {
            throw new IOException(
                "Das Array nach " + rulesKey
                + " ist nicht geschlossen."
            );
        }

        // Die Vorlage enthält eine URL-Regel.
        // Nur deren Ausdruck innerhalb von URLFilterRules ändern.
        String rulesContent =
            text.substring(arrayStart, arrayEnd);

        rulesContent = replaceStringAfterKey(
            rulesContent,
            "<key>expression</key>",
            replacement
        );

        rulesContent = replaceBooleanAfterKey(
            rulesContent,
            "<key>regex</key>",
            true
        );

        return text.substring(0, arrayStart)
        + rulesContent
        + text.substring(arrayEnd);
    }

    private static String replaceStringAfterKey(
    String text,
    String key,
    String replacement
    ) throws IOException {

        int keyIndex = text.indexOf(key);

        if (keyIndex < 0) {
            throw new IOException(
                "Der Schlüssel " + key
                + " fehlt in template.seb."
            );
        }

        // Unterstützt sowohl <string>...</string>
        // als auch leere Werte wie <string />.
        Pattern stringPattern = Pattern.compile(
                "(\\s*)(?:<string\\s*/>|<string>.*?</string>)",
                Pattern.DOTALL
            );

        Matcher matcher = stringPattern.matcher(text);

        matcher.region(
            keyIndex + key.length(),
            text.length()
        );

        if (!matcher.lookingAt()) {
            throw new IOException(
                "Nach " + key
                + " wurde kein direkter String-Wert gefunden."
            );
        }

        String newValue = matcher.group(1)
            + "<string>"
            + escapeXml(replacement)
            + "</string>";

        return text.substring(0, matcher.start())
        + newValue
        + text.substring(matcher.end());
    }

    private static String replaceBooleanAfterKey(
    String text,
    String key,
    boolean value
    ) throws IOException {

        int keyIndex = text.indexOf(key);

        if (keyIndex < 0) {
            throw new IOException(
                "Der Schlüssel " + key
                + " fehlt in template.seb."
            );
        }

        Pattern booleanPattern = Pattern.compile(
                "(\\s*)<(?:true|false)\\s*/>"
            );

        Matcher matcher = booleanPattern.matcher(text);

        matcher.region(
            keyIndex + key.length(),
            text.length()
        );

        // Nur den direkt folgenden Wert ersetzen,
        // nicht versehentlich einen späteren booleschen Wert.
        if (!matcher.lookingAt()) {
            throw new IOException(
                "Nach " + key
                + " wurde kein direkter boolescher Wert gefunden."
            );
        }

        String newValue = matcher.group(1)
            + (value ? "<true />" : "<false />");

        return text.substring(0, matcher.start())
        + newValue
        + text.substring(matcher.end());
    }

    private static String createHtmlPage(
    String title,
    String folderName,
    String url
    ) {
        String imagePath =
            encodePathSegment(folderName + ".png");
        String sebPath =
            encodePathSegment(folderName + ".seb");

        return "<!DOCTYPE html>\n"
        + "<html lang=\"de\">\n"
        + "<head>\n"
        + "  <meta charset=\"UTF-8\">\n"
        + "  <meta name=\"viewport\" "
        + "content=\"width=device-width, initial-scale=1\">\n"
        + "  <title>" + escapeHtml(title) + "</title>\n"
        + "</head>\n"
        + "<body>\n"
        + "  <h1>" + escapeHtml(title) + "</h1>\n"
        + "  <p>Starte auf dem iPad die "
        + "<b>App Safe Exam Browser</b> "
        + "und scanne diesen QR-Code:</p>\n"
        + "  <img src=\"" + escapeHtml(imagePath)
        + "\" alt=\"QR-Code für die SEB-Datei\">\n"
        + "  <p><a href=\"" + escapeHtml(sebPath)
        + "\">Link zur SEB-Datei</a></p>\n"
        + "  <p><a href=\"" + escapeHtml(url)
        + "\">Link zur Website</a></p>\n"
        + "</body>\n"
        + "</html>\n";
    }

    private static File createUniqueFolder(
    File parent,
    String title
    ) {
        File folder = new File(parent, title);

        if (folder.mkdir()) {
            return folder;
        }

        if (!folder.exists()) {
            return null;
        }

        int number = 1;

        while (number < Integer.MAX_VALUE) {
            folder = new File(parent, title + number);

            if (folder.mkdir()) {
                return folder;
            }

            if (!folder.exists()) {
                return null;
            }

            number++;
        }

        return null;
    }

    private static boolean isSafeFileName(String name) {
        if (name.isEmpty()
        || name.equals(".")
        || name.equals("..")
        || name.endsWith(".")
        || name.endsWith(" ")
        || name.matches(".*[<>:\"/\\\\|?*\\p{Cntrl}].*")) {
            return false;
        }

        // Reservierte Windows-Dateinamen ausschließen.
        return !name.matches(
            "(?i)^(?:CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\\..*)?$"
        );
    }

    private static boolean isHttpUrl(String text) {
        if (text == null) {
            return false;
        }

        try {
            URI uri = new URI(text);
            String scheme = uri.getScheme();

            return uri.getHost() != null
            && uri.getRawUserInfo() == null
            && scheme != null
            && (scheme.equalsIgnoreCase("http")
                || scheme.equalsIgnoreCase("https"));

        } catch (Exception ex) {
            return false;
        }
    }

    private static BufferedImage createQrCode(String text)
    throws WriterException {

        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.MARGIN, 2);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

        QRCodeWriter writer = new QRCodeWriter();

        BitMatrix matrix = writer.encode(
                text,
                BarcodeFormat.QR_CODE,
                240,
                240,
                hints
            );

        return MatrixToImageWriter.toBufferedImage(matrix);
    }

    private static void chooseDirectory(JFrame parent) {
        JFileChooser chooser = new JFileChooser();

        chooser.setDialogTitle("SEB-Verzeichnis auswählen");
        chooser.setFileSelectionMode(
            JFileChooser.DIRECTORIES_ONLY
        );
        chooser.setAcceptAllFileFilterUsed(false);

        String currentPath = directoryField.getText().trim();

        if (!currentPath.isEmpty()) {
            File currentDirectory = new File(currentPath);

            if (currentDirectory.isDirectory()) {
                chooser.setCurrentDirectory(currentDirectory);
            }
        }

        int result = chooser.showOpenDialog(parent);

        if (result == JFileChooser.APPROVE_OPTION) {
            String selectedPath =
                chooser.getSelectedFile().getAbsolutePath();

            directoryField.setText(selectedPath);

            if (saveDirectoryToJson(selectedPath)) {
                statusLabel.setText(
                    "SEB-Verzeichnis gespeichert."
                );
            } else {
                statusLabel.setText(
                    "Verzeichnis gewählt, aber JSON-Datei "
                    + "nicht gespeichert."
                );
            }

            parent.pack();
        }
    }

    private static String loadDirectoryFromJson() {
        if (!CONFIG_FILE.isFile()) {
            return "";
        }

        try {
            String json = new String(
                    Files.readAllBytes(CONFIG_FILE.toPath()),
                    StandardCharsets.UTF_8
                );

            Pattern pattern = Pattern.compile(
                    "\"sebDirectory\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\""
                );

            Matcher matcher = pattern.matcher(json);

            if (matcher.find()) {
                return unescapeJson(matcher.group(1));
            }

        } catch (IOException | IllegalArgumentException ex) {
            return "";
        }

        return "";
    }

    private static boolean saveDirectoryToJson(
    String directory
    ) {
        String json = "{\n  \"sebDirectory\": \""
            + escapeJson(directory)
            + "\"\n}\n";

        try {
            Files.write(
                CONFIG_FILE.toPath(),
                json.getBytes(StandardCharsets.UTF_8)
            );
            return true;

        } catch (IOException ex) {
            return false;
        }
    }

    private static String escapeJson(String text) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);

            switch (ch) {
                case '\\':
                    result.append("\\\\");
                    break;
                case '"':
                    result.append("\\\"");
                    break;
                case '\b':
                    result.append("\\b");
                    break;
                case '\f':
                    result.append("\\f");
                    break;
                case '\n':
                    result.append("\\n");
                    break;
                case '\r':
                    result.append("\\r");
                    break;
                case '\t':
                    result.append("\\t");
                    break;
                default:
                    if (ch < 0x20) {
                        result.append(
                            String.format("\\u%04x", (int) ch)
                        );
                    } else {
                        result.append(ch);
                    }
            }
        }

        return result.toString();
    }

    private static String unescapeJson(String text) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);

            if (ch != '\\') {
                result.append(ch);
                continue;
            }

            if (++i >= text.length()) {
                throw new IllegalArgumentException(
                    "Ungültige JSON-Zeichenfolge."
                );
            }

            char escaped = text.charAt(i);

            switch (escaped) {
                case '"':
                case '\\':
                case '/':
                    result.append(escaped);
                    break;
                case 'b':
                    result.append('\b');
                    break;
                case 'f':
                    result.append('\f');
                    break;
                case 'n':
                    result.append('\n');
                    break;
                case 'r':
                    result.append('\r');
                    break;
                case 't':
                    result.append('\t');
                    break;
                case 'u':
                    if (i + 4 >= text.length()) {
                        throw new IllegalArgumentException(
                            "Ungültige Unicode-Escape-Sequenz."
                        );
                    }

                    String hex = text.substring(i + 1, i + 5);
                    result.append(
                        (char) Integer.parseInt(hex, 16)
                    );
                    i += 4;
                    break;
                default:
                    throw new IllegalArgumentException(
                        "Unbekannte JSON-Escape-Sequenz."
                    );
            }
        }

        return result.toString();
    }

    private static String escapeXml(String text) {
        return text.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;");
    }

    private static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }

        return text.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
    }

    private static String encodePathSegment(String text) {
        try {
            return URLEncoder.encode(
                text,
                StandardCharsets.UTF_8.name()
            ).replace("+", "%20");

        } catch (java.io.UnsupportedEncodingException ex) {
            throw new IllegalStateException(
                "UTF-8 ist nicht verfügbar.",
                ex
            );
        }
    }

    private static void clearQr() {
        qrLabel.setIcon(null);
        addressLabel.setText(" ");
    }

    private static String normalizeUrl(String input) {
        if (input == null) {
            return null;
        }

        String url = input.trim();

        if (url.isEmpty()) {
            return null;
        }

        // Ergänzt https://, wenn noch kein Protokoll angegeben wurde.
        if (!url.matches("(?i)^https?://.*")) {
            url = "https://" + url;
        }

        try {
            URI uri = new URI(url);

            if (!isHttpUrl(url)) {
                return null;
            }

            // Domain und Protokoll vereinheitlichen.
            String scheme =
                uri.getScheme().toLowerCase(Locale.ROOT);

            String authority =
                uri.getRawAuthority().toLowerCase(Locale.ROOT);

            StringBuilder normalized = new StringBuilder();
            normalized.append(scheme);
            normalized.append("://");
            normalized.append(authority);

            if (uri.getRawPath() != null) {
                normalized.append(uri.getRawPath());
            }

            if (uri.getRawQuery() != null) {
                normalized.append('?');
                normalized.append(uri.getRawQuery());
            }

            if (uri.getRawFragment() != null) {
                normalized.append('#');
                normalized.append(uri.getRawFragment());
            }

            // www. wird nicht automatisch ergänzt:
            // Domains mit und ohne www. können unterschiedliche
            // Websites sein.
            return new URI(normalized.toString()).toASCIIString();

        } catch (Exception ex) {
            return null;
        }
    }

    private static void appendFolderLinkToRootIndex(
    File sebDirectory,
    String folderName
    ) throws IOException {

        File rootIndex = new File(sebDirectory, "index.html");

        if (!rootIndex.isFile()) {
            throw new IOException(
                "Im SEB-Stammverzeichnis wurde keine index.html "
                + "gefunden: "
                + rootIndex.getAbsolutePath()
            );
        }

        String content = new String(
                Files.readAllBytes(rootIndex.toPath()),
                StandardCharsets.UTF_8
            );

        String encodedFolderName =
            encodePathSegment(folderName);

        String id = folderName
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9_-]+", "-")
            .replaceAll("^-+|-+$", "");

        if (id.isEmpty()) {
            id = "ordner";
        }

        String link = "  <h2 id=\""
            + escapeHtml(id)
            + "\"><a href=\""
            + escapeHtml(encodedFolderName + "/index.html")
            + "\">"
            + escapeHtml(folderName)
            + "</a></h2>\n";

        String lowerContent =
            content.toLowerCase(Locale.ROOT);

        int bodyEnd = lowerContent.lastIndexOf("</body>");

        if (bodyEnd >= 0) {
            content = content.substring(0, bodyEnd)
            + link
            + content.substring(bodyEnd);
        } else {
            content = content + "\n" + link;
        }

        Files.write(
            rootIndex.toPath(),
            content.getBytes(StandardCharsets.UTF_8)
        );
    }
}
