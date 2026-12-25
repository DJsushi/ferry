# The engine library unzips Python with commons-compress, which creates its zip field classes by reflection.
-keep class org.apache.commons.compress.archivers.zip.** implements org.apache.commons.compress.archivers.zip.ZipExtraField { <init>(); }

# Jackson fills yt-dlp's metadata into these by reflection.
-keep class com.yausername.youtubedl_android.mapper.** { *; }
-keepattributes *Annotation*,Signature

# ReadLinks stores these; stable names keep an update from reading one field as another.
-keep class dev.gaens.ferry.** implements java.io.Serializable { <fields>; }
