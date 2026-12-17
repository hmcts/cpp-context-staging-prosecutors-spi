package uk.gov.moj.cpp.staging.soap.schema;

import static org.apache.commons.io.FileUtils.readFileToString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import uk.gov.cjse.schemas.common.operations.RouteDataRequestType;
import uk.gov.dca.xmlschemas.libra.StdProsPoliceNewCaseStructure;

import java.io.File;
import java.io.IOException;

import javax.xml.bind.JAXBException;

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

    /**
     * CIMD-4534: the standard CJSE XSD accepts a blank offence code, so the case reaches Prosecution Case File
     * and its SPI error queue. A missing OffenceCode element or a code over 8 characters is rejected (OI 1310).
     */
    @Nested
    @DisplayName("CIMD-4534: police case offence code against the CJSE XSD")
    class OffenceCodeSchemaValidation {

        private static final String OFFENCE_CODE_ELEMENT = "<DC:OffenceCode>MD71530</DC:OffenceCode>";

        @Test
        void getStdProsPoliceNewCaseStructure_emptyOffenceCode_should_passSchemaValidationAsEmptyCode() throws Exception {
            final StdProsPoliceNewCaseStructure policeCase = unmarshalWithOffenceCodeElement("<DC:OffenceCode></DC:OffenceCode>");

            assertThat(offenceCodeOf(policeCase), is(""));
        }

        @Test
        void getStdProsPoliceNewCaseStructure_selfClosingOffenceCode_should_passSchemaValidationAsEmptyCode() throws Exception {
            final StdProsPoliceNewCaseStructure policeCase = unmarshalWithOffenceCodeElement("<DC:OffenceCode/>");

            assertThat(offenceCodeOf(policeCase), is(""));
        }

        @Test
        void getStdProsPoliceNewCaseStructure_whitespaceOnlyOffenceCode_should_passSchemaValidationWithCodeUnchanged() throws Exception {
            final StdProsPoliceNewCaseStructure policeCase = unmarshalWithOffenceCodeElement("<DC:OffenceCode>   </DC:OffenceCode>");

            assertThat(offenceCodeOf(policeCase), is("   "));
        }

        @Test
        void getStdProsPoliceNewCaseStructure_offenceCodeOfEightCharacters_should_passSchemaValidation() throws Exception {
            final StdProsPoliceNewCaseStructure policeCase = unmarshalWithOffenceCodeElement("<DC:OffenceCode>MD715301</DC:OffenceCode>");

            assertThat(offenceCodeOf(policeCase), is("MD715301"));
        }

        @Test
        void getStdProsPoliceNewCaseStructure_offenceCodeElementMissing_should_failSchemaValidation() throws Exception {
            final String policeCase = policeCaseWithOffenceCodeElement("");

            assertThrows(JAXBException.class, () -> new ObjectUnMarshaller().getStdProsPoliceNewCaseStructure(policeCase));
        }

        @Test
        void getStdProsPoliceNewCaseStructure_offenceCodeLongerThanEightCharacters_should_failSchemaValidation() throws Exception {
            final String policeCase = policeCaseWithOffenceCodeElement("<DC:OffenceCode>MD7153012</DC:OffenceCode>");

            assertThrows(JAXBException.class, () -> new ObjectUnMarshaller().getStdProsPoliceNewCaseStructure(policeCase));
        }

        private StdProsPoliceNewCaseStructure unmarshalWithOffenceCodeElement(final String offenceCodeElement) throws Exception {
            return new ObjectUnMarshaller().getStdProsPoliceNewCaseStructure(policeCaseWithOffenceCodeElement(offenceCodeElement));
        }

        private String policeCaseWithOffenceCodeElement(final String offenceCodeElement) throws IOException {
            final String policeCase = readFileToString(new File(ObjectUnMarshallerTest.class.getClassLoader().getResource("spiInCaseExamples/PoliceCase.xml").getFile()));
            assertThat("fixture must contain the offence code element", policeCase.contains(OFFENCE_CODE_ELEMENT), is(true));
            return policeCase.replace(OFFENCE_CODE_ELEMENT, offenceCodeElement);
        }

        private String offenceCodeOf(final StdProsPoliceNewCaseStructure policeCase) {
            return policeCase.getCase().getDefendant().get(0).getOffence().get(0).getBaseOffenceDetails().getOffenceCode();
        }
    }
}
