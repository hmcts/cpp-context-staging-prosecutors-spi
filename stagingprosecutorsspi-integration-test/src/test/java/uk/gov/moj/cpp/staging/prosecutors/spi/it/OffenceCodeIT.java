package uk.gov.moj.cpp.staging.prosecutors.spi.it;

import uk.gov.moj.cpp.staging.prosecutors.spi.helper.SPIInSoapHelper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static java.util.UUID.randomUUID;
import static uk.gov.moj.cpp.staging.prosecutors.spi.helper.SPIInSoapHelper.sendAndVerifySPImessage;
import static uk.gov.moj.cpp.staging.prosecutors.spi.helper.SPIInSoapHelper.verifyCCCommand;
import static uk.gov.moj.cpp.staging.prosecutors.spi.utils.TestConfig.TEST_CONFIG_INSTANCE;
import static uk.gov.moj.cpp.staging.prosecutors.spi.utils.TestUtils.readFile;
import static uk.gov.moj.cpp.staging.prosecutors.spi.utils.TestUtils.stubPCFcommand;

/**
 * CIMD-4534 (revert of DD-40520): SPI-IN accepts an offence with a blank code, with no MDI 309, and sends it
 * to Prosecution Case File with offenceCode "" so PCF routes the case to the SPI error queue.
 * A missing OffenceCode element or a code longer than 8 characters breaks the standard CJSE XSD and is
 * answered with OI 1310 UnusableDataStream.
 */
@DisplayName("CIMD-4534: SPI-IN offence code handling")
@SuppressWarnings({"squid:S2699"})
class OffenceCodeIT extends AbstractIT {

    private static final String MESSAGE_PATH = "external/message/offencecode/";
    private static final String PCF_COMMAND_WITH_BLANK_OFFENCE_CODE = MESSAGE_PATH + "SingleOffenceWithBlankOffenceCodePCF.json";
    private static final int UNUSABLE_DATA_STREAM_CODE = 1310;
    private static final String UNUSABLE_DATA_STREAM = "UnusableDataStream";

    @BeforeEach
    void setUp() {
        TEST_CONFIG_INSTANCE.setUp();
    }

    @Test
    void receiveSpiMessage_blankOffenceCode_should_beAcceptedAndSentToPcfWithBlankCode() throws Exception {
        stubPCFcommand(randomUUID());

        sendAndVerifySPImessage(TEST_CONFIG_INSTANCE.getURN(), MESSAGE_PATH + "SingleOffenceWithBlankOffenceCode.xml", MESSAGE_PATH + "SingleOffenceWithBlankOffenceCode.json",
                TEST_CONFIG_INSTANCE.getRequestId(), TEST_CONFIG_INSTANCE.getCorrelationId());

        verifyCCCommand(PCF_COMMAND_WITH_BLANK_OFFENCE_CODE, TEST_CONFIG_INSTANCE.getURN(), TEST_CONFIG_INSTANCE.getOiId());
    }

    @Test
    void receiveSpiMessage_missingOffenceCodeElement_should_beRejectedWithUnusableDataStream() throws Exception {
        sendAndVerifyUnusableDataStream("SingleOffenceWithMissingOffenceCode.xml");
    }

    @Test
    void receiveSpiMessage_offenceCodeLongerThanEightCharacters_should_beRejectedWithUnusableDataStream() throws Exception {
        sendAndVerifyUnusableDataStream("SingleOffenceWithTooLongOffenceCode.xml");
    }

    private void sendAndVerifyUnusableDataStream(final String fixture) throws Exception {
        final SPIInSoapHelper spiInSoapHelper = new SPIInSoapHelper(TEST_CONFIG_INSTANCE.getURN());
        final String spiInMessage = spiInSoapHelper.replaceURNInSPI(readFile(MESSAGE_PATH + fixture))
                .replace("CORRELATION_ID", TEST_CONFIG_INSTANCE.getCorrelationId());

        spiInSoapHelper.sendSPIInMessage(spiInMessage, TEST_CONFIG_INSTANCE.getRequestId());

        spiInSoapHelper.validateCJSEEvent();
        spiInSoapHelper.validateCppMessagePreparedEventWithErrorCode(TEST_CONFIG_INSTANCE.getCorrelationId(), UNUSABLE_DATA_STREAM_CODE, UNUSABLE_DATA_STREAM);
    }
}
