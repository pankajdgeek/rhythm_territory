# Go/No-Go Recommendation — Rhythm Territory Phase 1

**Sprint**: S03 — Simulated Daily Validation
**Decision date**: Day 22 (fill in actual date)
**Decision maker**: [FILL IN — name/handle]
**Red team reviewer**: [FILL IN — name/handle]

> This document must be completed AFTER all 7-day playtest data is collected.
> Sections marked `[FILL IN]` require real data. Do not complete this template prematurely.
> The recommendation at the bottom is the ONLY output that matters — fill in everything above it honestly.

---

## Input: S03 Playtest Summary

Refer to `docs/playtest-data.md` for the full data. This section summarizes the key numbers used in the decision.

- Tester cohort size: 15
- Days of data collected: 7
- Analytics logs available: [YES / NO — FILL IN]
- Survey responses available: [YES / NO — FILL IN]
- Any data collection failures or gaps: [FILL IN]

---

## Criterion 1: 7-Day Completion Rate vs Thresholds

**Question**: Do players return daily without being chased?

```
Measured completion rate: [FILL IN] %
(testers who completed all 7 days / 15 enrolled)

Threshold evaluation:
  KILL    < 30%  →  [TRIGGERED / NOT TRIGGERED — FILL IN]
  CONTINUE > 50%  →  [MET / NOT MET — FILL IN]
  STRONG   > 70%  →  [MET / NOT MET — FILL IN]

Criterion 1 verdict: [KILL / MARGINAL / PASS / STRONG — FILL IN]
```

**Interpretation**: [FILL IN — 2-3 sentences on what this number means. Was attrition gradual or sudden? Was there a specific day where drop-off accelerated?]

---

## Criterion 2: Day 7 vs Day 1 Satisfaction Delta

**Question**: Does enjoyment hold after novelty wears off?

```
Day 1 avg satisfaction: [FILL IN] / 5
Day 7 avg satisfaction: [FILL IN] / 5
Delta (Day 7 - Day 1): [FILL IN]
Percentage change: [FILL IN] %

Threshold evaluation:
  KILL    drops > 30%   →  [TRIGGERED / NOT TRIGGERED — FILL IN]
  CONTINUE stable ±15%  →  [MET / NOT MET — FILL IN]
  STRONG  increases     →  [MET / NOT MET — FILL IN]

Criterion 2 verdict: [KILL / MARGINAL / PASS / STRONG — FILL IN]
```

**Interpretation**: [FILL IN — what drove the satisfaction trend? Did specific beat types score higher or lower? Any qualitative feedback on the trajectory?]

---

## Criterion 3: 5-Signal Results

**Question**: Do multiple independent signals confirm (or deny) the core mechanic?

| Signal | Threshold | Result | Pass? |
|---|---|---|---|
| SIG-1: 7-day completion | > 50% complete all 7 days | [FILL IN] % | [PASS / FAIL] |
| SIG-2: Satisfaction delta | Day 7 within ±15% of Day 1 | [FILL IN] % | [PASS / FAIL] |
| SIG-3: Unprompted mentions | > 3 / 15 mention without prompting | [FILL IN] / 15 | [PASS / FAIL] |
| SIG-4: In-session replay | > 40% of Day 1 testers replay | [FILL IN] % | [PASS / FAIL] |
| SIG-5: Territory connection | > 50% report caring about map | [FILL IN] % | [PASS / FAIL] |

```
Total signals passing: [FILL IN] / 5
Gate threshold: 3 of 5

Criterion 3 verdict: [FAIL (< 3) / PASS (≥ 3) — FILL IN]
```

**Signal analysis**: [FILL IN — which signals were strongest? Which were marginal? Were there any surprises — signals expected to pass that failed, or vice versa?]

---

## Criterion 4: Beat Quality Mean Rating

**Question**: Is the procedural beat generator producing beats worth playing daily?

```
Mean beat quality rating (all 7 days, all testers): [FILL IN] / 5
Target threshold: >= 3.5 / 5

Criterion 4 verdict: [FAIL (< 3.5) / PASS (>= 3.5) — FILL IN]
```

