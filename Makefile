SHELL := /bin/bash
.DEFAULT_GOAL := debug

ROOT_DIR          := $(CURDIR)
BUILD_DIR         := $(ROOT_DIR)/.build
TMP_BASE          := $(BUILD_DIR)/tmp
FAKE_HOME         := $(BUILD_DIR)/user-home
OUT_DIR           := $(BUILD_DIR)/out

JAVA_SRC          := $(ROOT_DIR)/Financas.java
MANIFEST          := $(ROOT_DIR)/AndroidManifest.xml

JDK_DIR           := $(BUILD_DIR)/jdk
JDK_URL           := https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse?project=jdk

ANDROID_HOME      ?= $(BUILD_DIR)/android-sdk
ANDROID_USER_HOME := $(BUILD_DIR)/android-user-home
CMDLINE_DIR       := $(ANDROID_HOME)/cmdline-tools/latest
CMDLINE_URL       := https://dl.google.com/android/repository/commandlinetools-linux_latest.zip
SDKMANAGER        := $(CMDLINE_DIR)/bin/sdkmanager
ADB               := $(ANDROID_HOME)/platform-tools/adb

COMPILE_SDK       := 35
MIN_SDK           := 26
TARGET_SDK        := 35
VERSION_CODE      := 30303
VERSION_NAME      := 3.3.3
BUILD_TOOLS       := 35.0.0

BUILD_TOOLS_DIR   := $(ANDROID_HOME)/build-tools/$(BUILD_TOOLS)
AAPT2             := $(BUILD_TOOLS_DIR)/aapt2
ZIPALIGN          := $(BUILD_TOOLS_DIR)/zipalign
D8_JAR            := $(BUILD_TOOLS_DIR)/lib/d8.jar
APKSIGNER_JAR     := $(BUILD_TOOLS_DIR)/lib/apksigner.jar
ANDROID_JAR       := $(ANDROID_HOME)/platforms/android-$(COMPILE_SDK)/android.jar

MAX_HEAP          := 512m

KEYSTORE          ?= $(BUILD_DIR)/debug.keystore
KEY_ALIAS         ?= androiddebugkey
KEY_PASS          ?= android
STORE_PASS        ?= $(KEY_PASS)
export KEY_PASS STORE_PASS

DEBUG_APK         := $(OUT_DIR)/financas-debug.apk
RELEASE_APK       := $(OUT_DIR)/financas-release.apk

JAVA_HOME_AUTO     = $(shell if [ -x "$(JDK_DIR)/bin/javac" ]; then echo "$(JDK_DIR)"; elif [ -n "$$JAVA_HOME" ] && [ -x "$$JAVA_HOME/bin/javac" ]; then echo "$$JAVA_HOME"; elif command -v javac >/dev/null 2>&1; then dirname $$(dirname $$(readlink -f $$(command -v javac))); fi)

.PHONY: help setup init-dirs check-tools install-jdk install-sdk keystore build debug release install log clean distclean

help: ## Mostra os comandos disponíveis
	@echo "Finanças v$(VERSION_NAME) (Diretório plano / sem Gradle / Java puro)"
	@grep -E '^[a-zA-Z_-]+:.*?## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-14s\033[0m %s\n", $$1, $$2}'

init-dirs:
	@mkdir -p "$(BUILD_DIR)" "$(TMP_BASE)" "$(FAKE_HOME)/.android" "$(ANDROID_HOME)" "$(ANDROID_USER_HOME)" "$(OUT_DIR)"

check-tools:
	@for cmd in curl unzip zip tar; do \
		if ! command -v $$cmd >/dev/null 2>&1; then \
			echo "Ferramenta ausente: $$cmd. Instale no Debian 12+ com: sudo apt-get install -y curl unzip zip tar ca-certificates"; \
			exit 1; \
		fi; \
	done

setup: init-dirs check-tools install-jdk install-sdk keystore ## Baixa JDK 17 Temurin portátil e Android SDK 35 em .build/

install-jdk: init-dirs check-tools ## Baixa Eclipse Temurin JDK 17 portátil em .build/jdk
	@if [ ! -x "$(JDK_DIR)/bin/javac" ]; then \
		echo "==> Baixando Eclipse Temurin JDK 17 portátil para $(JDK_DIR)..."; \
		TMP_TAR=$$(mktemp -p "$(TMP_BASE)" jdk-XXXXXX.tar.gz); \
		TMP_DIR=$$(mktemp -d -p "$(TMP_BASE)" jdk-XXXXXX); \
		trap 'rm -rf "$$TMP_TAR" "$$TMP_DIR"' EXIT; \
		curl -fL --retry 3 -o "$$TMP_TAR" "$(JDK_URL)"; \
		tar -xzf "$$TMP_TAR" -C "$$TMP_DIR"; \
		EXTRACTED=$$(find "$$TMP_DIR" -mindepth 1 -maxdepth 1 -type d | head -n 1); \
		rm -rf "$(JDK_DIR)"; \
		mv "$$EXTRACTED" "$(JDK_DIR)"; \
		echo "==> JDK 17 portátil instalado em $(JDK_DIR)"; \
	fi

