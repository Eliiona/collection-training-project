package lv.bootcamp.shelter.service;

import lv.bootcamp.shelter.model.Animal;
import lv.bootcamp.shelter.service.data.ShelterReportData;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class ReportExportService {

    public void writeReport(Path outputPath, ShelterReportData reportData) {
        List<Animal> allAnimals = reportData.importResult().allAnimals();

        try (BufferedWriter br = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)){
            br.write("=== Shelter Intake Report ===");
            br.newLine();
            br.write("Date generated: " + LocalDate.now());
            br.newLine();
            br.newLine();
            br.write("Total imported: " + allAnimals.size());
            br.newLine();
            br.write("Total skipped: " + reportData.importResult().skippedRows());
            br.newLine();
            br.newLine();
            br.write("--- Unique species ---");
            br.newLine();
            br.write(getAllSpecies(allAnimals));
            br.newLine();
            br.newLine();
            writeSpeciesBreakdown(br,reportData);
            br.newLine();
            writeOldest(br, reportData);
            br.newLine();
            writeAnimalsNeedingVetInput(br, reportData);

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String getAllSpecies(List<Animal> allAnimals){
        return allAnimals.stream()
                .map(Animal::getSpecies)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private void writeSpeciesBreakdown(BufferedWriter br, ShelterReportData reportData) throws IOException {
        br.write("--- Per-species breakdown---");
        br.newLine();

        for (String species : reportData.uniqueSpecies()) {
            List<Animal> speciesAnimals = reportData.animalsBySpecies().getOrDefault(species, List.of());
            int total = speciesAnimals.size();
            String vaccinatedOutOfTotal = reportData.vaccinatedPerSpecies().getOrDefault(species, "0/0");
            String line = String.format("%-8s %d total, %s vaccinated", species + ":", total, vaccinatedOutOfTotal);            br.write(line);
            br.newLine();
        }
    }

    private void writeOldest(BufferedWriter br, ShelterReportData reportData) throws IOException {
        br.write("--- Oldest per species ---");
        br.newLine();

        for (Animal animal : reportData.oldestAnimalsPerSpecies().values()) {
            String line = String.format("%-8s %s (age %d)",
                    animal.getSpecies() + ":",
                    animal.getName(),
                    animal.getAge());
            br.write(line);
            br.newLine();
        }
    }

    private void writeAnimalsNeedingVetInput(BufferedWriter br, ShelterReportData reportData) throws IOException {
        br.write("--- Needs Vet input to determine age ---");
        for (Animal animal : reportData.animalsNeedingVetInput()) {
            br.newLine();
            br.write(String.format("%s(%s)", animal.getName(), animal.getSpecies()));
        }
    }
}
