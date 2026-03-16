# Game Design Document: Rhythm Territory

## Core Loop

```
Open app → Play daily beat (60-90 sec) → See territory change → Check map → Share result → Close
                                                                                    ↓
                                                                         Come back tomorrow
                                                                         (streak + territory at stake)
```

## One Mechanic

Tap to a generated beat. Stay on beat — your color spreads. Miss — it retreats. Where colors meet — stronger rhythm wins.

## The Daily Beat

- ONE procedural beat per day, same for all players worldwide
- 60-90 seconds long
- Generated from a daily seed (date-based RNG) ensuring deterministic output
- 4-phase structure that evolves like a DJ set:

| Phase | Time | BPM Feel | Character |
|-------|------|----------|-----------|
| **Slow Open** | 0-15s | Sparse, steady | Simple kick + hi-hat. Easy entry. Builds confidence. |
| **Lock In** | 15-30s | Syncopated, layered | Melody enters. Off-beat taps. Pattern complexity rises. |
| **Drop** | 30-45s | Dense, rapid-fire | The hard section. Fast taps, tight patterns. Separates accuracy. |
| **Hold** | 45-60s | Sustained, deliberate | Cooldown. Slow taps reinforce territory defense. Consistency rewarded. |

## Scoring

### Tap Accuracy Tiers

| Tier | Window | Points | Territory Effect |
|------|--------|--------|-----------------|
| **Perfect** | ±20ms | 100 | Expand 1 hex + combo bonus |
| **Great** | ±50ms | 75 | Expand 1 hex |
| **Good** | ±100ms | 50 | Hold (no change) |
| **OK** | ±150ms | 25 | Hold (no change) |
| **Miss** | >150ms | 0 | Retreat 1 hex |

### Combo System
- Consecutive Perfect/Great taps build a combo counter
- Combo multiplier amplifies territory expansion (e.g., combo 10 = expand 2 hexes per tap)
- Any Miss breaks the combo

### Final Score
- **Accuracy %** = (weighted points earned / max possible points) × 100
- This is the number that matters — for territory, for leaderboards, for the 30-day rank

## Territory Map

### Structure
- Persistent shared hex grid (~50-100 regions)
- Each hex is owned by one player (or unowned)
- Visual: solid color fill with pulse animation. Brighter = higher defense.

### How Territory Changes
After each daily play:
1. Player's accuracy score is compared to ghost opponents in adjacent hexes
2. If player score > ghost score: player takes the hex (color flips)
3. If player score < ghost score: hex stays with current owner
4. If player misses a day: border hexes lose 1 defense level per missed day. After 3 missed days, border hexes become unowned.

### Streak Defense Bonus
- Each consecutive day played adds +2% defense strength to all owned hexes (capped at +40% at 20-day streak)
- Long streaks make territory harder to take — rewarding consistency over single-session skill

### Collision Resolution
When two players' territories are adjacent and both played today:
- Compare accuracy scores for today's beat
- Higher accuracy wins contested hexes
- Equal accuracy: defender holds (streak bonus is tiebreaker)

## Ghost Replay System

### What is a Ghost?
Every player's daily run is recorded as a ghost — a compact data structure:

```json
{
  "player_id": "abc123",
  "beat_id": "2026-03-16",
  "score": 89.2,
  "accuracy_data": [
    {"time_ms": 450, "tap_ms": 448, "tier": "perfect"},
    {"time_ms": 900, "tap_ms": 912, "tier": "great"},
    {"time_ms": 1350, "tap_ms": 1500, "tier": "miss"}
  ],
  "combo_max": 14,
  "timestamp": "2026-03-16T08:32:00Z"
}
```

Size: ~1-5 KB per ghost.

### Ghost Matchmaking
- Not real-time matchmaking — SQL query on ghost table
- Select 3-5 ghosts near player's skill level for today's beat
- Algorithm: `WHERE score BETWEEN (player_avg - range) AND (player_avg + range)`
- Slightly-better-than-you ghosts create aspiration, not frustration

### Ghost Display
- During play: ghost's tap indicators appear subtly on screen (transparent colored circles)
- After play: territory map shows where ghost's accuracy beat or lost to yours
- Ghost is visual presence, not interactive — you can't interfere with their replay

