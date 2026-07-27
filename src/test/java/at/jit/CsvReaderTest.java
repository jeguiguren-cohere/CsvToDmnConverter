package at.jit;

import at.jit.entity.CsvPojo;
import at.jit.service.CsvReader;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class CsvReaderTest {
    static final String RULE_ID_CSV = "src/test/resources/t2_ruleid.expout.csv";

    // A CSV exported with the rule-id column (-ri) must be readable back with the
    // same flag: the leading rule-id column is skipped so the first real input is
    // not misparsed as the rule id.
    @Test
    public void givenCsvWithRuleIdColumn_whenReadWithIncludeRuleId_thenRuleIdColumnIsSkipped() {
        final CsvPojo pojo = new CsvReader(false, true).readCsv(RULE_ID_CSV);

        assertEquals(Collections.singletonList("RiskLevel"), pojo.getInColName());
        assertEquals(Collections.singletonList("Assignee"), pojo.getOutColName());
        assertEquals(Collections.singletonList("string"), pojo.getInColDataType());
        assertEquals(Collections.singletonList("string"), pojo.getOutColDataType());

        // the rule-id column is captured per row (not discarded) so it can be restored on import
        assertEquals(Arrays.asList("Rule_4", "Rule_7", "Rule_10"), pojo.getRuleIds());

        assertEquals(Arrays.asList("low", "medium", "high"),
                Arrays.asList(
                        pojo.getInData().get(0).get(0),
                        pojo.getInData().get(1).get(0),
                        pojo.getInData().get(2).get(0)));
        assertEquals(Arrays.asList("john", "mary", "susie"),
                Arrays.asList(
                        pojo.getOutData().get(0).get(0),
                        pojo.getOutData().get(1).get(0),
                        pojo.getOutData().get(2).get(0)));
    }
}
