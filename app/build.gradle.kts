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
		targetSdk = 37
		versionCode = 14
		versionName = "0.14"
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
