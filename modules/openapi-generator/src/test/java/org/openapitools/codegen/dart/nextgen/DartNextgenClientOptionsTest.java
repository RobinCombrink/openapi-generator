package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.AbstractOptionsTest;
import org.openapitools.codegen.CodegenConfig;
import org.openapitools.codegen.languages.DartNextgenClientCodegen;
import org.openapitools.codegen.options.DartNextgenClientOptionsProvider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class DartNextgenClientOptionsTest extends AbstractOptionsTest {

    private final DartNextgenClientCodegen codegen = mock(DartNextgenClientCodegen.class, mockSettings);

    public DartNextgenClientOptionsTest() {
        super(new DartNextgenClientOptionsProvider());
    }

    @Override
    protected CodegenConfig getCodegenConfig() {
        return codegen;
    }

    @Override
    protected void verifyOptions() {
        verify(codegen).setPubName(DartNextgenClientOptionsProvider.PUB_NAME_VALUE);
        verify(codegen).setPubVersion(DartNextgenClientOptionsProvider.PUB_VERSION_VALUE);
        verify(codegen).setPubDescription(DartNextgenClientOptionsProvider.PUB_DESCRIPTION_VALUE);
        verify(codegen).setPubHomepage(DartNextgenClientOptionsProvider.PUB_HOMEPAGE_VALUE);
        verify(codegen).setPubRepository(DartNextgenClientOptionsProvider.PUB_REPOSITORY_VALUE);
        verify(codegen).setPubPublishTo(DartNextgenClientOptionsProvider.PUB_PUBLISH_TO_VALUE);
        verify(codegen).setPubLibrary(DartNextgenClientOptionsProvider.PUB_LIBRARY_VALUE);
        verify(codegen).setPubAuthor(DartNextgenClientOptionsProvider.PUB_AUTHOR_VALUE);
        verify(codegen).setPubAuthorEmail(DartNextgenClientOptionsProvider.PUB_AUTHOR_EMAIL_VALUE);
        verify(codegen).setSourceFolder(DartNextgenClientOptionsProvider.SOURCE_FOLDER_VALUE);
        verify(codegen).setUseEnumExtension(true);
        verify(codegen).setSortParamsByRequiredFlag(false);
        verify(codegen).setSortModelPropertiesByRequiredFlag(true);
        verify(codegen).setEnsureUniqueParams(false);
        verify(codegen).setPrependFormOrBodyParameters(true);
        verify(codegen, org.mockito.Mockito.atLeastOnce()).setDisallowAdditionalPropertiesIfNotPresent(true);
        verify(codegen).setEnumUnknownDefaultCase(true);
        assertThat(codegen.openapiNormalizer()).containsEntry("USE_ONE_OF_FOR_ANY_OF", "true");
    }
}
