# ADR-001: Relax the local CJSE XSD for the offence code

## Status
Proposed. Needs acceptance by the PO and the CJSE interface owner (CIMD-4534).

## Date
2026-12-02

## Context
CIMD-4534 requires that an SPI-IN case is **accepted** when an offence code is missing or invalid. The
case must then go to the SPI error queue in Prosecution Case File (PCF), where a court user corrects the
code. It must not be rejected back to the police. QA and the PO confirmed what counts as an invalid code:
- an empty `<OffenceCode/>`;
- a whitespace-only code;
- no `OffenceCode` element at all;
- a code longer than 8 characters.

SPI validates every inbound new-case message against its local copy of the CJSE Standard Prosecutor
Police v1.2 schema (`stagingprosecutorsspi-cjse-schema/src/main/resources/xsd/`). This happens at intake in
`DataStreamOIValidationRule` → `ObjectUnMarshaller`, and again with the same XSD when `SpiStagingCaseProcessor`
unmarshals the case. In that copy:
- `OffenceCode` is **mandatory**, because the element in `CPP-StdProsPoliceComplexTypes-v1-2.xsd` has no
  `minOccurs`;
- `OffenceCodeType` has **`maxLength 8`** (`CPP-StdProsPoliceSimpleTypes-v1-2.xsd`).

So a missing or over-long code is rejected with OI error **1310 UnusableDataStream** before any business
logic runs. The ticket's acceptance criteria cannot be met without changing what the XSD accepts.

## Decision
We will deviate from the published CJSE v1.2 schema in SPI's local copy only:
1. `OffenceCode` becomes optional (`minOccurs="0"`).
2. `OffenceCodeType` loses its `maxLength 8`.

An XML comment next to each change points to this ADR. JAXB types are regenerated from the XSD; nothing
generated is edited by hand.

The rest of the SPI change set:
- removes MDI error 309 `InvalidOffenceCode` (`OffenceCodeValidationRule`);
- adds normalisation in the event processor's `OffenceConverter`. It strips surrounding whitespace
  (`String.strip()`, the same rule as `isBlank`; a non-breaking space is not whitespace and stays part of
  the code), then sends a blank code, or a code still longer than 8 characters, to PCF as `""`, which PCF
  reports as `OFFENCE_CODE_IS_INVALID`;
- logs over-long codes at WARN for tracking. The logged value is the stripped code, capped at 20 code
  points, with control, format and line/paragraph-separator characters replaced.

The original code is kept in the SPI event store (`prosecution-case-received`).

## Options considered
| Option | Pros | Cons |
|--------|------|------|
| **A. Relax the local XSD (chosen)** | Smallest change; standard JAXB validation still runs for every other field; behaviour is explicit and documented | Local XSD no longer matches CJSE v1.2; any future CJSE XSD refresh must re-apply it |
| B. Keep the XSD, reject as today | No interface deviation | Fails the ticket: missing and long codes never reach the error queue |
| C. Rewrite the message before XSD validation (inject or blank the element) | Leaves the XSD untouched | Mutates inbound CJSE content before validation; hidden, fragile, and harder to audit than an explicit schema change |
| D. Also raise PCF's 8-character limit for long codes | PCF would keep the original long code | PCF's schema and viewstore column are shared by every channel; the ticket requires no impact on CPPI/CPCI/SJP/MCC journeys; per-channel limits there are too complex (agreed 2026-12-01) |

## Consequences
- **Positive:** police cases with a missing, blank, whitespace-only or over-long offence code are
  accepted and corrected through the existing SPI error queue and workflow activity, instead of being
  rejected.
- **Interface:** SPI now accepts messages that a strict CJSE v1.2 validator would reject. The CJSE
  interface owner must be told, and this should be recorded in the interface documentation.
- **Outbound results:** the same `BaseOffenceDetailStructure` is used in the SPI-OUT result schema, so
  SPI's local XSD (used only by integration tests to validate outbound results) is looser too. Runtime
  results are unaffected, because `results/offenceDetails.json` still requires `offenceCode`.
- **Maintenance:** whoever next refreshes these XSDs from CJSE must re-apply this deviation. The XML
  comments flag it.
- **Data:** for an over-long code PCF receives `""`, so a caseworker picks the correct PNLD code. The
  police's original value is kept only in the SPI event store. The WARN log holds the stripped value,
  capped at 20 code points and sanitised, which is enough to spot and trace such messages.
- **Release order:** the PCF change (blank-code guard, PCF branch `dev/CIMD-4534`) must be live before
  or together with this change. Otherwise blank codes fail inside PCF after SPI has replied Success.
- Follow-up: none raised. `spiOffence.json` still declares `maxLength 8`, but nothing on this path uses
  it; it is out of scope.

## Compliance notes
- No case or defendant identifiers are logged. The WARN contains the offence sequence number, the code
  length and the code value. Because an over-long code is not a valid CJS reference code, it is
  police-supplied free text that could in principle contain anything. The 20-code-point cap and character
  sanitising limit both the data exposed and log injection. Logging the value was requested explicitly
  (2026-12-01) to track whether such codes arrive.
- No schema, RAML or descriptor change on the JSON/event side. The SPI event contract (`baseOffence.json`)
  already allows a missing or long code.
- MOJ/GDS: the change keeps a human in the loop (error queue and workflow activity) instead of an
  automated rejection, in line with "no case goes unprocessed".
