package com.lge.winx.biz.measure.massupload;

import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadMapBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * ref/04_Upload_Sample_NewOnly.xlsx 파싱 결과 확인.
 * nodeBusinessId=2, user=1 일 때 예상 결과 추론용.
 */
@SpringBootTest
class MassUploadSampleFileParseTest {

    @Autowired
    private MassUploadExcelParser parser;
    @Autowired
    private MassUploadMapBuilder mapBuilder;

    @Test
    void parseSampleFileAndPrint() throws Exception {
        Path path = Paths.get("src/main/java/com/lge/winx/biz/measure/massupload/ref/04_Upload_Sample_NewOnly.xlsx");
        if (!Files.exists(path)) {
            path = Paths.get("src/test/resources/04_Upload_Sample_NewOnly.xlsx");
        }
        if (!Files.exists(path)) {
            System.out.println("FILE_NOT_FOUND: " + path.toAbsolutePath());
            return;
        }
        try (InputStream is = Files.newInputStream(path)) {
            MassUploadParseResult result = parser.parse(is);
            if (result.hasParseErrors()) {
                System.out.println("PARSE_ERRORS: " + result.getParseErrors());
                return;
            }
            int m = result.getMeasureRows() != null ? result.getMeasureRows().size() : 0;
            int t = result.getTaskRows() != null ? result.getTaskRows().size() : 0;
            int p = result.getPotentialRows() != null ? result.getPotentialRows().size() : 0;
            System.out.println("=== PARSE SUMMARY ===");
            System.out.println("Measure rows: " + m + ", Task rows: " + t + ", Potential rows: " + p);
            System.out.println("totalRows: " + result.getTotalRows());

            if (result.getMeasureRows() != null && !result.getMeasureRows().isEmpty()) {
                System.out.println("\n=== MEASURE UPLOAD (first 5 rows) ===");
                for (int i = 0; i < Math.min(5, result.getMeasureRows().size()); i++) {
                    var row = result.getMeasureRows().get(i);
                    System.out.println("Row " + row.getRowNumber() + ": " + row.getCells());
                }
            }
            if (result.getTaskRows() != null && !result.getTaskRows().isEmpty()) {
                System.out.println("\n=== TASK UPLOAD (first 3 rows) ===");
                for (int i = 0; i < Math.min(3, result.getTaskRows().size()); i++) {
                    var row = result.getTaskRows().get(i);
                    System.out.println("Row " + row.getRowNumber() + ": " + row.getCells());
                }
            }
            if (result.getPotentialRows() != null && !result.getPotentialRows().isEmpty()) {
                System.out.println("\n=== POTENTIAL UPLOAD (first 3 rows) ===");
                for (int i = 0; i < Math.min(3, result.getPotentialRows().size()); i++) {
                    var row = result.getPotentialRows().get(i);
                    System.out.println("Row " + row.getRowNumber() + ": " + row.getCells());
                }
            }

            var map = mapBuilder.buildMap(result);
            System.out.println("\n=== MAP KEYS (Measure ID or Mapping Code) ===");
            System.out.println("Keys: " + map.keySet());
        }
    }
}
