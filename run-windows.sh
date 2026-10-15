#!/usr/bin/env bash
#
# Build in WSL, run the dev client natively on Windows.
#
# Why this exists: WSLg renders the Swing client slowly, and the Jagex Launcher
# writes credentials.properties into the *Windows* home — so a Windows-side run
# is both faster and needs no token copying.
#
# Why no Windows JDK is required: compiling happens here in WSL (JDK 21,
# targeting Java 11 bytecode), and RuneLite ships its own Temurin 11 JRE, which
# is all that is needed to *run* a self-contained jar.
#
# Usage:
#   ./run-windows.sh              # isolated home (default): deterministic character, your config untouched
#   ./run-windows.sh --real-home  # use your real ~/.runelite: your profiles and hub plugins,
#                                 #   but RuneLite picks the character from its own saved session,
#                                 #   and it WILL write to the profile it logs into
#   ./run-windows.sh --no-build   # skip the gradle step, relaunch the existing jar
#   ./run-windows.sh --timings    # frame-time stopwatch on; play a few minutes, read the report
#   ./run-windows.sh --audit      # walk every cache id the dataset needs, write a report, and say so
#   ./run-windows.sh --as NAME    # always log in as character NAME from now on (remembered)
#   ./run-windows.sh --forget     # stop pinning a character; use whoever the launcher last ran
#
# Pinning a character. The Jagex Launcher rewrites credentials.properties for
# whichever character it last launched, so without a pin the dev client follows
# the launcher. With one, this script keeps that character's login in its own
# store under the staging folder and uses it every run: it picks up a fresh copy
# whenever the launcher's file names the pinned character, and saves the token
# RuneLite refreshes on the way out. The name is remembered in the staging folder,
# never in this file, which is public. If there is no saved login yet (or it has
# gone stale and the client sits at the login screen), pick that character in the
# Jagex Launcher, press Play once, close RuneLite, and run this again.
#
# The last two are the same capabilities as `./gradlew runWithTimings` and
# `./gradlew auditCacheIds` — and on this machine they are the ones to use.
# Those Gradle tasks run a *Linux-side* client whose user.home is ~, so they read
# ~/.runelite/credentials.properties: a different file from the one the Jagex
# Launcher writes at C:\Users\<you>\.runelite\. Relaunching a character in the
# launcher cannot change what they log in as, because nothing carries a Windows
# credentials file across the WSL boundary. Observed 2026-08-24: the Gradle task
# logged in as a stale account while the launcher had a different character
# selected, and RuneLite then refreshed the stale token on startup so the file
# looked freshly written. This script copies the Windows credentials in on every
# run, which is why it gets the character you actually picked.
set -euo pipefail

# Asked of Windows rather than hardcoded: this file is public, and a default here is
# somebody's account name shipped to strangers for no benefit. Override with
# WIN_USER=... if the detection is wrong, e.g. a Microsoft account whose profile
# directory does not match the display name.
WIN_USER="${WIN_USER:-$(cmd.exe /c 'echo %USERNAME%' 2>/dev/null | tr -d '\r\n')}"
if [ -z "$WIN_USER" ] || [ ! -d "/mnt/c/Users/${WIN_USER}" ]; then
	echo "could not work out your Windows username (got '${WIN_USER:-}')." >&2
	echo "Run:  WIN_USER=yourname $0 $*" >&2
	exit 1
fi
WIN_HOME_UNIX="/mnt/c/Users/${WIN_USER}"
JRE="${WIN_HOME_UNIX}/AppData/Local/RuneLite/jre/bin/java.exe"
STAGE_UNIX="${WIN_HOME_UNIX}/osrs-dev"
STAGE_WIN="C:\\Users\\${WIN_USER}\\osrs-dev"
JAR_NAME="lively-cities-all.jar"

# Isolated by default. With your real home present, RuneLite logs in as whoever
# its own saved session says — not as whoever credentials.properties names — and
# it saves a config patch into that profile on exit. Neither is wanted for a
# throwaway test client, so the safe mode is the default and the other is opt-in.
isolated=1
build=1
timings=0
audit=0
pin_to=""
forget=0
while [ $# -gt 0 ]; do
	case "$1" in
		--isolated) isolated=1 ;;
		--real-home) isolated=0 ;;
		--no-build) build=0 ;;
		--timings) timings=1 ;;
		--audit) audit=1 ;;
		--as=*) pin_to="${1#--as=}" ;;
		--as)
			[ $# -ge 2 ] || { echo "--as needs a character name" >&2; exit 2; }
			pin_to="$2"; shift ;;
		--forget) forget=1 ;;
		*) echo "unknown option: $1" >&2; exit 2 ;;
	esac
	shift
done

[ -x "$JRE" ] || { echo "RuneLite's bundled JRE not found at $JRE" >&2; exit 1; }

cd "$(dirname "$0")"

if [ "$build" = 1 ]; then
	echo "==> building (WSL, JDK $(javac -version 2>&1 | awk '{print $2}'))"
	./gradlew shadowJar -q
