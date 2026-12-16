# Smart Study — Offline Study Companion

An Android app for turning scanned or typed notes into extractive summaries, key terms, practice questions, and local quiz analytics.

**Portfolio modernization:** this branch intentionally removes the cloud Gemini integration and any API-key embedding. The learning tools run on-device, so users can practice without a cloud account. The earlier hybrid implementation remains accessible in Git history.

## Features

- **Scan or type:** CameraX captures a page; bundled ML Kit Latin text recognition extracts readable text. Typed or pasted notes provide an alternative without camera access.
- **Study workspace:** review the original notes, prepare an extractive summary, view key terms and start a quiz when suitable questions are available.
- **Practice:** deterministic keyword-based multiple-choice and fill-in-the-blank questions. Answers are checked against the generated answer, not arbitrary response length. Scores are the percentage of correct answers.
- **Progress:** Room records completed quizzes (including zero scores), shows session count and average score, and plots quiz history in chronological order.
- **Local data:** no embedded Gemini API key or cloud upload workflow; the manifest explicitly removes INTERNET permission. Database backup is disabled/excluded in the Android configuration. Unfinished in-memory study sessions may be lost if Android kills the process.

## Architecture

```mermaid
flowchart TD
  A[Scan a page or type notes] --> B[Review original text]
  B --> C[Local Kotlin study engine]
  C --> D[Extractive summary and keywords]
  C --> E[Practice quiz]
  E --> F[Completed session]
  F --> G[(Room)]
  G --> H[Progress dashboard]
```

| Layer | Technology |
| --- | --- |
| UI | Kotlin, XML, Material 3, ViewBinding, Navigation |
| State | Android ViewModel, LiveData, coroutines |
| OCR | CameraX and bundled ML Kit Latin text recognition |
| Learning logic | Frequency-based extractive ranking, whole-word cloze questions, exact normalized scoring |
| Storage | Room SQLite database |
| Progress | MPAndroidChart |
| Verification | JVM unit tests; Android SDK build workflow |

## Run in Android Studio

Install Android Studio, Android SDK Platform 35, and JDK 17. The minimum supported Android API level is 24.

```bash
git clone https://github.com/connectwithsagar/Smart-Study.git
cd Smart-Study
```

Open the folder in Android Studio, let Gradle sync, and run the **app** configuration on an emulator or Android phone. A physical phone is recommended for testing camera focus and OCR. No Gemini key is needed.

Build and run tests on Windows:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Linux/macOS:

```bash
bash ./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK, if the build succeeds, is under `app/build/outputs/apk/debug/`.

## Test checklist

The branch includes eight new JVM tests for summary sentence preservation, distinct keywords and options, input validation, blank/unsuitable notes, answer matching and quiz progress. Test execution and the Android APK build require a configured Android/Gradle environment. XML syntax, version catalog parsing and layout binding IDs were checked during the review; device runtime has not been verified.

Manual verification after a successful build:

- Deny camera permission; use the manual notes option.
- Scan a printed page in different orientations and review OCR text.
- Prepare typed notes, edit the original, regenerate summary, and answer practice questions.
- Rotate the phone during an unfinished quiz; answered count and score should remain intact.
- Save a quiz with a score of zero and confirm it contributes to progress.
- In airplane mode, verify OCR, summary, practice and local persistence.
- Inspect navigation and readability on a small screen and at larger font sizes.

## Limitations and roadmap

The study engine is heuristic, not a generative model or semantic grader. Recognition of handwriting and question quality vary with the source; printed English text is the best-supported use case. It does not infer conceptual understanding from free-form writing. No arbitrary "correct" scoring of written explanations is implemented.

Existing Room schema and records are unchanged; prior scores may have been produced by older scoring logic. Completed sessions persist on-device. No new exported APK or Play Store release has been published as part of this branch.

Future improvements: review/delete saved notes, optional authenticated backend for cloud-assisted AI with explicit consent, broader language support, spaced repetition, and device instrumentation tests.

Developed by Sagar Singh.
