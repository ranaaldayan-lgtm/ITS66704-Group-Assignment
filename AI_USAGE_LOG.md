# AI usage log

Record EVERY use of an AI assistant for this assignment (chatbots, coding assistants, IDE
completion). Undeclared use is academic misconduct; declared use is assessed in the viva.

| Date | Member | Tool | What I asked (short) | What I used from the answer | Files affected |
|------|--------|------|----------------------|------------------------------|----------------|
| 2026-11-19 | Amir Aqil bin Azlan | Gemini | Implement owner-scoped `AppointmentListTools` and register it in `MyScenarioModule` | Generated starter scaffold for `AppointmentListTools` enforcing owner isolation via `@ToolMemoryId` and wired it into `MyScenarioModule.tools()`; verified against thin-tool and `Money.rm` formatting rules. | `AppointmentListTools.java`, `MyScenarioModule.java` |
| 2026-11-19 | Amir Aqil bin Azlan | Gemini | Implement Part A input/output guardrails (Rule P5) and JUnit 5 tests | Used `ExtendedScopeInputGuardrail` (role-hijacking, rule-override, and cross-owner probe checks), `NoVetAdviceGuardrail` (enforcing Rule P5 with `"De-shedding Treatment"` and disclaimer whitelists), wired both in `MyScenarioModule`, and added unit tests in `GuardrailTest`. | `ExtendedScopeInputGuardrail.java`, `NoVetAdviceGuardrail.java`, `MyScenarioModule.java`, `GuardrailTest.java` |