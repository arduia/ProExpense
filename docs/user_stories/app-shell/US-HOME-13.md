# User Story

> **ID:** US-HOME-13 · **Service:** `app` (Home), `feature:reports` · **Screen:** 03 Home, 12 Reports
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** any user

## Title

> See how my week is going

## User Story

**As a** person who records expenses
**I want to** see the week's daily average, how it compares and what it went on
**So that** I know at a glance how my week is, and can look into any day or category

## Description

### Background

Defined by `docs/product_requirements/app-shell/REQ-HOME-5.md`, which has the full rules and cases.

### Scope

**In Scope** — the Home week card; the same bars in the Week view of Reports.

**Out of Scope** — income, budgets, forecasts, the Journal week strip.

## Acceptance Criteria

### Scenario 1 — At a glance (C1, C2)

**Given** $177.50 spent last week and $159.30 the week before
**When** I look at last week
**Then** I see $25.35 a day, $177.50 spent and $18.20 more than the week before; for the current week the same days are compared

### Scenario 2 — Reading a day (C5, C7, C8)

**Given** a week with spending
**When** I slide across the bars, rest on one, or scroll the page from them
**Then** sliding shows each day, resting on a bar only shows that day, and scrolling selects nothing

### Scenario 3 — One category (C9 to C11)

**Given** a week with several categories
**When** I tap one
**Then** the bars show only its amounts, with its share, its average and its biggest expense, until I tap it again

A week with only one category shows no category strip.

### Scenario 4 — Another week (C18, C11)

**Given** entries over several weeks
**When** I tap the week's name and choose one
**Then** that week shows with the same weekday, and a category it does not have is no longer chosen

### Scenario 5 — Reports (C21, C22)

**Given** the Week view in Reports
**When** I slide on the bars or swipe below them
**Then** sliding reads days, a swipe outside the bars changes the week, and the total matches Home

## Functional Requirements

* [x] REQ-HOME-5 R1 to R23.

## Priority

🟡 Should
