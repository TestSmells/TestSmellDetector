package testsmell.smell;

import com.github.javaparser.ast.CompilationUnit;
import org.junit.jupiter.api.Test;
import testsmell.Util;
import thresholds.DefaultThresholds;

import java.io.FileNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IgnoredTestTest {

    private IgnoredTest analyze(String testSource) throws FileNotFoundException {
        CompilationUnit testUnit = Util.parseJava(testSource);
        IgnoredTest smell = new IgnoredTest(new DefaultThresholds());
        smell.runAnalysis(testUnit, null, "SampleTest", "");
        return smell;
    }

    @Test
    void junit4IgnoreOnMethodIsDetected() throws FileNotFoundException {
        IgnoredTest smell = analyze(
                "import org.junit.Ignore;\n" +
                "import org.junit.Test;\n" +
                "public class SampleTest {\n" +
                "    @Ignore @Test public void skipped() { }\n" +
                "    @Test public void runs() { }\n" +
                "}\n");
        assertTrue(smell.hasSmell());
        assertEquals(1, smell.getNumberOfSmellyTests());
    }

    @Test
    void junit5DisabledOnMethodIsDetected() throws FileNotFoundException {
        IgnoredTest smell = analyze(
                "import org.junit.jupiter.api.Disabled;\n" +
                "import org.junit.jupiter.api.Test;\n" +
                "public class SampleTest {\n" +
                "    @Disabled(\"flaky\") @Test public void skipped() { }\n" +
                "    @Test public void runs() { }\n" +
                "}\n");
        assertTrue(smell.hasSmell());
        assertEquals(1, smell.getNumberOfSmellyTests());
    }

    @Test
    void junit5DisabledOnClassIsDetected() throws FileNotFoundException {
        IgnoredTest smell = analyze(
                "import org.junit.jupiter.api.Disabled;\n" +
                "import org.junit.jupiter.api.Test;\n" +
                "@Disabled\n" +
                "public class SampleTest {\n" +
                "    @Test public void runs() { }\n" +
                "}\n");
        assertTrue(smell.hasSmell());
    }

    @Test
    void testsWithoutIgnoreOrDisabledAreNotDetected() throws FileNotFoundException {
        IgnoredTest smell = analyze(
                "import org.junit.jupiter.api.Test;\n" +
                "public class SampleTest {\n" +
                "    @Test public void runs() { }\n" +
                "    @Test public void alsoRuns() { }\n" +
                "}\n");
        assertFalse(smell.hasSmell());
    }
}
