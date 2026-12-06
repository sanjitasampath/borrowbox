package borrowbox.repository;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Thread-safe RFC-4180 CSV storage manager for all persistent BorrowBox files.
 * Handles missing or malformed files gracefully without crashing the UI.
 */
public class FileStorageManager {
    private final Path dataDir;

    public FileStorageManager() {
        this(Paths.get("data"));
    }

    public FileStorageManager(Path dataDir) {
        this.dataDir = dataDir;
        try {
            Files.createDirectories(this.dataDir);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to initialize BorrowBox data directory: " + dataDir, e);
        }
    }

    public Path getDataDir() {
        return dataDir;
    }

    public boolean exists(String fileName) {
        return Files.exists(dataDir.resolve(fileName));
    }

    public synchronized List<List<String>> readCsv(String fileName) {
        Path file = dataDir.resolve(fileName);
        List<List<String>> rows = new ArrayList<>();
        if (!Files.exists(file)) {
            return rows;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            StringBuilder raw = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                raw.append(line).append("\n");
            }
            List<List<String>> parsed = parseCsv(raw.toString());
            if (parsed.size() > 1) {
                // Skip header row
                for (int i = 1; i < parsed.size(); i++) {
                    List<String> row = parsed.get(i);
                    if (!row.isEmpty() && !(row.size() == 1 && row.get(0).isEmpty())) {
                        rows.add(row);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Warning: Could not read " + fileName + " (" + e.getMessage() + ")");
        }
        return rows;
    }

    public synchronized void writeCsv(String fileName, List<String> headers, List<List<String>> rows) {
        Path target = dataDir.resolve(fileName);
        Path temp = dataDir.resolve(fileName + ".tmp");
        try {
            Files.createDirectories(dataDir);
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(encodeRow(headers));
                writer.newLine();
                for (List<String> row : rows) {
                    writer.write(encodeRow(row));
                    writer.newLine();
                }
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFallback) {
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                System.err.println("Error saving " + fileName + ": " + e.getMessage());
            }
        }
    }

    private String encodeRow(List<String> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(escapeCell(cells.get(i)));
        }
        return sb.toString();
    }

    private String escapeCell(String val) {
        if (val == null) return "";
        boolean needsQuotes = val.contains(",") || val.contains("\"") || val.contains("\n") || val.contains("\r");
        if (!needsQuotes) return val;
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }

    private List<List<String>> parseCsv(String content) {
        List<List<String>> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cell.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    currentRow.add(cell.toString());
                    cell.setLength(0);
                } else if (ch == '\r') {
                    // ignore CR
                } else if (ch == '\n') {
                    currentRow.add(cell.toString());
                    rows.add(currentRow);
                    currentRow = new ArrayList<>();
                    cell.setLength(0);
                } else {
                    cell.append(ch);
                }
            }
        }
        if (cell.length() > 0 || !currentRow.isEmpty()) {
            currentRow.add(cell.toString());
            rows.add(currentRow);
        }
        return rows;
    }

    public static String col(List<String> row, int index) {
        return index >= 0 && index < row.size() ? row.get(index) : "";
    }

    public static int colInt(List<String> row, int index, int fallback) {
        try {
            String s = col(row, index);
            return s.isBlank() ? fallback : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static double colDouble(List<String> row, int index, double fallback) {
        try {
            String s = col(row, index);
            return s.isBlank() ? fallback : Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static boolean colBool(List<String> row, int index, boolean fallback) {
        String s = col(row, index);
        return s.isBlank() ? fallback : Boolean.parseBoolean(s.trim());
    }
}
