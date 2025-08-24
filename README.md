# Reddit Media Grabber

Bulk-download Reddit-hosted media (images, galleries, videos) from a shared Reddit post.

## Build (Windows PowerShell)

```powershell
# Ensure JAVA_HOME points to JDK 17+ (22 works)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-22"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

# Build Debug APK
./gradlew.bat :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Test
```powershell
./gradlew.bat :app:testDebugUnitTest --tests "com.example.redditmediagrabber.RedditParserTest"
```

## Use
- Share a Reddit post to the app. It detects media and downloads to Downloads/RedditMedia (API 29+) or app external files on older Android.

