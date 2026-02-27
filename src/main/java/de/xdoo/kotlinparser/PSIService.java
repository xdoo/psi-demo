package de.xdoo.kotlinparser;

import org.jetbrains.kotlin.cli.common.CLIConfigurationKeys;
import org.jetbrains.kotlin.cli.common.messages.MessageCollector;
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles;
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment;
import org.jetbrains.kotlin.com.intellij.openapi.Disposable;
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer;
import org.jetbrains.kotlin.com.intellij.psi.PsiFile;
import org.jetbrains.kotlin.com.intellij.psi.PsiManager;
import org.jetbrains.kotlin.com.intellij.testFramework.LightVirtualFile;
import org.jetbrains.kotlin.config.CompilerConfiguration;
import org.jetbrains.kotlin.idea.KotlinFileType;
import org.jetbrains.kotlin.psi.KtClass;
import org.jetbrains.kotlin.psi.KtFile;
import org.jetbrains.kotlin.psi.KtNamedFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class PSIService {

    private static final Logger log = LoggerFactory.getLogger(PSIService.class);
    private Disposable disposable;
    private KotlinCoreEnvironment environment;

    @PostConstruct
    void init() {
        this.disposable = Disposer.newDisposable();
        this.environment = createEnvironment(this.disposable);
    }

    @PreDestroy
    void shutdown() {
        if (this.disposable != null) {
            Disposer.dispose(this.disposable);
        }
    }

    public void analyzeSource(String fileName, String source) {
        analyzeSourceToClassInfos(fileName, source);
    }

    public List<ClassInfo> analyzeSourceToClassInfos(String fileName, String source) {
        KtFile ktFile = toKtFile(environment, fileName, source);
        return processKtFile(ktFile);
    }

    private KotlinCoreEnvironment createEnvironment(Disposable disposable) {
        CompilerConfiguration cfg = new CompilerConfiguration();
        cfg.put(CLIConfigurationKeys.MESSAGE_COLLECTOR_KEY, MessageCollector.Companion.getNONE());

        return KotlinCoreEnvironment.createForProduction(
                disposable,
                cfg,
                EnvironmentConfigFiles.JVM_CONFIG_FILES
        );
    }

    private List<ClassInfo> processKtFile(KtFile ktFile) {
        List<ClassInfo> classInfos = new ArrayList<>();
        ktFile.getDeclarations().forEach(declaration -> {
            if (declaration instanceof KtClass kc) {
                classInfos.add(processClass(kc));
            }
        });
        log.info("KtFile: {}", ktFile);
        return classInfos;
    }

    private ClassInfo processClass(KtClass kc) {
        String className = kc.getName();
        log.info(className);
        List<String> annotations = collectClassAnnotations(kc);
        List<MethodInfo> methods = collectClassMethods(kc);
        return new ClassInfo(className, annotations, methods);
    }

    private List<String> collectClassAnnotations(KtClass kc) {
        List<String> annotations = new ArrayList<>();
        if (kc.getModifierList() == null) {
            return annotations;
        }
        kc.getModifierList().getAnnotationEntries().forEach(annotationEntry -> annotations.add(annotationEntry.getText()));
        return annotations;
    }

    private List<MethodInfo> collectClassMethods(KtClass kc) {
        List<MethodInfo> methods = new ArrayList<>();
        kc.getDeclarations().forEach(member -> {
            if (member instanceof KtNamedFunction fn) {
                methods.add(collectMethod(fn));
            }
        });
        return methods;
    }

    private MethodInfo collectMethod(KtNamedFunction fn) {
        String name = fn.getName();
        log.info(name);
        List<String> annotations = new ArrayList<>();
        List<String> annotationArguments = new ArrayList<>();
        if (fn.getModifierList() == null) {
            return new MethodInfo(name, annotations, annotationArguments);
        }
        fn.getModifierList().getAnnotationEntries().forEach(annotationEntry -> {
            annotations.add(annotationEntry.getText());
            annotationArguments.addAll(collectAnnotationArguments(annotationEntry));
        });
        return new MethodInfo(name, annotations, annotationArguments);
    }

    private List<String> collectAnnotationArguments(org.jetbrains.kotlin.psi.KtAnnotationEntry annotationEntry) {
        List<String> args = new ArrayList<>();
        if (annotationEntry.getValueArgumentList() == null) {
            return args;
        }
        annotationEntry.getValueArguments().forEach(arg -> {
            if (arg.getArgumentExpression() != null) {
                args.add(arg.getArgumentExpression().getText());
            }
        });
        return args;
    }

    private KtFile toKtFile(KotlinCoreEnvironment env, String fileName, String code) {
        LightVirtualFile vFile = new LightVirtualFile(fileName, KotlinFileType.INSTANCE, code);
        vFile.setCharset(StandardCharsets.UTF_8);

        PsiFile psi = PsiManager.getInstance(env.getProject()).findFile(vFile);
        if (!(psi instanceof KtFile)) {
            throw new IllegalStateException("Not a KtFile: " + (psi == null ? "null" : psi.getClass()));
        }
        return (KtFile) psi;
    }

}