## Streak System

### Counter
- Increments each day the player completes the daily beat
- Resets to 0 if a day is missed (unless streak shield is active)

### Streak Shield
- Protects territory for one missed day
- 1 free shield per season
- Additional shields: $0.99-$1.99 IAP or earned via rewarded video
- Cap: 3 shields per season (prevents hoarding)

### Streak Milestones
| Streak | Reward |
|--------|--------|
| 7 days | Bronze border on territory |
| 14 days | Silver border |
| 30 days | Gold border |
| 60 days | Pulsing glow effect |
| 100 days | Unique territory animation |

## Two-Week Seasons

### Cadence
- Every 14 days: map resets to unowned
- Season leaderboard archived
- Lifetime accuracy stats persist across seasons

### Season Flow
- **Day 1-3**: Land grab. Everyone expands into unclaimed territory. Easy to grow.
- **Day 4-10**: Contest. Territories collide. Daily beat accuracy determines who holds.
- **Day 11-14**: Defense. Streak holders fortify. Late pushes for leaderboard position.
- **Reset**: Map clears. Fresh start. Streak continues across seasons.

### Why 2 Weeks
- Short enough that new/returning players are never "too far behind"
- Frequent enough to create urgency ("season ends in 3 days")
- 26 seasons per year = 26 fresh starts

## Sharing

### Emoji Grid
After each play, generate a shareable result:

```
🟩🟩🟩🟩⬜
🟩🟩🟨🟩🟩
🟩🟨🟩🟩⬜
🟩🟩🟩🟨🟩
🎵 Day 23 | 89.2% | +4 territory
```

- 🟩 = Perfect/Great
- 🟨 = Good/OK
- ⬜ = Miss
- One-tap copy to clipboard
- Designed for Twitter/X, iMessage, WhatsApp, Discord

## Progressive Onboarding (No Tutorial)

### Day 1: Just Tap
- Simple beat (80 BPM, kick only)
- Large timing windows (all tiers widened 50%)
- Place player in low-competition map zone
- Show territory expanding with each tap — immediate visual feedback

### Day 2: Feel the Combo
- Slightly complex beat (add hi-hat)
- Normal timing windows
- Combo counter appears — show multiplied territory expansion
- First ghost opponent (easy, 70% accuracy)

### Day 3: The Stakes
- Full 4-phase beat
- Normal everything
- Place near active territory border — first real collision
- Streak counter appears: "Day 3"

### Day 4+: Full Game
- All mechanics active
- Normal difficulty and competition

## Audio Design

### Procedural Generation
- Rule-based engine (NOT AI music generation)
- Templates: verse, chorus, bridge, drop
- Constraints: 4/4 time, 90-140 BPM, pentatonic/major scale
- Daily seed ensures all players get the same beat
- Human-crafted synth presets and drum kits layered over procedural patterns

### Sound Palette (Phase 1)
- 3-5 royalty-free sample packs ($50-300)
- Drum kit (kick, snare, hi-hat, crash)
- Synth leads (saw, square, pad)
- Bass (sub, pluck)
- Ambient textures (reverb tails, risers)

### Earworm Design
- Short loops (4-8 bar phrases) with repetition
- Hooks in the Lock In phase that stick in your head
- Variable: some days electronic, some days lo-fi, some days intense

## Visual Design

### Principles
- **Zero art assets**: Everything is procedural color + geometric shapes + animation
- **No text on gameplay screen**: Score, combo, and territory are all visual
- **Color is identity**: Each player is a unique hue. Territory is literally your color spreading.
- **Pulse is rhythm**: Screen elements pulse with the beat. Miss = pulse dampens. Hit = pulse amplifies.

### Color System
- Player assigned a unique hue on registration
- Territory: solid fill with brightness indicating defense strength
- Contested hexes: blend/shimmer between two colors
- Unowned hexes: dark gray with subtle pulse

### Animations
- **Tap hit**: Ripple effect from tap point, hex fills with color
- **Combo**: Hexes glow brighter, pulse faster
- **Territory gain**: Color wash floods into new hex
- **Territory loss**: Color fades, hex grays out
- **Miss**: Brief screen dim, border hex flickers
- **Season reset**: All hexes gray out in a wave, then map goes blank
