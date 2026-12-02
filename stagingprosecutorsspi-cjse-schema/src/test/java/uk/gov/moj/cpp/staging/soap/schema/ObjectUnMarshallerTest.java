package uk.gov.moj.cpp.staging.soap.schema;

import static org.apache.commons.io.FileUtils.readFileToString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import uk.gov.cjse.schemas.common.operations.RouteDataRequestType;
import uk.gov.dca.xmlschemas.libra.StdProsPoliceNewCaseStructure;

import java.io.File;
import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class ObjectUnMarshallerTest {

    @Test
    public void PoliceCaseStructureSchemaValidationTest() throws Exception {

        final String payload = readFileToString(new File(this.getClass().getClassLoader().getResource("spiInCaseExamples/IndividualDefendantAllfields.xml").getFile()));

        final ObjectUnMarshaller objectUnMarshaller = new ObjectUnMarshaller();
        final RouteDataRequestType routeDataRequestType = objectUnMarshaller.getRouteDataRequestType(payload);
        assertNotNull(routeDataRequestType);
        assertEquals("1.0", routeDataRequestType.getVersionNumber());
    }

    @Nested
    @DisplayName("CIMD-4534: police case offence code is accepted by the CJSE XSD")
    class OffenceCodeSchemaValidation {

        private static final String OFFENCE_CODE_ELEMENT = "<DC:OffenceCode>MD71530</DC:OffenceCode>";

        @Test
        void getStdProsPoliceNewCaseStructure_offenceCodeElementMissing_should_passSchemaValidation() throws Exception {
            final StdProsPoliceNewCaseStructure policeCase = unmarshalWithOffenceCodeElement("");

            assertThat(offenceCodeOf(policeCase), is(nullValue()));
        }

        @Test
        void getStdProsPoliceNewCaseStructure_offenceCodeLongerThanEightCharacters_should_passSchemaValidation() throws Exception {
            final StdProsPoliceNewCaseStructure policeCase = unmarshalWithOffenceCodeElement("<DC:OffenceCode>MD7153012345</DC:OffenceCode>");

            assertThat(offenceCodeOf(policeCase), is("MD7153012345"));
        }

        @Test
        void getStdProsPoliceNewCaseStructure_emptyOffenceCode_should_passSchemaValidation() throws Exception {
            final StdProsPoliceNewCaseStructure policeCase = unmarshalWithOffenceCodeElement("<DC:OffenceCode></DC:OffenceCode>");

            assertThat(offenceCodeOf(policeCase), is(""));
        }

        private StdProsPoliceNewCaseStructure unmarshalWithOffenceCodeElement(final String offenceCodeElement) throws Exception {
            final String policeCase = policeCaseXml();
            assertThat("fixture must contain the offence code element", policeCase.contains(OFFENCE_CODE_ELEMENT), is(true));
            return new ObjectUnMarshaller().getStdProsPoliceNewCaseStructure(policeCase.replace(OFFENCE_CODE_ELEMENT, offenceCodeElement));
        }

        private String offenceCodeOf(final StdProsPoliceNewCaseStructure policeCase) {
            return policeCase.getCase().getDefendant().get(0).getOffence().get(0).getBaseOffenceDetails().getOffenceCode();
        }

        private String policeCaseXml() throws IOException {
            return readFileToString(new File(ObjectUnMarshallerTest.class.getClassLoader().getResource("spiInCaseExamples/PoliceCase.xml").getFile()));
        }
    }
}
