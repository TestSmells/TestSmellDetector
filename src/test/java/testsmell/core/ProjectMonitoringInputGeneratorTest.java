package testsmell.core;

import io.InputData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectMonitoringInputGeneratorTest {

    @TempDir
    Path tempDir;

    private Path project;

    private void file(String relativePath) throws IOException {
        Path path = project.resolve(relativePath);
        Files.createDirectories(path.getParent());
        Files.write(path, Collections.singletonList("class Placeholder {}"));
    }

    private Map<String, InputData> scan() throws IOException {
        List<InputData> inputs = new ProjectMonitoringInputGenerator(project.toFile()).getInputData();
        return inputs.stream().collect(Collectors.toMap(
                input -> new File(input.getTestPath()).getName(), Function.identity()));
    }

    private String production(Map<String, InputData> inputs, String testFileName) throws IOException {
        String path = inputs.get(testFileName).getProductionPath();
        if (path.isEmpty()) {
            return "";
        }
        // The generator reports canonical paths. Compare against the canonical project path, since a
        // temporary folder can have more than one spelling (e.g. Windows short names like RUNNER~1).
        Path canonicalProject = project.toFile().getCanonicalFile().toPath();
        return canonicalProject.relativize(Paths.get(path)).toString().replace(File.separatorChar, '/');
    }

    @Test
    void pairsTestsWithProductionClassesAcrossModulesAndNamingConventions() throws IOException {
        project = tempDir.resolve("shop");
        file("core/src/main/java/com/shop/Cart.java");
        file("core/src/test/java/com/shop/CartTest.java");
        file("core/src/main/java/com/shop/Price.java");
        file("core/src/test/java/com/shop/PriceTests.java");
        file("core/src/main/java/com/shop/Order.java");
        file("core/src/test/java/com/shop/TestOrder.java");
        file("api/src/main/java/com/shop/api/Client.java");
        file("api/src/test/java/com/shop/api/ClientIT.java");
        file("app/src/main/java/com/shop/app/Screen.java");
        file("app/src/androidTest/java/com/shop/app/ScreenTestCase.java");

        Map<String, InputData> inputs = scan();

        assertEquals(5, inputs.size());
        assertEquals("core/src/main/java/com/shop/Cart.java", production(inputs, "CartTest.java"));
        assertEquals("core/src/main/java/com/shop/Price.java", production(inputs, "PriceTests.java"));
        assertEquals("core/src/main/java/com/shop/Order.java", production(inputs, "TestOrder.java"));
        assertEquals("api/src/main/java/com/shop/api/Client.java", production(inputs, "ClientIT.java"));
        assertEquals("app/src/main/java/com/shop/app/Screen.java", production(inputs, "ScreenTestCase.java"));
        inputs.values().forEach(input -> assertEquals("shop", input.getApplication()));
    }

    @Test
    void keepsTestsWithoutProductionClassAndSkipsHelpersAndBuildOutput() throws IOException {
        project = tempDir.resolve("shop");
        file("src/test/java/com/shop/CheckoutFlowTest.java");
        file("src/test/java/com/shop/Fixtures.java");
        file("src/main/java/com/shop/CartTest.java");
        file("build/generated/src/test/java/com/shop/GeneratedTest.java");
        file("target/src/test/java/com/shop/CopiedTest.java");

        Map<String, InputData> inputs = scan();

        assertEquals(Collections.singleton("CheckoutFlowTest.java"), inputs.keySet());
        assertEquals("", production(inputs, "CheckoutFlowTest.java"));
    }

    @Test
    void producesRowsInInputCsvFormat() throws IOException {
        project = tempDir.resolve("shop");
        file("src/main/java/Cart.java");
        file("src/test/java/CartTest.java");

        List<String> rows = new ProjectMonitoringInputGenerator(project.toFile()).getInputList();

        assertEquals(1, rows.size());
        List<String> columns = Arrays.asList(rows.get(0).split(","));
        assertEquals("shop", columns.get(0));
        assertTrue(columns.get(1).endsWith("CartTest.java"));
        assertTrue(columns.get(2).endsWith("Cart.java"));
    }

    @Test
    void quotesCsvFieldsThatNeedIt() throws IOException {
        assertEquals("plain/path/CartTest.java", ProjectMonitoringInputGenerator.csvField("plain/path/CartTest.java"));
        assertEquals("\"my,shop\"", ProjectMonitoringInputGenerator.csvField("my,shop"));
        assertEquals("\"say \"\"hi\"\"\"", ProjectMonitoringInputGenerator.csvField("say \"hi\""));

        project = tempDir.resolve("my,shop");
        file("src/test/java/CartTest.java");
        String row = new ProjectMonitoringInputGenerator(project.toFile()).getInputList().get(0);
        assertTrue(row.startsWith("\"my,shop\",\""), row);
    }

    @Test
    void recognisesTestNamingConventions() {
        assertEquals(Collections.singletonList("Cart"), ProjectMonitoringInputGenerator.productionClassNames("CartTest"));
        assertEquals(Collections.singletonList("Cart"), ProjectMonitoringInputGenerator.productionClassNames("CartTests"));
        assertEquals(Collections.singletonList("Cart"), ProjectMonitoringInputGenerator.productionClassNames("CartIT"));
        assertEquals(Collections.singletonList("Cart"), ProjectMonitoringInputGenerator.productionClassNames("TestCart"));
        assertTrue(ProjectMonitoringInputGenerator.productionClassNames("Fixtures").isEmpty());
        assertTrue(ProjectMonitoringInputGenerator.productionClassNames("Testimonial").isEmpty());
        assertFalse(ProjectMonitoringInputGenerator.productionClassNames("TestCartTest").isEmpty());
    }

    @Test
    void rejectsSomethingThatIsNotADirectory() throws IOException {
        project = tempDir.resolve("shop");
        file("README.md");
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectMonitoringInputGenerator(project.resolve("README.md").toFile()));
    }
}
