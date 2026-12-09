package lv.bootcamp.shelter.service;

import com.google.gson.*;
import lv.bootcamp.shelter.service.data.ShelterReportData;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class JsonReportExportService {

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class,
                    (JsonSerializer<LocalDate>) (src, typeOfSrc, context) ->
                            src == null ? JsonNull.INSTANCE : new JsonPrimitive(src.toString()))
            .setPrettyPrinting()
            .create();


    public void writeJsonReport(Path outputPath, ShelterReportData reportData) {
        Map<String, Integer> countPerSpecies = new TreeMap<>();
        for (String species : reportData.uniqueSpecies()) {
            countPerSpecies.put(species, reportData.animalsBySpecies().getOrDefault(species, List.of()).size());
        }

        Map<String, Object> summary = new LinkedHashMap<>();

        summary.put("generatedDate", LocalDate.now());
        summary.put("totalImported", reportData.importResult().allAnimals().size());
        summary.put("skippedTotal", reportData.importResult().skippedRows());
        summary.put("uniqueSpecies", reportData.uniqueSpecies());
        summary.put("animalCountBySpecies", countPerSpecies);
        summary.put("vaccinatedPerSpecies", reportData.vaccinatedPerSpecies());
        summary.put("oldestAnimalsPerSpecies", reportData.oldestAnimalsPerSpecies());
        summary.put("animalsNeedingVetInput", reportData.animalsNeedingVetInput());

        try (BufferedWriter br = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)){
            GSON.toJson(summary, br);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
