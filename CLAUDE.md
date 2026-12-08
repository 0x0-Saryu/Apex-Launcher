# Repository Instructions — Apex Launcher

Before any UI/UX work, read and follow `DESIGN_RULES.md`.
For native C/JNI changes, validate bounds, UTF-8 string cleanup, and pending JVM exceptions.
All automated Gradle checks run via `.github/workflows/apex-ci-layered.yml` or the `gradle-run` wrapper when JDK/Android SDK are available.
