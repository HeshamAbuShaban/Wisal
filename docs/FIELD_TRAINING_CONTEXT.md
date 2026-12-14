# Field Training Context

This file separates **course facts** from **product work**. Do not let the portfolio claim more than what is true.

## Course facts

| Item | Value |
|---|---|
| Course | ITMB 3329 — Field Training, Section 101 |
| College | University College of Applied Sciences (UCAS) |
| Program | Mobile Applications Design & Programming |
| Student | Hisham Bakr Hisham Abu Shaaban — 120237797 |
| Semester | 2026/2027, first semester (20261) |
| Academic supervisor | م. فراس فؤاد محمد العجلة |
| Email / extension | `felejla@ucas.edu.ps` / 5498 |
| Final deadline | **Thursday 31 Dec 2026, 23:59** |
| Classroom | https://classroom.google.com/c/ODk3Mjk1NzkxMjcw |

## Required final documents, in order

1. **Official training letter** — copy of the letter sent to the company.
2. **Attendance sheet** — full period, signed and stamped by the company.
3. **Company evaluation of the student** — official form, signed and stamped.
4. **Portfolio** — designed document, not a diary; college logo in the header, cover page, student/company/supervisor data, consistent typography and page numbers, one section per project with Introduction / Problem Statement / Work Description / Work Link, screenshots and working links.

Also required: cover data, weekly evidence, working links, reasonable file sizes, backup.

Source of truth: `/home/oldbrain_exe/WorkingOn/Collage/04_Field_Training/final_portfolio_checklist.md` and the official `field_final_requirements.pdf`.

## The unresolved problem

The course expects a **company** that hosts the training, an official letter, a stamped attendance sheet and a company evaluation.

The Wisal work is a **three-person student team project**, not a registered company. At the time of writing:

- The Wisal project was mentioned verbally to the supervisor as a possible training entity.
- **Written approval has not been obtained.**
- No official letter has been issued to a Wisal entity.
- No attendance sheet or company evaluation exists.

Therefore:

- Do **not** write "company: Wisal" on the cover until the supervisor confirms it in writing.
- Do **not** claim the training started before the official letter, if a letter is required.
- Do **not** fabricate a stamp, signature, attendance record or evaluation.

## What can be documented honestly

Regardless of the entity decision, this repository is real work:

- Kotlin/Compose Android app with a complete demo flow.
- Real API integration against the team's backend contract.
- Arabic-first RTL design system.
- Unit tests, defensive mappers, offline/demo strategy.
- Documented decisions, known limitations, build instructions.
- Screenshots and a runnable APK.

That is portfolio evidence of **work**, even if the course ultimately requires a different host entity.

## Ask the supervisor in writing

Send a short message (email or Classroom) covering:

1. The team project is a real mobile platform with a web/backend team; Hisham owns the Android client.
2. Can this project count as the field-training entity?
3. If yes, what replaces the company letter, stamp and evaluation?
4. If no, what is the required alternative before 31 Dec?

Draft (Arabic, edit before sending):

> السلام عليكم م. فراس،
>
> أنا هشام أبو شعبان، طالب ITMB 3329 — الشعبة 101. أعمل على تطبيق أندرويد لمنصة «وِصال»، وهي منصة ويب لفريق من ثلاثة طلاب (واجهة، تصميم، وخادم)، وأنا مسؤول عن تطبيق الموبايل. العمل حقيقي وموثّق: كود، اختبارات، تصميم عربي RTL، وتكامل مع API الفريق.
>
> سؤالي: هل يمكن اعتماد مشروع «وِصال» كجهة تدريب ميداني؟ وإذا كان ذلك ممكناً، ما البديل الرسمي لخطاب الشركة وكشف الحضور وتقييم المؤسسة؟ وإن لم يكن ممكناً، أرجو إرشادي إلى البديل المطلوب قبل الموعد النهائي 31 ديسمبر.
>
> شكراً لوقتكم.

Keep the message factual; do not attach credentials or private accounts.

## Portfolio plan for this work

Suggested section structure:

1. **Project overview** — Wisal platform, team roles, why a mobile client.
2. **Problem statement** — fragmented, stale status information in Gaza.
3. **My role** — Android client: architecture, UI, API integration, tests.
4. **Work description** — stack, demo/remote strategy, RTL design system, screens, defensive API mapping, limitations.
5. **Evidence** — screenshots, APK, test output, API snapshot, architecture diagram.
6. **Work link** — repository/Drive link that the supervisor can open (check Incognito).
7. **Reflection** — decisions, trade-offs, what would be next (Room, real map, push).

Do not include: tokens, test passwords, private user data, screenshots of admin credentials, or claims that the backend is healthy.

## Evidence checklist

- [ ] Written supervisor answer about the entity.
- [ ] Screenshots: auth/demo, home, filters, detail, status update, review, favorites, contribute, profile, about.
- [ ] `./gradlew testDebugUnitTest` output.
- [ ] APK build path and size.
- [ ] API snapshot date and health result.
- [ ] Architecture and design notes (this `docs/` folder).
- [ ] Weekly log with dates and hours (only if accurate).
- [ ] Working link with viewer permission.

## Deadline math

From 2026-12-14 to 2026-12-31 is 17 days, including weekends. The binding constraint is not coding; it is the **written entity approval** and the stamped documents. Pursue that first, in parallel with finishing the app and portfolio.
