# User Story

> **ID:** US-ACC-4 · **Service:** `core:data`, `core:storage`, `feature:sync`, `app` · **Screen:** 40 Your account · 43 What friends see (the same page, by the eye)
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** 🎉 James (Event Organizer)
> **Requirement:** [REQ-PRD-5](../../product_requirements/product/REQ-PRD-5.md)

## Title

> Decide what friends see

---

## User Story

**As** 🎉 James (Event Organizer)
**I want to** see my profile as my friends do
**So that** I know what I share before I share it

---

## Background

Name, picture and account type are visible. Everything else is a choice.

---

## Acceptance Criteria

### Scenario 1 — Nothing chosen

**Given** I never chose anything, **When** a friend scans my code, **Then** they see name, avatar and type, and no email, number, balance or currency (C39)

Tests: `SqlDelightAccountRepositoryTest.aPhotoAndAnEmailAreHiddenUntilTheUserShowsThem`, `ContactCardTest.aCardWithOnlyANameIsFine`

### Scenario 2 — See it as they do

**Given** Your account is open, **When** I tap the eye, **Then** the same page shows only what friends get, without my photo if I have one; tapping the eye again or going back shows my own view (C48)

Tests: `MoreFlowBackTest.theFriendsView_isTheSamePage_andBackLeavesItFirst`, `VisibleFlowTest.theEye_switchesTheViewOfTheSamePage`, `VisibleScreenshotTest.photo_not_shown`

### Scenario 3 — Show my email

**Given** I am signed in, **When** I turn Email on, **Then** friends who scan me from now on see it

Tests: `VisibleFlowTest.theEmail_isHiddenUntilShown`, `VisibleScreenshotTest.email_shown`

### Scenario 4 — Account name

**Given** Account details are open, **When** I type any name, or empty it again, **Then** it is saved, friends see nothing of it; emoji and more than 30 characters cannot be typed (C21)

Tests: `AccountNameRulesTest.anyNameIsFine`, `AccountNameRulesTest.emojiAreNot`, `AccountNameRulesTest.thirtyCharactersAtMost`, `SqlDelightAccountRepositoryTest.theAccountNameIsOptional`

---

## Functional Requirements

* [x] R17 name, avatar and type, shown by the eye on Your account
* [x] R18 check code and optional account name only in Account details
* [x] R20 email hidden at first
