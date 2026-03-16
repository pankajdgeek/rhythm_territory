# Rhythm Territory — Playtest Instructions

## Public URL

```
https://[username].github.io/rhythm_territory/prototype.html
```

Replace `[username]` with the GitHub account name after deploying to GitHub Pages.

To deploy: push to `main` branch, enable GitHub Pages in Settings > Pages, set source to "Deploy from a branch" using `main` / `(root)`.

---

## Facilitator Guide

### Framing (say this before the tester starts)

> "We're testing a game concept, not your skills. There are no right or wrong reactions.
> We want your honest reaction — not encouragement. If something feels boring, confusing,
> or bad, that's the most valuable thing you can tell us. Please think out loud as you play."

Do NOT explain the game mechanics before they start. Observe what they discover naturally.

### Session Setup

1. Send the tester the URL (or sit them at your device)
2. Start a timer when they tap "Play Today's Beat"
3. Take notes on the observation checklist below — don't interrupt
4. After the session ends, ask the post-session questions verbatim

### Observation Checklist (5 Signals)

Mark each signal as observed (Y), not observed (N), or unclear (?).

| Signal | What to watch for | Y/N/? |
|--------|-------------------|-------|
| SIG-1: Voluntary replay | Tester taps "Play Again" or asks to retry without being prompted | |
| SIG-2: Territory emotional reaction | Tester reacts verbally or physically to territory gain/loss (gasps, leans forward, curses, celebrates) | |
| SIG-3: Ghost rivalry | Tester comments on the ghost scores, mentions wanting to beat them, or adjusts strategy mid-play to compete | |
| SIG-4: Beat enjoyment | Tester nods, taps along, smiles, or otherwise shows physical engagement with the rhythm | |
| SIG-5: Share intent | Tester mentions showing this to someone, asks how to save score, or asks if this is a real app | |

### Timing Notes

Record:
- Time from game start until first voluntary action (replay or quit)
- Any moment where engagement visibly increased or dropped
- Any moment of confusion (tester hesitates, asks "what am I supposed to do?")

---

## Post-Session Questions

Ask these verbatim. Do not lead. Record answers in `docs/playtest-data.md`.

**Q1 (Download intent, 1-10 scale)**
> "If this were a real app on the App Store right now, how likely would you be to download it?
> 1 = definitely not, 10 = downloading it right now."

**Q2 (What did you like?)**
> "What, if anything, felt satisfying or interesting?"

**Q3 (What felt bad?)**
> "What felt confusing, frustrating, or boring?"

**Q4 (Core loop check)**
> "Can you describe in one sentence what this game is about?"

**Q5 (Return intent)**
> "If this game had a daily beat every day, would you come back tomorrow to play it?"

---

## 48-Hour Follow-Up

Send testers a one-question follow-up message 48 hours after the session:

> "Quick follow-up on the rhythm game prototype — did you think about it at all in the last 48 hours?
> Yes / No / Only when you messaged me"

Record the response in the "48h follow-up" column of `docs/playtest-data.md`.

---

## Tester Personas (Target Recruitment)

Recruit at least 2-3 testers from each persona for signal reliability.

| Persona | Who they are | Recruitment note |
|---------|-------------|-----------------|
| Rhythm Gamer | Plays Beat Saber, Guitar Hero, Cytus, Osu | Gaming Discord, Reddit r/rhythmgames |
| Casual Mobile | Plays Wordle, Duolingo, Candy Crush daily | Friends, family, coworkers |
| Competitive Mobile | Plays Clash, Brawl Stars, CoD Mobile | Gaming friends, Discord |
| Music Lover | Attends concerts, plays instrument, Spotify heavy user | Friends, local music venues |
| Non-Gamer | Does not self-identify as a gamer | Non-gaming coworkers, family |

---

## Kill Thresholds

If after 10 testers these signals are not met, stop testing and reassess the concept:

- SIG-1 (voluntary replay): fewer than 3 out of 10 testers = FAIL
- SIG-2 (territory reaction): fewer than 4 out of 10 testers = FAIL
- Download intent median below 6 = FAIL

See `docs/risk-analysis.md` for full phase gate criteria.
