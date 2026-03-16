# Validation Gaps — Assumptions Not Tested by Prototype

**Sprint**: S03 — Simulated Daily Validation
**Document purpose**: Explicitly name what the prototype CANNOT validate, and assign each gap a Phase 1 milestone.
**Author**: [FILL IN]
**Date**: 2026-03-16

> These gaps do NOT block the go/no-go decision. The go/no-go gate tests what it can.
> This document exists so Phase 1 planning does not inherit unexamined assumptions.
> Every gap listed here requires a specific Phase 1 validation milestone.

---

## Why Document Gaps

The prototype answers: "Does the core rhythm-to-territory mechanic create a 'play again' impulse that sustains over 7 days in a controlled setting?"

It cannot answer everything. A prototype built on HTML5 with synthetic ghosts, 15 self-selected testers, and researcher-administered access is a different context than a live app on the App Store with strangers competing on a shared map. The differences are meaningful.

Documenting gaps now prevents three failure modes:
1. The team treats a prototype pass as broader validation than it is.
2. Phase 1 builds without addressing known unknowns.
3. Post-launch failure is attributed to bad execution when it was actually a bad untested assumption.

---

## Gap 1: Real Daily Appointment Without Reminders

**Assumption tested in prototype**: Testers who have been briefed and are actively participating in a study will return daily.

**Assumption NOT tested**: Organic users with no researcher relationship, competing for attention against every other app on their phone, will form a daily habit from app-store discoverability alone — without the social pressure of a study context.

**Why it matters**: Habit formation research suggests the first 7 days are when apps live or die. Prototype testers were recruited and briefed — they had social obligation to return. Real users do not. The true retention metric is push notification opt-in rate × notification open rate × cold-start completion rate, none of which the prototype measures.

**Signal proxy in prototype**: Unprompted mentions (SIG-3) is the closest — testers thinking about the game outside a session is a weak proxy for organic habit. But a study context inflates this too.

**Phase 1 validation milestone**: Day 7 and Day 14 retention from cold App Store install cohort (no push notifications for first cohort). Target: Day 7 retention ≥ 20% (industry benchmark for casual games). Measure alongside push opt-in rate. If Day 7 retention < 20% without push, evaluate push cadence and onboarding before scaling.

---

## Gap 2: Ghost Replays Feeling Competitive When Testers Know They Are Synthetic

**Assumption tested in prototype**: Testers experienced ghost opponents and reported whether territory felt contested.

**Assumption NOT tested**: Testers were told (or could easily infer) that ghosts are synthetic, calibrated to specific skill tiers. Competitive drive requires belief that the opponent is a real person who cares about the outcome. Synthetic ghosts at known skill tiers may produce challenge without producing rivalry.

**Why it matters**: The core emotional hook of async ghost competition is "I want to take back that hex from that specific player." If testers never believed the ghosts were real people, SIG-5 (territory emotional connection) measures something weaker than what Phase 1 will offer — real players competing on a shared persistent map.

**Failure mode**: Phase 1 launches with real async ghosts and real shared territory. Emotional investment in territory is much higher than the prototype measured, and the game feels more competitive and therefore more stressful. Some players churn from competition anxiety rather than habituation. The prototype would have given no warning.

**Alternate failure mode**: Phase 1 launches and the ghost data is sparse (low DAU in early days). Ghost skill distribution is unrealistic. Territory feels unchallenged. Players lose the competitive hook entirely.

**Phase 1 validation milestone**: First 50 real users generate real ghost replays. Measure: do players with at least one contested hex session retain at higher rates than players who never experienced contestation? Run A/B: show ghost as "Anonymous Player 4721" vs show ghost as "Ghost Opponent." Track if named ghosts produce measurably higher SIG-5 analog.

---

## Gap 3: Territory Persistence Emotional Stakes Over Multi-Week Ownership

**Assumption tested in prototype**: Testers experienced localStorage territory persisting across multiple sessions within a 7-day window.

**Assumption NOT tested**: Whether owning a hex for 2-3 weeks creates meaningful emotional stakes at map reset (season end). The production design calls for 2-week seasons. The prototype has no season reset. The emotional arc of "I built this, now it's gone, but my lifetime stats remain" is entirely untested.

**Why it matters**: Season resets are a high-risk mechanic. Done right (see: Clash Royale, Fortnite), they create anticipation and fresh-start motivation. Done wrong, they feel like progress erasure — and players quit at reset rather than re-engage. The prototype cannot de-risk this because no tester has experienced a reset after sustained ownership.

