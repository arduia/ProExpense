# Pipeline stage table — paste into `status.md` above the default step rows

Audit setting: `<default | all | refinement,technical-design,final | none>` · Requirement: `<REQ-ID>`

Legend: ⬜ pending · 🔄 in progress · ⏸ awaiting approval · ✅ done · ⏭️ skipped (reason) ·
🔁 reopened · 🚧 escalated (item awaiting the requester's suggestion) · ❌ blocked

| Stage | Gated? | State | Evidence |
|-------|--------|-------|----------|
| S1 Requirement & design sample | yes/no | ⬜ | requirement path, canvas title (no link), approved option, approval reference |
| S2 Mockup refinement | no (approved at S3) | ⬜ | draft spec paths, `design/design-report.md`, deviation check result |
| S3 Technical solution & mockup review | yes/no | ⬜ | TD path, full/light, chosen option, approval reference |
| S4 Design detail | no (shown at the manual audit) | ⬜ | stress variants, annotations and open questions (counts), promoted images, deviation check result |
| S5 Implementation | no | ⬜ | commit SHAs |
| S6 Verification | no | ⬜ | `verification.md`, commands, rounds |
| S7 Working feature | yes/no (manual audit) | ⬜ | `origin/<branch>` @ SHA, `audit-final.md`, approval reference, cleanup commit |

The default workflow's step rows (1 … 8) stay below this table. A step attached to a skipped stage is
`⏭️ pipeline stage skipped`; the row is never deleted.
