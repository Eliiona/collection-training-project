package lv.bootcamp.shelter.service;

import lombok.extern.slf4j.Slf4j;
import lv.bootcamp.shelter.model.Animal;
import lv.bootcamp.shelter.service.data.ImportResult;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
public class CsvImportService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public ImportResult importAnimals(Path inputPath) {
        Objects.requireNonNull(inputPath, "inputPath must not be null");
        log.info("Starting import from {}", inputPath);

        List<Animal> allAnimals = new ArrayList<>();
        int skippedRows = 0;

        // Read intake.csv with UTF-8.
        boolean exists = Files.exists(inputPath);
        if (exists) {
            try (BufferedReader br = Files.newBufferedReader(inputPath, StandardCharsets.UTF_8)) {
                String header = br.readLine(); // Skip header row.
                String line;

                while ((line = br.readLine()) != null) {
                    String[] parts = line.split(",", -1);

                    // Skip malformed rows and log warnings.
                    if (parts.length < 5) {
                        log.warn("Skipping malformed row:{}", line);
                        skippedRows++;
                        continue;
                    }

                    // Parsing name
                    String name;
                    if (parts[0].trim().isBlank()) {
                        log.warn("Invalid value: name must not be blank in row: {}", line);
                        skippedRows++;
                        continue;
                    }
                    name = parts[0].trim();

                    // Parsing species
                    String species;
                    if (parts[1].trim().isBlank()) {
                        log.warn("Invalid value: species must not be blank in row: {}", line);
                        skippedRows++;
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
                            skippedRows++;
                            continue;
                        }
                    }

                    // Parsing vaccination status
                    boolean vaccinated = Boolean.parseBoolean(parts[3].trim());

                    // Parse intakeDate using DateTimeFormatter.
                    LocalDate intakeDate;
                    try {
                        intakeDate = LocalDate.parse(
                                parts[4].trim(),
                                DATE_FORMATTER
                        );
                    } catch (DateTimeParseException e) {
                        log.warn("Invalid date '{}' in row: {}", parts[4].trim(), line);
                        skippedRows++;
                        continue;
                    }

                    // Map each row to Animal object.
                    Animal animal = new Animal(name, species, age, vaccinated, intakeDate);

                    allAnimals.add(animal);
                    log.info("Animal {}, successfully added", name);
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return new ImportResult(allAnimals, skippedRows);
    }
}
