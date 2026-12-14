# Fitech Blog Android App

Native Android app starter for Fitech Nig Ltd, written in Java.

## Features
- Latest published posts loaded from the existing WordPress site.
- Search and topic filters.
- In-app article reader and full website view.
- About and Contact screens.

## WordPress source
https://fitechng.wordpress.com

REST API: https://fitechng.wordpress.com/wp-json/wp/v2/posts?per_page=30&_embed

## Build
The GitHub Actions workflow will build a debug APK and upload it as an artifact.

Open this project in Android Studio, sync Gradle, then choose Build > Build APK(s).

Package ID: `com.fitechng.blog`  
Minimum Android: 6.0 (API 23)  
Target SDK: 35