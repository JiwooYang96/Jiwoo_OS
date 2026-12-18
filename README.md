# Jiwoo OS

A personal daily tracker: a month calendar of shifts, deadlines and events, with a daily log underneath.

- **Calendar**: each day shows its shift (Day, Reinforce, Night, Recovery, Base), any deadline, and how many wins were logged. Set one day's shift and the next days are predicted from the 4-day cycle (shown faded).
- **Daily log**: sleep, phone hours, study minutes, habit check-ins, mood, wins (small or big), and one honest line about the day.
- **Deadlines and events**: a countdown to the next one sits at the top of the page.
- **Last 7 days**: wins, logging streak, study hours, sleep and phone averages, and habit counts.

It's a single file, `index.html`, with no build step. Running as a Claude artifact, it saves to the owner's Claude account so data syncs across devices. Opened anywhere else, it saves to the browser's localStorage.

Personal data is never stored in this repository.
