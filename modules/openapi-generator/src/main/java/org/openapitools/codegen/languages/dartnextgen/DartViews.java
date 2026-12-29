package org.openapitools.codegen.languages.dartnextgen;

import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@SuperBuilder(toBuilder = true)
public final class DartViews extends DartClass {

    @Getter
    public static final class ViewConstructor {
        private final String name;
        private final String own;
        private final List<String> others;
        private final List<String> otherNames;
        private final String pattern;

        ViewConstructor(DartField view, List<DartField> views, List<DartField> fields) {
            List<DartField> rest = views.stream().filter(other -> other != view).collect(Collectors.toList());
            this.name = view.getName();
            this.own = view.getType().getNonNull().getSource() + " this." + view.getName();
            this.others = Stream.concat(rest.stream(), fields.stream()).map(DartField::getFormal).collect(Collectors.toList());
            this.otherNames = rest.stream().map(DartField::getName).collect(Collectors.toList());
            this.pattern = views.stream()
                    .map(other -> other == view ? "final " + name + "?" : "_")
                    .collect(Collectors.joining(", ", "(", views.size() == 1 ? ",)" : ")"));
        }
    }

    private final List<DartField> memberViews;

    @Override
    public boolean isViews() {
        return true;
    }

    @Override
    String exampleFrom(Examples examples) {
        examples.doubt();
        return memberViews.stream()
                .map(view -> Examples.within(examples.of(view.getType().getNonNull()),
                        value -> examples.construct(getName() + "." + view.getName(), List.of(value), getFields())))
                .filter(example -> example != null)
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<DartField> getListed() {
        return getCompared();
    }

    @Override
    public List<DartField> getCompared() {
        return Stream.concat(getFields().stream(), memberViews.stream()).collect(Collectors.toList());
    }

    public String getOverrideCheck() {
        return "";
    }

    public List<ViewConstructor> getViewConstructors() {
        return memberViews.stream().map(view -> new ViewConstructor(view, memberViews, getFields())).collect(Collectors.toList());
    }

    public String getViewsPattern() {
        return memberViews.stream().map(DartField::getName).collect(Collectors.joining(", ", "(", memberViews.size() == 1 ? ",)" : ")"));
    }

    public String getMemberNames() {
        return memberViews.stream().map(view -> view.getType().getNonNull().getSource()).collect(Collectors.joining(", "));
    }
}
