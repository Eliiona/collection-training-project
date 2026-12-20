package lv.bootcamp.shelter.service;

import lombok.extern.slf4j.Slf4j;
import lv.bootcamp.shelter.model.Animal;
import lv.bootcamp.shelter.service.data.ImportResult;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

@Slf4j
public class CsvImportService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final Path PROCESSED_REGISTRY_PATH = Path.of("output", "processed-files.txt");

    public List<ImportResult> importAnimals(Path inputPath) {
        Objects.requireNonNull(inputPath, "inputPath must not be null");
        log.info("Starting import from {}", inputPath);

        Set<String> processedFiles = loadProcessedFiles();

        List<ImportResult> importResults;
        try (Stream<Path> walk = Files.walk(inputPath)) {
            importResults = walk
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".csv"))
                    .filter(path -> {
                        String fileName = path.getFileName().toString();
                        if (processedFiles.contains(fileName)) {
                            log.info("Skipping already processed file: {}", fileName);
                            return false;
                        }
                        return true;
                    })
                    .peek(csvPath -> log.info("Found csv file: {}", csvPath))
                    .map(this::parseCsvFile)
                    .toList();
        } catch (IOException e) {
            log.warn("Skipping: nothing found in path: {}", inputPath);
            throw new RuntimeException(e);
        }
        return importResults;
    }

    private Set<String> loadProcessedFiles() {
        Set<String> processed = new HashSet<>();
        if (!Files.exists(PROCESSED_REGISTRY_PATH)) {
            return processed;
        }
        try {
            for (String line : Files.readAllLines(PROCESSED_REGISTRY_PATH, StandardCharsets.UTF_8)) {
                if (!line.isBlank()) {
                    processed.add(line.trim());
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read processed files registry", e);
        }
        return processed;
    }

    private void markAsProcessed(Path csvPath) {
        try {
            if (PROCESSED_REGISTRY_PATH.getParent() != null) {
                Files.createDirectories(PROCESSED_REGISTRY_PATH.getParent());
            }
            String fileName = csvPath.getFileName().toString() + System.lineSeparator();
            Files.writeString(
                    PROCESSED_REGISTRY_PATH,
                    fileName,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException e) {
            throw new RuntimeException("Failed to update processed files registry for " + csvPath, e);
        }
    }

    private ImportResult parseCsvFile(Path csvPath) {
        List<Animal> animals = new ArrayList<>();
        int skippedCount = 0;
        List<Integer> skippedRows = new ArrayList<>();

        try (BufferedReader br = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            br.readLine(); // Skip header row.
            String line;
            int lineIndex = 1;

            while ((line = br.readLine()) != null) {
                lineIndex++;
                String[] parts = line.split(",", -1);

                // Skip malformed rows and log warnings.
                if (parts.length < 5) {
                    log.warn("Skipping malformed row:{}", line);
                    skippedCount = handleSkippingRow(skippedCount, skippedRows, lineIndex);
                    continue;
                }

                // Parsing name
                String name;
                if (parts[0].trim().isBlank()) {
                    log.warn("Invalid value: name must not be blank in row: {}", line);
                    skippedCount = handleSkippingRow(skippedCount, skippedRows, lineIndex);
                    continue;
                }
                name = parts[0].trim();

                // Parsing species
                String species;
                if (parts[1].trim().isBlank()) {
                    log.warn("Invalid value: species must not be blank in row: {}", line);
                    skippedCount = handleSkippingRow(skippedCount, skippedRows, lineIndex);
                    continue;
                }
                species = parts[1].trim();

                // Allow blank age as unknown (null), but reject non-numeric age values.
                Integer age;
                String ageLine = parts[2].trim();
                if (ageLine.isBlank()) {
                    age = null;
                } else {
                    try {
                        age = Integer.parseInt(ageLine);
                    } catch (NumberFormatException e) {
                        log.warn("Invalid age '{}' in row: {}", ageLine, line);
                        skippedCount = handleSkippingRow(skippedCount, skippedRows, lineIndex);
                        continue;
                    }
                }

                // Parsing vaccination status
                String vaccinationStatus = parts[3].trim();
                if (!vaccinationStatus.equals("true") && !vaccinationStatus.equals("false")) {
                    log.warn("Invalid vaccination status '{}' in row: {}", vaccinationStatus, line);
                    skippedCount = handleSkippingRow(skippedCount, skippedRows, lineIndex);
                    continue;
                }

                boolean vaccinated = Boolean.parseBoolean(vaccinationStatus);

                // Parse intakeDate using DateTimeFormatter.
                LocalDate intakeDate;
                try {
                    intakeDate = LocalDate.parse(
                            parts[4].trim(),
                            DATE_FORMATTER
                    );
                } catch (DateTimeParseException e) {
                    log.warn("Invalid date '{}' in row: {}", parts[4].trim(), line);
                    skippedCount = handleSkippingRow(skippedCount, skippedRows, lineIndex);
                    continue;
                }

                // Map each row to Animal object.
                Animal animal = new Animal(name, species, age, vaccinated, intakeDate);

                animals.add(animal);
                log.info("Animal {}, successfully added", name);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        markAsProcessed(csvPath);
        return new ImportResult(animals, skippedCount, skippedRows);
    }

    private static int handleSkippingRow(int skippedCount, List<Integer> skippedRows, int lineIndex) {
        skippedCount++;
        skippedRows.add(lineIndex);
        return skippedCount;
    }
}