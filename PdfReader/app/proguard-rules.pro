# PDFBox-Android loads fonts and resources reflectively.
-keep class com.tom_roush.pdfbox.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn org.bouncycastle.**

# Keep Room-generated implementations (Room ships consumer rules too; this is a safety net).
-keep class * extends androidx.room.RoomDatabase
