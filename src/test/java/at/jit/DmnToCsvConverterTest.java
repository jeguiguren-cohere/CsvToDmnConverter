package at.jit;

import at.jit.service.DmnToCsvConverter;
import org.apache.commons.io.FileUtils;
import org.junit.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.Assert.assertTrue;

public class DmnToCsvConverterTest {
    static final String INPUT_DMN_FILE = "src/test/resources/t2.input.dmn";
    static final String ACT_CSV_RESULT_FILE = "src/test/resources/t2_ruleid.actout.csv";
    static final String EXP_CSV_RESULT_FILE = "src/test/resources/t2_ruleid.expout.csv";

    @Test
    public void givenDmnFile_whenConvertedWithRuleId_thenRuleIdIsFirstColumn() throws IOException {
        new DmnToCsvConverter().convertDmnToCsv(INPUT_DMN_FILE, ACT_CSV_RESULT_FILE, false, true);

        assertTrue(FileUtils.contentEqualsIgnoreEOL(new File(EXP_CSV_RESULT_FILE), new File(ACT_CSV_RESULT_FILE), "UTF-8"));
    }
}
