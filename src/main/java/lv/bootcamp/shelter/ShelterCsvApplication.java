package lv.bootcamp.shelter;

import lv.bootcamp.shelter.service.CsvImportService;
import lv.bootcamp.shelter.service.JsonReportExportService;
import lv.bootcamp.shelter.service.ReportExportService;
import lv.bootcamp.shelter.service.ShelterAnalyticsService;
import lv.bootcamp.shelter.service.data.ImportResult;
import lv.bootcamp.shelter.service.data.ShelterReportData;

import java.nio.file.Path;
import java.util.List;

public class ShelterCsvApplication {

    public static void main(String[] args) {
        Path inputPath = Path.of("src", "main", "resources", "data");

        CsvImportService importService = new CsvImportService();
        ShelterAnalyticsService analyticsService = new ShelterAnalyticsService();
        ReportExportService reportExportService = new ReportExportService();
        JsonReportExportService jsonReportExportService = new JsonReportExportService();

        List<ImportResult> importResults = importService.importAnimals(inputPath);
        List<ShelterReportData> reportDataList = analyticsService.buildReportData(importResults);
        reportExportService.writeReport(reportDataList);
        jsonReportExportService.writeJsonReport(reportDataList);
    }
}