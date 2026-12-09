package lv.bootcamp.shelter.service;

import lombok.extern.slf4j.Slf4j;
import lv.bootcamp.shelter.model.Animal;
import lv.bootcamp.shelter.service.data.ImportResult;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
public class CsvImportService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int EXPECTED_COLUMNS = 5;

    public List<ImportResult> importAnimals(Path inputPath) {
        Objects.requireNonNull(inputPath, "inputPath must not be null");
        log.info("Starting import from {}", inputPath);

        if (!Files.exists(inputPath)) {
            log.warn("Path does not exist: {}", inputPath);
            return List.of();
        }

        try (Stream<Path> walk = Files.walk(inputPath)) {
            return walk
                    .filter(Files::isRegularFile)
                    .filter(this::isCsvFile)
                    .peek(csvPath -> log.info("Found csv file: {}", csvPath))
                    .map(this::parseCsvFile)
                    .toList();
        } catch (IOException e) {
            log.error("Failed while scanning path: {}", inputPath, e);
            throw new UncheckedIOException("Error scanning path: " + inputPath, e);
        }
    }

    private boolean isCsvFile(Path path) {
        Path fileName = path.getFileName();
        return fileName != null && fileName.toString().toLowerCase().endsWith(".csv");
    }

    private ImportResult parseCsvFile(Path csvPath) {
        List<Animal> animals = new ArrayList<>();
        int skippedRows = 0;

        if (!Files.exists(csvPath)) {
            return new ImportResult(animals, skippedRows);
        }

        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            reader.readLine(); // Skip header row

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }

                Optional<Animal> parsedAnimal = parseLine(line);
                if (parsedAnimal.isPresent()) {
                    Animal animal = parsedAnimal.get();
                    animals.add(animal);
                    log.info("Animal {} successfully added", animal.getName());
                } else {
                    skippedRows++;
                }
            }
        } catch (IOException e) {
            log.error("Failed while reading csv file: {}", csvPath, e);
            throw new UncheckedIOException("Error reading CSV file: " + csvPath, e);
        }

        return new ImportResult(animals, skippedRows);
    }

    private Optional<Animal> parseLine(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length != EXPECTED_COLUMNS) {
            log.warn("Skipping malformed row (expected {} columns, got {}): {}", EXPECTED_COLUMNS, parts.length, line);
            return Optional.empty();
        }

        String name = parts[0].trim();
        if (name.isBlank()) {
            log.warn("Invalid value: name must not be blank in row: {}", line);
            return Optional.empty();
        }

        String species = parts[1].trim();
        if (species.isBlank()) {
            log.warn("Invalid value: species must not be blank in row: {}", line);
            return Optional.empty();
        }

        Integer age = parseAge(parts[2].trim(), line);
        if (age == null && !parts[2].trim().isBlank()) {
            return Optional.empty();
        }

        boolean vaccinated = Boolean.parseBoolean(parts[3].trim());

        String dateValue = parts[4].trim();
        LocalDate intakeDate;
        try {
            intakeDate = LocalDate.parse(dateValue, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            log.warn("Invalid date '{}' in row: {}", dateValue, line);
            return Optional.empty();
        }

        return Optional.of(new Animal(name, species, age, vaccinated, intakeDate));
    }

    private Integer parseAge(String ageValue, String rawLine) {
        if (ageValue.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(ageValue);
        } catch (NumberFormatException e) {
            log.warn("Invalid age '{}' in row: {}", ageValue, rawLine);
            return null;
        }
    }
}