# Tasks

## 1. Data

- [ ] 1.1 Read untrimmed yt-dlp metadata for a real YouTube, Instagram and Reddit link and note which give size, bitrate and duration; verify the table in `design.md` matches the findings
- [ ] 1.2 Keep the duration, and size and bitrate per format, in the domain model; verify unit tests on saved fixtures

## 2. Estimate

- [ ] 2.1 Compute the estimate for a choice from size, or bitrate and duration; verify unit tests for each source in `design.md`, including "nothing known gives no estimate"
- [ ] 2.2 Fill the gaps for sites without a duration or bitrate (HEAD or the DASH manifest); verify on the emulator that YouTube, Instagram and Reddit estimates are within about 30 % of the downloaded file, and record the numbers in `design.md`

## 3. Sheet

- [ ] 3.1 Show the estimate on the button for Save and Send, updating with the choice and never blocking it; verify Compose UI tests per scenario and that the text fits a 360 dp wide screen
