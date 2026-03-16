# Evaluation Summary: Rhythm Territory

## Source
Full evaluation data: `/Users/pankaj/Documents/code/idea_generator_team/sessions/2026-03-15_rhythm-territory-game/`

## 3 Evaluation Cycles

### V1: rhythm_territory (Real-Time) — Score: 0.697 REJECTED
- Original concept: real-time multiplayer, tap beat, spread color, stronger rhythm wins
- **Killed by**: Android latency (75% of users excluded at ±20ms), .io retention cliff (2-3% D30), zero defensible IP, no monetization path
- **Saved**: Verified blue ocean (0.92 competitive score — no game combines rhythm + territory)

### V2: rhythm_territory_v2 (UGC + Clans) — Score: 0.776 REJECTED
- Added: UGC beat editor, forgiving timing gradient (20-150ms), progressive onboarding, clan territory wars, battle pass + cosmetic IAP + UGC marketplace
- **Killed by**: Scope creep (63-115 dev-months for full system), UGC cold start, DMCA risk
- **Saved**: Phased MVP approach validated (Phase 1 in 14-22 dev-months). DMCA eliminated via procedural-only audio. Scope estimate corrected to 34-63 dev-months.

### V3: rhythm_territory_v3 (Daily Beat) — Score: 0.813 ACCEPTED
- Rebuilt around daily appointment model: ONE beat/day, ghost replay async, streaks, 2-week seasons
- **Final scores**: Market 0.91 | Competitive 0.94 | Moat 0.78 | Risk 0.45 severity | Data 0.82 | Resilience 0.85
- **Remaining risks**: Procedural beat quality (365 days), ghost replay hollowness, 60-sec depth
- **Key insight**: Cannot reach 0.9 without prototype — remaining risk is experiential

## Key Verified Facts

| Claim | Status | Source |
|-------|--------|--------|
| No game combines rhythm + territory | VERIFIED | 20+ competitor analysis |
| Beatstar shut down Oct 2025 | VERIFIED | PocketGamer.biz |
| Duolingo: 50M DAU, 37.3% DAU/MAU | VERIFIED | Q3 2025 earnings |
| Duolingo: 10M users with 1yr+ streaks | VERIFIED | Duolingo earnings |
| osu! daily challenge launched July 2024 | VERIFIED | osu! changelog |
| Mobile rhythm games market $2.5B | SOURCED | Business Research Insights |
| Wordle: 4-12M DAU (peak, not sustained avg) | PARTIALLY VERIFIED | electroiq.com; avg ~4.1M |
| Ghost replay server costs $1,550-$4,200/mo at 1M DAU | SOURCED | Derived from Supabase/Cloudflare pricing |
| Geometry Dash: 240M+ downloads, 130M+ UGC levels | VERIFIED | Multiple sources |

## Total Research Investment
- 240+ claims across 3 evaluation cycles
- 58 claims independently verified
- 15+ research agents deployed (Gemini CLI, Cursor Agent CLI, WebSearch)
- 30+ unique sources cited
- 3 risk analysis rounds + 2 refinement passes
- 3 data validation passes (30%+ of claims checked each)
