package lv.bootcamp.shelter.service;

import com.google.gson.*;
import lv.bootcamp.shelter.service.data.ShelterReportData;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class JsonReportExportService {

    private static final DateTimeFormatter FILE_NAME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss_SSS");

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class,
                    (JsonSerializer<LocalDate>) (src, typeOfSrc, context) ->
                            src == null ? JsonNull.INSTANCE : new JsonPrimitive(src.toString()))
            .setPrettyPrinting()
            .create();

    public void writeJsonReport(List<ShelterReportData> reportDataList) {
        for (ShelterReportData reportData : reportDataList) {
            Map<String, Integer> countPerSpecies = new TreeMap<>();
            for (String species : reportData.uniqueSpecies()) {
                countPerSpecies.put(species, reportData.animalsBySpecies().getOrDefault(species, List.of()).size());
            }

            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("generatedDate", LocalDate.now());
            summary.put("totalImported", reportData.importResult().allAnimals().size());
            summary.put("skippedTotal", reportData.importResult().skippedCount());
            summary.put("uniqueSpecies", reportData.uniqueSpecies());
            summary.put("animalCountBySpecies", countPerSpecies);
            summary.put("vaccinatedPerSpecies", reportData.vaccinatedPerSpecies());
            summary.put("oldestAnimalsPerSpecies", reportData.oldestAnimalsPerSpecies());
            summary.put("animalsNeedingVetInput", reportData.animalsNeedingVetInput());
            summary.put("InvalidRows", reportData.importResult().skippedRows());

            try (BufferedWriter writer = Files.newBufferedWriter(
                    Path.of("output", "JSON-report-" + LocalDateTime.now().format(FILE_NAME_FORMATTER) + ".json"),
                    StandardCharsets.UTF_8)) {
                GSON.toJson(summary, writer);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}