install-sdk: init-dirs check-tools install-jdk ## Baixa Android SDK 35 mínimo + adb em .build/android-sdk
	@if [ ! -x "$(SDKMANAGER)" ]; then \
		echo "==> Baixando Android Command-line Tools..."; \
		mkdir -p "$(ANDROID_HOME)/cmdline-tools"; \
		TMP_ZIP=$$(mktemp -p "$(TMP_BASE)" cmdline-XXXXXX.zip); \
		TMP_DIR=$$(mktemp -d -p "$(TMP_BASE)" cmdline-XXXXXX); \
		trap 'rm -rf "$$TMP_ZIP" "$$TMP_DIR"' EXIT; \
		curl -fL --retry 3 -o "$$TMP_ZIP" "$(CMDLINE_URL)"; \
		unzip -q -o "$$TMP_ZIP" -d "$$TMP_DIR"; \
		rm -rf "$(CMDLINE_DIR)"; \
		mv "$$TMP_DIR/cmdline-tools" "$(CMDLINE_DIR)"; \
	fi
	@if [ ! -f "$(ANDROID_JAR)" ] || [ ! -x "$(AAPT2)" ] || [ ! -x "$(ADB)" ]; then \
		JAVA_HOME="$(JAVA_HOME_AUTO)"; \
		export JAVA_HOME HOME="$(FAKE_HOME)" TMPDIR="$(TMP_BASE)" ANDROID_HOME="$(ANDROID_HOME)" ANDROID_SDK_ROOT="$(ANDROID_HOME)" ANDROID_USER_HOME="$(ANDROID_USER_HOME)"; \
		yes | "$(SDKMANAGER)" --sdk_root="$(ANDROID_HOME)" --licenses >/dev/null || true; \
		"$(SDKMANAGER)" --sdk_root="$(ANDROID_HOME)" "platform-tools" "platforms;android-$(COMPILE_SDK)" "build-tools;$(BUILD_TOOLS)"; \
	fi

