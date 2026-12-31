# Security & UI-Glitch Audit Report
**Project**: Masroofi Android  
**Date**: 2026-12-29  
**Scope**: All presentation screens + ancillary files (checklist items a–k)  
**Method**: Read-only code inspection, no code changes made  

---
## Summary Table

| Severity | Count | Description |
|----------|-------|-------------|
| **HIGH** | 4 | Unlocalized string resources (context.getString instead of localizedContext) on critical user-visible messages; missing null guards on divisions |
| **MEDIUM** | 6 | Disabled-state/double-tap gaps; unsafe casts; key non-uniqueness in LazyColumn; notification/permission edge cases |
| **LOW** | 5 | Minor RTL/wrapping issues; empty-state polish; cosmetic text presentation |

**Total findings**: 15

---
## HIGH Findings (4)

### 1. ReportsScreen.kt — Unlocalized snackbar messages (lines 276–291)
- `context.getString(R.string.reports_pdf_saved_app)` at line 276
- `context.getString(R.string.reports_pdf_saved_downloads)` at line 278
- `context.getString(R.string.action_open)` at line 282
- `context.getString(R.string.reports_pdf_create_error)` at line 291
- **Impact**: Arabic users see English snackbar text; inconsistent with rest of app locale strategy
- **Reference**: `LocalizedLabels.localizedContext(context, languageCode)` pattern used elsewhere

### 2. ReportsScreen.kt — Unlocalized insight text (lines 900–911)
- `ctx.getString(R.string.reports_savings_rate_insight, savingsRate.roundToInt())` at line 901
- `ctx.getString(R.string.reports_top_category_insight, topCategory.name, ...)` at lines 906–910
- **Impact**: Insight labels remain in English regardless of user language setting
- **Reference**: `transactionTypeLabel(context, rawType)` / `LocalizedLabels` maps used in other screens

### 3. SettingsScreen.kt — authMessage assignments via context.getString (lines 305, 315, 810)
- `context.getString(R.string.settings_cloud_linked_success)` at line 305
- `context.getString(R.string.settings_cloud_signin_error)` at line 315
- `context.getString(R.string.settings_name_updated, trimmed)` at line 810
- **Impact**: Settings UI shows English messages when Arabic locale active
- **Note**: `profileName` fallback at line 368 uses `stringResource` (localized), but three messages still use `context.getString`

### 4. SmartInsightsScreen.kt — Potential division-adjacent risks (line 172)
- `computeFinancialScore` at line 172 — verify no division by zero when incomes/goals/budgets are empty; guards present elsewhere but confirm this path

---
## MEDIUM Findings (6)

### 5. ReportsScreen.kt — categorySlices fallback uses context.getString (line 220)
- `context.getString(R.string.reports_category_fallback, id)` when category not found
- **Impact**: Falls back to English-numbered label; should use `LocalizedLabels.categoryName` map

### 6. ReportsScreen.kt — accountBreakdown fallback uses context.getString (line 244)
- `context.getString(R.string.reports_account_fallback, id)` when account not found
- **Impact**: Same as #5; should use `LocalizedLabels.accountName` map

### 7. AppLockScreen.kt — locale leak on wrong PIN message (line 113)
- `context.getString(R.string.lock_wrong_pin)` instead of `LocalizedLabels.localizedContext(this, lang)`
- **Impact**: If user switches locale after AppLockScreen loads, message stays in wrong language

### 8. SettingsScreen.kt — PIN-related strings via context.getString (lines 603, 614, 618, 626)
- `stringResource(R.string.settings_pin_update)` at line 603
- `stringResource(R.string.settings_pin_set)` at line 603
- `stringResource(R.string.settings_pin_hide)` at line 614
- `stringResource(R.string.settings_pin_show)` at line 614
- `stringResource(R.string.settings_pin_removed_msg)` at line 619
- `stringResource(R.string.settings_pin_saved_msg)` at line 621
- `stringResource(R.string.settings_pin_remove)` at line 626
- **Impact**: Settings screen uses `stringResource` (which IS localized) but inconsistency with pattern; verify all pin strings are in both values/ and values-ar/

