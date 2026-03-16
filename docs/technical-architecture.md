# Feasibility Update: Compose Multiplatform Stack

**Date**: 2026-03-16
**Replaces**: Unity tech stack recommendation in feasibility.md

---

## Updated Tech Stack: Compose Multiplatform + KMP

The original feasibility analysis recommended Unity + FMOD. After review, **Compose Multiplatform (CMP)** is the recommended stack for Rhythm Territory v3. Unity is overkill for a 2D hex grid + color pulse game with no sprites, no physics, and no complex rendering.

### Why CMP Over Unity

| Factor | CMP | Unity |
|--------|-----|-------|
| Code sharing | ~85-90% shared Kotlin | C# only, no web reuse |
| App size | ~15-25 MB | ~50-80 MB (engine runtime) |
| License fees | Free, open source | Runtime fee after $200K revenue |
| Audio latency | Oboe (Android) + AVAudioEngine (iOS) — same underlying libs | FMOD wraps same libs |
| 2D rendering | Compose Canvas — hex grids, color fills, pulses | Full 2D engine (overkill) |
| IAP | Native Google Billing / StoreKit 2 (full control) | Unity IAP wrapper (known reliability issues) |
| Web future | Kotlin/Wasm (maturing) | WebGL (heavy, poor mobile web) |
| Ecosystem fit | Kotlin devs productive immediately | Requires Unity/C# experience |

### Full Stack

| Layer | Choice |
|-------|--------|
| UI Framework | Compose Multiplatform 1.7+ |
| Shared Logic | Kotlin Multiplatform (KMP) |
| Audio (Android) | Oboe via JNI (~10-20ms latency) |
| Audio (iOS) | AVAudioEngine via Kotlin/Native (~5-10ms) |
| Networking | Ktor Client (shared) |
| Local DB | SQLDelight (shared schema, native SQLite) |
| Serialization | kotlinx.serialization |
| DI | Koin |
| Backend | Supabase (PostgreSQL) + Cloudflare Workers |
| Object Storage | Cloudflare R2 (zero egress) |
| Push (Android) | Firebase Cloud Messaging |
| Push (iOS) | APNs via Kotlin/Native |
| IAP (Android) | Google Play Billing via expect/actual |
| IAP (iOS) | StoreKit 2 via Kotlin/Native |
| Audio Assets | Royalty-free sample packs ($50-300) |

### expect/actual Boundaries (~15% of codebase)

```kotlin
// Audio
expect class RhythmAudioEngine {
    fun loadBeat(beatData: BeatMap)
    fun play()
    fun getCurrentPositionMs(): Long
    fun calibrate(onComplete: (offsetMs: Long) -> Unit)
}

// Billing
expect class BillingEngine {
    suspend fun purchaseStreakShield(): PurchaseResult
    suspend fun subscribeSeasonPass(tier: SubscriptionTier): PurchaseResult
}

// Platform Share
expect fun shareBeatResult(text: String)

// Push Notifications
expect fun registerForPush(onToken: (String) -> Unit)

// Haptic Feedback
expect fun triggerHaptic(type: HapticType)
```

Everything else — game logic, beat generator, territory engine, ghost replay, scoring, streak system, UI rendering, networking — is 100% shared Kotlin.

### Build vs Buy (Updated)

| Component | Decision | Implementation |
|-----------|----------|---------------|
| Procedural beat generator | BUILD | 100% shared Kotlin. Music theory rules + kotlinx.serialization. |
| Rhythm audio engine | BUILD (expect/actual) | Android: Oboe JNI. iOS: AVAudioEngine cinterop. 2-3 weeks. |
| Per-device calibration | BUILD (expect/actual) | Oboe round-trip test (Android). Trivial on iOS. |
| Ghost replay | BUILD (shared) | Data class + serialization. 1-2 weeks. |
| Territory engine | BUILD (shared) | Pure Kotlin game logic. |
| IAP | BUILD (expect/actual) | Native billing APIs. No Unity wrapper. |
| Backend | USE (Supabase) | Managed PostgreSQL + Cloudflare Workers. |
| Local cache | USE (SQLDelight) | Shared SQL schema, native drivers. |

### Team (Updated for CMP)

| Role | Responsibilities | Platform Work |
|------|-----------------|---------------|
| Lead KMP Developer | Shared game logic, rhythm engine, territory, ghost replay, beat generator | Oboe JNI (Android audio) |
| Compose UI + Backend Dev | Canvas rendering (hex map, pulses), Supabase setup, Ktor APIs, Cloudflare Workers | StoreKit 2 (iOS IAP) |
| Audio/Game Designer | Beat generation rules, difficulty tuning, sound selection, onboarding flow | AVAudioEngine (iOS audio) |
| Part-time UI/UX Designer | Color palette, animations, app store assets | — |

### Cost (Unchanged)

CMP doesn't change development costs — same team size, same timeline. But eliminates:
- Unity runtime fee (saves money at scale)
- FMOD license (saves $500+/year after $200K revenue)
- App size overhead (15-25 MB vs 50-80 MB = better install conversion)

Phase 1 MVP: $30-80K (bootstrap) or $155-290K (hired team).
Server costs at 1M DAU: ~$660/month.

---

*This update replaces the Unity recommendation. All other feasibility findings (complexity matrix, risk assessment, timeline, cost estimates) remain valid — the game logic and infrastructure are framework-agnostic.*
