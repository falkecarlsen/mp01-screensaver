plugins {
	id("com.android.application")
}

android {
	namespace = "io.github.falkecarlsen.mp01screensaver"
	compileSdk = 37
	buildToolsVersion = "37.0.0"

	defaultConfig {
		applicationId = "io.github.falkecarlsen.mp01screensaver"
		minSdk = 34
		// The phone's Android 14: only behaviour tested on it. Raise to 35 with the official A15 (edge-to-edge in settings).
		targetSdk = 34
		versionCode = 19
		versionName = "0.19"
	}

	buildTypes {
		release {
			isMinifyEnabled = false
			signingConfig = signingConfigs.getByName("debug")
		}
	}
	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}
}

dependencies {
	testImplementation("junit:junit:4.13.2")
}
