package lv.bootcamp.shelter.service;

import lv.bootcamp.shelter.model.Animal;
import lv.bootcamp.shelter.service.data.ImportResult;
import lv.bootcamp.shelter.service.data.ShelterReportData;

import java.util.*;
import java.util.stream.Collectors;

public class ShelterAnalyticsService {

    public ShelterReportData buildReportData(ImportResult importResult) {
        List<Animal> allAnimals = importResult.allAnimals();

        Set<String> uniqueSpecies;
        Map<String, List<Animal>> animalsBySpecies;
        List<Animal> animalsNeedingVetInput;
        Map<String, String> vaccinatedPerSpecies;
        Map<String, Animal> oldestAnimalsPerSpecies;



        // - Sorted set of unique species
        uniqueSpecies = allAnimals.stream()
                .map(Animal::getSpecies)
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.toCollection(TreeSet::new));

        animalsBySpecies = allAnimals.stream()
                .collect(Collectors.groupingBy(
                        Animal::getSpecies,
                        TreeMap::new,
                        Collectors.toCollection(ArrayList::new)
                ));


        animalsNeedingVetInput = allAnimals.stream()
                .filter(animal -> animal.getAge() == null)
                .sorted(Comparator.comparing(Animal::getSpecies))
                .toList();


        // Map with animal species as keys
        // and values formatted as
        // "vaccinated/unvaccinated" counts (e.g. "6/4")
        vaccinatedPerSpecies = allAnimals.stream()
                .collect(Collectors.groupingBy(
                        Animal::getSpecies,
                        TreeMap::new,
                        Collectors.collectingAndThen(
                                Collectors.partitioningBy(Animal::isVaccinated, Collectors.counting()),
                                counts -> counts.getOrDefault(true, 0L) + "/" + counts.getOrDefault(false, 0L)
                        )
                ));

        oldestAnimalsPerSpecies = allAnimals.stream()
                .filter(animal -> animal.getAge() != null)
                .collect(Collectors.groupingBy(
                        Animal::getSpecies,
                        TreeMap::new,
                        Collectors.collectingAndThen(
                                Collectors.maxBy(Comparator.comparing(Animal::getAge)),
                                Optional::orElseThrow
                        )
                ));

        return new ShelterReportData(
                importResult,
                uniqueSpecies,
                animalsBySpecies,
                animalsNeedingVetInput,
                vaccinatedPerSpecies,
                oldestAnimalsPerSpecies);
    }
}
