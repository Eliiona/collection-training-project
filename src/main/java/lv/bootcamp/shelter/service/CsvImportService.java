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
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class CsvImportService {

    public ImportResult importAnimals(Path inputPath) {
        log.info("Starting import from {}", inputPath);

        List<Animal> allAnimals = new ArrayList<>();

        // TODO Step 1:

        // 1) Read intake.csv with UTF-8.
        boolean exists = Files.exists(inputPath);
        if (exists){
            try (BufferedReader br = Files.newBufferedReader(inputPath, StandardCharsets.UTF_8)) {
                String header = br.readLine(); // 2) Skip header row.
                String line;
                while ((line = br.readLine()) != null){
                    String[] parts = line.split(",", -1);

                    // 3) Skip malformed rows and log warnings.
                    if (parts.length < 5){
                        log.warn("Skipping malformed row:{}", line);
                        continue;
                    }
                    String name = parts[0].trim();

                    String species = parts[1].trim();

                    // 4) Allow blank age as unknown (null), but reject non-numeric age values.
                    Integer age;
                    String ageLine = parts[2].trim();
                    if (ageLine.isBlank()) {
                        age = null;
                    }
                    age = Integer.parseInt(ageLine);


                    boolean vacinated = Boolean.parseBoolean(parts[3].trim());

                    // 5) Parse intakeDate using DateTimeFormatter.
                    LocalDate intakeDate = LocalDate.parse(
                            parts[4].trim(),
                            DateTimeFormatter.ofPattern("dd.MM.yyyy")
                    );

                    // 6) Map each row to Animal object.
                    Animal animal = new Animal(name, species, age, vacinated, intakeDate);

                    allAnimals.add(animal);
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        return new ImportResult(allAnimals, 0);
    }
}
