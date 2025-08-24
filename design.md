text
# Reddit Media Grabber – Android Bulk Downloader App Design

## Overview

**Reddit Media Grabber** is a lightweight Android application that enables users to bulk-download all media (images, videos) from any public Reddit post with a single tap. Users simply share a Reddit post to the app from their mobile device; the app captures the URL and automatically downloads all media files in the background, notifying the user via a toast when all downloads are complete.

---

## Features

- **Share Integration:** App appears in Android's share menu. User shares any Reddit post to the app.
- **Automatic Media Extraction:** Captures the shared Reddit post URL and parses for all media links (including Reddit galleries and videos).
- **Bulk Background Download:** Downloads all detected media files in the background, storing them in the selected device folder.
- **Completion Notification:** On finishing all downloads, a Toast notification informs the user.
- **Minimal Permissions:** Requests only needed storage access.
- **Lightweight UI:** A simple progress UI and error/success summary.
- **Modern Android Compatibility:** Designed for API 23+ for broad device support.
- **Scoped Storage:** Respects user privacy and new Android storage rules.

---

## Architecture

| Layer               | Responsibility                                                        |
|---------------------|-----------------------------------------------------------------------|
| **UI Layer**        | Main activity (showing progress + summary); minimal configuration     |
| **Intent Receiver** | Handles incoming share intents (ACTION_SEND, text/plain)              |
| **URL Parser**      | Fetches and parses Reddit post data from `.json` endpoint             |
| **Downloader**      | Background downloads (using WorkManager or coroutines)                |
| **Storage Manager** | Manages local file saving in scoped user-selected location            |
| **Notifier**        | Toasts user when all downloads are complete                           |

---

## Flow Diagram

[User shares Reddit Post]
↓
[App receives Share Intent]
↓
[Extract Reddit Post URL]
↓
[Fetch .json Reddit API]
↓
[Parse gallery/media URLs]
↓
[Bulk Download in Background]
↓
[Show Completion Toast]

text

---

## Implementation Details

### 1. Share Intent Handler

- Register `"android.intent.action.SEND"` with `text/plain` in your manifest:
    ```
    <intent-filter>
        <action android:name="android.intent.action.SEND"/>
        <category android:name="android.intent.category.DEFAULT"/>
        <data android:mimeType="text/plain"/>
    </intent-filter>
    ```
- In your Activity/Receiver, extract the shared URL from the intent.

### 2. Reddit Post Parsing

- Append `.json` to the Reddit post URL to fetch public post data:
    - Example: `https://www.reddit.com/r/Android/comments/postid.json`
- Parse media links:
    - **Image/GIF**: direct `url` field
    - **Gallery**: `media_metadata` (iterate for all items)
    - **Reddit Videos**: `media.reddit_video.fallback_url`
    - **Other Media**: handle if needed (skip external for MVP)

### 3. Background Download Logic

- Use Android **WorkManager** or **Coroutine + Service** for off-main-thread download.
    - Each media URL triggers an async file download with OkHttp/HttpURLConnection.
    - Save files with smart naming (`post_title_index.ext`) in the Downloads or user-chosen folder.
    - Track completed/failed downloads.

### 4. Notify User on Completion

- On finishing all downloads, show a `Toast` notification:  
    `"Download complete! X files saved."`

### 5. Storage Permissions

- Use Storage Access Framework (SAF) for choosing download location if required.
- For Android 10+, prefer scoped storage (no global permissions needed).

### 6. Minimal UI

- On launch: show download progress bar and file count (optional).
- After completion: show summary ("X succeeded, Y failed").

---

## File Structure

/src
/ui // MainActivity, progress overlays
/service // DownloadService, BroadcastReceiver
/parser // RedditJsonParser
/downloader // DownloadManager/Worker
/util // FileUtils, NetworkUtils

text

---

## Libraries & Tools

- **OkHttp** or **HttpURLConnection** — for networking
- **Gson** or **Kotlinx.serialization** — for JSON parsing
- **WorkManager** or **coroutines** — for background work
- **Glide/Picasso** *(optional)* — for image preview

---

## Example: Download Worker (Pseudocode)

class DownloadWorker(...) : CoroutineWorker(...) {
override suspend fun doWork(): Result {
val urls = inputData.getStringArray("MEDIA_URLS")
var success = 0
urls?.forEach { url ->
if (downloadFile(url)) success++
}
showToast("Download complete! $success / ${urls.size} files saved.")
return Result.success()
}
}

text

---

## User Experience

1. User browses Reddit, finds a post with multiple media files.
2. User taps "Share", selects "Reddit Media Grabber".
3. App grabs URL, downloads all images/videos in background.
4. When done, a toast notification summarizes the result.

---

## Notes & Limitations

- Only processes public Reddit posts.
- Handles Reddit-hosted galleries, images, and videos.
- Additional features (future): choose download location, retry failed files, support external video hosts.

---

## References

- [WorkManager Guide – Android Docs][6]
- [Reddit Public Post Structure][4]
- [Android Share Intent Example][6][9][11]