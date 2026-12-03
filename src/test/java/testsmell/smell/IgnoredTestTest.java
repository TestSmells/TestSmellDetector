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

    /**
     * Regression test for #28: JUnit 5 test methods are usually package-private, and a test* name
     * must not make them look like skipped JUnit 3 tests.
     */
    @Test
    void junit5PackagePrivateTestMethodsAreNotDetected() throws FileNotFoundException {
        IgnoredTest smell = analyze(
                "import org.junit.jupiter.api.Test;\n" +
                "import static org.junit.jupiter.api.Assertions.*;\n" +
                "public class UnderComp_equals_0_0_Test {\n" +
                "    @Test void testEqualsReflexive() { UnderComp obj = new UnderComp(); assertTrue(obj.equals(obj)); }\n" +
                "    @Test void testEqualsSymmetric() { assertTrue(new UnderComp().equals(new UnderComp())); }\n" +
                "    void testHelper() { }\n" +
                "}\n");
        assertFalse(smell.hasSmell());
    }

    @Test
    void junit3NonPublicTestMethodIsDetected() throws FileNotFoundException {
        IgnoredTest smell = analyze(
                "import junit.framework.TestCase;\n" +
                "public class SampleTest extends TestCase {\n" +
                "    public void testRuns() { }\n" +
                "    void testNeverRuns() { }\n" +
                "    private void testAlsoNeverRuns() { }\n" +
                "}\n");
        assertTrue(smell.hasSmell());
        assertEquals(2, smell.getNumberOfSmellyTests());
    }

    @Test
    void junit3PublicTestMethodsAreNotDetected() throws FileNotFoundException {
        IgnoredTest smell = analyze(
                "import android.test.AndroidTestCase;\n" +
                "public class SampleTest extends AndroidTestCase {\n" +
                "    public void testRuns() { }\n" +
                "    public void testAlsoRuns() { }\n" +
                "}\n");
        assertFalse(smell.hasSmell());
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
