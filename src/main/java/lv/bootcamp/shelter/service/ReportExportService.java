package lv.bootcamp.shelter.service;

import lv.bootcamp.shelter.model.Animal;
import lv.bootcamp.shelter.service.data.ShelterReportData;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReportExportService {

    private static final DateTimeFormatter FILE_NAME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss_SSS");

    public void writeReport(List<ShelterReportData> reportDataList) {
        for (ShelterReportData reportData : reportDataList) {
            List<Animal> allAnimals = reportData.importResult().allAnimals();

            try (BufferedWriter bw = Files.newBufferedWriter(
                    Path.of("output", "upload-report-" + LocalDateTime.now().format(FILE_NAME_FORMATTER) + ".txt"),
                    StandardCharsets.UTF_8)) {
                bw.write("=== Shelter Intake Report ===");
                bw.newLine();
                bw.write("Date generated: " + LocalDate.now());
                bw.newLine();
                bw.newLine();
                bw.write("Total imported: " + allAnimals.size());
                bw.newLine();
                bw.write("Total skipped: " + reportData.importResult().skippedCount());
                bw.newLine();
                bw.newLine();
                bw.write("--- Unique species ---");
                bw.newLine();
                bw.write(getUniqueSpecies(reportData));
                bw.newLine();
                bw.newLine();
                writeSpeciesBreakdown(bw, reportData);
                bw.newLine();
                writeOldest(bw, reportData);
                bw.newLine();
                writeAnimalsNeedingVetInput(bw, reportData);
                writeSkippedRows(bw, reportData);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private String getUniqueSpecies(ShelterReportData reportData) {
        return String.join(", ", reportData.uniqueSpecies());
    }

    private void writeSpeciesBreakdown(BufferedWriter bw, ShelterReportData reportData) throws IOException {
        bw.write("--- Per-species breakdown---");
        bw.newLine();

        for (String species : reportData.uniqueSpecies()) {
            List<Animal> speciesAnimals = reportData.animalsBySpecies().getOrDefault(species, List.of());
            int total = speciesAnimals.size();
            String vaccinatedOutOfTotal = reportData.vaccinatedPerSpecies().getOrDefault(species, "0 vaccinated, 0 unvaccinated");
            String line = String.format("%-8s %d total, %s", species + ":", total, vaccinatedOutOfTotal);
            bw.write(line);
            bw.newLine();
        }
    }

    private void writeOldest(BufferedWriter bw, ShelterReportData reportData) throws IOException {
        bw.write("--- Oldest per species ---");
        bw.newLine();

        for (Animal animal : reportData.oldestAnimalsPerSpecies().values()) {
            String line = String.format("%-8s %s (age %d)",
                    animal.getSpecies() + ":",
                    animal.getName(),
                    animal.getAge());
            bw.write(line);
            bw.newLine();
        }
    }

    private void writeAnimalsNeedingVetInput(BufferedWriter bw, ShelterReportData reportData) throws IOException {
        bw.write("--- Needs Vet input to determine age ---");
        bw.newLine();
        bw.write(String.join(", ", reportData.animalsNeedingVetInput()));
        bw.newLine();
    }

    private void writeSkippedRows(BufferedWriter bw, ShelterReportData reportData) throws IOException {
        bw.newLine();
        bw.write("Invalid Rows: " + String.join(", ", reportData.importResult().skippedRows()
                        .stream()
                        .map(String::valueOf)
                        .toList())
        );
    }
}