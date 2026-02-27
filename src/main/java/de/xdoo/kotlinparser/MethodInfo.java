package de.xdoo.kotlinparser;

import java.util.List;

public record MethodInfo(String name, List<String> annotations, List<String> annotationArguments) {
}