fi

src=$(ls -t build/libs/*all.jar | head -1)
mkdir -p "$STAGE_UNIX"
cp "$src" "${STAGE_UNIX}/${JAR_NAME}"
echo "==> staged $(du -h "${STAGE_UNIX}/${JAR_NAME}" | cut -f1) -> ${STAGE_WIN}\\${JAR_NAME}"

# Credentials sanity: the Jagex Launcher rewrites this file for whichever
# character it last launched, so say who we are about to log in as. A stale or
# absent file is why a dev client sits on the login screen.
creds="${WIN_HOME_UNIX}/.runelite/credentials.properties"
iso_creds="${STAGE_UNIX}/home/.runelite/credentials.properties"

# The pinned character, if any, lives beside the staged jar rather than in this file.
pin_file="${STAGE_UNIX}/dev-character"
store_dir="${STAGE_UNIX}/credentials"
if [ "$forget" = 1 ]; then
	rm -f "$pin_file"
	echo "==> no character pinned; following the Jagex Launcher"
fi
if [ -n "$pin_to" ]; then
	printf '%s\n' "$pin_to" > "$pin_file"
	echo "==> pinned character: ${pin_to} (remembered in ${STAGE_WIN}\\dev-character)"
fi
character=""
[ -f "$pin_file" ] && character="$(head -n1 "$pin_file" | tr -d '\r\n')"

display_name_of() { grep -oE '^JX_DISPLAY_NAME=.*' "$1" 2>/dev/null | cut -d= -f2- | tr -d '\r'; }

if [ -n "$character" ] && [ "$isolated" = 1 ]; then
	# Keep the newest login that names the pinned character: the launcher's file
	# when it was last used for this character, the isolated home's when RuneLite
	# refreshed the token there, or the saved copy otherwise.
	mkdir -p "$store_dir"
	saved="${store_dir}/${character}.properties"
	best=""
	for f in "$creds" "$iso_creds" "$saved"; do
		[ -f "$f" ] || continue
		[ "$(display_name_of "$f" | tr '[:upper:]' '[:lower:]')" = "$(printf '%s' "$character" | tr '[:upper:]' '[:lower:]')" ] || continue
		if [ -z "$best" ] || [ "$f" -nt "$best" ]; then best="$f"; fi
	done
	if [ -z "$best" ]; then
		echo "!! no saved login for ${character} yet." >&2
		echo "   In the Jagex Launcher pick ${character}, press Play once, close RuneLite," >&2
		echo "   then run this again. (Launcher's file currently names: $(display_name_of "$creds"))" >&2
		exit 1
	fi
	[ "$best" = "$saved" ] || cp -p "$best" "$saved"
	creds="$saved"
	echo "==> credentials: ${character} (pinned; login saved $(date -r "$saved" '+%Y-%m-%d %H:%M:%S'))"
elif [ -f "$creds" ]; then
	[ -n "$character" ] && echo "==> --real-home: the pinned character (${character}) does not apply; RuneLite picks from its own session"
	echo "==> credentials: $(display_name_of "$creds") (written $(date -r "$creds" '+%H:%M:%S'))"
else
	echo "==> WARNING: no credentials.properties — the client will stop at the login screen."
	echo "    Launch RuneLite once via the Jagex Launcher with the character you want."
fi

# cmd.exe cannot hold a WSL path as its working directory ("UNC paths are not
# supported"), so drive it from a real Windows directory.
cd "$STAGE_UNIX"

jvm_args=(-ea)
if [ "$isolated" = 1 ]; then
	mkdir -p "${STAGE_UNIX}/home"
	# Redirecting user.home moves .runelite wholesale: fresh cache, no profiles,
	# no hub plugins, and your real config is untouched. Credentials must be
	# copied in for auto-login to work.
	if [ -f "$creds" ]; then
		mkdir -p "${STAGE_UNIX}/home/.runelite"
		cp "$creds" "${STAGE_UNIX}/home/.runelite/credentials.properties"
	fi
	# Seed the game cache from the real home. Without this the client starts with
	# an empty cache and client.loadModelData() returns null for everything —
	# which renders as citizens missing limbs or not appearing at all. Observed
	# 2026-08-23: 84 distinct model ids failed against a 280 KB cold cache while
	# the real one held 26 MB. Copy once; afterwards the isolated cache warms
	# itself like any other.
	# Mirror whatever layout the real home uses, rather than deciding per cache.
	# The only difference between the two run modes is user.home, so a cache the
	# client reads from $HOME/.runelite/<d> has to be seeded to
	# <stage>/home/.runelite/<d>. Forcing jagexcache to <stage>/home/<d> was a
	# bug that hid for two weeks: the copy succeeded, every guard below passed,
	# and the client never looked there. Observed 2026-09-04 — a 384 MB seed
	# nothing had ever read, sitting beside the 217 MB cache the client had
	# built itself from cold, which is the exact condition this seeding exists
	# to prevent. Guards that check a copy succeeded cannot tell you it landed
	# somewhere anyone reads.
	for d in cache jagexcache; do
		rel=".runelite/${d}"
		real="${WIN_HOME_UNIX}/${rel}"
		if [ ! -d "$real" ]; then
			rel="${d}"
			real="${WIN_HOME_UNIX}/${rel}"
		fi
		iso="${STAGE_UNIX}/home/${rel}"
		if [ -d "$real" ] && [ "$(du -s "$real" 2>/dev/null | cut -f1)" -gt 2048 ]; then
			cur=$(du -s "$iso" 2>/dev/null | cut -f1 || echo 0)
			if [ "${cur:-0}" -lt 2048 ]; then
				echo "==> seeding $d from your real home ($(du -sh "$real" | cut -f1)) — one-off"
				mkdir -p "$(dirname "$iso")"
				# NOT `|| true`. A swallowed copy failure leaves a cold cache, and a cold
				# cache is exactly the "citizens missing limbs" symptom this seeding exists
				# to prevent — so a silent failure here reproduces the bug it is fixing.
				# Fail loudly, and verify the result rather than trusting the exit code:
				# a partial copy (interrupted run, locked file) exits 0 on some paths.
				if ! cp -r "$real" "$(dirname "$iso")/"; then
					echo "!! seeding $d FAILED — models will not load. Aborting rather than" >&2
					echo "   launching a client that renders citizens with missing parts." >&2
					echo "   Close any running client (it may hold a lock) and retry." >&2
					exit 1
				fi
				got=$(du -s "$iso" 2>/dev/null | cut -f1 || echo 0)
				want=$(du -s "$real" 2>/dev/null | cut -f1 || echo 0)
				# 90% is slack for filesystem/block-size differences across the 9p mount,
				# not for missing files.
				if [ "${got:-0}" -lt $(( want * 9 / 10 )) ]; then
					echo "!! seeded $d is only ${got}K of ${want}K — partial copy. Aborting." >&2
					echo "   Delete ${iso} and retry." >&2
					exit 1
				fi
			fi
		fi
	done
	jvm_args+=("-Duser.home=${STAGE_WIN}\\home")
	echo "==> isolated: user.home -> ${STAGE_WIN}\\home (profiles untouched, cache seeded)"
else
	echo "==> using your real C:\\Users\\${WIN_USER}\\.runelite (profiles, hub plugins, cache)"
fi

# The two dev-only capabilities. Each needs BOTH its system property and
# --developer-mode, which is passed unconditionally below — the same AND gate the
# Gradle tasks satisfy, and the reason neither can be switched on by a hub user.
# Property names are duplicated from build.gradle on purpose: this launcher does
# not go through Gradle at all. FrameTimingsTest greps this file so the two
# cannot drift apart silently.
if [ "$timings" = 1 ]; then
	jvm_args+=(-Dlivelycities.frameTimings=true)
fi
if [ "$audit" = 1 ]; then
	jvm_args+=(-Dlivelycities.validateCacheIds=true)
fi

# Where the reports land. In isolated mode user.home is redirected, so they do
# NOT appear in your real ~/.runelite — saying so here is cheaper than hunting
# for a file that was written correctly somewhere else.
if [ "$timings" = 1 ] || [ "$audit" = 1 ]; then
	if [ "$isolated" = 1 ]; then
		report_dir_win="${STAGE_WIN}\\home\\.runelite\\lively-cities"
		report_dir_unix="${STAGE_UNIX}/home/.runelite/lively-cities"
	else
		report_dir_win="C:\\Users\\${WIN_USER}\\.runelite\\lively-cities"
		report_dir_unix="${WIN_HOME_UNIX}/.runelite/lively-cities"
	fi
	[ "$timings" = 1 ] && echo "==> frame timings ON — play a few minutes; a report lands every 3 min"
	[ "$audit" = 1 ] && echo "==> cache id audit ON — runs once at startup, no play needed"
	echo "==> reports: ${report_dir_win}"
	echo "    (from WSL: ${report_dir_unix})"
fi

echo "==> launching"
if [ -z "$character" ] || [ "$isolated" != 1 ]; then
	exec "$JRE" "${jvm_args[@]}" -jar "${STAGE_WIN}\\${JAR_NAME}" --developer-mode --debug
fi

# Pinned: wait for the client, then keep the token RuneLite refreshed in the
# isolated home, so the saved login does not go stale between runs.
status=0
"$JRE" "${jvm_args[@]}" -jar "${STAGE_WIN}\\${JAR_NAME}" --developer-mode --debug || status=$?
if [ -f "$iso_creds" ] && [ "$iso_creds" -nt "$saved" ] \
	&& [ "$(display_name_of "$iso_creds" | tr '[:upper:]' '[:lower:]')" = "$(printf '%s' "$character" | tr '[:upper:]' '[:lower:]')" ]; then
	cp -p "$iso_creds" "$saved"
	echo "==> saved ${character}'s refreshed login for next time"
fi
exit "$status"