**Failure mode**: Players who own territory for 2 weeks form attachment. At season reset, a meaningful fraction interprets the reset as punishment and churns. The "lifetime stats persist" feature does not compensate for perceived map ownership loss.

**Phase 1 validation milestone**: End-of-season survey for the first season reset. Measure: (a) did players anticipate and engage with the reset event, or was it a surprise? (b) did players return after the reset at rates comparable to pre-reset return? Target: Day 1 post-reset retention within 20% of Day 1 pre-reset retention. If below, evaluate season reset ceremony design before Season 2.

---

## Gap 4: Procedural Beat Quality Over 30+ Days

**Assumption tested in prototype**: 7 pre-generated beats were rated by testers. Mean quality target is ≥ 3.5/5.

**Assumption NOT tested**: Whether the beat generator can produce satisfying variety without perceptible repetition across 30, 60, or 90 consecutive days. The prototype tests a single week. The production game requires daily beats for the lifetime of the game (minimum 6-month seasons). Beat sameness fatigue is a known failure mode in procedural content games.

**Why it matters**: Player reviews of procedural games frequently cite "it starts feeling the same after a week" as the primary churn driver. The beat generator's seed space may produce audibly distinct beats within the first 7 days but converge on similar patterns over a month because the 4-phase structure (Slow Open → Lock In → Drop → Hold) constrains variety.

**Phase 1 validation milestone**: Generate and internally evaluate 30 consecutive daily beats before Phase 1 launch. Have at least 3 independent listeners rate each beat 1-5. Target: no more than 3 consecutive days with ratings below 3.5, and no beat rated below 2.5. If quality degrades across the 30-day set, expand the generator's parameter space before launch. Additionally: add "report a bad beat" feedback mechanism in Phase 1 to catch procedural failures in production.

---

## Gap 5: Streak Switching Costs by Day 7

**Assumption tested in prototype**: Testers who played for 7 days developed a streak. SIG-3 (unprompted mentions) and SIG-5 (territory emotional connection) partially capture whether the streak mechanic added stakes.

**Assumption NOT tested**: Whether streak loss by Day 7 produces the intended "I need to protect this" tension, or instead produces frustration and churn. The prototype cannot test streak loss reactions because the study protocol actively encouraged daily play and testers had external motivation to continue regardless of streak status.

**Why it matters**: Streak mechanics are a double-edged retention tool. A streak that can be lost creates anxiety that motivates return — until one miss breaks it. Post-miss behavior is the critical data point: do players restart and rebuild (resilient engagement) or quit (punished disengagement)? Games that use streaks without calibrated forgiveness mechanics (e.g., streak freeze) frequently show that streak loss is a primary churn driver among committed players.

**Phase 1 validation milestone**: Instrument Phase 1 to log streak loss events and the subsequent 48-hour return rate for each lost-streak player. Target: ≥ 60% of players who lose a streak return within 48 hours. If below 60%, evaluate streak freeze or grace period mechanic. Additionally: survey players who churned — determine what percentage cite streak loss as a contributing factor. If > 25% cite it, streak design requires adjustment before scaling.

---

## Summary: Gap-to-Milestone Mapping

| Gap | Core Assumption Untested | Phase 1 Milestone | Target Metric |
|---|---|---|---|
| GAP-1: Daily appointment without researcher | Organic habit formation | Day 7 / Day 14 cold-install retention | ≥ 20% Day 7 retention |
| GAP-2: Ghost competition believability | Real vs synthetic rivalry | A/B ghost naming + retention correlation | Named ghosts: no stat-sig churn increase |
| GAP-3: Multi-week territory ownership | Season reset emotional arc | Post-reset Day 1 return rate | Within 20% of pre-reset baseline |
| GAP-4: Beat quality over 30+ days | Procedural variety at scale | Internal 30-day beat quality audit | No beat < 2.5/5, mean ≥ 3.5/5 |
| GAP-5: Streak loss behavior | Streak loss as churn driver | Streak loss 48h return rate | ≥ 60% return after streak loss |

---

## How to Use This Document

This document should be reviewed at the start of Phase 1 planning. Each gap should be assigned an owner, a sprint milestone, and a measurement plan. Gaps that are not addressed before the Phase 1 launch date should be flagged as accepted risks with documented rationale.

Gaps are not failure indicators — they are the expected output of a disciplined prototype process. The prototype tested what it could test cheaply. Phase 1 tests what requires a real product.
