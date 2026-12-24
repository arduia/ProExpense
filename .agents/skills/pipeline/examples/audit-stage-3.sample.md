# Profile in sync — technical solution

> **Sample document** — shows the external interaction diagram that opens the filled-in
> `audit-stage-3.md`, plus the description it leads into; the remaining sections follow the template.
> The feature, tables, keys and fields are illustrative, not a description of the app.

## 1. External interactions

*The first thing the reviewer sees: what this change does to everything outside the app itself — stored
data, preferences, files, the backup format, network requests and responses, push messages, the Android
system — and what that means for people who already use the app.*

<!-- interaction-graph
{
  "app": "Profile name and picture, copied to the user's own Drive when sync is on",
  "changes": [
    {
      "surface": "database",
      "name": "Encrypted database, version 3 → 4",
      "direction": "both",
      "compatibility": "migration",
      "note": "all records are kept; an older app version cannot open the database afterwards.",
      "items": [
        {"change": "added", "text": "table profile_sync (id, revision, synced_at)"},
        {"change": "changed", "text": "profile.picture: may be empty → required, default avatar 1"}
      ]
    },
    {
      "surface": "preferences",
      "name": "App settings store",
      "direction": "both",
      "compatibility": "safe",
      "note": "the old key is read once, moved to the database, then deleted.",
      "items": [
        {"change": "added", "text": "profile_sync_enabled (yes/no, off by default)"},
        {"change": "removed", "text": "profile_name"}
      ]
    },
    {
      "surface": "network",
      "name": "Google Drive · POST /upload/files (only when sync is on)",
      "direction": "both",
      "compatibility": "breaking",
      "note": "phones still on the older app version cannot read a version 2 file; they show \"update the app\".",
      "items": [
        {"change": "changed", "part": "request", "text": "formatVersion: 1 → 2"},
        {"change": "added", "part": "request", "text": "profile { name, picture } (optional)"},
        {"change": "changed", "part": "response", "text": "fields read: id → id, headRevisionId"}
      ]
    }
  ],
  "unchanged": ["files", "backup", "push", "system"]
}
-->
<!-- interaction-graph:begin -->
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 948 644" width="948" height="644" style="max-width:100%;height:auto" font-family="Inter, Helvetica, Arial, sans-serif" role="img" aria-label="External interactions: 3 of 7 outside surfaces change · 1 breaking · 1 needing a migration">
<rect width="948" height="644" fill="#ffffff"/>
<text x="24" y="34" font-size="18" font-weight="700" fill="#0f172a" text-anchor="start">3 of 7 outside surfaces change · 1 breaking · 1 needing a migration</text>
<text x="24" y="64" font-size="15" font-weight="700" fill="#15803d" text-anchor="start">+</text>
<text x="38" y="64" font-size="12" font-weight="400" fill="#475569" text-anchor="start">added</text>
<text x="108" y="64" font-size="15" font-weight="700" fill="#1d4ed8" text-anchor="start">~</text>
<text x="122" y="64" font-size="12" font-weight="400" fill="#475569" text-anchor="start">changed</text>
<text x="192" y="64" font-size="15" font-weight="700" fill="#b91c1c" text-anchor="start">−</text>
<text x="206" y="64" font-size="12" font-weight="400" fill="#475569" text-anchor="start">removed</text>
<rect x="324" y="92" width="600" height="138" rx="10" fill="#fffbeb" stroke="#b45309" stroke-width="2"/>
<text x="338" y="116" font-size="15" font-weight="700" fill="#0f172a" text-anchor="start">Database schema</text>
<rect x="789" y="102" width="123" height="20" rx="10" fill="#b45309"/>
<text x="850" y="116" font-size="10" font-weight="700" fill="#ffffff" text-anchor="middle">NEEDS MIGRATION</text>
<text x="338" y="140" font-size="12" font-weight="400" fill="#475569" text-anchor="start">Encrypted database, version 3 → 4</text>
<text x="340" y="158" font-size="15" font-weight="700" fill="#15803d" text-anchor="start">+</text>
<text x="358" y="158" font-size="12" font-weight="400" fill="#0f172a" text-anchor="start">table profile_sync (id, revision, synced_at)</text>
<text x="340" y="176" font-size="15" font-weight="700" fill="#1d4ed8" text-anchor="start">~</text>
<text x="358" y="176" font-size="12" font-weight="400" fill="#0f172a" text-anchor="start">profile.picture: may be empty → required, default avatar 1</text>
<text x="338" y="194" font-size="12" font-weight="400" fill="#475569" text-anchor="start">Existing users: all records are kept; an older app version cannot open the</text>
<text x="338" y="212" font-size="12" font-weight="400" fill="#475569" text-anchor="start">database afterwards.</text>
<path d="M198 161H319" fill="none" stroke="#b45309" stroke-width="2"/>
<path d="M319 161l-9 -5v10z" fill="#b45309"/>
<text x="258" y="154" font-size="11" font-weight="600" fill="#475569" text-anchor="middle">writes →</text>
<path d="M198 161l9 -5v10z" fill="#b45309"/>
<text x="258" y="177" font-size="11" font-weight="600" fill="#475569" text-anchor="middle">← reads</text>
<rect x="324" y="248" width="600" height="120" rx="10" fill="#f0fdf4" stroke="#15803d" stroke-width="2"/>
<text x="338" y="272" font-size="15" font-weight="700" fill="#0f172a" text-anchor="start">Shared preferences &amp; keys</text>
<rect x="866" y="258" width="46" height="20" rx="10" fill="#15803d"/>
<text x="889" y="272" font-size="10" font-weight="700" fill="#ffffff" text-anchor="middle">SAFE</text>
<text x="338" y="296" font-size="12" font-weight="400" fill="#475569" text-anchor="start">App settings store</text>
<text x="340" y="314" font-size="15" font-weight="700" fill="#15803d" text-anchor="start">+</text>
<text x="358" y="314" font-size="12" font-weight="400" fill="#0f172a" text-anchor="start">profile_sync_enabled (yes/no, off by default)</text>
<text x="340" y="332" font-size="15" font-weight="700" fill="#b91c1c" text-anchor="start">−</text>
<text x="358" y="332" font-size="12" font-weight="400" fill="#0f172a" text-anchor="start">profile_name</text>
<text x="338" y="350" font-size="12" font-weight="400" fill="#475569" text-anchor="start">Existing users: the old key is read once, moved to the database, then deleted.</text>
<path d="M198 308H319" fill="none" stroke="#15803d" stroke-width="2"/>
<path d="M319 308l-9 -5v10z" fill="#15803d"/>
<text x="258" y="301" font-size="11" font-weight="600" fill="#475569" text-anchor="middle">writes →</text>
<path d="M198 308l9 -5v10z" fill="#15803d"/>
<text x="258" y="324" font-size="11" font-weight="600" fill="#475569" text-anchor="middle">← reads</text>
<rect x="324" y="386" width="600" height="156" rx="10" fill="#fef2f2" stroke="#b91c1c" stroke-width="2"/>
<text x="338" y="410" font-size="15" font-weight="700" fill="#0f172a" text-anchor="start">Network API</text>
<rect x="838" y="396" width="74" height="20" rx="10" fill="#b91c1c"/>
<text x="875" y="410" font-size="10" font-weight="700" fill="#ffffff" text-anchor="middle">BREAKING</text>
<text x="338" y="434" font-size="12" font-weight="400" fill="#475569" text-anchor="start">Google Drive · POST /upload/files (only when sync is on)</text>
<text x="340" y="452" font-size="15" font-weight="700" fill="#1d4ed8" text-anchor="start">~</text>
<text x="358" y="452" font-size="12" font-weight="400" fill="#0f172a" text-anchor="start">Request: formatVersion: 1 → 2</text>
<text x="340" y="470" font-size="15" font-weight="700" fill="#15803d" text-anchor="start">+</text>
<text x="358" y="470" font-size="12" font-weight="400" fill="#0f172a" text-anchor="start">Request: profile { name, picture } (optional)</text>
<text x="340" y="488" font-size="15" font-weight="700" fill="#1d4ed8" text-anchor="start">~</text>
<text x="358" y="488" font-size="12" font-weight="400" fill="#0f172a" text-anchor="start">Response: fields read: id → id, headRevisionId</text>
<text x="338" y="506" font-size="12" font-weight="400" fill="#475569" text-anchor="start">Existing users: phones still on the older app version cannot read a version 2</text>
<text x="338" y="524" font-size="12" font-weight="400" fill="#475569" text-anchor="start">file; they show &quot;update the app&quot;.</text>
<path d="M198 464H319" fill="none" stroke="#b91c1c" stroke-width="2"/>
<path d="M319 464l-9 -5v10z" fill="#b91c1c"/>
<text x="258" y="457" font-size="11" font-weight="600" fill="#475569" text-anchor="middle">request →</text>
<path d="M198 464l9 -5v10z" fill="#b91c1c"/>
<text x="258" y="480" font-size="11" font-weight="600" fill="#475569" text-anchor="middle">← response</text>
<rect x="24" y="92" width="170" height="450" rx="14" fill="#e0f2fe" stroke="#01579b" stroke-width="2"/>
<text x="109" y="283" font-size="15" font-weight="700" fill="#01579b" text-anchor="middle">Pro Expense app</text>
<text x="109" y="305" font-size="12" font-weight="400" fill="#0f172a" text-anchor="middle">Profile name and</text>
<text x="109" y="322" font-size="12" font-weight="400" fill="#0f172a" text-anchor="middle">picture, copied to</text>
<text x="109" y="339" font-size="12" font-weight="400" fill="#0f172a" text-anchor="middle">the user&#x27;s own Drive</text>
<text x="109" y="356" font-size="12" font-weight="400" fill="#0f172a" text-anchor="middle">when sync is on</text>
<rect x="24" y="560" width="900" height="60" rx="10" fill="#f8fafc" stroke="#94a3b8" stroke-width="1.5" stroke-dasharray="5 4"/>
<text x="38" y="582" font-size="12" font-weight="700" fill="#475569" text-anchor="start">Checked, not touched</text>
<text x="38" y="603" font-size="12" font-weight="400" fill="#475569" text-anchor="start">Files on the device  ·  Export &amp; import format  ·  Push messages  ·  Android system &amp; other apps</text>
</svg>
<!-- interaction-graph:end -->

## 2. Description

The profile stays in the encrypted database and is added to the sync file the user already opted into.
This reuses the existing upload, so there is no new service, account or permission.

Full technical design: `docs/technical_designs/<service>/<document>.md`
