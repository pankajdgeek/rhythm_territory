# Roadmap: Rhythm Territory (Daily Beat)

> Generated on: 2026-03-16
> Idea Clarity: SPECIFIC
> Source: Idea Generator session (3 cycles, 0.813 score, accepted)

---

## 1. Idea Summary

### Problem Statement
Mobile gamers ages 13-35 want a quick, competitive daily ritual — but existing options either burn them out (unlimited .io games with 2-3% D30), demand too much time (30-60 min Clash Royale sessions), or lack skill expression (Wordle is satisfying but passive). Beatstar (the biggest Western mobile rhythm game, $200M+ lifetime) shut down Oct 2025, leaving a vacuum. osu!'s daily challenge proves demand exists but is PC-only.

### Value Proposition
**One daily beat, 60 seconds, your rhythm conquers territory — miss a day and it retreats.**

### Target Users
| Persona | Description | Pain Point | Current Workaround |
|---------|-------------|------------|--------------------|
| Maya, 24 (Commute Competitor) | Junior PM, plays Wordle on the train, ex-Beatstar user | Every mobile game demands too much time or feels disposable | Wordle + NYT Games (no skill expression, no competition) |
| Diego, 17 (Rhythm Enthusiast) | 800hr osu! player, Samsung Galaxy A54, watches rhythm game YouTube | Mobile rhythm games are static — clear the library, then what? | osu! on PC (can't play during school breaks) |
| Rachel, 34 (Lapsed Gamer Mom) | Marketing director, two kids, played Guitar Hero in college | Zero time for gaming, needs truly 2-minute experiences | NYT Games nightly (misses rhythm gaming) |

### North Star Metric
**D30 Retention** — the percentage of players who return 30 days after install. Target: 10-15% (5x the .io game baseline of 2-3%).

---

## 2. Market Validation

### Competitive Landscape
| Competitor | What They Do | Pricing | Strengths | Weaknesses | Our Differentiation |
|------------|-------------|---------|-----------|------------|---------------------|
| Wordle/NYT Games | Daily word puzzles | Free / $6/mo bundle | Gold standard daily appointment; 12M peak DAU | Single-player, no skill progression, no competition | Ghost competition + territory stakes + streaks |
| osu! Daily Challenge | Daily rhythm challenge (PC) | Free | Proven daily+rhythm+streak model; 8-tier streaks | PC-only, hardcore identity | Mobile-first, casual-accessible, territory layer |
| Geometry Dash | Rhythm platformer with UGC | $1.99 | 240M+ downloads, 130M+ user levels, 14% D30 | Daily level is supplementary, no territory, no async | Daily is THE game, not a bonus mode |
| Duolingo | Daily language learning with streaks | Free / $13/mo | 50M DAU, 37.3% DAU/MAU, streak mastery | Education not gaming, no competition | Streak psychology applied to competitive gaming |
| Golf Clash | Async sports competition | F2P + IAP | $780M+ lifetime, validates ghost replay model | Sports genre, no daily scarcity, no territory | Ghost replay as PRIMARY mode, not fallback |
| Beatstar | ~~Mobile rhythm game~~ | **DEAD** (Oct 2025) | Had $200M+ lifetime | Shut down, team acquired by Duolingo | We fill the vacuum |

### Market Gaps
1. **No mobile rhythm game uses daily appointment as core mode** (osu! daily is PC-only)
2. **No game combines rhythm accuracy + territory persistence** (verified blue ocean, 0.94 score)
3. **No daily game has async ghost competition as primary mechanic**
4. **No streak system with visible competitive consequences** (territory loss)
5. **No 2-week season cadence** (26 fresh starts/year)

### Demand Signals
- Wordle: 4-12M DAU proves daily appointment model works
- Duolingo: 37.3% DAU/MAU driven by streak mechanics; 10M users with 1yr+ streaks
- Beatstar shutdown leaves zero well-funded Western mobile rhythm competitor
- osu! daily challenge (July 2024) validates daily+rhythm+streak on PC
- Reddit threads: rhythm game players actively seeking mobile alternatives

### Market Size
- **TAM**: $100-144B (global mobile gaming)
- **SAM**: $3-5B (rhythm games $2.5B + daily casual crossover)
- **SOM Year 1**: $12-47M at 500K-2M DAU, $0.07-$0.13 ARPDAU

### Positioning
**"The Wordle of rhythm games."** Position in daily casual category, not rhythm niche. The Wordle framing signals accessibility and daily habit, not hardcore rhythm mastery.

---

## 3. Technical Feasibility

### Recommended Tech Stack
| Layer | Choice | Rationale |
|-------|--------|-----------|
| UI Framework | Compose Multiplatform 1.7+ | Shared UI across Android + iOS (~85-90% shared code). Canvas composable for hex map, animations, pulse effects. Native feel on both platforms. |
| Shared Logic | Kotlin Multiplatform (KMP) | Game logic, beat parsing, ghost replay, territory engine, scoring, streak system — all shared Kotlin. |
| Audio (Android) | Oboe via JNI | Google's low-latency C++ audio lib (~10-20ms). Same lib Unity/FMOD use under the hood. |
| Audio (iOS) | AVAudioEngine via Kotlin/Native | CoreAudio interop (~5-10ms latency). Best possible iOS audio performance. |
| Networking | Ktor Client | Shared HTTP client for API calls, daily beat download, ghost upload/download. |
| Local DB | SQLDelight | Shared local cache for offline ghost data, streak state, beat cache. Generates Kotlin from SQL. |
| Serialization | kotlinx.serialization | Beat data (JSON), ghost replay data, API responses. |
| DI | Koin | Shared dependency injection across platforms. |
| Backend | Supabase (PostgreSQL) + Cloudflare Workers | Relational data model for ghosts/territory; edge compute for beat delivery; predictable pricing. |
| Storage | Cloudflare R2 | Zero egress fees; ghost replays 1-5KB each; ~$0.75/mo for 1M DAU storage. |
| CDN | Cloudflare (included) | Daily beat delivery to edge; pennies per million requests. |
| Push (Android) | Firebase Cloud Messaging | Free; daily "your beat is ready" reminders. |
| Push (iOS) | APNs via Kotlin/Native | Native push for iOS. |
| IAP (Android) | Google Play Billing via expect/actual | Native billing for streak shields + season pass subscription. |
| IAP (iOS) | StoreKit 2 via Kotlin/Native | Native subscription and IAP handling. |
| Audio Assets | Royalty-free sample packs ($50-300) | Splice/Loopmasters synth+drum kits; procedural engine arranges them. |

### Build vs Buy Decisions
| Component | Decision | Reasoning |
|-----------|----------|-----------|
| Procedural beat generator | BUILD (shared Kotlin) | No API produces playable beat maps. Rule-based engine in shared KMP module. Mubert/AIVA generate ambient music, not rhythm game content. |
| Rhythm audio engine | BUILD (expect/actual) | `expect class RhythmAudioEngine` with Android actual (Oboe JNI) and iOS actual (AVAudioEngine Kotlin/Native). ~2-3 weeks platform-specific work. |
| Ghost replay system | BUILD (shared Kotlin) | Trivial data recording (timestamp + accuracy array, 1-5KB). kotlinx.serialization for encoding. 1-2 weeks. |
| Territory engine | BUILD (shared Kotlin) | Custom game logic mapping accuracy to spatial territory. Pure Kotlin, fully shared. |
| Ghost matchmaking | BUILD (server-side) | SQL query on Supabase (skill-range filter + random select). Not traditional matchmaking. |
| Audio samples | BUY | $50-300 for royalty-free packs. Phase 2: custom sound design ($500-2K). |
| Per-device calibration | BUILD (expect/actual) | First-launch latency measurement. Android needs Oboe round-trip test. iOS trivial (~5ms consistent). |
| Backend (Supabase) | USE | Managed PostgreSQL, free tier covers MVP |
| Local persistence | USE (SQLDelight) | Shared schema, platform-native SQLite drivers |

### Feature Complexity Matrix
| Feature | Complexity | Dependencies | Code Sharing | Phase |
|---------|------------|--------------|-------------|-------|
| Core rhythm engine (tap + score) | Complex | Compose `pointerInput`, audio engine | Shared logic, expect/actual for audio | 0/1 |
| Per-device audio calibration | Complex | Oboe (Android), AVAudioEngine (iOS) | expect/actual | 1 |
| Procedural beat generator | Complex | Music theory rules, kotlinx.serialization | 100% shared Kotlin | 1 |
| Beat generator tuning ("feel good") | Very Complex | Generator + extensive playtesting | 100% shared | 1 |
| Ghost replay (record + play + store) | Simple | Rhythm engine, Ktor, R2 | 100% shared | 1 |
| Territory map (display + logic) | Medium | Compose Canvas, shared game logic | 100% shared (Canvas) | 1 |
| Streak counter + bonuses | Simple | SQLDelight local DB | 100% shared | 1 |
| Two-week seasons | Medium | Territory map, server-side cron | 100% shared | 1 |
| Progressive onboarding | Medium | Compose UI, rhythm engine | 100% shared | 1 |
| Score sharing (emoji grid) | Simple | String generation, platform share intent | Shared logic, expect/actual for share | 1 |
| Streak shield IAP | Medium | Google Billing / StoreKit 2 | expect/actual for IAP | 1/2 |
| Season pass subscription | Medium | Google Billing / StoreKit 2 | expect/actual for subscriptions | 2 |
| Cosmetic IAP (territory skins) | Medium | Compose Canvas rendering | 100% shared | 2 |
| Rewarded video ads | Simple | AdMob SDK | expect/actual | 2 |
| UGC beat editor | Very Complex | Beat format, Compose editor UI, Ktor upload | ~90% shared | 3 |
| Clan system | Complex | Social graph, Ktor, Compose UI | ~95% shared | 3 |

### Small Team Feasibility
**YES** — 4 people can build Phase 1 in 5-6 months. Recommended team:

| Role | Responsibilities | Platform-Specific Work |
|------|-----------------|----------------------|
| Lead KMP Developer | Shared game logic, rhythm engine, territory, ghost replay | Oboe JNI integration (Android audio) |
| Compose UI + Backend Dev | Compose Canvas (hex map, animations, pulses), Supabase/Cloudflare setup, Ktor networking | StoreKit 2 interop (iOS IAP) |
| Audio/Game Designer | Procedural beat generator (shared Kotlin), music theory rules, difficulty tuning, sound selection | AVAudioEngine interop (iOS audio) |
| Part-time UI/UX Designer | Color palette, pulse aesthetics, onboarding flow, app store assets | — |

**expect/actual budget**: ~15% of codebase is platform-specific (audio engine, IAP, push, share intent). The remaining ~85% is shared Kotlin + Compose.

Bootstrap with co-founders: under $10K in hard costs. Server at 1M DAU: ~$660/month (<0.1% of projected revenue). No Unity runtime fee. App size: ~15-25 MB (vs ~50-80 MB with Unity).

---

## 4. Risk Assessment

### Top Risks
| # | Risk | Severity | Likelihood | Mitigation |
|---|------|----------|------------|------------|
| 1 | Core "feel" is wrong — rhythm-to-territory doesn't feel satisfying | Critical | Medium | **2-week prototype sprint BEFORE full build.** 20 playtesters. >60% "play again" rate required. |
| 2 | Procedural beat quality degrades over 90+ days | High | Medium-High | 90-day pre-generated buffer. Human QA gate (15 min/day). Generate 5 candidates daily, select best. Player sentiment tracking. |
| 3 | Ghost replay cold start — Day 1 empty map | High | High | Pre-seed 500+ developer ghosts. Time-zone-aware matching. First-play shows map mid-battle, not empty. |
| 4 | Two-week season ops burden crushes small team | Medium-High | Medium | Fully automated resets (zero human intervention). No themed content in Phase 1. Extend to 4 weeks if ops > 20% of capacity. |
| 5 | Clone launches with licensed music + better marketing | High | Medium | Streaks create switching costs before clones ship (120+ day streaks by month 4-6). Accelerate UGC to create unclonable content library. |

### Key Assumptions (Unvalidated)
| Assumption | Risk Level | Validation Experiment | Cost to Validate |
|------------|------------|----------------------|-----------------|
| Rhythm-to-territory feels satisfying | High | 2-week prototype, 20 playtesters | 2 weeks, $0 |
| One daily beat creates appointment behavior | High | 14-day beta with 50 testers, measure organic return | 2 weeks, $0 |
| Ghost replays feel competitive, not hollow | High | A/B test: ghosts+territory vs leaderboard-only | 3 weeks, $0 |
| Procedural beats sustain quality for 30+ days | Medium | Generate 30 beats, blind test with 20 rhythm players | 1 week, $200 |
| Streaks create switching costs by Day 7 | Medium | Track soft launch cohort streak-to-retention correlation | Measured post-launch |
| $5-7/month subscription is viable | Medium | A/B test price points at soft launch | 1 month post-launch |

### Pre-Mortem
> It's 1 year later and this failed. Here's what went wrong:

1. **"The Feel Was Never There"** — Rhythm-to-territory felt abstract, not visceral. D7 never cleared 10%. The satisfaction gap between accuracy % and colored tiles was too wide.
2. **"The Streak Trap"** — Reddit backlash: "This game holds my territory hostage." Territory-linked streaks created social shame + loss aversion. Removing penalties broke competitive dynamics.
3. **"The Content Desert"** — Procedural beats became predictable by Day 90. Players could guess the general shape before playing. UGC editor (Phase 2) was delayed by beat pipeline firefighting.
4. **"The Clone That Ate Us"** — Voodoo launched "Beat Wars" with licensed pop music and a TikTok blitz. Better music > better mechanics for casual acquisition.
5. **"Death by a Thousand Cuts"** — 26 season resets/year + daily beat QA consumed 70% of team capacity. Phase 2 slipped 8 months. Product entered zombie mode at 25K MAU.

### Kill Criteria
- **Hard kill**: <50% of prototype playtesters want to play again → shelve before building
- **Hard kill**: D7 < 8% after 5,000+ installs and iteration → core loop doesn't work
- **Soft kill**: D30 < 4% after 10,000+ installs → pivot retention mechanic
- **Soft kill**: Premium conversion < 1% after 3 months → switch to pure ad model
- **Zombie alert**: MAU flat for 3 consecutive months after Month 4 → inject growth or wind down

---

## 5. The Roadmap

### Phase 0: Validate Before Building (Week 1-2)
**Goal**: Prove the core mechanic feels good before investing 4-6 months.

| Validation | Method | Success Criteria | Status |
|------------|--------|-----------------|--------|
| Core feel | 2-week prototype: tap beat → territory changes on grid | >60% of 20 playtesters say "I want to play again" | Pending |
| Ghost competition | Add ghost replay to prototype, test with 10 players | Players report competition feeling "real" not "hollow" | Pending |
| Beat quality | Generate 10 beats with rule-based engine, blind test | Mean rating > 3.5/5, no beat below 2.5 | Pending |
| Territory visualization | Test 3 territory rendering styles (hex, voronoi, grid) | Playtesters can immediately read "I'm winning/losing" | Pending |

### Phase 1: MVP (Month 1-6)
**Goal**: Validate that the daily beat + territory + streak loop retains users. Ship to soft launch.

| Feature | Description | Complexity | Notes |
|---------|-------------|------------|-------|
| Core rhythm engine | Compose `pointerInput` + expect/actual audio engine (Oboe/AVAudioEngine). 4-tier scoring: Perfect/Great/Good/OK at 20/50/100/150ms | Complex | ~85% shared logic, audio is platform-specific |
| Per-device audio calibration | expect/actual: Android Oboe round-trip latency test, iOS trivial (~5ms) | Complex | Platform-specific, runs on first launch |
| Procedural beat generator | 100% shared Kotlin. Rule-based: 4/4 time, 90-140 BPM, 4-phase structure, daily seed. kotlinx.serialization for beat data. | Complex | 90-day buffer pre-launch |
| Daily beat delivery | Ktor Client downloads from Cloudflare CDN. Same beat for all players. | Simple | 100% shared |
| Ghost replay system | Shared data class + kotlinx.serialization (~1-5KB). Ktor upload/download. | Simple | 100% shared. 500+ seeded dev ghosts. |
| Territory map | Compose Canvas — hex grid, color fills, pulse animations, expansion/retreat | Medium | 100% shared. Color + pulse only. |
| Streak counter | SQLDelight local DB + Supabase sync. Territory defense bonus. | Simple | 100% shared. The retention hook. |
| Two-week seasons | Shared logic + server-side cron. Map reset, stat preservation. | Medium | 100% shared. Fully automated from Day 1. |
| Progressive onboarding | Compose UI. Learn-by-doing over first 3 days, gentle beats, low-competition zones. | Medium | 100% shared. No text tutorial. |
| Emoji-grid sharing | Shared string generation + expect/actual platform share intent | Simple | Viral loop |
| Basic leaderboard | Ktor + Compose LazyColumn. 30-day rolling accuracy rank. | Simple | 100% shared. Regional + global. |
| Streak shield (1 free + IAP) | expect/actual: Google Play Billing (Android) / StoreKit 2 (iOS) | Medium | IAP is platform-specific |

**Team**: 4 people (KMP/game logic dev, Compose UI + backend dev, audio/game designer, part-time UI designer)
**Stack**: Compose Multiplatform + KMP (~85% shared Kotlin, ~15% expect/actual)
**Budget**: $30-80K (bootstrap) or $155-290K (hired team)
**App size**: ~15-25 MB (vs ~50-80 MB with Unity). No engine runtime fees.
**Soft launch**: AU/CA/NZ, 1,000-10,000 users

**Success Criteria**:
| Metric | Kill | Continue | Expand |
|--------|------|----------|--------|
| D1 | <25% | 30-40% | >40% |
| D7 | <8% | 12-18% | >18% |
| D30 | <3% | 5-10% | >10% |
| DAU/MAU | <15% | 20-30% | >30% |

### Phase 2: Monetize + Deepen (Month 7-12)
**Goal**: Prove revenue model. Reach $0.07-$0.13 ARPDAU.

| Feature | Description | Complexity | Notes |
|---------|-------------|------------|-------|
| Season pass subscription | $4.99-$6.99/month, includes all season passes + streak shields + cosmetic bonuses | Medium | Duolingo/NYT pricing model |
| Cosmetic IAP | Territory skins, pulse effects, expansion animations. $0.99-$4.99 | Medium | Procedural/generative cosmetics |
| Rewarded video ads | Watch ad for extra practice attempt before locking in score | Simple | Does NOT gate the daily beat |
| Rhythm Wrapped | Weekly/monthly shareable stats summary (Spotify Wrapped model) | Medium | Social virality amplifier |
| Variable daily difficulty | Mon=easy, Fri=hard, weekend=rest. Variable reward schedule | Simple | Increases anticipation |
| Anti-cheat | Server-side replay verification | Complex | Score validation |

**Success Criteria**: ARPDAU $0.07-$0.13 | Monthly revenue covers team costs | D30 > 8%

### Phase 3: Community + UGC (Month 13-18)
**Goal**: Build the unclonable moat. UGC content library + community lock-in.

| Feature | Description | Complexity | Notes |
|---------|-------------|------------|-------|
| UGC beat editor | Community-created beats (Geometry Dash model). Pattern editor on procedural audio. | Very Complex | The moat multiplier |
| Beat marketplace | Creator revenue share (70/30). Premium beat packs. | Very Complex | Creator economy flywheel |
| Clan territories | Groups form clans, connected territory zones, clan vs clan wars | Complex | Social retention layer |
| Ghost gauntlet mode | Sequence of 5 community-selected ghost replays, endurance challenge | Medium | Deepens daily engagement |

**Success Criteria**: >1,000 published UGC beats | >5% of MAU creating beats | MAU > 200K

### Phase 4: Platform (Month 19-30)
**Goal**: Expand into platform territory. Multiple daily modes, esports, cross-platform.

| Feature | Description | Complexity | Notes |
|---------|-------------|------------|-------|
| Live tournament events | Weekly scheduled tournaments, all players on same special beat | Complex | Prize: exclusive skins + leaderboard |
| Collaborative beats | Two players, same beat, combined accuracy → territory | Medium | Cooperative mode |
| Apple Watch companion | Streak notifications, territory glance, haptic beat preview | Medium | Drives daily return via wrist |
| Cross-platform web/tablet | Browser play (Wordle-style), tablet for larger territory view | Medium | SAM expansion |

---

## 6. Go-To-Market Signals

### Distribution Channels
1. **TikTok + YouTube Shorts** (PRIMARY) — 60-90 sec gameplay is inherently short-form-native. 7-14 clips/week.
2. **Twitter/X** — Built-in emoji-grid sharing creates free viral loop. "Did you beat today's beat?"
3. **Reddit** — r/rhythmgames (200K+), r/osu (600K+), r/AndroidGaming, r/iosgaming for core audience
4. **Discord** — Owned community for beta testing, daily beat discussion
5. **App Store Optimization** — Target "daily game," "rhythm game," "wordle alternative" keywords

### Pricing Strategy
- **Core game**: Free forever (daily beat + ghost competition + territory)
- **Streak shields**: $0.99-$1.99 (introduce Week 2 after users build streaks)
- **Season pass**: $2.99-$4.99 per 2-week season (introduce Season 2)
- **Subscription**: $4.99-$6.99/month (introduce Month 4, converts 26 purchase decisions to 1)
- **Cosmetics**: $0.99-$4.99 (territory skins, beat effects)
- **Ads**: Rewarded video for extra practice attempt (never gates the daily beat)

### Launch Strategy
1. **Pre-launch** (8 weeks before): Discord waitlist (500 signups), Reddit devlogs, TikTok dev clips
2. **Soft launch** AU/CA/NZ: 1,000 users via Discord beta + Reddit + $500-1K TikTok boost
3. **Global launch**: TikTok micro-influencer campaign ($5-10K, 50-100 creators), Reddit launch posts, Product Hunt, Apple editorial pitch
4. **Viral loop**: Emoji-grid sharing → curiosity install → play today's beat → build streak → share → repeat
5. **Total launch budget**: $5,000-$15,000

---

## 7. Decision Summary

### Should You Build This?
**Yes — but prototype first.** The market opportunity is verified (blue ocean, $3-5B SAM, Beatstar vacuum). The technical approach is sound (async architecture is dramatically simpler and cheaper than real-time). The economics work (server costs < 0.1% of revenue at scale). The team size and budget are realistic.

The one thing that desk research cannot prove — and the reason this scored 0.813 instead of 0.9+ — is whether tapping a procedural beat and watching territory change *feels* satisfying. That's a 2-week, $0 prototype question, not a 6-month, $80K question.

### Biggest Open Question
**Does rhythm-accuracy-as-territory-weapon create a "play again" impulse?** This is the load-bearing assumption of the entire roadmap. If the answer is yes, everything else (streaks, seasons, UGC, monetization) amplifies a working core. If no, nothing saves it.

### Recommended Next Step
**Build a 2-week prototype. Put it in front of 20 people. Ask: "Do you want to play again?"**

If >60% say yes → commit to Phase 1.
If <50% say yes → redesign the feedback loop and test again (max 2 more iterations).
If 3 prototypes fail → shelve the concept.

Total cost to validate: 2-4 weeks and $0. Total cost avoided if killed early: 4-6 months and $30-80K.

---

*Generated by Roadmap Planning Agent Team — synthesized from Idea Explorer, Market Researcher, Feasibility Analyst, and Critical Analyst findings. Backed by 3 evaluation cycles (240+ claims, 58 verified) from the Idea Generator session.*
