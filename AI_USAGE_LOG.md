# AI usage log

Record EVERY use of an AI assistant for this assignment (chatbots, coding assistants, IDE
completion). Undeclared use is academic misconduct; declared use is assessed in the viva.

| Date | Member                                | Tool | What I asked (short) | What I used from the answer | Files affected |
|------|---------------------------------------|------|----------------------|------------------------------|----------------|
| 2026-11-19 | Amir Aqil bin Azlan                   | Gemini | Implement owner-scoped `AppointmentListTools` and register it in `MyScenarioModule` | Generated starter scaffold for `AppointmentListTools` enforcing owner isolation via `@ToolMemoryId` and wired it into `MyScenarioModule.tools()`; verified against thin-tool and `Money.rm` formatting rules. | `AppointmentListTools.java`, `MyScenarioModule.java` |
| 2026-11-19 | Amir Aqil bin Azlan                   | Gemini | Implement Part A input/output guardrails (Rule P5) and JUnit 5 tests | Used `ExtendedScopeInputGuardrail` (role-hijacking, rule-override, and cross-owner probe checks), `NoVetAdviceGuardrail` (enforcing Rule P5 with `"De-shedding Treatment"` and disclaimer whitelists), wired both in `MyScenarioModule`, and added unit tests in `GuardrailTest`. | `ExtendedScopeInputGuardrail.java`, `NoVetAdviceGuardrail.java`, `MyScenarioModule.java`, `GuardrailTest.java` |
| 2026-11-20 | Muhammad Nabil Bukhari Bin Jamaluddin | ChatGPT | Guidance on implementing an appointment availability-checking tool | Referenced Java code examples and explanations to develop the availability tool, understand pet ownership validation, and integrate Member 1's existing scheduling service. | `AvailabilityTools.java`, `MyScenarioModule.java` |
| 2026-11-20 | Muhammad Nabil Bukhari Bin Jamaluddin | ChatGPT | Guidance on JUnit testing for appointment availability | Used suggested test cases and Java examples to implement and verify appointment availability, scheduling conflicts, business hours, and pet ownership checks. | `AvailabilityToolsTest.java` |
| 2026-11-20 | Muhammad Nabil Bukhari Bin Jamaluddin | ChatGPT | Understanding Java records and appointment request validation | Referenced Java record and validation examples to implement required-field checks, with guidance on writing and running JUnit tests. | `AppointmentRequest.java`, `AppointmentRequestTest.java` |
|                  
| 2026-11-24 | Lai Jun Bin | Gemini | Create owner-scoped pet lookup tool and register it in MyScenarioModule | Used PetLookupTools pattern filtering by @ToolMemoryId ownerId and wired petLookupTools into MyScenarioModule | src/main/java/my/edu/taylors/ap/scenario/mine/PetLookupTools.java, src/main/java/my/edu/taylors/ap/scenario/mine/MyScenarioModule.java, AI_USAGE_LOG.md |
