# Gson reads these DTOs reflectively. Keep them if release minification is
# enabled later.
-keep class ps.wisal.app.core.network.dto.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
