# Verification — <branch> · <REQ-ID>

## Requirement matrix

| Requirement / case | Test or manual check | Result |
|--------------------|----------------------|--------|

## Required verification

| Item (from the requirement) | How proven | Result |
|-----------------------------|------------|--------|

## Navigation matrix

| Screen | Entered from | On-screen back → | System back → | Same? | Proof |
|--------|--------------|------------------|---------------|-------|-------|

Root rule (tab → Home → exit): <proof>

## Shared components

| Role | Shared component | Screens using it | Measured (size / inset) | Hand-built copies | Result |
|------|------------------|------------------|-------------------------|-------------------|--------|

## State matrix

| Screen | State | Condition that produces it | Preview + baseline | Result |
|--------|-------|----------------------------|--------------------|--------|

| Screen | Transition (before → trigger → after) | Allowed while settling | Forbidden intermediate states | Test (records every state) | Result |
|--------|---------------------------------------|------------------------|-------------------------------|----------------------------|--------|

Exercised on the rendered screen (auditor pass): <sequence run, and what was seen>

## Commands

| Command | Outcome |
|---------|---------|

## UI audits

- `compose-product-auditor` (post-implementation): <verdict>
- Design conformance (canvas render-and-compare, screenshots vs approved images): <result>

## Rounds (5 ⇄ 6)

| Round | Findings returned | Fix commit | Re-verification | Count per failure (max 5) |
|-------|-------------------|------------|-----------------|---------------------------|

## Escalations

| Finding | Attempts and evidence | Fallback applied (Decision log #) | Decision needed from the requester |
|---------|-----------------------|-----------------------------------|------------------------------------|

## Deviations from the technical design

<List with reasons, or "none".>
