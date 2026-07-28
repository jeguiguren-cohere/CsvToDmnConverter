package at.jit.service;

import at.jit.constants.Converter;
import com.opencsv.CSVWriter;
import org.camunda.bpm.model.dmn.Dmn;
import org.camunda.bpm.model.dmn.DmnModelInstance;
import org.camunda.bpm.model.dmn.impl.instance.DecisionImpl;
import org.camunda.bpm.model.dmn.instance.DecisionTable;
import org.camunda.bpm.model.dmn.instance.Definitions;
import org.camunda.bpm.model.dmn.instance.DmnElement;
import org.camunda.bpm.model.dmn.instance.Input;
import org.camunda.bpm.model.dmn.instance.InputEntry;
import org.camunda.bpm.model.dmn.instance.InputExpression;
import org.camunda.bpm.model.dmn.instance.Output;
import org.camunda.bpm.model.dmn.instance.OutputEntry;
import org.camunda.bpm.model.dmn.instance.Rule;
import org.camunda.bpm.model.dmn.instance.Text;

import java.io.File;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class DmnToCsvConverter {
    private final List<List<String>> csvFormatArray;

    boolean includeCamundaVariables = false;
    boolean includeRuleId = false;
    public DmnToCsvConverter() {
        this.csvFormatArray = new ArrayList<>();
    }

    public void convertDmnToCsv(final String dmnFile, final String csv, boolean includeCamundaVariables, boolean includeRuleId) {
        final DmnModelInstance readFile = Dmn.readModelFromFile(new File(dmnFile));
        final Definitions def = readFile.getDefinitions();
        final DecisionImpl decImpl = (DecisionImpl) new ArrayList(def.getDrgElements()).get(0);
        final DecisionTable decisionTable = (DecisionTable) new ArrayList(decImpl.getChildElementsByType(DecisionTable.class)).get(0);

        final List<Rule> ruleList = new ArrayList<>(decisionTable.getRules());
        this.includeCamundaVariables = includeCamundaVariables;
        this.includeRuleId = includeRuleId;
        setHeaders(decImpl, decisionTable);
        setContent(ruleList);

        writeToFile(csv, csvFormatArray);
    }

    private void setHeaders(final DecisionImpl decImpl, final DecisionTable decisionTable) {
        final List<String> idNameHit = new ArrayList<>();

        final List<Rule> ruleList = new ArrayList<>(decisionTable.getRules());

        final List<Input> inputLabels = new ArrayList<>(decisionTable.getInputs());
        final List<Output> outputsLabels = new ArrayList<>(decisionTable.getOutputs());

        idNameHit.add(decImpl.getId());
        idNameHit.add(decImpl.getName());
        idNameHit.add(decisionTable.getHitPolicy().toString());

        csvFormatArray.add(idNameHit);

        final List<String> inOutLabels = new ArrayList<>();
        if (includeRuleId) inOutLabels.add(Converter.RULE_ID_COLUMN);

        final Rule firstRuleList = ruleList.get(0);
        for (int i = 0; i < firstRuleList.getInputEntries().size(); i++) {
            inOutLabels.add(Converter.INPUT);
        }

        for (int i = 0; i < firstRuleList.getOutputEntries().size(); i++) {
            inOutLabels.add(Converter.OUTPUT);
        }

        csvFormatArray.add(inOutLabels);

        final List<String> labels = new ArrayList<>();
        final List<String> inputOutputVariables = new ArrayList<>();
        if (includeRuleId) {
            labels.add(Converter.RULE_ID_COLUMN);
            inputOutputVariables.add(Converter.RULE_ID_COLUMN);
        }

        for (final Input input : inputLabels) {
            labels.add(input.getLabel());
            inputOutputVariables.add(input.getCamundaInputVariable());
        }

        for (final Output output : outputsLabels) {
            labels.add(output.getLabel());
            inputOutputVariables.add(output.getName());
        }

        csvFormatArray.add(labels);
        if (includeCamundaVariables) csvFormatArray.add(inputOutputVariables);

        final List<Input> inputColProperties = (List<Input>) decisionTable.getChildElementsByType(Input.class);
        final List<Output> outputColProperties = (List<Output>) decisionTable.getChildElementsByType(Output.class);

        final List<String> datatypes = new ArrayList<>();
        if (includeRuleId) datatypes.add("string");

        for (final Input input : inputColProperties) {
            datatypes.add(((List<InputExpression>) input.getChildElementsByType(InputExpression.class)).get(0).getTypeRef());
        }

        for (final Output output : outputColProperties) {
            datatypes.add(output.getTypeRef());
        }

        csvFormatArray.add(datatypes);
    }

    private void setContent(List<Rule> ruleList) {
        for (final Rule rule : ruleList) {
            final List<InputEntry> inputEntryList = new ArrayList(rule.getInputEntries());
            final List<OutputEntry> outputEntryList = new ArrayList(rule.getOutputEntries());

            final List<String> singleRule = new ArrayList<>();

            if (includeRuleId) {
                singleRule.add(rule.getId());
            }

            for (final InputEntry inputEntry : inputEntryList) {
                setRuleElement(singleRule, inputEntry);
            }

            for (final OutputEntry outputEntry : outputEntryList) {
                setRuleElement(singleRule, outputEntry);
            }

            if (rule.getDescription() != null) {
                singleRule.add(rule.getDescription().getTextContent());
            }

            csvFormatArray.add(singleRule);
        }
    }

    public void setRuleElement(final List<String> singleRule, final DmnElement entry) {
        final Text text = (Text) new ArrayList(entry.getChildElementsByType(Text.class)).get(0);
        final String textContent = text.getTextContent();
        singleRule.add(unwrapSimpleStringLiteral(textContent));
    }

    /**
     * Strips the surrounding quotes only when the value is a single, simple FEEL string
     * literal (e.g. {@code "SomeString"} -> {@code SomeString}). FEEL expressions that merely
     * start and end with a quote but contain more structure -- disjunction lists such as
     * {@code "A","B","C"} or function calls such as {@code list contains(items, "x")} -- are
     * kept verbatim so they survive the round-trip and are correctly quoted by the CSV writer.
     */
    private String unwrapSimpleStringLiteral(final String textContent) {
        if (textContent.length() >= 2
                && textContent.startsWith("\"")
                && textContent.endsWith("\"")
                && textContent.indexOf('"', 1) == textContent.length() - 1) {
            return textContent.substring(1, textContent.length() - 1);
        }
        return textContent;
    }

    public void writeToFile(String csv, List<List<String>> csvData) {
        try (
                Writer writer = Files.newBufferedWriter(Paths.get(csv));
                CSVWriter csvWriter = new CSVWriter(writer,
                        CSVWriter.DEFAULT_SEPARATOR,
                        CSVWriter.DEFAULT_QUOTE_CHARACTER,
                        CSVWriter.DEFAULT_QUOTE_CHARACTER,
                        CSVWriter.DEFAULT_LINE_END);
        ) {
            // applyQuotesToAll=false: only fields containing separators, quotes or newlines
            // (e.g. FEEL disjunctions and list contains(...) calls) get quoted. Using the quote
            // char as the escape char yields RFC 4180 doubled quotes ("") that Excel understands.
            csvData.forEach(line -> csvWriter.writeNext(line.stream().toArray(String[]::new), false));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
