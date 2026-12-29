package org.openapitools.codegen.languages.dartnextgen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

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
        boolean isEmpty = model != null && (model.getName() + "()").equals(example);
        return isEmpty
                ? model.getAsked().stream()
                .map(field -> within(of(field.getType().getNonNull()), value -> model.getName() + "(" + field.getName() + ": " + value + ")"))
                .filter(value -> value != null)
                .findFirst()
                .orElse(null)
                : example;
    }

    DartModel withExample(DartModel model) {
        isCertain = true;
        isHoldingFiles = false;
        String example = named(model.getName());
        return model.toBuilder().example(example).exampleCertain(isCertain).holdingFiles(isHoldingFiles).build();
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
            return build(model);
        } finally {
            path.pop();
        }
    }

    private String build(DartModel model) {
        if (model.isEnumeration()) {
            return model.getName() + "." + model.getValues().get(0).getName();
        }
        if (model.isExtensionType()) {
            return within(of(model.getValueType()), value -> model.getName() + "(" + value + ")");
        }
        if (model.isUnion()) {
            return exampleOfUnion(model);
        }
        if (model.isViews()) {
            return exampleOfViews(model);
        }
        return model.isPublicConstructor() ? construct(model.getName(), List.of(), model.getAsked()) : exampleOfChild(model);
    }

    private static String within(String value, UnaryOperator<String> wrap) {
        return value == null ? null : wrap.apply(value);
    }

    private String exampleOfUnion(DartModel model) {
        isCertain = isCertain && model.getCases().stream().noneMatch(DartModel.Case::isTried);
        for (DartModel.Wrapper wrapper : model.getWrappers()) {
            String value = wrapper.getLiteral() == null ? of(wrapper.getType()) : "";
            if (value != null) {
                return wrapper.getName() + "(" + value + ")";
            }
        }
        return model.getMemberClasses().stream().map(this::named).filter(value -> value != null).findFirst().orElse(null);
    }

    private String exampleOfViews(DartModel model) {
        isCertain = false;
        return model.getMemberViews().stream()
                .map(view -> within(of(view.getType().getNonNull()),
                        value -> construct(model.getName() + "." + view.getName(), List.of(value), model.getFields())))
                .filter(value -> value != null)
                .findFirst()
                .orElse(null);
    }

    private String exampleOfChild(DartModel model) {
        return model.getKinds().stream()
                .map(kind -> named(kind.getName()))
                .filter(value -> value != null)
                .findFirst()
                .orElse(null);
    }

    private String construct(String constructor, List<String> positional, List<DartField> fields) {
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
