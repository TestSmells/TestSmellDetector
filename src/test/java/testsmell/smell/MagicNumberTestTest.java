package testsmell.smell;

import com.github.javaparser.ast.CompilationUnit;
import org.junit.jupiter.api.Test;
import testsmell.Util;
import thresholds.DefaultThresholds;
import thresholds.SpadiniThresholds;
import thresholds.Thresholds;

import java.io.FileNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MagicNumberTestTest {

    private MagicNumberTest analyze(String testSource, Thresholds thresholds) throws FileNotFoundException {
        CompilationUnit testUnit = Util.parseJava(testSource);
        MagicNumberTest smell = new MagicNumberTest(thresholds);
        smell.runAnalysis(testUnit, null, "SampleTest", "");
        return smell;
    }

    private MagicNumberTest analyze(String testSource) throws FileNotFoundException {
        return analyze(testSource, new DefaultThresholds());
    }

    private static String testClass(String... methods) {
        StringBuilder source = new StringBuilder(
                "import org.junit.Test;\n" +
                "import static org.junit.Assert.*;\n" +
                "public class SampleTest {\n");
        for (String method : methods) {
            source.append("    ").append(method).append("\n");
        }
        return source.append("}\n").toString();
    }

    @Test
    void numericLiteralInAssertionIsDetected() throws FileNotFoundException {
        MagicNumberTest smell = analyze(testClass(
                "@Test public void testAdd() { assertEquals(3, new Calc().add(1, 2)); }"));
        assertTrue(smell.hasSmell());
        assertEquals(1, smell.getNumberOfSmellyTests());
    }

    /**
     * Regression test for #27: with the default threshold of 0, a test without any numeric
     * literal was reported because the comparison was magicCount >= 0.
     */
    @Test
    void assertionWithoutNumbersIsNotDetected() throws FileNotFoundException {
        MagicNumberTest smell = analyze(testClass(
                "@Test public void testStatus() { assertEquals(\"ready\", new Order().status()); }"));
        assertFalse(smell.hasSmell());
        assertEquals(0, smell.getNumberOfSmellyTests());
    }

    @Test
    void testWithoutAssertionsIsNotDetected() throws FileNotFoundException {
        MagicNumberTest smell = analyze(testClass(
                "@Test public void testRuns() { new Calc().add(1, 2); }"));
        assertFalse(smell.hasSmell());
    }

    @Test
    void onlyTestsWithMagicNumbersAreCounted() throws FileNotFoundException {
        MagicNumberTest smell = analyze(testClass(
                "@Test public void testAdd() { assertEquals(3, new Calc().add(1, 2)); }",
                "@Test public void testName() { assertEquals(\"calc\", new Calc().name()); }",
                "@Test public void testNotNull() { assertNotNull(new Calc()); }"));
        assertTrue(smell.hasSmell());
        assertEquals(1, smell.getNumberOfSmellyTests());
    }

    @Test
    void spadiniThresholdsBehaveTheSame() throws FileNotFoundException {
        String source = testClass(
                "@Test public void testAdd() { assertEquals(3, new Calc().add(1, 2)); }",
                "@Test public void testName() { assertEquals(\"calc\", new Calc().name()); }");
        MagicNumberTest smell = analyze(source, new SpadiniThresholds());
        assertEquals(1, smell.getNumberOfSmellyTests());
    }
}
