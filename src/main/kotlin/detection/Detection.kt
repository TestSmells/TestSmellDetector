package detection

import testsmell.AbstractSmell
import testsmell.TestFile
import testsmell.TestSmellDetector

/**
 * Runs the detection by exploiting the TestSmellDetector class
 */
class Detection(private val project: String,
                private val testClassPath: String,
                private val productionClassPath: String,
                private val testSmellDetector: TestSmellDetector,
                private val projectRoot: String = "") {

    /**
     * Analyze a given pair and return a DetectionResult
     */
    fun detectSmells(getSmellValue: (AbstractSmell) -> Any): DetectionResult {
        val testFile = TestFile(project, testClassPath, productionClassPath, projectRoot)
        val tempFile: TestFile = testSmellDetector.detectSmells(testFile)

        val smellLists: List<String> = testSmellDetector.testSmellNames
        // A smell is null when it could not be analysed, e.g. one that needs the production class
        // when none was given. Report it as an empty value instead of failing the whole run.
        val smellValues: List<Any> = tempFile.testSmells.map { smell: AbstractSmell? ->
            if (smell == null) "" else getSmellValue.invoke(smell)
        }

        val outputs: List<Pair<String, String>> = smellLists.zip(smellValues.map { e -> e.toString() })

        return DetectionResult(
                application = project,
                testFileName = tempFile.testFileName,
                testFilePath = tempFile.testFilePath,
                productionFilePath = tempFile.productionFilePath,
                relativeTestFilePath = tempFile.relativeTestFilePath,
                relativeProductionFilePath = tempFile.relativeProductionFilePath,
                numberOfTestMethods = testFile.numberOfTestMethods,
                smellResult = outputs
        )
    }
}