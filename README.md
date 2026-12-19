# Jiwoo OS

A personal daily tracker: a month calendar of shifts, deadlines and events, with a daily log underneath.

- **Calendar**: each day shows its shift (Day, Reinforce, Night, Recovery, Base), any deadline, and how many wins were logged. Set one day's shift and the next days are predicted from the 4-day cycle (shown faded).
- **Daily log**: sleep, phone hours, study minutes, habit check-ins, mood, wins (small or big), and one honest line about the day.
- **Deadlines and events**: a countdown to the next one sits at the top of the page.
- **Last 7 days**: wins, logging streak, study hours, sleep and phone averages, and habit counts.

It's a single file, `index.html`, with no build step. Running as a Claude artifact, it saves to the owner's Claude account so data syncs across devices. Opened anywhere else, it saves to the browser's localStorage.

Personal data is never stored in this repository.

## Jiwoo Guard (Android)

`guard/` is a small Android app that keeps Instagram to DMs only. Any other screen (Reels, feed, Explore) sends you back to your inbox. While it's locked, it also closes its own settings and uninstall screens.

To unlock it, you pick a length (15, 30 or 60 minutes, or off for 24 hours), make your case to Claude in Jiwoo OS, and enter the 6-digit code Claude gives you. Codes are tied to a one-time request, so an old code can't be reused.

GitHub Actions builds the APK on every push and publishes it as the `guard-latest` release.
