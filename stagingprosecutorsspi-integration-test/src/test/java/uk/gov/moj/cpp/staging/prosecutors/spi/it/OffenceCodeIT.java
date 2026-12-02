package uk.gov.moj.cpp.staging.prosecutors.spi.it;

import static java.util.UUID.randomUUID;
import static uk.gov.moj.cpp.staging.prosecutors.spi.helper.SPIInSoapHelper.sendAndVerifySPImessage;
import static uk.gov.moj.cpp.staging.prosecutors.spi.helper.SPIInSoapHelper.verifyCCCommand;
import static uk.gov.moj.cpp.staging.prosecutors.spi.utils.TestConfig.TEST_CONFIG_INSTANCE;
import static uk.gov.moj.cpp.staging.prosecutors.spi.utils.TestUtils.stubPCFcommand;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * CIMD-4534: SPI-IN accepts an offence whose code is empty, missing or longer than 8 characters
 * (previously rejected with MDI 309 or OI 1310). The SPI event keeps the original code, and the
 * command to Prosecution Case File carries offenceCode "" so PCF routes the case to the SPI error queue.
 * SPIInSoapHelper.sendAndVerifySPImessage also asserts the Success response, so these tests fail
 * if the message is rejected.
 */
@DisplayName("CIMD-4534: SPI-IN offence code handling")
@SuppressWarnings({"squid:S2699"})
public class OffenceCodeIT extends AbstractIT {

    private static final String MESSAGE_PATH = "external/message/offencecode/";
    private static final String PCF_COMMAND_WITH_BLANK_OFFENCE_CODE = MESSAGE_PATH + "SingleOffenceWithBlankOffenceCodePCF.json";

    @BeforeEach
    public void setUp() {
        TEST_CONFIG_INSTANCE.setUp();
    }

    @Test
    public void receiveSpiMessage_blankOffenceCode_should_beAcceptedAndSentToPcfWithBlankCode() throws Exception {
        sendAndVerify("SingleOffenceWithBlankOffenceCode");
    }

    @Test
    public void receiveSpiMessage_missingOffenceCodeElement_should_beAcceptedAndSentToPcfWithBlankCode() throws Exception {
        sendAndVerify("SingleOffenceWithMissingOffenceCode");
    }

    @Test
    public void receiveSpiMessage_offenceCodeLongerThanEightCharacters_should_beAcceptedAndSentToPcfWithBlankCode() throws Exception {
        sendAndVerify("SingleOffenceWithTooLongOffenceCode");
    }

    private void sendAndVerify(final String fixture) throws Exception {
        stubPCFcommand(randomUUID());
        sendAndVerifySPImessage(TEST_CONFIG_INSTANCE.getURN(), MESSAGE_PATH + fixture + ".xml", MESSAGE_PATH + fixture + ".json",
                TEST_CONFIG_INSTANCE.getRequestId(), TEST_CONFIG_INSTANCE.getCorrelationId());
        verifyCCCommand(PCF_COMMAND_WITH_BLANK_OFFENCE_CODE, TEST_CONFIG_INSTANCE.getURN(), TEST_CONFIG_INSTANCE.getOiId());
    }
}
