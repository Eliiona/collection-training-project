package lv.bootcamp.shelter.service;

import lv.bootcamp.shelter.model.Animal;
import lv.bootcamp.shelter.service.data.ImportResult;
import lv.bootcamp.shelter.service.data.ShelterReportData;

import java.util.*;
import java.util.stream.Collectors;

public class ShelterAnalyticsService {

    public List<ShelterReportData> buildReportData(List<ImportResult> importResults) {
        Objects.requireNonNull(importResults, "importResults must not be null");

        List<ShelterReportData> results = new ArrayList<>();

        for (ImportResult importResult : importResults) {
            List<Animal> allAnimals = importResult.allAnimals();

            // Sorted set of unique species
            Set<String> uniqueSpecies = allAnimals.stream()
                    .map(Animal::getSpecies)
                    .collect(Collectors.toCollection(TreeSet::new));

            Map<String, List<Animal>> animalsBySpecies = allAnimals.stream()
                    .collect(Collectors.groupingBy(
                            Animal::getSpecies,
                            TreeMap::new,
                            Collectors.toCollection(ArrayList::new)
                    ));

            List<String> animalsNeedingVetInput = allAnimals.stream()
                    .filter(animal -> animal.getAgeOptional().isEmpty())
                    .sorted(Comparator.comparing(Animal::getSpecies))
                    .map(animal -> animal.getName()+ "(" + animal.getSpecies() +")")
                    .toList();

            // Map with animal species as keys
            // and values formatted as
            // "vaccinated/unvaccinated" counts (e.g. "6 vaccinated, 4 unvaccinated")
            Map<String, String> vaccinatedPerSpecies = allAnimals.stream()
                    .collect(Collectors.groupingBy(
                            Animal::getSpecies,
                            TreeMap::new,
                            Collectors.collectingAndThen(
                                    Collectors.partitioningBy(Animal::isVaccinated, Collectors.counting()),
                                    counts ->
                                            counts.getOrDefault(true, 0L)
                                                    + " vaccinated, "
                                                    + counts.getOrDefault(false, 0L)
                                                    + " not vaccinated"
                            )
                    ));

            Map<String, Animal> oldestAnimalsPerSpecies = allAnimals.stream()
                    .filter(animal -> animal.getAgeOptional().isPresent())
                    .collect(Collectors.groupingBy(
                            Animal::getSpecies,
                            TreeMap::new,
                            Collectors.collectingAndThen(
                                    Collectors.maxBy(Comparator.comparing(animal -> animal.getAgeOptional().orElseThrow())),
                                    Optional::orElseThrow
                            )
                    ));

            results.add(
                    new ShelterReportData(
                            importResult,
                            uniqueSpecies,
                            animalsBySpecies,
                            animalsNeedingVetInput,
                            vaccinatedPerSpecies,
                            oldestAnimalsPerSpecies
                    )
            );
        }
        return results;
    }
}