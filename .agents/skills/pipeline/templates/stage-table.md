# Pipeline stage table — paste into `status.md` above the default step rows

Audit setting: `<default | all | refinement,technical-design,final | none>` · Requirement: `<REQ-ID>`

Legend: ⬜ pending · 🔄 in progress · ⏸ awaiting approval · ✅ done · ⏭️ skipped (reason) ·
🔁 reopened · 🚧 escalated (item awaiting the requester's suggestion) · ❌ blocked

| Stage | Gated? | State | Evidence |
|-------|--------|-------|----------|
| S1 Requirement & design sample | yes/no | ⬜ | requirement path, canvas title (no link), approved option, approval reference |
| S2 Design refinement | no (reported at S3) | ⬜ | spec paths, `design/design-report.md`, deviation check result |
| S3 Technical solution review | yes/no | ⬜ | TD path, full/light, chosen option, approval reference |
| S4 Implementation | no | ⬜ | commit SHAs |
| S5 Verification | no | ⬜ | `verification.md`, commands, rounds |
| S6 Working feature | yes/no (manual audit) | ⬜ | `origin/<branch>` @ SHA, `audit-final.md`, approval reference, cleanup commit |

The default workflow's step rows (1 … 8) stay below this table. A step attached to a skipped stage is
`⏭️ pipeline stage skipped`; the row is never deleted.
