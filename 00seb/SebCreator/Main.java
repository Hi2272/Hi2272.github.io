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
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {
    private static final File CONFIG_FILE = new File("seb-config.json");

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
        directoryField = new JTextField(28);
        directoryField.setEditable(false);

        JCheckBox allowSubpagesCheckBox =
            new JCheckBox("Unterseiten erlauben");

        JButton browseButton = new JButton("Suchen …");
        JButton generateButton = new JButton("Ordner und QR-Code erstellen");

        qrLabel = new JLabel("", SwingConstants.CENTER);
        addressLabel = new JLabel(" ");
        statusLabel = new JLabel(" ");

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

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
        panel.add(new JLabel("SEB-Verzeichnis:"), c);

        JPanel directoryPanel = new JPanel(new BorderLayout(8, 0));
        directoryPanel.add(directoryField, BorderLayout.CENTER);
        directoryPanel.add(browseButton, BorderLayout.EAST);

        c.gridy = 3;
        panel.add(directoryPanel, c);

        c.gridy = 4;
        panel.add(allowSubpagesCheckBox, c);

        c.gridy = 5;
        panel.add(generateButton, c);

        c.gridy = 6;
        c.fill = GridBagConstraints.NONE;
        panel.add(qrLabel, c);

        c.gridy = 7;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(addressLabel, c);

        c.gridy = 8;
        panel.add(statusLabel, c);

        browseButton.addActionListener(event -> chooseDirectory(frame));

        generateButton.addActionListener(event -> {
                    String title = titleField.getText().trim();
                    String directoryPath = directoryField.getText().trim();

                    if (title.isEmpty()) {
                        statusLabel.setText("Bitte gib einen Titel ein.");
                        clearQr();
                        return;
                    }

                    if (!isSafeFileName(title)) {
                        statusLabel.setText(
                            "Der Titel darf keine Dateipfad-Zeichen enthalten."
                        );
                        clearQr();
                        return;
                    }

                    if (directoryPath.isEmpty()) {
                        statusLabel.setText("Bitte wähle ein SEB-Verzeichnis aus.");
                        clearQr();
                        return;
                    }

                    File sebDirectory = new File(directoryPath);

                    if (!sebDirectory.isDirectory()) {
                        statusLabel.setText("Das SEB-Verzeichnis ist ungültig.");
                        clearQr();
                        return;
                    }

                    String sebPathPart = getPathStartingAtHi2272(directoryPath);

                    if (sebPathPart == null) {
                        statusLabel.setText(
                            "Im SEB-Verzeichnis wurde kein Pfadteil „hi2272“ gefunden."
                        );
                        clearQr();
                        return;
                    }

                    File newFolder = createUniqueFolder(sebDirectory, title);

                    if (newFolder == null) {
                        statusLabel.setText("Der neue Ordner konnte nicht erstellt werden.");
                        clearQr();
                        return;
                    }

                    String folderName = newFolder.getName();
                    String qrAddress = "seb://Hi2272.github.io/00seb/" + folderName + ".seb";

                    try {
                        BufferedImage image = createQrCode(qrAddress);
                        File pngFile = new File(newFolder, folderName + ".png");

                        ImageIO.write(image, "png", pngFile);

                        qrLabel.setIcon(new ImageIcon(image));
                        addressLabel.setText("<html>" + escapeHtml(qrAddress) + "</html>");
                        statusLabel.setText(
                            "Ordner und QR-Code erstellt: " + pngFile.getAbsolutePath()
                        );

                    } catch (WriterException ex) {
                        statusLabel.setText("Der QR-Code konnte nicht erstellt werden.");
                        clearQr();
                    } catch (IOException ex) {
                        statusLabel.setText("Die PNG-Datei konnte nicht gespeichert werden.");
                        clearQr();
                    }

                    // Die Checkbox wird angezeigt, aber nicht in den seb://-Link codiert.
                    // Dafür wäre ein passendes SEB-Konfigurationsformat erforderlich.
            });

        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        String savedDirectory = loadDirectoryFromJson();

        if (savedDirectory != null && !savedDirectory.trim().isEmpty()) {
            directoryField.setText(savedDirectory);
        } else {
            SwingUtilities.invokeLater(() -> chooseDirectory(frame));
        }
    }

    private static File createUniqueFolder(File parent, String title) {
        File folder = new File(parent, title);

        if (folder.mkdir()) {
            return folder;
        }

        int number = 1;

        while (true) {
            folder = new File(parent, title + number);

            if (folder.mkdir()) {
                return folder;
            }

            if (!folder.exists()) {
                return null;
            }

            number++;
        }
    }

    private static String getPathStartingAtHi2272(String path) {
        String normalizedPath = path.replace('\\', '/');
        int index = normalizedPath.indexOf("hi2272");

        if (index < 0) {
            return null;
        }

        return normalizedPath.substring(index);
    }

    private static boolean isSafeFileName(String name) {
        return !name.matches(".*[<>:\"/\\\\|?*\\p{Cntrl}].*")
        && !name.equals(".")
        && !name.equals("..");
    }

    private static BufferedImage createQrCode(String text)
    throws WriterException {
        Map<EncodeHintType, Object> hints =
            new HashMap<EncodeHintType, Object>();
        hints.put(EncodeHintType.MARGIN, 2);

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
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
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
                statusLabel.setText("SEB-Verzeichnis gespeichert.");
            } else {
                statusLabel.setText(
                    "Verzeichnis gewählt, aber JSON-Datei nicht gespeichert."
                );
            }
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
        } catch (IOException ex) {
            return "";
        }

        return "";
    }

    private static boolean saveDirectoryToJson(String directory) {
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
        return text.replace("\\", "\\\\")
        .replace("\"", "\\\"");
    }

    private static String unescapeJson(String text) {
        return text.replace("\\\"", "\"")
        .replace("\\\\", "\\");
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;");
    }

    private static void clearQr() {
        qrLabel.setIcon(null);
        addressLabel.setText(" ");
    }
}
