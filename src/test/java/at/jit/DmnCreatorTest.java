package at.jit;

import at.jit.entity.CsvPojo;
import at.jit.service.CsvReader;
import at.jit.service.DmnCreator;
import org.camunda.bpm.model.dmn.DmnModelInstance;
import org.camunda.bpm.model.dmn.impl.instance.DecisionImpl;
import org.camunda.bpm.model.dmn.instance.DecisionTable;
import org.camunda.bpm.model.dmn.instance.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DmnCreatorTest {
    static final String RULE_ID_CSV = "src/test/resources/t2_ruleid.expout.csv";

    // Rule ids from a -ri CSV are restored onto the rebuilt rules, so a DMN -> CSV -> DMN
    // round-trip keeps its original rule ids instead of regenerating them.
    @Test
    public void givenCsvWithRuleIds_whenCreateDmnWithIncludeRuleId_thenRulesKeepTheirIds() {
        final CsvPojo pojo = new CsvReader(false, true).readCsv(RULE_ID_CSV);

        final DmnModelInstance dmn = new DmnCreator(false, true).createDmnFromCsvPojo(pojo);

        assertEquals(Arrays.asList("Rule_4", "Rule_7", "Rule_10"), ruleIdsOf(dmn));
    }

    // A blank rule-id cell falls back to a generated id, so a partially-filled column still works.
    @Test
    public void givenBlankRuleId_whenCreateDmnWithIncludeRuleId_thenFallsBackToGeneratedId() {
        final CsvPojo pojo = new CsvPojo();
        pojo.setDmnId("decision");
        pojo.setDmnTitle("Title");
        pojo.setHitPolicy("unique");
        pojo.setInColName(Collections.singletonList("RiskLevel"));
        pojo.setInColDataType(Collections.singletonList("string"));
        pojo.setOutColName(Collections.singletonList("Assignee"));
        pojo.setOutColDataType(Collections.singletonList("string"));
        pojo.setInData(Arrays.asList(Collections.singletonList("low"), Collections.singletonList("high")));
        pojo.setOutData(Arrays.asList(Collections.singletonList("john"), Collections.singletonList("mary")));
        pojo.setRowAnnotation(Arrays.asList("", ""));
        pojo.setRuleIds(Arrays.asList("Rule_custom", ""));

        final DmnModelInstance dmn = new DmnCreator(false, true).createDmnFromCsvPojo(pojo);
        final List<String> ids = ruleIdsOf(dmn);

        assertEquals("Rule_custom", ids.get(0));
        assertTrue("blank rule id should fall back to a generated Rule_ id, got: " + ids.get(1),
                ids.get(1).startsWith("Rule_") && !ids.get(1).equals("Rule_custom"));
    }

    private static List<String> ruleIdsOf(final DmnModelInstance dmn) {
        final DecisionImpl decision = (DecisionImpl) new ArrayList<>(dmn.getDefinitions().getDrgElements()).get(0);
        final DecisionTable table = (DecisionTable) new ArrayList<>(decision.getChildElementsByType(DecisionTable.class)).get(0);
        final List<String> ids = new ArrayList<>();
        for (final Rule rule : table.getRules()) {
            ids.add(rule.getId());
        }
        return ids;
    }
}