keystore: init-dirs install-jdk ## Gera .build/debug.keystore localmente
	@if [ ! -f "$(KEYSTORE)" ]; then \
		SP="$${STORE_PASS:-}"; \
		KP="$${KEY_PASS:-}"; \
		if [ -z "$$SP" ]; then SP="android"; fi; \
		if [ -z "$$KP" ]; then KP="$$SP"; fi; \
		if [ $${#SP} -lt 6 ]; then \
			echo "Erro: STORE_PASS deve ter pelo menos 6 caracteres (atual: $${#SP})." >&2; \
			exit 1; \
		fi; \
		if [ $${#KP} -lt 6 ]; then \
			echo "Erro: KEY_PASS deve ter pelo menos 6 caracteres (atual: $${#KP})." >&2; \
			exit 1; \
		fi; \
		JAVA_HOME="$(JAVA_HOME_AUTO)"; \
		STORE_PASS="$$SP" KEY_PASS="$$KP" HOME="$(FAKE_HOME)" TMPDIR="$(TMP_BASE)" "$$JAVA_HOME/bin/keytool" \
			-J-Xmx$(MAX_HEAP) -J-Duser.home="$(FAKE_HOME)" \
			-genkeypair -keystore "$(KEYSTORE)" -storepass:env STORE_PASS -keypass:env KEY_PASS \
			-alias "$(KEY_ALIAS)" -keyalg RSA -keysize 2048 -validity 10000 \
			-dname "CN=Financas Release,O=Financas,C=BR"; \
	fi

build: debug ## Alias para 'make debug'

define write_res
	@mkdir -p "$(1)/values" "$(1)/drawable" "$(1)/drawable-nodpi" "$(1)/xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<resources>' \
		'    <string name="app_name">Finanças</string>' \
		'    <style name="Theme.Financas" parent="@android:style/Theme.DeviceDefault.NoActionBar">' \
		'        <item name="android:windowBackground">#221F22</item>' \
		'        <item name="android:windowNoTitle">true</item>' \
		'        <item name="android:windowActionBar">false</item>' \
		'        <item name="android:statusBarColor">@android:color/transparent</item>' \
		'        <item name="android:navigationBarColor">@android:color/transparent</item>' \
		'        <item name="android:windowDrawsSystemBarBackgrounds">true</item>' \
		'        <item name="android:enforceStatusBarContrast">false</item>' \
		'        <item name="android:enforceNavigationBarContrast">false</item>' \
		'    </style>' \
		'</resources>' \
		> "$(1)/values/app.xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<vector xmlns:android="http://schemas.android.com/apk/res/android"' \
		'    xmlns:aapt="http://schemas.android.com/aapt"' \
		'    android:width="108dp"' \
		'    android:height="108dp"' \
		'    android:viewportWidth="512"' \
		'    android:viewportHeight="512">' \
		'    <path android:pathData="M112,0L400,0A112,112 0 0 1 512,112L512,400A112,112 0 0 1 400,512L112,512A112,112 0 0 1 0,400L0,112A112,112 0 0 1 112,0z" android:fillColor="#FF19181A" />' \
		'    <path android:pathData="M256,108L256,404" android:strokeWidth="38" android:strokeLineCap="round" android:strokeLineJoin="round">' \
		'        <aapt:attr name="android:strokeColor">' \
		'            <gradient android:startX="0" android:startY="0" android:endX="512" android:endY="512" android:type="linear">' \
		'                <item android:offset="0" android:color="#FFFFD866" />' \
		'                <item android:offset="1" android:color="#FFFC9867" />' \
		'            </gradient>' \
		'        </aapt:attr>' \
		'    </path>' \
		'    <path android:pathData="M332,162H214a52,52 0 0,0 0,104h84a52,52 0 0,1 0,104H174" android:strokeWidth="38" android:strokeLineCap="round" android:strokeLineJoin="round">' \
		'        <aapt:attr name="android:strokeColor">' \
		'            <gradient android:startX="0" android:startY="0" android:endX="512" android:endY="512" android:type="linear">' \
		'                <item android:offset="0" android:color="#FFFFD866" />' \
		'                <item android:offset="1" android:color="#FFFC9867" />' \
		'            </gradient>' \
		'        </aapt:attr>' \
		'    </path>' \
		'</vector>' \
		> "$(1)/drawable/ic_launcher.xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<vector xmlns:android="http://schemas.android.com/apk/res/android"' \
		'    android:width="24dp"' \
		'    android:height="24dp"' \
		'    android:viewportWidth="24"' \
		'    android:viewportHeight="24">' \
		'    <path' \
		'        android:fillColor="#FFFFFF"' \
		'        android:pathData="M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM13,17h-2v-1.2c-1.4,-0.3 -2.3,-1.2 -2.4,-2.5h1.7c0.1,0.7 0.7,1.2 1.7,1.2 1,0 1.6,-0.5 1.6,-1.1 0,-0.6 -0.4,-1 -1.8,-1.3 -1.8,-0.4 -2.9,-1.1 -2.9,-2.7 0,-1.3 0.9,-2.2 2.1,-2.5V5.5h2v1.3c1.2,0.3 2,1.1 2.2,2.4h-1.7c-0.1,-0.6 -0.6,-1.1 -1.5,-1.1 -0.9,0 -1.4,0.4 -1.4,1 0,0.6 0.5,0.9 1.9,1.2 1.8,0.4 2.8,1.1 2.8,2.8 0,1.4 -0.9,2.3 -2.3,2.7V17z" />' \
		'</vector>' \
		> "$(1)/drawable/ic_notification.xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<full-backup-content>' \
		'    <include domain="sharedpref" path="financas_prefs.xml" />' \
		'    <include domain="file" path="financas_data.json" />' \
		'</full-backup-content>' \
		> "$(1)/xml/backup_rules.xml"
	@printf '%s\n' \
		'<?xml version="1.0" encoding="utf-8"?>' \
		'<data-extraction-rules>' \
		'    <cloud-backup>' \
		'        <include domain="sharedpref" path="financas_prefs.xml" />' \
		'        <include domain="file" path="financas_data.json" />' \
		'    </cloud-backup>' \
		'    <device-transfer>' \
		'        <include domain="sharedpref" path="financas_prefs.xml" />' \
		'        <include domain="file" path="financas_data.json" />' \
		'    </device-transfer>' \
		'</data-extraction-rules>' \
		> "$(1)/xml/data_extraction_rules.xml"
endef

define run_apk_pipeline
	$(call write_res,$(OUT_DIR)/$(1)/res)
	@set -euo pipefail; \
	JAVA_HOME="$(JAVA_HOME_AUTO)"; \
	if [ -z "$$JAVA_HOME" ]; then echo "JDK não encontrado. Execute make setup."; exit 1; fi; \
	export HOME="$(FAKE_HOME)" TMPDIR="$(TMP_BASE)" ANDROID_USER_HOME="$(ANDROID_USER_HOME)"; \
	WORK="$(OUT_DIR)/$(1)"; \
	rm -rf "$$WORK/gen" "$$WORK/classes" "$$WORK/dex" "$$WORK/compiled_res.zip" "$$WORK/base.apk" "$$WORK/unaligned.apk" "$$WORK/aligned.apk" "$$WORK/classes.jar" "$$WORK/sources.txt"; \
	mkdir -p "$$WORK/gen" "$$WORK/classes" "$$WORK/dex"; \
	"$(AAPT2)" compile --dir "$$WORK/res" -o "$$WORK/compiled_res.zip"; \
	"$(AAPT2)" link -o "$$WORK/base.apk" -I "$(ANDROID_JAR)" --manifest "$(MANIFEST)" \
		--java "$$WORK/gen" --min-sdk-version "$(MIN_SDK)" --target-sdk-version "$(TARGET_SDK)" \
		--version-code "$(VERSION_CODE)" --version-name "$(VERSION_NAME)" --auto-add-overlay \
		$(3) "$$WORK/compiled_res.zip"; \
	find "$$WORK/gen" -name '*.java' > "$$WORK/sources.txt"; \
	echo "$(JAVA_SRC)" >> "$$WORK/sources.txt"; \
	"$$JAVA_HOME/bin/javac" -J-Xmx$(MAX_HEAP) -J-Djava.io.tmpdir="$(TMP_BASE)" \
		-encoding UTF-8 --release 17 -Xlint:deprecation -cp "$(ANDROID_JAR)" -d "$$WORK/classes" @"$$WORK/sources.txt"; \
	"$$JAVA_HOME/bin/jar" -J-Xmx128m cf "$$WORK/classes.jar" -C "$$WORK/classes" .; \
	"$$JAVA_HOME/bin/java" -Xmx$(MAX_HEAP) -Djava.io.tmpdir="$(TMP_BASE)" \
		-cp "$(D8_JAR)" com.android.tools.r8.D8 --min-api "$(MIN_SDK)" $(4) \
		--lib "$(ANDROID_JAR)" --output "$$WORK/dex" "$$WORK/classes.jar"; \
	cp "$$WORK/base.apk" "$$WORK/unaligned.apk"; \
	(cd "$$WORK/dex" && zip -q -j -u "$$WORK/unaligned.apk" classes*.dex); \
	"$(ZIPALIGN)" -f -p 4 "$$WORK/unaligned.apk" "$$WORK/aligned.apk"; \
	SP="$${STORE_PASS:-}"; \
	KP="$${KEY_PASS:-}"; \
	if [ -z "$$SP" ]; then SP="android"; fi; \
	if [ -z "$$KP" ]; then KP="$$SP"; fi; \
	if [ $${#SP} -lt 6 ] || [ $${#KP} -lt 6 ]; then \
		echo "Erro: STORE_PASS e KEY_PASS devem ter pelo menos 6 caracteres." >&2; \
		exit 1; \
	fi; \
	STORE_PASS="$$SP" KEY_PASS="$$KP" "$$JAVA_HOME/bin/java" -Xmx$(MAX_HEAP) -Djava.io.tmpdir="$(TMP_BASE)" -Duser.home="$(FAKE_HOME)" \
		-jar "$(APKSIGNER_JAR)" sign --ks "$(KEYSTORE)" --ks-key-alias "$(KEY_ALIAS)" \
		--ks-pass env:STORE_PASS --key-pass env:KEY_PASS --out "$(2)" "$$WORK/aligned.apk"; \
	"$$JAVA_HOME/bin/java" -Xmx$(MAX_HEAP) -jar "$(APKSIGNER_JAR)" verify "$(2)"; \
	echo "==> APK ($(1)) pronto em: $(2)"
endef

debug: init-dirs install-jdk install-sdk keystore ## Compila APK Debug automaticamente
	$(call run_apk_pipeline,debug,$(DEBUG_APK),--debug-mode,--debug)

release: init-dirs install-jdk install-sdk keystore ## Compila APK Release automaticamente
	$(call run_apk_pipeline,release,$(RELEASE_APK),,--release)

install: debug ## Instala o APK Debug via adb
	HOME="$(FAKE_HOME)" ANDROID_USER_HOME="$(ANDROID_USER_HOME)" "$(ADB)" install -r "$(DEBUG_APK)"

log: ## Mostra logs do app via adb logcat
	HOME="$(FAKE_HOME)" ANDROID_USER_HOME="$(ANDROID_USER_HOME)" "$(ADB)" logcat -v brief Financas:V AndroidRuntime:E *:S

clean: ## Limpa saídas de compilação
	@rm -rf "$(OUT_DIR)" "$(TMP_BASE)"

distclean: clean ## Remove .build/ inteiro
	@rm -rf "$(BUILD_DIR)"
