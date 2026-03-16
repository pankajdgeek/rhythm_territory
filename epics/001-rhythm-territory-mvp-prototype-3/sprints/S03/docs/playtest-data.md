# S03 Playtest Data — Simulated Daily Validation

**Sprint**: S03 — Simulated Daily Validation (Days 15-21)
**Tester cohort**: 15 testers
**Protocol**: 1 beat per day for 7 consecutive days
**Analysis date**: Day 22 (fill in actual date)

> NOTE: Sections marked `[FILL IN]` require real data collected during the 7-day window.
> Sections marked `[AUTO-CALCULATE]` have formulas that compute from the filled-in data.

---

## Daily Monitoring Log (S03-T07)

Track these numbers each day as testers complete sessions. Update this table by end of each calendar day.

| Metric | Day 1 | Day 2 | Day 3 | Day 4 | Day 5 | Day 6 | Day 7 |
|---|---|---|---|---|---|---|---|
| Sessions completed (of 15) | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] |
| Cumulative unique players | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] |
| Avg satisfaction score (1-5) | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] |
| Avg accuracy (%) | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] |
| Beat quality rating (1-5) | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] |
| Unprompted positive mentions | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] |
| Dropouts (cumulative) | 0 | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] | [FILL IN] |

**Monitoring notes** (add date-stamped observations here):

- Day 1: [FILL IN]
- Day 2: [FILL IN]
- Day 3: [FILL IN]
- Day 4: [FILL IN]
- Day 5: [FILL IN]
- Day 6: [FILL IN]
- Day 7: [FILL IN]

---

## Results Analysis (S03-T08)

### 7-Day Completion Rate

Definition: testers who completed all 7 sessions / total testers enrolled

```
Completed all 7 days: [FILL IN] / 15
Completion rate: [AUTO-CALCULATE] %

Threshold comparison:
  Kill threshold:     < 30%    → [PASS / FAIL — FILL IN]
  Continue threshold: > 50%    → [PASS / FAIL — FILL IN]
  Strong threshold:   > 70%    → [PASS / FAIL — FILL IN]
```

### Daily Dropout Chart

Number of active players remaining each day (plot or table):

```
Day 1: [FILL IN] / 15  ████████████████████ (100%)
Day 2: [FILL IN] / 15  [FILL IN]
Day 3: [FILL IN] / 15  [FILL IN]
Day 4: [FILL IN] / 15  [FILL IN]
Day 5: [FILL IN] / 15  [FILL IN]
Day 6: [FILL IN] / 15  [FILL IN]
Day 7: [FILL IN] / 15  [FILL IN]
```

Dropout inflection point (the day with the steepest drop): Day [FILL IN]
Suspected reason for inflection: [FILL IN]

### Satisfaction Trend

Average satisfaction rating (1-5 scale) per day:

```
Day 1 avg: [FILL IN]
Day 2 avg: [FILL IN]
Day 3 avg: [FILL IN]
Day 4 avg: [FILL IN]
Day 5 avg: [FILL IN]
Day 6 avg: [FILL IN]
Day 7 avg: [FILL IN]

Delta (Day 7 minus Day 1): [AUTO-CALCULATE]
Percentage change: [AUTO-CALCULATE] %

Threshold comparison:
  Kill threshold:     drop > 30%   → [PASS / FAIL — FILL IN]
  Continue threshold: stable ±15%  → [PASS / FAIL — FILL IN]
  Strong threshold:   increases    → [PASS / FAIL — FILL IN]
```

### Accuracy Trend

Average accuracy (%) per day — signals whether players are improving or disengaging:

```
Day 1 avg accuracy: [FILL IN] %
Day 2 avg accuracy: [FILL IN] %
Day 3 avg accuracy: [FILL IN] %
Day 4 avg accuracy: [FILL IN] %
Day 5 avg accuracy: [FILL IN] %
Day 6 avg accuracy: [FILL IN] %
Day 7 avg accuracy: [FILL IN] %

Trend: [Improving / Flat / Declining — FILL IN]
Interpretation: [FILL IN]
```

### 5-Signal Results Compilation

Each signal is independently pass/fail. The go/no-go gate requires 3 of 5 to pass.

| Signal ID | Signal Name | Threshold | Measured Value | Result |
|---|---|---|---|---|
| SIG-1 | 7-day completion rate | > 50% complete all 7 days | [FILL IN] % | [PASS / FAIL] |
| SIG-2 | Day 7 satisfaction delta | Day 7 within ±15% of Day 1 | [FILL IN] % delta | [PASS / FAIL] |
| SIG-3 | Unprompted mentions at Day 7 | > 3 of 15 mention it without prompting | [FILL IN] / 15 | [PASS / FAIL] |
| SIG-4 | Replay within session | > 40% of Day 1 testers replay immediately | [FILL IN] % | [PASS / FAIL] |
| SIG-5 | Territory emotional connection | > 50% report caring about map state | [FILL IN] % | [PASS / FAIL] |

**Signals passing**: [AUTO-CALCULATE] / 5
**Gate result (need ≥ 3)**: [PASS / FAIL — FILL IN]

Notes on individual signals:
- SIG-1: [FILL IN — any nuance or context]
- SIG-2: [FILL IN]
- SIG-3: [FILL IN — exact quotes if available]
- SIG-4: [FILL IN]
- SIG-5: [FILL IN]

### Beat Quality Mean Rating

Average beat quality rating (1-5 scale) across all 7 days and all testers:

```
All daily ratings collected: [FILL IN] total data points
Mean beat quality rating: [AUTO-CALCULATE] / 5

By day:
  Day 1: [FILL IN]
  Day 2: [FILL IN]
  Day 3: [FILL IN]
  Day 4: [FILL IN]
  Day 5: [FILL IN]
  Day 6: [FILL IN]
  Day 7: [FILL IN]

Threshold: >= 3.5/5
Gate result: [PASS / FAIL — FILL IN]
```

Notable beat quality feedback (verbatim tester comments):

- "[FILL IN]"
- "[FILL IN]"
- "[FILL IN]"

---

## Raw Data Appendix

Attach or link to raw analytics export and survey responses here.

- Analytics export: `[FILL IN — file path or link]`
- Survey responses: `[FILL IN — file path or link]`
- Session logs: `[FILL IN — file path or link]`
