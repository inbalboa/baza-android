# Same string as versionName in app/build.gradle.kts: last commit date, not today
TAG := $(shell printf '%s.%04d' "$$(git log -1 --format=%cd --date=format:%Y%m%d)" "$$(git rev-list HEAD --count)")

build:
	@printf "==> Generating signed APK...\n"
	@sh gradlew clean
	@sh gradlew assembleRelease
	@rsync --archive --delete app/build/outputs/apk/release/ app/release/
	@printf "\n==> APK copied to app/release/\n"

lint:
	@printf "==> Linting...\n"
	@sh gradlew lint

clean:
	@printf "==> Cleaning...\n"
	@sh gradlew clean

install-debug:
	@printf "==> Installing debug...\n"
	@sh gradlew installDebug

install:
	@printf "==> Installing release...\n"
	@sh gradlew installRelease

uninstall:
	@printf "==> Uninstalling...\n"
	@sh gradlew uninstallAll

test:
	@printf "==> Unit testing...\n"
	@sh gradlew test

run:
	@printf "==> Running app...\n"
	@adb shell am start -n com.github.inbalboa.baza/.MainActivity

deploy: install run
	@printf "==> Deploying...\n"

clear-app-data:
	@printf "==> Clearing app data...\n"
	adb shell pm clear com.github.inbalboa.baza

stop:
	@printf "==> Stopping Gradle...\n"
	@sh gradlew --stop

version:
	@printf 'Baza %s\n' "$(TAG)"

release:
	@printf "v$(TAG)\n"
	@printf "==> tagging...\n"
	@git tag -a "v$(TAG)" -m "Release $(TAG)"
	@printf "==> pushing...\n"
	@git push --atomic origin master "v$(TAG)"
	@printf "\nReleased at %s\n\n" "`date`"

.DEFAULT_GOAL := build
.PHONY: install-debug install uninstall test run deploy build lint clean clear-app-data stop release version