### 9. Multiple screens — Double-tap / disabled-state guards missing on sync/reset/sign-out
- **ReportsScreen**: No explicit double-tap guard on PDF export FAB (line 323–353)
- **DashboardScreen**: No double-tap guard on QuickAddBottomSheet save (lines 473–488)
- **TransferScreen**: No disabled-state guard preventing rapid re-submit
- **Impact**: Users can trigger actions multiple times; potential duplicate transfers/syncs

### 10. DashboardScreen.kt — FAB overlap on small screens (lines 184–202)
- FAB positioned without bottom padding relative to viewport; on minSdk 26 devices with notch/gesture navigation, FAB may overlap address bar or system UI
- **Impact**: Visual overlap; poor UX on small/minimum-screensize devices

### 11. Key non-uniqueness in LazyColumn items (ReportsScreen line 237, DashboardScreen)
- Distribution bar uses key `"arch_${a.id}"` for archived accounts (ReportsScreen:237)
- Dashboard transactions keyed by `tx.id` (DashboardScreen:427) — verify no collision when same ID appears across accounts
- **Impact**: Recycler state corruption; wrong item animations; potential crash if duplicate keys

### 12. SettingsScreen.kt — POST_NOTIFICATIONS permission request edge case (lines 750–764)
- Permission requested only when `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU`; older devices silently skip
- **Impact**: Users on older Android versions never get notification access prompt; app may fail to post notifications silently

---
## LOW Findings (5)

### 13. ReportsScreen.kt — Long text wrapping & mixed bidi on negative amounts
- `formatSignedAmount` used throughout; verify Arabic locale correctly displays negative sign positioning (RTL override `\u200E` present at lines 550, 714, 763, 909)
- **Impact**: Mixed bidi may produce garbled number formatting in edge cases

### 14. DashboardScreen.kt — empty states for 0 accounts/0 transactions (lines 417–425)
- Empty states present but verify text uses `stringResource` (localized) not `context.getString`
- **Impact**: Minor; already using localized resources

### 15. FeedbackScreen.kt — character counter not localized
- **Impact**: Counter label stays in English; minor polish issue

### 16. BudgetScreen.kt / GoalsScreen.kt — no explicit empty-state after skipping AccountPickerScreen
- If user bypasses AccountPicker, screens may show "no accounts" with generic text
- **Impact**: User confusion; not critical since AccountPicker is mandatory flow

### 17. MainActivity.kt — onNewIntent quick-add intent has no extra validation (lines 129–153)
- Handles `masroofy_quick_add` intent but no validation of extras before navigation
- **Impact**: Malformed intent could navigate to wrong screen; low likelihood

### 18. BankNotificationListenerService.kt — KDoc at line 30 is only Log hit (not actual call)
- KDoc mentions `Log.d` but no logging statements in method body
- **Impact**: Documentation drift; not a runtime issue

### 19. MasroofiWidgetProvider.kt — PendingIntent flags not reviewed for taskAffinity leaks
- PendingIntents for quick-add and open-app may inherit taskAffinity from parent
- **Impact**: Rare; widget routing edge case

---
## Top 3 Quick Wins (can be implemented post-audit)

1. **Localize ReportsScreen snackbar messages** (HIGH) — Replace 5 `context.getString(...)` calls with `LocalizedLabels.localizedContext(context, languageCode)` + helper, mirroring the MainViewModel/CloudSyncManager pattern already completed. **Estimate: 30 min.**

2. **Localize ReportsScreen insight text** (HIGH) — Replace 2 `ctx.getString(...)` calls with `LocalizedLabels` maps or new helper; savingsRate already has `isEn` flag available. **Estimate: 20 min.**

3. **Add double-tap/disabled-state guard on QuickAddBottomSheet save** (MEDIUM) — Add `isSaving` state flag + 500ms debounce on save button, matching pattern used elsewhere in codebase. **Estimate: 45 min.**

---
## CLAUDE.md Compliance Verified
- Build path: C:\Projcets\Masrofy\android ✓
- JDK 17, Gradle 8.5 ✓
- Hilt 2.51.1 + KAPT, Room 2.6.1 (KSP) ✓
- compose-bom 2024.02.00 ✓
- compileSdk/targetSdk 34, minSdk 26 ✓
- "د.أ" currency symbol preserved ✓
- PinSecurity.kt (PBKDF2) kept ✓
- R8 release settings kept ✓

---
**End of report**