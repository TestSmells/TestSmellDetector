package testsmell;

import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TestFileProjectRootTest {

    private static String path(String... parts) {
        return File.separator + String.join(File.separator, parts);
    }

    @Test
    void relativePathsUseTheProjectRootWhenGiven() {
        String root = path("work", "shop");
        TestFile file = new TestFile("shop",
                path("work", "shop", "src", "test", "java", "com", "shop", "CartTest.java"),
                path("work", "shop", "src", "main", "java", "com", "shop", "Cart.java"),
                root);
        String sep = File.separator;
        assertEquals("src" + sep + "test" + sep + "java" + sep + "com" + sep + "shop" + sep + "CartTest.java",
                file.getRelativeTestFilePath());
        assertEquals("src" + sep + "main" + sep + "java" + sep + "com" + sep + "shop" + sep + "Cart.java",
                file.getRelativeProductionFilePath());
    }

    @Test
    void withoutProjectRootTheProjectNameSearchIsUnchanged() {
        TestFile file = new TestFile("shop",
                path("work", "shop", "src", "test", "java", "CartTest.java"),
                "");
        String sep = File.separator;
        assertEquals("src" + sep + "test" + sep + "java" + sep + "CartTest.java", file.getRelativeTestFilePath());
        assertEquals("", file.getRelativeProductionFilePath());
    }

    @Test
    void pathOutsideTheProjectRootFallsBackToTheProjectNameSearch() {
        TestFile file = new TestFile("shop",
                path("elsewhere", "shop", "CartTest.java"),
                "",
                path("work", "shop"));
        assertEquals("CartTest.java", file.getRelativeTestFilePath());
    }
}
