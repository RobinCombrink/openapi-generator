package org.openapitools.codegen.languages.dartnextgen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

final class Examples {

    private final Map<String, DartModel> modelsByName = new HashMap<>();
    private final Deque<String> path = new ArrayDeque<>();
    private boolean isCertain = true;
    private boolean isHoldingFiles;

    Examples(Collection<DartModel> models) {
        models.forEach(model -> modelsByName.put(model.getName(), model));
    }

    String of(DartType type) {
        return type.example(this::named);
    }

    String withAValue(DartType type) {
        String example = of(type);
        DartModel model = modelsByName.get(type.getSource());
        boolean isEmpty = model instanceof DartObject && (model.getName() + "()").equals(example);
        return isEmpty ? withFirstField((DartObject) model) : example;
    }

    private String withFirstField(DartObject model) {
        return model.getAsked().stream()
                .map(field -> within(of(field.getType().getNonNull()), value -> model.getName() + "(" + field.getName() + ": " + value + ")"))
                .filter(value -> value != null)
                .findFirst()
                .orElse(null);
    }

    DartModel withExample(DartModel model) {
        isCertain = true;
        isHoldingFiles = false;
        String example = named(model.getName());
        return model.toBuilder().example(example).exampleCertain(isCertain).holdingFiles(isHoldingFiles).build();
    }

    void doubt() {
        isCertain = false;
    }

    private String named(String name) {
        if (name.equals(DartType.FILE.getSource())) {
            isHoldingFiles = true;
            return name + ".bytes([1, 2, 3])";
        }
        DartModel model = modelsByName.get(name);
        if (model == null || path.contains(name)) {
            return null;
        }
        path.push(name);
        try {
            return model.exampleFrom(this);
        } finally {
            path.pop();
        }
    }

    static String within(String value, UnaryOperator<String> wrap) {
        return value == null ? null : wrap.apply(value);
    }

    String firstOf(Stream<String> names) {
        return names.map(this::named).filter(value -> value != null).findFirst().orElse(null);
    }

    String construct(String constructor, List<String> positional, List<DartField> fields) {
        List<String> arguments = new ArrayList<>(positional);
        for (DartField field : fields) {
            if (!field.isRequired() || field.isKeepingOthers()) {
                continue;
            }
            String value = of(field.getType());
            if (value == null) {
                return null;
            }
            arguments.add(field.getName() + ": " + value);
        }
        return constructor + "(" + String.join(", ", arguments) + ")";
    }
}
