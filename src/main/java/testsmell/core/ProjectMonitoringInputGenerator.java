package testsmell.core;

import io.InputData;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.filefilter.FileFilterUtils;
import org.apache.commons.io.filefilter.IOFileFilter;
import org.apache.commons.io.filefilter.NameFileFilter;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Generates detector input from a project root directory, so a project can be analysed without
 * writing an input CSV by hand.
 * <p>
 * Every test source root ({@code src/test/java} or {@code src/androidTest/java}) found under the
 * directory is scanned, which covers single- and multi-module Maven and Gradle projects. A file is
 * treated as a test class when its name follows a common convention: {@code FooTest},
 * {@code FooTests}, {@code FooTestCase}, {@code FooIT} or {@code TestFoo}. It is paired with
 * {@code Foo.java} in the same package under the module's {@code src/main/java}; when no such
 * class exists the test is still analysed, without a production file. Build output, VCS and IDE
 * directories are skipped.
 */
public class ProjectMonitoringInputGenerator {

    private static final List<String> TEST_SOURCE_ROOTS = Arrays.asList("src/test/java", "src/androidTest/java");
    private static final String PRODUCTION_SOURCE_ROOT = "src/main/java";
    private static final String[] SKIPPED_DIRECTORIES = {
            "build", "target", "out", "bin", "node_modules", ".git", ".gradle", ".idea", ".mvn"
    };
    private static final Pattern TEST_SUFFIX = Pattern.compile("^(.+?)(Tests?|TestCase|IT)$");
    private static final Pattern TEST_PREFIX = Pattern.compile("^Test([A-Z].*)$");

    private final String applicationName;
    private final String projectRoot;
    private final List<InputData> inputData = new ArrayList<>();

    public ProjectMonitoringInputGenerator(File directory) throws IOException {
        if (!directory.isDirectory()) {
            throw new IllegalArgumentException("Not a directory: " + directory);
        }
        File root = directory.getCanonicalFile();
        applicationName = root.getName();
        projectRoot = root.getPath();

        IOFileFilter javaFiles = FileFilterUtils.suffixFileFilter(".java");
        IOFileFilter keptDirectories = FileFilterUtils.notFileFilter(new NameFileFilter(SKIPPED_DIRECTORIES));
        Collection<File> sourceFiles = FileUtils.listFiles(root, javaFiles, keptDirectories);

        sourceFiles.stream()
                .sorted(Comparator.comparing(File::getPath))
                .forEach(file -> toInput(root, file).ifPresent(inputData::add));
    }

    private java.util.Optional<InputData> toInput(File root, File testFile) {
        String path = toUnixPath(testFile.getPath());
        for (String testRoot : TEST_SOURCE_ROOTS) {
            int index = path.lastIndexOf("/" + testRoot + "/");
            if (index < 0) {
                continue;
            }
            String moduleRoot = path.substring(0, index);
            String relativePath = path.substring(index + testRoot.length() + 2);
            String className = testFile.getName().substring(0, testFile.getName().length() - ".java".length());
            List<String> productionCandidates = productionClassNames(className);
            if (productionCandidates.isEmpty()) {
                return java.util.Optional.empty();
            }
            String packagePath = relativePath.contains("/")
                    ? relativePath.substring(0, relativePath.lastIndexOf('/') + 1)
                    : "";
            String productionPath = productionCandidates.stream()
                    .map(name -> new File(moduleRoot + "/" + PRODUCTION_SOURCE_ROOT + "/" + packagePath + name + ".java"))
                    .filter(File::isFile)
                    .map(File::getPath)
                    .findFirst()
                    .orElse("");
            return java.util.Optional.of(new InputData(applicationName, testFile.getPath(), productionPath, projectRoot));
        }
        return java.util.Optional.empty();
    }

    /**
     * Returns the production class names a test class name can refer to, or an empty list when the
     * name does not follow a test naming convention (for example a test helper or fixture).
     */
    static List<String> productionClassNames(String testClassName) {
        List<String> names = new ArrayList<>();
        Matcher suffix = TEST_SUFFIX.matcher(testClassName);
        if (suffix.matches()) {
            names.add(suffix.group(1));
        }
        Matcher prefix = TEST_PREFIX.matcher(testClassName);
        if (prefix.matches()) {
            names.add(prefix.group(1));
        }
        return names;
    }

    private static String toUnixPath(String path) {
        return path.replace(File.separatorChar, '/');
    }

    public String getApplicationName() {
        return applicationName;
    }

    public List<InputData> getInputData() {
        return inputData;
    }

    /**
     * The generated input as "app,testPath,productionPath" rows, the same format as an input CSV.
     */
    public List<String> getInputList() {
        return inputData.stream()
                .map(input -> csvField(input.getApplication()) + "," + csvField(input.getTestPath()) + ","
                        + csvField(input.getProductionPath()))
                .collect(Collectors.toList());
    }

    /**
     * Quotes a field when it contains a comma, quote or line break (RFC 4180), doubling any quotes.
     */
    static String csvField(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public String getText() {
        return getInputList().stream().map(line -> line + "\n").collect(Collectors.joining());
    }
}