**Interpretation**: [FILL IN — was there variance between days? Were any specific days rated notably higher or lower? What did testers say about beat quality vs beat sameness?]

---

## Decision Logic

The overall recommendation follows this logic:

```
IF (Criterion 3 passes: ≥ 3 of 5 signals pass)
   AND (Criterion 1 passes: ≥ 50% completion)
   AND (Criterion 2 passes: satisfaction drop ≤ 30%)
   AND (Criterion 4 passes: beat quality ≥ 3.5/5)
THEN → Proceed to Phase 1

ELSE IF (any KILL threshold is triggered: completion < 30% OR satisfaction drops > 30%)
THEN → Shelve (do not invest further without fundamental redesign)

ELSE
THEN → Iterate (address specific failing signals, re-test targeted areas before committing to Phase 1)
```

**Criteria evaluation**:

| Criterion | Verdict | Weight |
|---|---|---|
| C1: 7-day completion | [PASS / FAIL / KILL — FILL IN] | Required |
| C2: Satisfaction delta | [PASS / FAIL / KILL — FILL IN] | Required |
| C3: 5-signal pass count | [PASS / FAIL — FILL IN] | Required |
| C4: Beat quality | [PASS / FAIL — FILL IN] | Required |

All four criteria must pass for a "Proceed" recommendation. A single KILL verdict overrides everything else.

---

## Final Recommendation

```
┌─────────────────────────────────────────────────────────────────┐
│                                                                   │
│   RECOMMENDATION:                                                 │
│                                                                   │
│   [ ] PROCEED TO PHASE 1                                          │
│       All criteria pass. Commit to CMP/KMP production build.     │
│       Estimated investment: $30-80K, 4-6 months.                 │
│                                                                   │
│   [ ] ITERATE                                                     │
│       Some criteria pass, no KILL threshold triggered.           │
│       Address specific failing signals before re-testing.        │
│       Specific actions required: [FILL IN]                       │
│                                                                   │
│   [ ] SHELVE                                                      │
│       One or more KILL thresholds triggered.                     │
│       Core mechanic does not demonstrate daily retention.        │
│       Do not invest further without fundamental redesign.        │
│                                                                   │
│   Decision: [FILL IN — mark one option above]                    │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘
```

**Rationale** (2-5 sentences explaining the decision): [FILL IN]

---

## If Iterating: Specific Actions Required

Only complete this section if the recommendation is "Iterate". Leave blank if Proceed or Shelve.

| Issue | Signal(s) Affected | Proposed Fix | Confidence |
|---|---|---|---|
| [FILL IN] | [FILL IN] | [FILL IN] | [High / Medium / Low] |
| [FILL IN] | [FILL IN] | [FILL IN] | [High / Medium / Low] |

Re-test plan: [FILL IN — what would a targeted re-test look like? Smaller cohort? Specific mechanic focus?]

---

## If Proceeding: Phase 1 Priorities

Only complete this section if the recommendation is "Proceed". Leave blank if Iterate or Shelve.

Based on prototype learnings, the following Phase 1 priorities are elevated:

1. [FILL IN — e.g., "Ghost replay must feel competitive — synthetic replays did not fully satisfy"]
2. [FILL IN]
3. [FILL IN]

Known weaknesses from prototype that Phase 1 must address (see also `docs/validation-gaps.md`):

- [FILL IN]
- [FILL IN]

---

## Red Team Sign-Off

A second reviewer must read this document, challenge the recommendation, and sign off before any budget commitment.

**Red team reviewer**: [FILL IN — name/handle]
**Review date**: [FILL IN]

Red team challenges raised:

1. [FILL IN — e.g., "SIG-3 passed but only 4 of 15 — barely above threshold. Is this enough signal?"]
2. [FILL IN]
3. [FILL IN]

Decision maker response to challenges: [FILL IN]

**Red team verdict**: [AGREE WITH RECOMMENDATION / DISAGREE — FILL IN]

If red team disagrees: [FILL IN — what would change the red team's verdict?]

---

**Document completed by**: [FILL IN]
**Date**: [FILL IN]
**Red team sign-off**: [FILL IN]
