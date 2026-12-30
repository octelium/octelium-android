.PHONY: release release-major release-minor release-patch sync-proto build-liboctelium build-host-libs \
	test lint build play-bundle check-alignment

release:
	@./scripts/release.sh "$(VERSION)"

release-major:
	@./scripts/release.sh major

release-minor:
	@./scripts/release.sh minor

release-patch:
	@./scripts/release.sh patch

sync-proto:
	./scripts/sync-proto.sh

build-liboctelium:
	./scripts/build-liboctelium.sh

build-host-libs:
	./scripts/build-host-libs.sh

test:
	./gradlew :core:test :app:testDebugUnitTest

lint:
	./gradlew :app:lintDebug

build:
	./gradlew :app:assembleDebug

play-bundle: build-liboctelium
	@test -z "$$OCTELIUM_ANDROID_KEYSTORE" || { echo "Unset OCTELIUM_ANDROID_KEYSTORE before preparing an unsigned bundle" >&2; exit 1; }
	@test "$$(cat liboctelium/LIBOCTELIUM_VERSION)" = "$$(sed -n 's/^octelium\.libVersion=//p' gradle.properties)" || { echo "Unexpected liboctelium version" >&2; exit 1; }
	./gradlew --no-configuration-cache :app:bundleRelease
	./scripts/check-elf-alignment.sh app/build/outputs/bundle/release/app-release.aab

check-alignment:
	./scripts/check-elf-alignment.sh app/build/outputs/apk/debug/app-debug.apk
