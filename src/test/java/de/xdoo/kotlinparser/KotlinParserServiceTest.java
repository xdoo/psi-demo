package de.xdoo.kotlinparser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KotlinParserServiceTest {

    private final KotlinParserService service = new KotlinParserService();

    @Test
    void analyzeSource_smokeTest() {
        service.init();
        try {
            List<ClassInfo> classInfos = service.analyzeSourceToClassInfos("SendEmailWorker.kt", getSource());

            assertEquals(1, classInfos.size());
            ClassInfo classInfo = classInfos.getFirst();
            assertEquals("SendEmailWorker", classInfo.name());
            assertTrue(classInfo.annotations().contains("@Component"));

            assertEquals(1, classInfo.methods().size());
            MethodInfo methodInfo = classInfo.methods().getFirst();
            assertEquals("sendEmail", methodInfo.name());
            assertTrue(methodInfo.annotations().contains("@ProcessEngineWorker(\"sendEmail\")"));
            assertEquals(List.of("\"sendEmail\""), methodInfo.annotationArguments());
        } finally {
            service.shutdown();
        }
    }

    private String getSource() {
        return "import org.springframework.stereotype.Component\n" +
                "import dev.bpmcrafters.processingengine.worker.ProcessEngineWorker\n" +
                "import dev.bpmcrafters.processingengine.worker.Variable\n" +
                "import dev.bpmcrafters.processingengineapi.CommonRestrictions.BUSINESS_KEY\n" +
                "\n" +
                "@Component\n" +
                "class SendEmailWorker {\n" +
                "  @ProcessEngineWorker(\"sendEmail\")\n" +
                "  fun sendEmail(@Variable(BUSINESS_KEY) businessKey: String) {\n" +
                "    println(\"Sending email for business key: $businessKey\")\n" +
                "  }\n" +
                "}\n";
    }
}
