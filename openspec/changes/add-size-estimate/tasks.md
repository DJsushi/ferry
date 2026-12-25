# Tasks

## 1. Data

- [x] 1.1 Read untrimmed yt-dlp metadata for a real YouTube, Instagram and Reddit link and note which give size, bitrate and duration; verify the table in `design.md` matches the findings
- [x] 1.2 Keep the duration, and size and bitrate per format, in the domain model; verify unit tests on saved fixtures

## 2. Estimate

- [x] 2.1 Compute the estimate for a choice from size, or bitrate and duration; verify unit tests for each source in `design.md`, including "nothing known gives no estimate"
- [x] 2.2 Fill the gaps for sites without a duration or bitrate (HEAD or the DASH manifest); verify on the emulator that YouTube, Instagram and Reddit estimates are within about 30 % of the downloaded file, and record the numbers in `design.md`

## 3. Sheet

- [x] 3.1 Show the estimate on the button for Save and Send, updating with the choice and never blocking it; verify Compose UI tests per scenario and that the text fits a 360 dp wide screen

## 4. Follow-ups

- [x] 4.1 Audio from Reddit posts could not be saved at all: Reddit's image server answered yt-dlp's request for the cover with a web page; ask for a picture, and verify saved MP3 and M4A files carry the cover
- [ ] 4.2 One of six Reddit "Original" audio files saved on the emulator had no cover, without an error; not reproduced in five more saves. Look at yt-dlp's warnings if it shows up again
