package testsmell.smell;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;
import testsmell.AbstractSmell;
import testsmell.SmellyElement;
import testsmell.TestClass;
import testsmell.TestMethod;
import thresholds.Thresholds;

import java.io.FileNotFoundException;
import java.util.List;

public class IgnoredTest extends AbstractSmell {

    public IgnoredTest(Thresholds thresholds) {
        super(thresholds);
    }

    /**
     * Checks of 'Ignored Test' smell
     */
    @Override
    public String getSmellName() {
        return "IgnoredTest";
    }

    /**
     * Analyze the test file for test methods that contain Ignored test methods
     */
    @Override
    public void runAnalysis(CompilationUnit testFileCompilationUnit, CompilationUnit productionFileCompilationUnit, String testFileName, String productionFileName) throws FileNotFoundException {
        IgnoredTest.ClassVisitor classVisitor;
        classVisitor = new IgnoredTest.ClassVisitor();
        classVisitor.visit(testFileCompilationUnit, null);
    }

    /**
     * Visitor class
     */
    private class ClassVisitor extends VoidVisitorAdapter<Void> {
        TestMethod testMethod;
        TestClass testClass;

        /**
         * JUnit 4 marks skipped tests with @Ignore; JUnit 5 uses @Disabled.
         */
        private boolean isIgnored(NodeWithAnnotations<?> n) {
            return n.getAnnotationByName("Ignore").isPresent() || n.getAnnotationByName("Disabled").isPresent();
        }

        /**
         * A JUnit 3 test method is named test*, has no @Test annotation, and belongs to a class that
         * extends a TestCase type (junit.framework.TestCase or an Android variant such as
         * AndroidTestCase or ActivityInstrumentationTestCase2).
         */
        private boolean isJUnit3TestMethod(MethodDeclaration n) {
            if (!n.getNameAsString().toLowerCase().startsWith("test") || n.getAnnotationByName("Test").isPresent()) {
                return false;
            }
            return n.findAncestor(ClassOrInterfaceDeclaration.class)
                    .map(c -> c.getExtendedTypes().stream()
                            .anyMatch(t -> t.getNameAsString().contains("TestCase")))
                    .orElse(false);
        }

        /**
         * This method will check if the class has the @Ignore (JUnit 4) or @Disabled (JUnit 5) annotation
         */
        @Override
        public void visit(ClassOrInterfaceDeclaration n, Void arg) {
            if (isIgnored(n)) {
                testClass = new TestClass(n.getNameAsString());
                testClass.setHasSmell(true);
                smellyElementsSet.add(testClass);
            }
            super.visit(n, arg);
        }

        /**
         * The purpose of this method is to 'visit' all test methods in the test file.
         */
        @Override
        public void visit(MethodDeclaration n, Void arg) {

            //JUnit 4 and JUnit 5
            //check if test method has Ignore or Disabled annotation
            if (n.getAnnotationByName("Test").isPresent()) {
                if (isIgnored(n)) {
                    testMethod = new TestMethod(n.getNameAsString());
                    testMethod.setSmell(true);
                    smellyElementsSet.add(testMethod);
                    return;
                }
            }

            //JUnit 3
            //check if test method is not public. JUnit 3 only runs public test* methods of TestCase
            //subclasses, so a non-public one is silently skipped. JUnit 4 and 5 identify tests by
            //annotation and run package-private methods, so this rule must not apply to them (#28).
            if (isJUnit3TestMethod(n)) {
                if (n.getModifiers().stream().noneMatch(m -> m.getKeyword() == Modifier.Keyword.PUBLIC)) {
                    testMethod = new TestMethod(n.getNameAsString());
                    testMethod.setSmell(true);
                    smellyElementsSet.add(testMethod);
                    return;
                }
            }
        }

    }
}
