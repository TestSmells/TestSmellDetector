package testsmell

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.versionOption
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.file
import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import detection.Detection
import detection.DetectionResult
import io.CSVWriter
import io.InputData
import testsmell.core.ProjectMonitoringInputGenerator
import thresholds.DefaultThresholds
import thresholds.SpadiniThresholds
import thresholds.Thresholds
import java.io.File

class DetectorRunner : CliktCommand() {
    init {
        versionOption(toolVersion(), message = { "TestSmellDetector $it" })
    }

    private val inputFile: File? by option("-f", "--file", help = "The csv input file").file()
    private val projectDirectory: File? by option("-p", "--project",
            help = "A project directory to scan for test files, instead of a csv input file")
            .file(mustExist = true, canBeFile = false)
    val thresholds: String by option("-t", "--thresholds", help = "The threshold to use for the detection")
            .choice("default", "spadini").default("default")
    private val granularity: String by option("-g", "--granularity", help = "Boolean value of numerical for the detection")
            .choice("boolean", "numerical").default("boolean")
    private val output: String by option("-o", "--output", help = "").default("test-smells.csv")

    override fun run() {
        if (inputFile != null && projectDirectory != null) {
            throw UsageError("Use either --file or --project, not both")
        }
        val inputData: List<InputData> = when {
            inputFile != null -> readInputFile(inputFile!!)
            projectDirectory != null -> ProjectMonitoringInputGenerator(projectDirectory!!).inputData
            else -> {
                println("No input file or project directory specified")
                return
            }
        }

        if (inputData.isEmpty()) {
            println("No test files found to analyse; nothing written to $output")
            return
        }

        val thresholdStrategy: Thresholds = if (thresholds == "default") DefaultThresholds() else SpadiniThresholds()
        val granularityFunction: ((AbstractSmell) -> Any) = {
            if (granularity == "boolean") {
                it.hasSmell()
            } else {
                it.numberOfSmellyTests
            }
        }

        val writer = CSVWriter(output)
        for (input in inputData) {
            val detection = Detection(
                    project = input.application,
                    testClassPath = input.testPath,
                    productionClassPath = input.productionPath,
                    testSmellDetector = TestSmellDetector(thresholdStrategy),
                    projectRoot = input.projectRoot
            )
            val detectedSmell: DetectionResult = detection.detectSmells(granularityFunction)
            writer.writeResult(detectedSmell)
        }
        projectDirectory?.let { println("Analysed ${inputData.size} test files in ${it.path}; results written to $output") }
    }

    /**
     * Reads the input file and returns a list of the files to analyze. The production file column
     * is optional.
     */
    private fun readInputFile(file: File): List<InputData> {
        val rows: List<List<String>> = csvReader().readAll(file)
        return rows.map { row ->
            InputData(application = row[0], testPath = row[1], productionPath = row.getOrElse(2) { "" })
        }
    }
}

/**
 * The version recorded in the jar's manifest at build time, or "development build" when running
 * from compiled classes (for example in tests or an IDE).
 */
fun toolVersion(): String = DetectorRunner::class.java.`package`?.implementationVersion ?: "development build"

fun main(args: Array<String>) = DetectorRunner().main(args)
