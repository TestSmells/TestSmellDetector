package testsmell

import com.github.ajalt.clikt.core.PrintMessage
import com.github.ajalt.clikt.core.UsageError
import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File

class TestProjectOption {

    @TempDir
    lateinit var tempDir: File

    private fun write(project: File, relativePath: String, content: String) {
        val file = File(project, relativePath)
        file.parentFile.mkdirs()
        file.writeText(content)
    }

    @Test
    fun `project option analyses every test file in the project`() {
        val project = File(tempDir, "shop")
        write(project, "src/main/java/com/shop/Cart.java",
                "package com.shop; public class Cart { public int size() { return 0; } }")
        write(project, "src/test/java/com/shop/CartTest.java",
                "package com.shop; import org.junit.Test; public class CartTest { @Test public void testEmpty() { } }")
        write(project, "src/test/java/com/shop/CheckoutTest.java",
                "package com.shop; import org.junit.Test; public class CheckoutTest { @Test public void testCheckout() { new Cart().size(); } }")
        val output = File(tempDir, "results.csv")

        DetectorRunner().parse(listOf("--project", project.path, "--output", output.path))

        val rows = csvReader().readAllWithHeader(output)
        Assertions.assertEquals(listOf("CartTest.java", "CheckoutTest.java"), rows.mapNotNull { it["TestClass"] }.sorted())
        val cartTest = rows.first { it["TestClass"] == "CartTest.java" }
        Assertions.assertEquals("true", cartTest["EmptyTest"])
        Assertions.assertTrue(cartTest["ProductionFilePath"]!!.endsWith("Cart.java"))
        // Paths are relative to the project root, even though the package (com.shop) contains the
        // project name (shop) again.
        Assertions.assertEquals("src/test/java/com/shop/CartTest.java",
                cartTest["RelativeTestFilePath"]!!.replace(File.separatorChar, '/'))
        Assertions.assertEquals("src/main/java/com/shop/Cart.java",
                cartTest["RelativeProductionFilePath"]!!.replace(File.separatorChar, '/'))
        // Without a production class the test is still analysed; smells that need the class
        // (such as Eager Test) are reported as empty instead of failing the run.
        val checkoutTest = rows.first { it["TestClass"] == "CheckoutTest.java" }
        Assertions.assertEquals("", checkoutTest["ProductionFilePath"])
        Assertions.assertEquals("", checkoutTest["Eager Test"])
        Assertions.assertEquals("false", checkoutTest["EmptyTest"])
    }

    @Test
    fun `file and project options cannot be combined`() {
        val project = File(tempDir, "shop").apply { mkdirs() }
        val input = File(tempDir, "input.csv").apply { writeText("") }

        assertThrows<UsageError> {
            DetectorRunner().parse(listOf("--file", input.path, "--project", project.path))
        }
    }

    @Test
    fun `version option prints the tool version`() {
        val message = assertThrows<PrintMessage> { DetectorRunner().parse(listOf("--version")) }
        // Classes run from the build output have no manifest version.
        Assertions.assertEquals("TestSmellDetector development build", message.message)
    }
}
